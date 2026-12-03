package com.puneet.soundbox.shared.networking

import com.puneet.soundbox.shared.config.AppConfig
import com.puneet.soundbox.shared.models.DeviceIdentity
import com.puneet.soundbox.shared.models.EvidenceType
import com.puneet.soundbox.shared.models.PaymentEvent
import com.puneet.soundbox.shared.models.PaymentSource
import com.puneet.soundbox.shared.models.VerificationStatus
import com.puneet.soundbox.shared.validation.PaymentValidator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

@Serializable
data class SupabasePaymentRecord(
    val event_id: String,
    val amount: Double,
    val currency: String = "INR",
    val sender_name: String? = null,
    val transaction_reference: String? = null,
    val payment_source: String,
    val evidence_type: String,
    val verification_status: String,
    val pairing_token: String,
    val is_demo: Boolean = false,
    val source_device_id: String = ""
)

@Serializable
data class SupabasePairingSession(
    val pairing_token: String,
    val pairing_token_hash: String,
    val target_device_id: String,
    val target_device_name: String,
    val target_ip: String? = null,
    val target_port: Int = 8088,
    val is_used: Boolean = false,
    val expires_at: String
)

class SupabaseClient private constructor() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val httpClient = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonSerializer = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private var realtimeWebSocket: WebSocket? = null
    private var heartbeatJob: Job? = null
    private var reconnectJob: Job? = null
    private var currentTopic: String? = null
    private var currentPairingToken: String? = null
    private var onPaymentReceivedCallback: ((PaymentEvent) -> Unit)? = null
    private val refCounter = AtomicInteger(1)
    private val shouldStayConnected = AtomicBoolean(false)
    private val pendingBroadcastQueue = ConcurrentLinkedQueue<Pair<PaymentEvent, String>>()

    private val _isRealtimeConnected = MutableStateFlow(false)
    val isRealtimeConnected: StateFlow<Boolean> = _isRealtimeConnected.asStateFlow()

    // -------------------------------------------------------------------------
    // REST API METHODS
    // -------------------------------------------------------------------------

    suspend fun insertPaymentEvent(event: PaymentEvent, pairingToken: String): Boolean {
        val normalizedToken = pairingToken.trim().uppercase()
        if (normalizedToken.isBlank()) return false

        // Broadcast immediately via Realtime WebSocket for lowest latency (<100ms)
        broadcastPaymentViaRealtime(event, normalizedToken)

        val record = SupabasePaymentRecord(
            event_id = event.eventId,
            amount = event.amount,
            currency = event.currency,
            sender_name = event.senderDisplayName,
            transaction_reference = event.transactionReference,
            payment_source = event.source.name,
            evidence_type = event.evidenceType.name,
            verification_status = event.verificationStatus.name,
            pairing_token = normalizedToken,
            is_demo = event.isDemo,
            source_device_id = event.deviceId
        )

        return try {
            val jsonBody = jsonSerializer.encodeToString(SupabasePaymentRecord.serializer(), record)
            val request = Request.Builder()
                .url("${AppConfig.SUPABASE_URL}/rest/v1/payment_events")
                .addHeader("apikey", AppConfig.SUPABASE_PUBLISHABLE_KEY)
                .addHeader("Authorization", "Bearer ${AppConfig.SUPABASE_PUBLISHABLE_KEY}")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "return=minimal")
                .post(jsonBody.toRequestBody("application/json".toMediaType()))
                .build()

            val response = httpClient.newCall(request).execute()
            val success = response.isSuccessful
            response.close()
            success
        } catch (_: Exception) {
            false
        }
    }

    suspend fun registerDevice(device: DeviceIdentity, pairingToken: String): Boolean {
        val body = buildJsonObject {
            put("device_id", device.deviceId)
            put("device_name", device.deviceName)
            put("device_type", device.deviceType)
            put("device_token", pairingToken.trim().uppercase())
            put("app_version", device.appVersion)
            put("is_active", true)
        }.toString()

        return try {
            val request = Request.Builder()
                .url("${AppConfig.SUPABASE_URL}/rest/v1/registered_devices?on_conflict=device_token,device_id")
                .addHeader("apikey", AppConfig.SUPABASE_PUBLISHABLE_KEY)
                .addHeader("Authorization", "Bearer ${AppConfig.SUPABASE_PUBLISHABLE_KEY}")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(body.toRequestBody("application/json".toMediaType()))
                .build()

            val response = httpClient.newCall(request).execute()
            val success = response.isSuccessful
            response.close()
            success
        } catch (_: Exception) {
            false
        }
    }

    suspend fun createPairingSession(
        pairingToken: String,
        targetDeviceId: String,
        targetDeviceName: String,
        targetIp: String?
    ): Boolean {
        val session = SupabasePairingSession(
            pairing_token = pairingToken.trim().uppercase(),
            pairing_token_hash = pairingToken.trim().uppercase(),
            target_device_id = targetDeviceId,
            target_device_name = targetDeviceName,
            target_ip = targetIp,
            target_port = 8088,
            is_used = false,
            expires_at = java.time.Instant.ofEpochMilli(System.currentTimeMillis() + 86400_000L).toString()
        )

        return try {
            val jsonBody = jsonSerializer.encodeToString(SupabasePairingSession.serializer(), session)
            val request = Request.Builder()
                .url("${AppConfig.SUPABASE_URL}/rest/v1/pairing_sessions?on_conflict=pairing_token")
                .addHeader("apikey", AppConfig.SUPABASE_PUBLISHABLE_KEY)
                .addHeader("Authorization", "Bearer ${AppConfig.SUPABASE_PUBLISHABLE_KEY}")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(jsonBody.toRequestBody("application/json".toMediaType()))
                .build()

            val response = httpClient.newCall(request).execute()
            val success = response.isSuccessful
            response.close()
            success
        } catch (_: Exception) {
            false
        }
    }

    suspend fun fetchPairingSession(pairingToken: String): SupabasePairingSession? {
        val token = pairingToken.trim().uppercase()
        if (token.isBlank()) return null

        return try {
            val request = Request.Builder()
                .url("${AppConfig.SUPABASE_URL}/rest/v1/pairing_sessions?pairing_token=eq.$token&limit=1")
                .addHeader("apikey", AppConfig.SUPABASE_PUBLISHABLE_KEY)
                .addHeader("Authorization", "Bearer ${AppConfig.SUPABASE_PUBLISHABLE_KEY}")
                .get()
                .build()

            val response = httpClient.newCall(request).execute()
            val body = response.body?.string()
            val success = response.isSuccessful
            response.close()

            if (success && !body.isNullOrBlank()) {
                val list = jsonSerializer.decodeFromString<List<SupabasePairingSession>>(body)
                list.firstOrNull()
            } else null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchLatestActivePairingSession(): SupabasePairingSession? {
        return try {
            val request = Request.Builder()
                .url("${AppConfig.SUPABASE_URL}/rest/v1/pairing_sessions?is_used=eq.false&order=created_at.desc&limit=1")
                .addHeader("apikey", AppConfig.SUPABASE_PUBLISHABLE_KEY)
                .addHeader("Authorization", "Bearer ${AppConfig.SUPABASE_PUBLISHABLE_KEY}")
                .get()
                .build()

            val response = httpClient.newCall(request).execute()
            val body = response.body?.string()
            val success = response.isSuccessful
            response.close()

            if (success && !body.isNullOrBlank()) {
                val list = jsonSerializer.decodeFromString<List<SupabasePairingSession>>(body)
                list.firstOrNull()
            } else null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun validateAndConsumePairing(pairingToken: String): Boolean {
        val token = pairingToken.trim().uppercase()
        val updateBody = buildJsonObject {
            put("is_used", true)
            put("used_at", java.time.Instant.now().toString())
        }.toString()

        return try {
            val request = Request.Builder()
                .url("${AppConfig.SUPABASE_URL}/rest/v1/pairing_sessions?pairing_token=eq.$token")
                .addHeader("apikey", AppConfig.SUPABASE_PUBLISHABLE_KEY)
                .addHeader("Authorization", "Bearer ${AppConfig.SUPABASE_PUBLISHABLE_KEY}")
                .addHeader("Content-Type", "application/json")
                .patch(updateBody.toRequestBody("application/json".toMediaType()))
                .build()

            val response = httpClient.newCall(request).execute()
            val success = response.isSuccessful
            response.close()
            success
        } catch (_: Exception) {
            false
        }
    }

    // -------------------------------------------------------------------------
    // SUPABASE REALTIME WEBSOCKET (Phoenix Channels Protocol)
    // -------------------------------------------------------------------------

    @Synchronized
    fun connectRealtime(pairingToken: String, onPaymentReceived: (PaymentEvent) -> Unit = {}) {
        val token = pairingToken.trim().uppercase()
        if (token.isBlank()) return

        currentPairingToken = token
        onPaymentReceivedCallback = onPaymentReceived
        shouldStayConnected.set(true)

        val roomTopic = "realtime:paydhwani:$token"
        currentTopic = roomTopic

        closeSocketInternal()

        val wsUrl = "${AppConfig.SUPABASE_URL.replace("https://", "wss://").replace("http://", "ws://")}/realtime/v1/websocket?apikey=${AppConfig.SUPABASE_PUBLISHABLE_KEY}&vsn=1.0.0"
        val request = Request.Builder().url(wsUrl).build()

        realtimeWebSocket = httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                _isRealtimeConnected.value = true
                joinPhoenixTopic(webSocket, roomTopic, token)
                startPhoenixHeartbeat(webSocket)
                flushPendingBroadcasts(webSocket)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleIncomingPhoenixMessage(text)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                _isRealtimeConnected.value = false
                if (shouldStayConnected.get()) {
                    scheduleRealtimeReconnect()
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _isRealtimeConnected.value = false
                if (shouldStayConnected.get()) {
                    scheduleRealtimeReconnect()
                }
            }
        })
    }

    fun reconnectIfNeeded() {
        val token = currentPairingToken ?: return
        val cb = onPaymentReceivedCallback ?: return
        if (shouldStayConnected.get() && !_isRealtimeConnected.value) {
            connectRealtime(token, cb)
        }
    }

    private fun joinPhoenixTopic(webSocket: WebSocket, topic: String, token: String) {
        val joinMsg = """
            {
                "topic": "$topic",
                "event": "phx_join",
                "payload": {
                    "config": {
                        "broadcast": { "self": false },
                        "presence": { "key": "" },
                        "postgres_changes": [
                            {
                                "event": "INSERT",
                                "schema": "public",
                                "table": "payment_events",
                                "filter": "pairing_token=eq.$token"
                            }
                        ]
                    }
                },
                "ref": "${refCounter.getAndIncrement()}"
            }
        """.trimIndent()
        webSocket.send(joinMsg)
    }

    private fun startPhoenixHeartbeat(webSocket: WebSocket) {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            while (isActive && _isRealtimeConnected.value && shouldStayConnected.get()) {
                delay(20_000L)
                val pingMsg = """
                    {
                        "topic": "phoenix",
                        "event": "heartbeat",
                        "payload": {},
                        "ref": "${refCounter.getAndIncrement()}"
                    }
                """.trimIndent()
                val sent = try {
                    webSocket.send(pingMsg)
                } catch (_: Exception) {
                    false
                }
                if (!sent) {
                    _isRealtimeConnected.value = false
                    scheduleRealtimeReconnect()
                    break
                }
            }
        }
    }

    private fun handleIncomingPhoenixMessage(text: String) {
        try {
            val root = jsonSerializer.parseToJsonElement(text).jsonObject
            val eventType = root["event"]?.jsonPrimitive?.content ?: return

            when (eventType) {
                "broadcast" -> {
                    val outerPayload = root["payload"]?.jsonObject ?: return
                    val innerPayload = outerPayload["payload"]?.jsonObject ?: return
                    val event = jsonSerializer.decodeFromString(
                        PaymentEvent.serializer(),
                        innerPayload.toString()
                    )
                    onPaymentReceivedCallback?.invoke(event)
                }

                "postgres_changes" -> {
                    val outerPayload = root["payload"]?.jsonObject ?: return
                    val dataObj = outerPayload["data"]?.jsonObject ?: return
                    val recordObj = dataObj["record"]?.jsonObject ?: return

                    val recordToken = recordObj["pairing_token"]?.jsonPrimitive?.content?.trim()?.uppercase()
                    val expectedToken = currentPairingToken?.trim()?.uppercase()
                    if (expectedToken != null && recordToken != expectedToken) return

                    val eventId = recordObj["event_id"]?.jsonPrimitive?.content ?: return
                    val amount = recordObj["amount"]?.jsonPrimitive?.doubleOrNull ?: return
                    if (amount <= 0.0) return

                    val currency = recordObj["currency"]?.jsonPrimitive?.content ?: "INR"
                    val senderName = recordObj["sender_name"]?.jsonPrimitive?.content
                    val txnRef = recordObj["transaction_reference"]?.jsonPrimitive?.content
                    val sourceStr = recordObj["payment_source"]?.jsonPrimitive?.content ?: "UNKNOWN"
                    val evidenceStr = recordObj["evidence_type"]?.jsonPrimitive?.content ?: "NOTIFICATION_LISTENER"
                    val verificationStr = recordObj["verification_status"]?.jsonPrimitive?.content ?: "UNVERIFIED"
                    val isDemo = recordObj["is_demo"]?.jsonPrimitive?.booleanOrNull ?: false
                    val deviceId = recordObj["source_device_id"]?.jsonPrimitive?.content ?: "Cloud"

                    val source = runCatching { PaymentSource.valueOf(sourceStr) }.getOrDefault(PaymentSource.UNKNOWN)
                    val evidenceType = runCatching { EvidenceType.valueOf(evidenceStr) }.getOrDefault(EvidenceType.NOTIFICATION_LISTENER)
                    val verificationStatus = runCatching { VerificationStatus.valueOf(verificationStr) }.getOrDefault(VerificationStatus.UNVERIFIED)
                    val timestamp = System.currentTimeMillis()

                    val event = PaymentEvent(
                        eventId = eventId,
                        source = source,
                        amount = amount,
                        currency = currency,
                        timestamp = timestamp,
                        transactionReference = txnRef,
                        senderDisplayName = senderName,
                        evidenceType = evidenceType,
                        verificationStatus = verificationStatus,
                        deviceId = deviceId,
                        rawEventHash = PaymentValidator.computeRawHash(source.name, amount, txnRef, timestamp),
                        isDemo = isDemo
                    )
                    onPaymentReceivedCallback?.invoke(event)
                }
            }
        } catch (_: Exception) {
            // Ignore malformed or non-payment control frames
        }
    }

    fun broadcastPaymentViaRealtime(event: PaymentEvent, pairingToken: String) {
        val token = pairingToken.trim().uppercase()
        if (token.isBlank()) return

        val socket = realtimeWebSocket
        if (socket != null && _isRealtimeConnected.value) {
            val sent = sendBroadcastFrame(socket, event, token)
            if (!sent) {
                pendingBroadcastQueue.offer(event to token)
                reconnectIfNeeded()
            }
        } else {
            pendingBroadcastQueue.offer(event to token)
            if (currentPairingToken == null) {
                connectRealtime(token)
            } else {
                reconnectIfNeeded()
            }
        }
    }

    private fun sendBroadcastFrame(socket: WebSocket, event: PaymentEvent, token: String): Boolean {
        val topic = "realtime:paydhwani:$token"
        val eventJson = jsonSerializer.encodeToString(PaymentEvent.serializer(), event)
        val broadcastMessage = """
            {
                "topic": "$topic",
                "event": "broadcast",
                "payload": {
                    "type": "broadcast",
                    "event": "payment_alert",
                    "payload": $eventJson
                },
                "ref": "${refCounter.getAndIncrement()}"
            }
        """.trimIndent()
        return try {
            socket.send(broadcastMessage)
        } catch (_: Exception) {
            false
        }
    }

    private fun flushPendingBroadcasts(socket: WebSocket) {
        while (pendingBroadcastQueue.isNotEmpty()) {
            val item = pendingBroadcastQueue.poll() ?: break
            sendBroadcastFrame(socket, item.first, item.second)
        }
    }

    private fun scheduleRealtimeReconnect() {
        heartbeatJob?.cancel()
        if (!shouldStayConnected.get()) return

        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(3_000L)
            val token = currentPairingToken
            val cb = onPaymentReceivedCallback
            if (shouldStayConnected.get() && token != null && cb != null) {
                connectRealtime(token, cb)
            }
        }
    }

    private fun closeSocketInternal() {
        heartbeatJob?.cancel()
        reconnectJob?.cancel()
        try {
            realtimeWebSocket?.close(1000, "Reconnecting")
        } catch (_: Exception) {}
        realtimeWebSocket = null
        _isRealtimeConnected.value = false
    }

    fun disconnectRealtime() {
        shouldStayConnected.set(false)
        currentPairingToken = null
        onPaymentReceivedCallback = null
        pendingBroadcastQueue.clear()
        closeSocketInternal()
    }

    companion object {
        @Volatile
        private var instance: SupabaseClient? = null

        fun getInstance(): SupabaseClient {
            return instance ?: synchronized(this) {
                instance ?: SupabaseClient().also { instance = it }
            }
        }
    }
}
