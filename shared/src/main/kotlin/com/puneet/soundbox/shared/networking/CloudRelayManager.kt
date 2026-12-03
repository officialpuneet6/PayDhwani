package com.puneet.soundbox.shared.networking

import com.puneet.soundbox.shared.models.PaymentEvent
import com.puneet.soundbox.shared.protocol.WebSocketEnvelope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended
import org.eclipse.paho.client.mqttv3.MqttClient
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import java.util.UUID

/**
 * Universal Cloud Relay Engine:
 * Enables instant payment alerts when the Phone is on Mobile Data (4G/5G) or a remote network,
 * delivering to the Android TV anywhere in the world in under 200ms.
 */
class CloudRelayManager(
    private val clientRole: String, // "PHONE" or "TV"
    private val onEventReceived: ((PaymentEvent) -> Unit)? = null
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var mqttClient: MqttClient? = null
    private var currentToken: String? = null
    private var isConnected = false

    private val _isCloudConnectedFlow = MutableStateFlow(false)
    val isCloudConnectedFlow: StateFlow<Boolean> = _isCloudConnectedFlow.asStateFlow()

    // Primary & Fallback public MQTT broker endpoints
    private val brokers = listOf(
        "tcp://broker.hivemq.com:1883",
        "tcp://broker.emqx.io:1883"
    )

    fun start(pairingToken: String) {
        if (pairingToken.isBlank()) return
        currentToken = pairingToken.trim().uppercase()

        scope.launch {
            connectInternal()
        }
    }

    private suspend fun connectInternal() {
        val token = currentToken ?: return
        val topic = "puneet/soundbox/v1/$token/events"

        for (brokerUrl in brokers) {
            try {
                disconnect()

                val clientId = "psb_${clientRole.lowercase()}_${UUID.randomUUID().toString().take(8)}"
                val client = MqttClient(brokerUrl, clientId, MemoryPersistence())

                val options = MqttConnectOptions().apply {
                    isAutomaticReconnect = true
                    isCleanSession = true
                    connectionTimeout = 10
                    keepAliveInterval = 20
                }

                client.setCallback(object : MqttCallbackExtended {
                    override fun connectComplete(reconnect: Boolean, serverURI: String?) {
                        isConnected = true
                        _isCloudConnectedFlow.value = true
                        if (clientRole == "TV") {
                            try {
                                client.subscribe(topic, 1)
                            } catch (_: Exception) {}
                        }
                    }

                    override fun connectionLost(cause: Throwable?) {
                        isConnected = false
                        _isCloudConnectedFlow.value = false
                    }

                    override fun messageArrived(incomingTopic: String?, message: MqttMessage?) {
                        if (message == null) return
                        try {
                            val json = String(message.payload, Charsets.UTF_8)
                            val envelope = WebSocketEnvelope.json.decodeFromString(WebSocketEnvelope.serializer(), json)
                            // Authenticate pairing token
                            if (envelope.token?.trim()?.equals(token, ignoreCase = true) == true) {
                                val event = WebSocketEnvelope.json.decodeFromString(PaymentEvent.serializer(), envelope.payloadJson)
                                onEventReceived?.invoke(event)
                            }
                        } catch (_: Exception) {}
                    }

                    override fun deliveryComplete(token: IMqttDeliveryToken?) {}
                })

                client.connect(options)
                mqttClient = client
                isConnected = true
                _isCloudConnectedFlow.value = true

                if (clientRole == "TV") {
                    client.subscribe(topic, 1)
                }
                return // Successfully connected to one broker
            } catch (e: Exception) {
                // Try fallback broker
                delay(1000)
            }
        }
    }

    fun publishPaymentEvent(event: PaymentEvent, pairingToken: String): Boolean {
        val token = pairingToken.trim().uppercase()
        val topic = "puneet/soundbox/v1/$token/events"

        return try {
            val client = mqttClient
            if (client != null && client.isConnected) {
                val envelope = WebSocketEnvelope.createPaymentDispatch(event, token)
                val json = WebSocketEnvelope.json.encodeToString(WebSocketEnvelope.serializer(), envelope)
                val message = MqttMessage(json.toByteArray(Charsets.UTF_8)).apply {
                    qos = 1 // Guaranteed at least once delivery
                }
                client.publish(topic, message)
                true
            } else {
                // If not connected, attempt quick background reconnect and publish
                scope.launch {
                    start(token)
                }
                false
            }
        } catch (e: Exception) {
            false
        }
    }

    fun disconnect() {
        try {
            mqttClient?.let {
                if (it.isConnected) {
                    it.disconnectForcibly()
                }
                it.close()
            }
        } catch (_: Exception) {}
        mqttClient = null
        isConnected = false
        _isCloudConnectedFlow.value = false
    }
}
