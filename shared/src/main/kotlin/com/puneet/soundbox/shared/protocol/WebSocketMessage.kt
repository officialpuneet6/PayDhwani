package com.puneet.soundbox.shared.protocol

import com.puneet.soundbox.shared.models.AnnouncementConfig
import com.puneet.soundbox.shared.models.DeviceIdentity
import com.puneet.soundbox.shared.models.PaymentEvent
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
enum class MessageType {
    HANDSHAKE_REQUEST,
    HANDSHAKE_RESPONSE,
    HEARTBEAT_PING,
    HEARTBEAT_PONG,
    PAYMENT_EVENT_DISPATCH,
    PAYMENT_EVENT_ACK,
    CONFIG_UPDATE,
    DISCONNECT_NOTICE,
    ERROR_ALERT
}

@Serializable
data class WebSocketEnvelope(
    val messageId: String,
    val type: MessageType,
    val timestamp: Long = System.currentTimeMillis(),
    val token: String? = null,
    val payloadJson: String = ""
) {
    companion object {
        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun createHandshakeRequest(device: DeviceIdentity, token: String): WebSocketEnvelope {
            return WebSocketEnvelope(
                messageId = java.util.UUID.randomUUID().toString(),
                type = MessageType.HANDSHAKE_REQUEST,
                token = token,
                payloadJson = json.encodeToString(device)
            )
        }

        fun createHandshakeResponse(success: Boolean, tvDevice: DeviceIdentity): WebSocketEnvelope {
            @Serializable
            data class HandshakeResult(val success: Boolean, val tvDevice: DeviceIdentity)

            return WebSocketEnvelope(
                messageId = java.util.UUID.randomUUID().toString(),
                type = MessageType.HANDSHAKE_RESPONSE,
                payloadJson = json.encodeToString(HandshakeResult(success, tvDevice))
            )
        }

        fun createPaymentDispatch(event: PaymentEvent, token: String): WebSocketEnvelope {
            return WebSocketEnvelope(
                messageId = event.eventId,
                type = MessageType.PAYMENT_EVENT_DISPATCH,
                token = token,
                payloadJson = json.encodeToString(event)
            )
        }

        fun createAck(originalMessageId: String): WebSocketEnvelope {
            return WebSocketEnvelope(
                messageId = java.util.UUID.randomUUID().toString(),
                type = MessageType.PAYMENT_EVENT_ACK,
                payloadJson = originalMessageId
            )
        }

        fun createPing(): WebSocketEnvelope {
            return WebSocketEnvelope(
                messageId = java.util.UUID.randomUUID().toString(),
                type = MessageType.HEARTBEAT_PING
            )
        }

        fun createPong(): WebSocketEnvelope {
            return WebSocketEnvelope(
                messageId = java.util.UUID.randomUUID().toString(),
                type = MessageType.HEARTBEAT_PONG
            )
        }

        fun createConfigSync(config: AnnouncementConfig, token: String): WebSocketEnvelope {
            return WebSocketEnvelope(
                messageId = java.util.UUID.randomUUID().toString(),
                type = MessageType.CONFIG_UPDATE,
                token = token,
                payloadJson = json.encodeToString(config)
            )
        }
    }
}
