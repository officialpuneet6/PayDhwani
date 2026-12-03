package com.puneet.soundbox.phone.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.puneet.soundbox.shared.models.EvidenceType
import com.puneet.soundbox.shared.models.PaymentSource
import com.puneet.soundbox.shared.models.VerificationStatus

@Entity(
    tableName = "payment_events",
    indices = [
        Index(value = ["transactionReference"]),
        Index(value = ["timestamp"]),
        Index(value = ["rawEventHash"])
    ]
)
data class PaymentEventEntity(
    @PrimaryKey
    val eventId: String,
    val source: String, // PaymentSource enum name
    val amount: Double,
    val currency: String = "INR",
    val timestamp: Long,
    val transactionReference: String? = null,
    val senderDisplayName: String? = null,
    val accountSuffix: String? = null,
    val evidenceType: String, // EvidenceType enum name
    val verificationStatus: String, // VerificationStatus enum name
    val confidence: Float,
    val deviceId: String,
    val rawEventHash: String,
    val isDemo: Boolean = false,
    val syncedToTv: Boolean = false
)

@Entity(tableName = "devices")
data class DeviceEntity(
    @PrimaryKey
    val deviceId: String,
    val deviceName: String,
    val deviceType: String, // "PHONE" or "ANDROID_TV"
    val ipAddress: String?,
    val port: Int?,
    val lastSeenTimestamp: Long,
    val isCurrentlyConnected: Boolean = false
)

@Entity(tableName = "pairings")
data class PairingEntity(
    @PrimaryKey
    val pairingId: String,
    val tvDeviceId: String,
    val tvDeviceName: String,
    val ipAddress: String,
    val port: Int,
    val pairingToken: String,
    val pairedAtTimestamp: Long,
    val isActive: Boolean = true
)

@Entity(tableName = "detection_sources")
data class DetectionSourceEntity(
    @PrimaryKey
    val sourceId: String, // e.g. "PHONEPE", "GOOGLE_PAY", "PAYTM", "BHIM", "BANK_SMS"
    val displayName: String,
    val packageName: String?,
    val isEnabled: Boolean = true,
    val isPermissionGranted: Boolean = false,
    val lastEventTimestamp: Long? = null,
    val totalEventsDetected: Long = 0
)

@Entity(
    tableName = "transaction_references",
    indices = [Index(value = ["referenceNumber"], unique = true)]
)
data class TransactionReferenceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val referenceNumber: String,
    val eventId: String,
    val source: String,
    val amount: Double,
    val recordedTimestamp: Long
)

@Entity(tableName = "automation_rules")
data class AutomationRuleEntity(
    @PrimaryKey
    val ruleKey: String,
    val isEnabled: Boolean,
    val title: String,
    val description: String,
    val ruleConfigJson: String = "{}"
)

@Entity(tableName = "voice_settings")
data class VoiceSettingsEntity(
    @PrimaryKey
    val id: Int = 1,
    val language: String = "hi",
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val announcementVolume: Float = 1.0f,
    val isVoiceAnnouncementEnabled: Boolean = true
)

@Entity(tableName = "sound_settings")
data class SoundSettingsEntity(
    @PrimaryKey
    val id: Int = 1,
    val masterVolume: Float = 1.0f,
    val soundEffectsEnabled: Boolean = true,
    val selectedSoundEffect: String = "chime_default",
    val repeatCount: Int = 1
)

@Entity(tableName = "user_preferences")
data class UserPreferenceEntity(
    @PrimaryKey
    val key: String,
    val value: String
)

@Entity(
    tableName = "event_logs",
    indices = [Index(value = ["timestamp"])]
)
data class EventLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val level: String, // "INFO", "WARN", "ERROR"
    val tag: String,
    val message: String
)
