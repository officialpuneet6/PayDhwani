package com.puneet.soundbox.phone.detection

import com.puneet.soundbox.shared.models.EvidenceType
import com.puneet.soundbox.shared.models.PaymentEvent
import com.puneet.soundbox.shared.models.PaymentSource
import com.puneet.soundbox.shared.models.VerificationStatus
import com.puneet.soundbox.shared.security.Sanitizer
import com.puneet.soundbox.shared.validation.PaymentValidator
import java.util.UUID
import java.util.regex.Pattern

object SmsParser {

    private val EXCLUDE_KEYWORDS = listOf(
        "otp", "one time password", "debited", "spent", "withdrawn", "atm", "paid to",
        "mandate", "loan", "emi", "claim", "offer", "discount", "reward"
    )

    private val CREDIT_PATTERNS = listOf(
        Pattern.compile("(?i)(?:credited with|credit of|received|credited by)\\s*(?:inr|rs\\.?|₹)?\\s*([0-9,]+(?:\\.[0-9]{1,2})?)"),
        Pattern.compile("(?i)(?:inr|rs\\.?|₹)\\s*([0-9,]+(?:\\.[0-9]{1,2})?)\\s*(?:credited|deposited|received)")
    )

    private val ACCOUNT_PATTERNS = listOf(
        Pattern.compile("(?i)(?:a/c|acct|account)\\s*(?:no\\.?)?\\s*[*xX]*([0-9]{3,4})"),
        Pattern.compile("(?i)[*xX]+([0-9]{4})")
    )

    private val REF_PATTERNS = listOf(
        Pattern.compile("""(?i)(?:upi ref(?:\s*no\.?)?|utr(?:\s*no\.?)?|ref no|txn id)[\s:.\-]*([A-Za-z0-9]{8,22})""")
    )

    fun parse(senderAddress: String?, messageBody: String?): PaymentEvent? {
        if (messageBody.isNullOrBlank()) return null
        val lower = messageBody.lowercase()

        // 1. Strict filtering of non-credits and OTPs
        for (keyword in EXCLUDE_KEYWORDS) {
            if (lower.contains(keyword)) {
                return null
            }
        }

        // Must explicitly indicate credit
        if (!lower.contains("credited") && !lower.contains("credit") && !lower.contains("received")) {
            return null
        }

        // 2. Extract Amount
        var amount: Double? = null
        for (pattern in CREDIT_PATTERNS) {
            val matcher = pattern.matcher(messageBody)
            if (matcher.find()) {
                val rawStr = matcher.group(1)?.replace(",", "")
                amount = rawStr?.toDoubleOrNull()
                if (amount != null && amount > 0.0) break
            }
        }
        if (amount == null) return null

        // 3. Extract Account Suffix
        var accountSuffix: String? = null
        for (pattern in ACCOUNT_PATTERNS) {
            val matcher = pattern.matcher(messageBody)
            if (matcher.find()) {
                accountSuffix = matcher.group(1)
                if (!accountSuffix.isNullOrBlank()) break
            }
        }

        // 4. Extract Reference
        var ref: String? = null
        for (pattern in REF_PATTERNS) {
            val matcher = pattern.matcher(messageBody)
            if (matcher.find()) {
                ref = matcher.group(1)?.trim()
                if (!ref.isNullOrBlank()) break
            }
        }

        val bankTag = senderAddress?.takeLast(6)?.uppercase() ?: "BANK"
        val timestamp = System.currentTimeMillis()
        val rawHash = PaymentValidator.computeRawHash("BANK_SMS", amount, ref, timestamp)

        return PaymentEvent(
            eventId = "sms_${UUID.randomUUID()}",
            source = PaymentSource.BANK_SMS,
            amount = amount,
            currency = "INR",
            timestamp = timestamp,
            transactionReference = ref,
            senderDisplayName = bankTag,
            accountSuffix = Sanitizer.maskAccountNumber(accountSuffix),
            evidenceType = EvidenceType.INCOMING_SMS,
            verificationStatus = VerificationStatus.VERIFIED, // Bank SMS alert is considered verified bank evidence
            confidence = 0.98f,
            deviceId = android.os.Build.MODEL ?: "Android-Phone",
            rawEventHash = rawHash,
            isDemo = false
        )
    }
}
