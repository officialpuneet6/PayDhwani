package com.puneet.soundbox.tv.networking

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.puneet.soundbox.shared.config.AppConfig
import com.puneet.soundbox.shared.models.AnnouncementConfig
import com.puneet.soundbox.shared.models.DeviceIdentity
import com.puneet.soundbox.shared.models.PaymentEvent
import com.puneet.soundbox.shared.networking.CloudRelayManager
import com.puneet.soundbox.shared.networking.SupabaseClient
import com.puneet.soundbox.shared.security.TokenGenerator
import com.puneet.soundbox.shared.validation.DuplicateDetector
import com.puneet.soundbox.shared.validation.DuplicateEvaluation
import com.puneet.soundbox.tv.MainActivity
import com.puneet.soundbox.tv.R
import com.puneet.soundbox.tv.audio.SoundManager
import com.puneet.soundbox.tv.audio.VoiceManager
import com.puneet.soundbox.tv.overlay.OverlayManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TvServerService : Service() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var server: TvWebSocketServer? = null
    private var cloudRelay: CloudRelayManager? = null
    private val supabase = SupabaseClient.getInstance()
    private val duplicateDetector = DuplicateDetector()

    private var wakeLock: PowerManager.WakeLock? = null
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private lateinit var soundManager: SoundManager
    private lateinit var voiceManager: VoiceManager
    private lateinit var overlayManager: OverlayManager

    override fun onCreate() {
        super.onCreate()
        instance = this
        soundManager = SoundManager(this)
        voiceManager = VoiceManager(this)
        overlayManager = OverlayManager(this)

        acquireWakeLock()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification("PayDhwani TV Active (Supabase + LAN)"))

        // Load or generate persistent pairing token
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        var token = prefs.getString(KEY_TOKEN, null)
        if (token.isNullOrBlank()) {
            token = TokenGenerator.generatePairingCode(6)
            prefs.edit().putString(KEY_TOKEN, token).apply()
        }
        currentPairingToken = token

        val port = 8088
        val ip = NetworkUtils.getLocalIpAddress(this)
        _serverIpFlow.value = ip
        _serverPortFlow.value = port

        // 1. Start Local WebSocket Server (Fast Local LAN)
        try {
            server = TvWebSocketServer(
                port = port,
                expectedToken = token,
                onPaymentReceived = { event ->
                    handleIncomingPayment(event)
                },
                onConfigReceived = { config ->
                    _currentConfigFlow.value = config
                    voiceManager.updateConfig(config)
                    overlayManager.updateConfig(config)
                },
                onClientStatusChanged = { count, clientName ->
                    _connectedClientCountFlow.value = count
                    _connectedPhoneNameFlow.value = clientName ?: if (count > 0) "Connected Phone" else "No Device Paired"
                }
            )
            server?.start()
        } catch (_: Exception) {}

        // 2. Start Cloud Relay (MQTT Fallback)
        cloudRelay = CloudRelayManager("TV", onEventReceived = { event ->
            handleIncomingPayment(event)
        }).also {
            it.start(token)
            scope.launch {
                it.isCloudConnectedFlow.collect { isCloudOnline ->
                    _isCloudRelayOnlineFlow.value = isCloudOnline
                }
            }
        }

        // 3. Connect to Supabase Realtime (Primary Cloud Connection)
        val tvIdentity = DeviceIdentity(
            deviceId = "tv_${Build.MODEL.replace(" ", "_")}",
            deviceName = "${Build.MANUFACTURER} PayDhwani TV",
            deviceType = "ANDROID_TV",
            appVersion = AppConfig.VERSION_NAME
        )
        scope.launch {
            supabase.registerDevice(tvIdentity, token)
            supabase.createPairingSession(token, tvIdentity.deviceId, tvIdentity.deviceName, ip)
        }

        supabase.connectRealtime(token) { incomingEvent ->
            handleIncomingPayment(incomingEvent)
        }

        scope.launch {
            supabase.isRealtimeConnected.collect { isOnline ->
                _isSupabaseOnlineFlow.value = isOnline
            }
        }

        registerNetworkCallback(token)
    }

    private fun registerNetworkCallback(token: String) {
        try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            connectivityManager = cm
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            val cb = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    val refreshedIp = NetworkUtils.getLocalIpAddress(this@TvServerService)
                    _serverIpFlow.value = refreshedIp
                    supabase.reconnectIfNeeded()
                    cloudRelay?.start(token)
                }
            }
            networkCallback = cb
            cm.registerNetworkCallback(request, cb)
        } catch (_: Exception) {}
    }

    private fun handleIncomingPayment(event: PaymentEvent) {
        // Prevent duplicate announcements between LAN, Cloud Relay & Supabase
        val eval = duplicateDetector.evaluate(event)
        if (eval is DuplicateEvaluation.Duplicate) {
            return
        }

        val eventToAnnounce = if (eval is DuplicateEvaluation.UpgradeEvidence) eval.mergedEvent else event

        // 1. Play sound chime
        if (_currentConfigFlow.value.soundEffectsEnabled) {
            soundManager.playChime(_currentConfigFlow.value.volume)
        }

        // 2. Announce via Hindi Voice
        if (_currentConfigFlow.value.voiceEnabled) {
            voiceManager.announce(eventToAnnounce)
        }

        // 3. Show Floating Overlay Popup on TV (Top-Right Corner)
        overlayManager.showPaymentAlert(eventToAnnounce)

        // 4. Update UI History list
        val currentList = _recentEventsFlow.value.toMutableList()
        currentList.add(0, eventToAnnounce)
        _recentEventsFlow.value = currentList.take(50)
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PayDhwani:TvWakeLock").apply {
            setReferenceCounted(false)
            acquire(24 * 60 * 60 * 1000L) // 24 hours
        }
    }

    override fun onDestroy() {
        try {
            networkCallback?.let { connectivityManager?.unregisterNetworkCallback(it) }
        } catch (_: Exception) {}
        try {
            server?.stop()
        } catch (_: Exception) {}
        cloudRelay?.disconnect()
        supabase.disconnectRealtime()
        wakeLock?.release()
        soundManager.release()
        voiceManager.release()
        overlayManager.dismissAll()
        instance = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "PayDhwani TV Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(statusText: String): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pi = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("PayDhwani TV")
            .setContentText(statusText)
            .setSmallIcon(R.drawable.tv_banner)
            .setContentIntent(pi)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "tv_paydhwani_channel"
        private const val NOTIFICATION_ID = 2002
        private const val PREFS_NAME = "paydhwani_tv_prefs"
        private const val KEY_TOKEN = "pairing_token"

        @Volatile
        private var instance: TvServerService? = null

        var currentPairingToken: String = ""
            private set

        private val _serverIpFlow = MutableStateFlow("127.0.0.1")
        val serverIpFlow = _serverIpFlow.asStateFlow()

        private val _serverPortFlow = MutableStateFlow(8088)
        val serverPortFlow = _serverPortFlow.asStateFlow()

        private val _connectedClientCountFlow = MutableStateFlow(0)
        val connectedClientCountFlow = _connectedClientCountFlow.asStateFlow()

        private val _connectedPhoneNameFlow = MutableStateFlow("No Device Paired")
        val connectedPhoneNameFlow = _connectedPhoneNameFlow.asStateFlow()

        private val _isCloudRelayOnlineFlow = MutableStateFlow(false)
        val isCloudRelayOnlineFlow = _isCloudRelayOnlineFlow.asStateFlow()

        private val _isSupabaseOnlineFlow = MutableStateFlow(false)
        val isSupabaseOnlineFlow = _isSupabaseOnlineFlow.asStateFlow()

        private val _recentEventsFlow = MutableStateFlow<List<PaymentEvent>>(emptyList())
        val recentEventsFlow = _recentEventsFlow.asStateFlow()

        private val _currentConfigFlow = MutableStateFlow(AnnouncementConfig())
        val currentConfigFlow = _currentConfigFlow.asStateFlow()

        fun updateConfig(config: AnnouncementConfig) {
            _currentConfigFlow.value = config
            instance?.voiceManager?.updateConfig(config)
            instance?.overlayManager?.updateConfig(config)
            instance?.server?.broadcastConfig(config)
        }

        fun triggerTestPayment(event: PaymentEvent) {
            instance?.handleIncomingPayment(event)
        }

        fun resetPairingToken(context: Context): String {
            val newToken = TokenGenerator.generatePairingCode(6)
            currentPairingToken = newToken
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_TOKEN, newToken).apply()
            instance?.cloudRelay?.start(newToken)
            instance?.supabase?.connectRealtime(newToken) { event ->
                instance?.handleIncomingPayment(event)
            }
            return newToken
        }

        fun startService(context: Context) {
            val intent = Intent(context, TvServerService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
