package com.puneet.soundbox.shared.models

import kotlinx.serialization.Serializable

@Serializable
data class DeviceIdentity(
    val deviceId: String,
    val deviceName: String,
    val deviceType: String, // "PHONE" or "ANDROID_TV"
    val appVersion: String,
    val ipAddress: String? = null,
    val port: Int? = null
)

@Serializable
data class AnnouncementConfig(
    val language: String = "hi", // "hi" for Hindi, "en" for English
    val speechRate: Float = 1.0f,
    val pitch: Float = 1.0f,
    val volume: Float = 1.0f,
    val soundEffectsEnabled: Boolean = true,
    val voiceEnabled: Boolean = true,
    val repeatCount: Int = 1,
    val popupDurationSeconds: Int = 7,
    val overlayPosition: OverlayPosition = OverlayPosition.TOP_RIGHT,
    val overlaySize: OverlaySize = OverlaySize.MEDIUM
)

@Serializable
enum class OverlayPosition {
    TOP_RIGHT,
    TOP_LEFT,
    BOTTOM_RIGHT,
    BOTTOM_LEFT
}

@Serializable
enum class OverlaySize {
    COMPACT,
    MEDIUM,
    LARGE
}
