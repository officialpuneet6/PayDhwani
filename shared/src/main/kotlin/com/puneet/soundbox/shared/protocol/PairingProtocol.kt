package com.puneet.soundbox.shared.protocol

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

@Serializable
data class PairingPayload(
    val tvDeviceId: String,
    val tvDeviceName: String,
    val ipAddress: String,
    val port: Int,
    val pairingToken: String,
    val expiresAt: Long
) {
    fun toQrString(): String {
        val encodedName = URLEncoder.encode(tvDeviceName, StandardCharsets.UTF_8.name())
        return "puneet-soundbox://pair?id=$tvDeviceId&name=$encodedName&ip=$ipAddress&port=$port&token=$pairingToken&exp=$expiresAt"
    }

    companion object {
        fun fromQrString(uriString: String): PairingPayload? {
            return try {
                val uri = URI(uriString)
                if (uri.scheme != "puneet-soundbox" || uri.host != "pair") {
                    return null
                }
                val queryParams = uri.query.split("&").associate { param ->
                    val parts = param.split("=")
                    val key = parts[0]
                    val value = if (parts.size > 1) URLDecoder.decode(parts[1], StandardCharsets.UTF_8.name()) else ""
                    key to value
                }

                PairingPayload(
                    tvDeviceId = queryParams["id"] ?: return null,
                    tvDeviceName = queryParams["name"] ?: "Android TV",
                    ipAddress = queryParams["ip"] ?: return null,
                    port = queryParams["port"]?.toIntOrNull() ?: 8088,
                    pairingToken = queryParams["token"] ?: return null,
                    expiresAt = queryParams["exp"]?.toLongOrNull() ?: (System.currentTimeMillis() + 600_000)
                )
            } catch (e: Exception) {
                null
            }
        }
    }
}
