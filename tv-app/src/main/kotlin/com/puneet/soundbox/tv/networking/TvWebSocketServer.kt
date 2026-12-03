package com.puneet.soundbox.tv.networking

import android.os.Build
import com.puneet.soundbox.shared.models.AnnouncementConfig
import com.puneet.soundbox.shared.models.DeviceIdentity
import com.puneet.soundbox.shared.models.PaymentEvent
import com.puneet.soundbox.shared.protocol.MessageType
import com.puneet.soundbox.shared.protocol.WebSocketEnvelope
import org.java_websocket.WebSocket
import org.java_websocket.handshake.ClientHandshake
import org.java_websocket.server.WebSocketServer
import java.net.InetSocketAddress
import java.util.concurrent.ConcurrentHashMap

class TvWebSocketServer(
    port: Int,
    private val expectedToken: String,
    private val onPaymentReceived: (PaymentEvent) -> Unit,
    private val onConfigReceived: (AnnouncementConfig) -> Unit,
    private val onClientStatusChanged: (connectedCount: Int, clientName: String?) -> Unit
) : WebSocketServer(InetSocketAddress(port)) {

    private val authenticatedClients = ConcurrentHashMap<WebSocket, DeviceIdentity>()

    override fun onStart() {
        // Server started successfully
    }

    override fun onOpen(conn: WebSocket?, handshake: ClientHandshake?) {
        // Awaiting HANDSHAKE_REQUEST from phone
    }

    override fun onClose(conn: WebSocket?, code: Int, reason: String?, remote: Boolean) {
        if (conn != null) {
            authenticatedClients.remove(conn)
            val latest = authenticatedClients.values.lastOrNull()
            onClientStatusChanged(authenticatedClients.size, latest?.deviceName)
        }
    }

    override fun onMessage(conn: WebSocket?, message: String?) {
        if (conn == null || message.isNullOrBlank()) return

        try {
            val envelope = WebSocketEnvelope.json.decodeFromString(WebSocketEnvelope.serializer(), message)

            when (envelope.type) {
                MessageType.HANDSHAKE_REQUEST -> {
                    if (envelope.token == expectedToken) {
                        val phoneDevice = WebSocketEnvelope.json.decodeFromString(DeviceIdentity.serializer(), envelope.payloadJson)
                        authenticatedClients[conn] = phoneDevice

                        val tvIdentity = DeviceIdentity(
                            deviceId = Build.SERIAL.takeIf { it != Build.UNKNOWN } ?: Build.MODEL,
                            deviceName = "${Build.MANUFACTURER} Android TV",
                            deviceType = "ANDROID_TV",
                            appVersion = "1.0.0"
                        )
                        val response = WebSocketEnvelope.createHandshakeResponse(true, tvIdentity)
                        conn.send(WebSocketEnvelope.json.encodeToString(WebSocketEnvelope.serializer(), response))

                        onClientStatusChanged(authenticatedClients.size, phoneDevice.deviceName)
                    } else {
                        conn.close(4001, "Invalid pairing token")
                    }
                }

                MessageType.PAYMENT_EVENT_DISPATCH -> {
                    if (authenticatedClients.containsKey(conn)) {
                        val event = WebSocketEnvelope.json.decodeFromString(PaymentEvent.serializer(), envelope.payloadJson)

                        // Send ACK back to phone
                        val ack = WebSocketEnvelope.createAck(envelope.messageId)
                        conn.send(WebSocketEnvelope.json.encodeToString(WebSocketEnvelope.serializer(), ack))

                        // Dispatch payment alert locally on TV
                        onPaymentReceived(event)
                    }
                }

                MessageType.CONFIG_UPDATE -> {
                    if (authenticatedClients.containsKey(conn)) {
                        val config = WebSocketEnvelope.json.decodeFromString(AnnouncementConfig.serializer(), envelope.payloadJson)
                        onConfigReceived(config)
                    }
                }

                MessageType.HEARTBEAT_PING -> {
                    val pong = WebSocketEnvelope.createPong()
                    conn.send(WebSocketEnvelope.json.encodeToString(WebSocketEnvelope.serializer(), pong))
                }

                else -> {}
            }
        } catch (e: Exception) {
            // Malformed message
        }
    }

    override fun onError(conn: WebSocket?, ex: Exception?) {
        // Socket error
    }

    fun broadcastConfig(config: AnnouncementConfig) {
        val envelope = WebSocketEnvelope.createConfigSync(config, expectedToken)
        val msg = WebSocketEnvelope.json.encodeToString(WebSocketEnvelope.serializer(), envelope)
        broadcast(msg)
    }
}

