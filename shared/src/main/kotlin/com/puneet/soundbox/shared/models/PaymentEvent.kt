package com.puneet.soundbox.shared.models

import kotlinx.serialization.Serializable

@Serializable
data class PaymentEvent(
    val eventId: String,
    val source: PaymentSource,
    val amount: Double,
    val currency: String = "INR",
    val timestamp: Long = System.currentTimeMillis(),
    val transactionReference: String? = null,
    val senderDisplayName: String? = null,
    val accountSuffix: String? = null,
    val evidenceType: EvidenceType = EvidenceType.NOTIFICATION_LISTENER,
    val verificationStatus: VerificationStatus = VerificationStatus.UNVERIFIED,
    val confidence: Float = 0.85f,
    val deviceId: String = "",
    val rawEventHash: String = "",
    val isDemo: Boolean = false
) {
    init {
        require(amount >= 0.0) { "Payment amount must not be negative: $amount" }
        require(currency.isNotBlank()) { "Currency must not be blank" }
    }
}
