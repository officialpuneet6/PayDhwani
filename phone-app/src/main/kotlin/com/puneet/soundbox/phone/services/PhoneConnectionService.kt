package com.puneet.soundbox.phone.services

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import androidx.core.app.NotificationCompat
import com.puneet.soundbox.phone.MainActivity
import com.puneet.soundbox.phone.R
import com.puneet.soundbox.phone.database.SoundBoxDatabase
import com.puneet.soundbox.phone.networking.ConnectionStatus
import com.puneet.soundbox.phone.networking.PhoneWebSocketClient
import com.puneet.soundbox.shared.config.AppConfig
import com.puneet.soundbox.shared.models.DeviceIdentity
import com.puneet.soundbox.shared.models.PaymentEvent
import com.puneet.soundbox.shared.networking.CloudRelayManager
import com.puneet.soundbox.shared.networking.SupabaseClient
import com.puneet.soundbox.shared.protocol.WebSocketEnvelope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class PhoneConnectionService : Service() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var database: SoundBoxDatabase
    private lateinit var client: PhoneWebSocketClient
    private var cloudRelay: CloudRelayManager? = null
    private val supabase = SupabaseClient.getInstance()
    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    @Volatile
    private var activeToken: String? = null
    @Volatile
    private var activeIp: String? = null
    @Volatile
    private var activePort: Int = 8088

    override fun onCreate() {
        super.onCreate()
        instance = this
        database = SoundBoxDatabase.getDatabase(this)
        acquireWakeLock()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification("Initializing PayDhwani link..."))
        ConnectionWatchdogWorker.schedule(this)

        // Ensure NotificationListenerService stays bound across restarts/updates
        requestNotificationListenerRebind()

        // 1. High-Speed Local LAN WebSocket Client
        client = PhoneWebSocketClient(
            onAckReceived = { messageId ->
                scope.launch {
                    database.paymentEventDao().markSynced(messageId)
                }
            }
        )

        // 2. Cloud Relay for Remote Mobile Data (4G/5G) / Anywhere Network
        cloudRelay = CloudRelayManager("PHONE")

        scope.launch {
            cloudRelay?.isCloudConnectedFlow?.collect { isCloud ->
                _isCloudRelayActiveFlow.value = isCloud
                updateStatusText()
            }
        }

        // 3. Supabase Realtime State
        scope.launch {
            supabase.isRealtimeConnected.collect { isSupabaseOnline ->
                _isSupabaseActiveFlow.value = isSupabaseOnline
                updateStatusText()
            }
        }

        // Observe local WebSocket connection status
        scope.launch {
            client.status.collectLatest { status ->
                _connectionStatusFlow.value = status
                updateStatusText()
            }
        }

        // Register NetworkCallback so switching Wi-Fi <-> 4G/5G reconnects immediately
        registerNetworkCallback()

        // Observe active pairing and auto-connect LAN, Cloud & Supabase Realtime
        scope.launch {
            database.pairingDao().getActivePairing().collectLatest { pairing ->
                if (pairing != null && pairing.isActive) {
                    activeToken = pairing.pairingToken
                    activeIp = pairing.ipAddress
                    activePort = pairing.port
                    _pairedTvNameFlow.value = pairing.tvDeviceName

                    // Connect Local Wi-Fi
                    if (pairing.ipAddress.isNotBlank()) {
                        client.connect(pairing.ipAddress, pairing.port, pairing.pairingToken)
                    }

                    // Connect Supabase Realtime WebSocket on Phone too (so instant broadcast works!)
                    supabase.connectRealtime(pairing.pairingToken)

                    // Connect Remote Cloud Relay
                    cloudRelay?.start(pairing.pairingToken)

                    // Sync & Register with Supabase
                    val myIdentity = DeviceIdentity(
                        deviceId = Build.MODEL,
                        deviceName = "${Build.MANUFACTURER} ${Build.MODEL}",
                        deviceType = "PHONE",
                        appVersion = AppConfig.VERSION_NAME
                    )
                    supabase.registerDevice(myIdentity, pairing.pairingToken)
                    supabase.validateAndConsumePairing(pairing.pairingToken)
                } else {
                    activeToken = null
                    activeIp = null
                    _pairedTvNameFlow.value = "No TV Paired"
                    client.disconnect()
                    cloudRelay?.disconnect()
                    supabase.disconnectRealtime()
                }
            }
        }
    }

    private fun acquireWakeLock() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PayDhwani:PhoneConnectionLock").apply {
                setReferenceCounted(false)
                acquire(24 * 60 * 60 * 1000L)
            }
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            @Suppress("DEPRECATION")
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                WifiManager.WIFI_MODE_FULL_LOW_LATENCY
            } else {
                WifiManager.WIFI_MODE_FULL_HIGH_PERF
            }
            wifiLock = wm?.createWifiLock(mode, "PayDhwani:WifiLock")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        } catch (_: Exception) {}
    }

    private fun requestNotificationListenerRebind() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                NotificationListenerService.requestRebind(
                    ComponentName(this, PuneetNotificationListener::class.java)
                )
            } catch (_: Exception) {}
        }
    }

    private fun registerNetworkCallback() {
        try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            connectivityManager = cm
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            val cb = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    val token = activeToken ?: return
                    supabase.reconnectIfNeeded()
                    cloudRelay?.start(token)
                    val ip = activeIp
                    if (!ip.isNullOrBlank() && _connectionStatusFlow.value != ConnectionStatus.AUTHENTICATED) {
                        client.connect(ip, activePort, token)
                    }
                }
            }
            networkCallback = cb
            cm.registerNetworkCallback(request, cb)
        } catch (_: Exception) {}
    }

    private fun updateStatusText() {
        val wsStatus = _connectionStatusFlow.value
        val isCloud = _isCloudRelayActiveFlow.value
        val isSupabase = _isSupabaseActiveFlow.value

        val statusText = when {
            wsStatus == ConnectionStatus.AUTHENTICATED && isSupabase -> "Connected (Wi-Fi + Supabase Cloud)"
            wsStatus == ConnectionStatus.AUTHENTICATED -> "Connected via Local Wi-Fi"
            isSupabase -> "Connected via Supabase Cloud (4G/5G)"
            isCloud -> "Connected via Cloud Relay (4G/5G)"
            activeToken != null -> "Reconnecting to ${_pairedTvNameFlow.value}..."
            else -> "Ready to pair with PayDhwani TV"
        }
        updateNotification(statusText)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_DISPATCH_EVENT) {
            val eventJson = intent.getStringExtra(EXTRA_EVENT_JSON)
            if (!eventJson.isNullOrBlank()) {
                try {
                    val event = WebSocketEnvelope.json.decodeFromString(PaymentEvent.serializer(), eventJson)
                    dispatchPaymentInternal(event)
                } catch (_: Exception) {}
            }
        }
        return START_STICKY
    }

    private fun dispatchPaymentInternal(event: PaymentEvent) {
        scope.launch {
            var token = activeToken
            if (token.isNullOrBlank()) {
                val pairing = database.pairingDao().getActivePairing().firstOrNull()
                if (pairing != null && pairing.isActive) {
                    token = pairing.pairingToken
                    activeToken = token
                    activeIp = pairing.ipAddress
                    activePort = pairing.port
                }
            }

            // 1. Dispatch through local LAN WebSocket (if on same network)
            client.dispatchPayment(event)

            // 2. Dispatch through Supabase Realtime & PostgreSQL Database (Global Connectivity)
            if (!token.isNullOrBlank()) {
                supabase.insertPaymentEvent(event, token)
                // 3. Fallback Cloud Relay (MQTT)
                cloudRelay?.publishPaymentEvent(event, token)
            }
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        // Auto-revive service if user swipes app from Recents
        try {
            val restartIntent = Intent(applicationContext, BootReceiver::class.java).apply {
                action = Intent.ACTION_BOOT_COMPLETED
            }
            val pi = PendingIntent.getBroadcast(
                applicationContext,
                9001,
                restartIntent,
                PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
            )
            val am = getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            am?.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + 1000L, pi)
        } catch (_: Exception) {}
    }

    override fun onDestroy() {
        try {
            networkCallback?.let { connectivityManager?.unregisterNetworkCallback(it) }
        } catch (_: Exception) {}
        try {
            wakeLock?.release()
        } catch (_: Exception) {}
        try {
            wifiLock?.release()
        } catch (_: Exception) {}
        client.disconnect()
        cloudRelay?.disconnect()
        supabase.disconnectRealtime()
        instance = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "PayDhwani Connection Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps PayDhwani connected to your TV"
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
            .setContentTitle("PayDhwani")
            .setContentText(statusText)
            .setSmallIcon(R.drawable.ic_soundbox_logo)
            .setContentIntent(pi)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    private fun updateNotification(text: String) {
        try {
            val manager = getSystemService(NotificationManager::class.java)
            manager?.notify(NOTIFICATION_ID, buildNotification(text))
        } catch (_: Exception) {}
    }

    companion object {
        private const val CHANNEL_ID = "paydhwani_foreground"
        private const val NOTIFICATION_ID = 1001

        const val ACTION_DISPATCH_EVENT = "com.puneet.soundbox.ACTION_DISPATCH"
        const val EXTRA_EVENT_JSON = "extra_event_json"

        @Volatile
        private var instance: PhoneConnectionService? = null

        private val _connectionStatusFlow = MutableStateFlow(ConnectionStatus.DISCONNECTED)
        val connectionStatusFlow: StateFlow<ConnectionStatus> = _connectionStatusFlow.asStateFlow()

        private val _isCloudRelayActiveFlow = MutableStateFlow(false)
        val isCloudRelayActiveFlow: StateFlow<Boolean> = _isCloudRelayActiveFlow.asStateFlow()

        private val _isSupabaseActiveFlow = MutableStateFlow(false)
        val isSupabaseActiveFlow: StateFlow<Boolean> = _isSupabaseActiveFlow.asStateFlow()

        private val _pairedTvNameFlow = MutableStateFlow("No TV Paired")
        val pairedTvNameFlow: StateFlow<String> = _pairedTvNameFlow.asStateFlow()

        val isTvConnected: Boolean
            get() = _connectionStatusFlow.value == ConnectionStatus.AUTHENTICATED ||
                    _isSupabaseActiveFlow.value ||
                    _isCloudRelayActiveFlow.value

        fun dispatchPaymentEvent(context: Context, event: PaymentEvent) {
            val currentInstance = instance
            if (currentInstance != null) {
                currentInstance.dispatchPaymentInternal(event)
            } else {
                val intent = Intent(context, PhoneConnectionService::class.java).apply {
                    action = ACTION_DISPATCH_EVENT
                    putExtra(EXTRA_EVENT_JSON, WebSocketEnvelope.json.encodeToString(PaymentEvent.serializer(), event))
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun startService(context: Context) {
            val intent = Intent(context, PhoneConnectionService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
