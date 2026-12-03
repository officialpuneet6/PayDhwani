package com.puneet.soundbox.phone.networking

import android.os.Build
import com.puneet.soundbox.shared.models.DeviceIdentity
import com.puneet.soundbox.shared.models.PaymentEvent
import com.puneet.soundbox.shared.protocol.MessageType
import com.puneet.soundbox.shared.protocol.WebSocketEnvelope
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
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.TimeUnit

enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    AUTHENTICATED,
    FAILED
}

class PhoneWebSocketClient(
    private val onAckReceived: (messageId: String) -> Unit = {}
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val client = OkHttpClient.Builder()
        .pingInterval(15, TimeUnit.SECONDS)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private var webSocket: WebSocket? = null
    private var pingJob: Job? = null
    private var reconnectJob: Job? = null

    private var targetIp: String? = null
    private var targetPort: Int = 8088
    private var pairingToken: String? = null
    private var shouldKeepConnected: Boolean = false

    private val _status = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    val status: StateFlow<ConnectionStatus> = _status.asStateFlow()

    private val pendingQueue = ConcurrentLinkedQueue<PaymentEvent>()

    fun connect(ip: String, port: Int, token: String) {
        targetIp = ip
        targetPort = port
        pairingToken = token
        shouldKeepConnected = true

        startConnection()
    }

    private fun startConnection() {
        val ip = targetIp ?: return
        val port = targetPort
        val token = pairingToken ?: return

        reconnectJob?.cancel()
        _status.value = ConnectionStatus.CONNECTING

        val request = Request.Builder()
            .url("ws://$ip:$port")
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                _status.value = ConnectionStatus.CONNECTED

                // Send Handshake
                val myIdentity = DeviceIdentity(
                    deviceId = Build.SERIAL.takeIf { it != Build.UNKNOWN } ?: Build.MODEL,
                    deviceName = "${Build.MANUFACTURER} ${Build.MODEL}",
                    deviceType = "PHONE",
                    appVersion = "1.0.0"
                )
                val envelope = WebSocketEnvelope.createHandshakeRequest(myIdentity, token)
                webSocket.send(WebSocketEnvelope.json.encodeToString(WebSocketEnvelope.serializer(), envelope))

                startHeartbeat()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val envelope = WebSocketEnvelope.json.decodeFromString(WebSocketEnvelope.serializer(), text)
                    when (envelope.type) {
                        MessageType.HANDSHAKE_RESPONSE -> {
                            _status.value = ConnectionStatus.AUTHENTICATED
                            flushQueue()
                        }
                        MessageType.PAYMENT_EVENT_ACK -> {
                            onAckReceived(envelope.payloadJson)
                        }
                        MessageType.HEARTBEAT_PONG -> {
                            // Heartbeat confirmed
                        }
                        else -> {}
                    }
                } catch (e: Exception) {
                    // Ignore malformed message
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                _status.value = ConnectionStatus.DISCONNECTED
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                _status.value = ConnectionStatus.DISCONNECTED
                scheduleReconnect()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _status.value = ConnectionStatus.FAILED
                scheduleReconnect()
            }
        })
    }

    private fun startHeartbeat() {
        pingJob?.cancel()
        pingJob = scope.launch {
            while (isActive && _status.value == ConnectionStatus.AUTHENTICATED) {
                delay(20_000L)
                val ping = WebSocketEnvelope.createPing()
                webSocket?.send(WebSocketEnvelope.json.encodeToString(WebSocketEnvelope.serializer(), ping))
            }
        }
    }

    private fun scheduleReconnect() {
        pingJob?.cancel()
        if (!shouldKeepConnected) return

        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(4_000L)
            if (shouldKeepConnected) {
                startConnection()
            }
        }
    }

    fun dispatchPayment(event: PaymentEvent) {
        val token = pairingToken ?: ""
        if (_status.value == ConnectionStatus.AUTHENTICATED && webSocket != null) {
            val envelope = WebSocketEnvelope.createPaymentDispatch(event, token)
            webSocket?.send(WebSocketEnvelope.json.encodeToString(WebSocketEnvelope.serializer(), envelope))
        } else {
            // Buffer in memory queue
            pendingQueue.offer(event)
        }
    }

    private fun flushQueue() {
        val token = pairingToken ?: return
        while (!pendingQueue.isEmpty()) {
            val event = pendingQueue.poll() ?: break
            val envelope = WebSocketEnvelope.createPaymentDispatch(event, token)
            webSocket?.send(WebSocketEnvelope.json.encodeToString(WebSocketEnvelope.serializer(), envelope))
        }
    }

    fun disconnect() {
        shouldKeepConnected = false
        reconnectJob?.cancel()
        pingJob?.cancel()
        webSocket?.close(1000, "User disconnected")
        webSocket = null
        _status.value = ConnectionStatus.DISCONNECTED
    }
}
