package com.puneet.soundbox.phone.detection

import com.puneet.soundbox.shared.models.EvidenceType
import com.puneet.soundbox.shared.models.PaymentEvent
import com.puneet.soundbox.shared.models.PaymentSource
import com.puneet.soundbox.shared.models.VerificationStatus
import com.puneet.soundbox.shared.security.Sanitizer
import com.puneet.soundbox.shared.validation.PaymentValidator
import java.util.UUID
import java.util.regex.Pattern

data class ParsedNotificationResult(
    val amount: Double,
    val senderName: String?,
    val reference: String?,
    val isCredit: Boolean,
    val confidence: Float
)

object NotificationParser {

    private val DEBIT_KEYWORDS = listOf(
        "debited", "paid to", "sent to", "withdrawn", "purchase at", "transfer to"
    )

    private val AMOUNT_PATTERNS = listOf(
        // "Received Rs.500 from...", "Payment of Rs 1,200 received"
        Pattern.compile("(?i)(?:received|credited with|credit of|payment of)\\s*(?:rs\\.?|inr|₹)?\\s*([0-9,]+(?:\\.[0-9]{1,2})?)"),
        // "Rohan sent you ₹500"
        Pattern.compile("(?i)(?:sent you|paid you)\\s*(?:rs\\.?|inr|₹)?\\s*([0-9,]+(?:\\.[0-9]{1,2})?)"),
        // "₹500 received"
        Pattern.compile("(?i)(?:rs\\.?|inr|₹)\\s*([0-9,]+(?:\\.[0-9]{1,2})?)\\s*(?:received|credited)")
    )

    private val KNOWN_APP_CREDIT_KEYWORDS = listOf(
        "received", "credited", "sent you", "paid you", "added to", "money received"
    )
    private val GENERIC_INR_PATTERN = Pattern.compile("(?i)(?:rs\\.?|inr|₹)\\s*([0-9,]+(?:\\.[0-9]{1,2})?)")

    private val SENDER_PATTERNS = listOf(
        Pattern.compile("(?i)(?:from|by)\\s+([A-Za-z0-9\\s]{3,30}?)(?:\\s+on|\\s+for|\\s+via|\\.|$)"),
        Pattern.compile("(?i)^([A-Za-z0-9\\s]{3,25})\\s+sent you")
    )

    private val REF_PATTERNS = listOf(
        Pattern.compile("(?i)(?:upi ref|ref no|utr|txn id|reference)[\\s:.-]*([A-Za-z0-9]{8,22})")
    )

    fun parse(packageName: String, title: String?, text: String?): PaymentEvent? {
        val fullContent = "${title.orEmpty()} ${text.orEmpty()}".trim()
        if (fullContent.isBlank()) return null

        // 1. Filter out debit messages immediately
        val lowerContent = fullContent.lowercase()
        if (DEBIT_KEYWORDS.any { lowerContent.contains(it) }) {
            return null
        }

        val source = PaymentSource.fromPackage(packageName)
        val parsed = extractPaymentDetails(fullContent, source != PaymentSource.UNKNOWN) ?: return null

        val sanitizedSender = Sanitizer.sanitizeSenderName(parsed.senderName)
        val timestamp = System.currentTimeMillis()
        val rawHash = PaymentValidator.computeRawHash(source.name, parsed.amount, parsed.reference, timestamp)

        return PaymentEvent(
            eventId = "ntf_${UUID.randomUUID()}",
            source = source,
            amount = parsed.amount,
            currency = "INR",
            timestamp = timestamp,
            transactionReference = parsed.reference,
            senderDisplayName = sanitizedSender,
            accountSuffix = null,
            evidenceType = EvidenceType.NOTIFICATION_LISTENER,
            verificationStatus = VerificationStatus.UNVERIFIED,
            confidence = parsed.confidence,
            deviceId = android.os.Build.MODEL ?: "Android-Phone",
            rawEventHash = rawHash,
            isDemo = false
        )
    }

    private fun extractPaymentDetails(text: String, isKnownPaymentApp: Boolean): ParsedNotificationResult? {
        var foundAmount: Double? = null

        for (pattern in AMOUNT_PATTERNS) {
            val matcher = pattern.matcher(text)
            if (matcher.find()) {
                val rawAmountStr = matcher.group(1)?.replace(",", "")
                foundAmount = rawAmountStr?.toDoubleOrNull()
                if (foundAmount != null && foundAmount > 0.0) break
            }
        }

        if (foundAmount == null && isKnownPaymentApp) {
            val lower = text.lowercase()
            if (KNOWN_APP_CREDIT_KEYWORDS.any { lower.contains(it) }) {
                val matcher = GENERIC_INR_PATTERN.matcher(text)
                if (matcher.find()) {
                    val rawAmountStr = matcher.group(1)?.replace(",", "")
                    foundAmount = rawAmountStr?.toDoubleOrNull()?.takeIf { it > 0.0 }
                }
            }
        }

        if (foundAmount == null) return null

        var foundSender: String? = null
        for (pattern in SENDER_PATTERNS) {
            val matcher = pattern.matcher(text)
            if (matcher.find()) {
                foundSender = matcher.group(1)?.trim()
                if (!foundSender.isNullOrBlank()) break
            }
        }

        var foundRef: String? = null
        for (pattern in REF_PATTERNS) {
            val matcher = pattern.matcher(text)
            if (matcher.find()) {
                foundRef = matcher.group(1)?.trim()
                if (!foundRef.isNullOrBlank()) break
            }
        }

        val confidence = when {
            foundRef != null && foundSender != null -> 0.95f
            foundRef != null || foundSender != null -> 0.85f
            else -> 0.75f
        }

        return ParsedNotificationResult(
            amount = foundAmount,
            senderName = foundSender,
            reference = foundRef,
            isCredit = true,
            confidence = confidence
        )
    }
}
