package com.puneet.soundbox.shared.validation

import com.puneet.soundbox.shared.models.EvidenceType
import com.puneet.soundbox.shared.models.PaymentEvent
import com.puneet.soundbox.shared.models.VerificationStatus
import java.security.MessageDigest

object PaymentValidator {
    private val SENSITIVE_PATTERNS = listOf(
        Regex("(?i)\\b(otp|one time password|cvv|pin|upi pin|password|secret)\\b"),
        Regex("\\b\\d{6}\\b.*(?:code|verification|otp)")
    )

    fun validateEvent(event: PaymentEvent): ValidationResult {
        if (event.amount <= 0.0) {
            return ValidationResult.Invalid("Amount must be strictly greater than 0: ${event.amount}")
        }
        if (event.amount > 1_000_000.0) {
            return ValidationResult.Invalid("Amount exceeds UPI single transaction limit safety threshold: ₹${event.amount}")
        }
        if (event.currency.uppercase() != "INR") {
            return ValidationResult.Invalid("Unsupported currency '${event.currency}', only INR is currently supported")
        }

        // Security check: ensure sender or reference never leaks OTP / PIN
        val textToCheck = "${event.senderDisplayName.orEmpty()} ${event.transactionReference.orEmpty()}"
        for (pattern in SENSITIVE_PATTERNS) {
            if (pattern.containsMatchIn(textToCheck)) {
                return ValidationResult.Invalid("Potential sensitive token or OTP pattern detected in payment metadata")
            }
        }

        return ValidationResult.Valid
    }

    fun computeRawHash(source: String, amount: Double, ref: String?, timestamp: Long): String {
        val input = "$source-$amount-${ref.orEmpty()}-${timestamp / 60_000}" // grouped by 1-minute bucket if ref missing
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }.take(16)
    }
}

sealed class ValidationResult {
    data object Valid : ValidationResult()
    data class Invalid(val reason: String) : ValidationResult()
}
