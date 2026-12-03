package com.puneet.soundbox.shared.models

import kotlinx.serialization.Serializable

@Serializable
enum class VerificationStatus {
    VERIFIED,     // Trusted official bank or gateway API confirmation
    UNVERIFIED,   // Notification or SMS evidence only
    PENDING,      // Partial evidence awaiting reconciliation
    DUPLICATE,    // Already processed payment within sliding window
    REJECTED      // Malformed, invalid amount, or security violation
}

@Serializable
enum class EvidenceType {
    NOTIFICATION_LISTENER,
    INCOMING_SMS,
    ACCOUNT_AGGREGATOR,
    BANK_DIRECT_API,
    WEBHOOK_SIGNATURE,
    MANUAL_TEST_EVENT
}
