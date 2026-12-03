package com.puneet.soundbox.shared.utilities

import com.puneet.soundbox.shared.models.PaymentEvent
import com.puneet.soundbox.shared.models.VerificationStatus
import java.text.NumberFormat
import java.util.Locale

object HindiSpeechSynthesizerHelper {

    fun generateAnnouncementText(event: PaymentEvent, preferredLanguage: String = "hi"): String {
        val amountInt = event.amount.toInt()
        val hasDecimals = (event.amount - amountInt) > 0.001
        val formattedAmount = if (hasDecimals) String.format(Locale.ENGLISH, "%.2f", event.amount) else amountInt.toString()

        if (event.isDemo) {
            return if (preferredLanguage == "hi") {
                "डेमो पेमेंट टेस्ट! आपको $formattedAmount रुपये प्राप्त हुए हैं।"
            } else {
                "Demo payment test! $formattedAmount rupees received."
            }
        }

        return when (event.verificationStatus) {
            VerificationStatus.VERIFIED -> {
                if (preferredLanguage == "hi") {
                    val hindiWords = convertNumberToHindiWords(amountInt)
                    "धन्यवाद! आपको $hindiWords रुपये प्राप्त हुए हैं।"
                } else {
                    val englishWords = convertNumberToEnglishWords(amountInt)
                    "Thank you! $englishWords rupees received successfully."
                }
            }
            VerificationStatus.UNVERIFIED -> {
                if (preferredLanguage == "hi") {
                    "पेमेंट नोटिफिकेशन प्राप्त हुई है: $formattedAmount रुपये। कृपया अपने बैंक खाते में पुष्टि करें।"
                } else {
                    "Payment notification received: $formattedAmount rupees. Please verify in your account."
                }
            }
            VerificationStatus.PENDING -> {
                if (preferredLanguage == "hi") {
                    "$formattedAmount रुपये का पेमेंट प्रोसेस में है।"
                } else {
                    "Payment of $formattedAmount rupees is currently pending."
                }
            }
            VerificationStatus.DUPLICATE, VerificationStatus.REJECTED -> {
                "" // Do not announce rejected or duplicate payments aloud
            }
        }
    }

    fun convertNumberToHindiWords(num: Int): String {
        if (num == 0) return "शून्य"
        if (num < 0) return num.toString()

        val units = arrayOf(
            "", "एक", "दो", "तीन", "चार", "पाँच", "छह", "सात", "आठ", "नौ", "दस",
            "ग्यारह", "बारह", "तेरह", "चौदह", "पंद्रह", "सोलह", "सत्रह", "अठारह", "उन्नीस"
        )
        val tens = arrayOf(
            "", "", "बीस", "तीस", "चालीस", "पचास", "साठ", "सत्तर", "अस्सी", "नब्बे"
        )

        val sb = StringBuilder()
        var n = num

        val crore = n / 10_000_000
        if (crore > 0) {
            sb.append(convertNumberToHindiWords(crore)).append(" करोड़ ")
            n %= 10_000_000
        }

        val lakh = n / 100_000
        if (lakh > 0) {
            sb.append(convertNumberToHindiWords(lakh)).append(" लाख ")
            n %= 100_000
        }

        val thousand = n / 1_000
        if (thousand > 0) {
            sb.append(convertNumberToHindiWords(thousand)).append(" हज़ार ")
            n %= 1_000
        }

        val hundred = n / 100
        if (hundred > 0) {
            sb.append(convertNumberToHindiWords(hundred)).append(" सौ ")
            n %= 100
        }

        if (n > 0) {
            if (n < 20) {
                sb.append(units[n])
            } else {
                val t = n / 10
                val u = n % 10
                if (u == 0) {
                    sb.append(tens[t])
                } else {
                    sb.append("${tens[t]} ${units[u]}")
                }
            }
        }

        return sb.toString().trim()
    }

    fun convertNumberToEnglishWords(num: Int): String {
        if (num == 0) return "zero"
        if (num < 0) return num.toString()

        val units = arrayOf(
            "", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
            "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen"
        )
        val tens = arrayOf(
            "", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"
        )

        val sb = StringBuilder()
        var n = num

        val lakh = n / 100_000
        if (lakh > 0) {
            sb.append(convertNumberToEnglishWords(lakh)).append(" lakh ")
            n %= 100_000
        }

        val thousand = n / 1_000
        if (thousand > 0) {
            sb.append(convertNumberToEnglishWords(thousand)).append(" thousand ")
            n %= 1_000
        }

        val hundred = n / 100
        if (hundred > 0) {
            sb.append(convertNumberToEnglishWords(hundred)).append(" hundred ")
            n %= 100
        }

        if (n > 0) {
            if (n < 20) {
                sb.append(units[n])
            } else {
                val t = n / 10
                val u = n % 10
                if (u == 0) {
                    sb.append(tens[t])
                } else {
                    sb.append("${tens[t]} ${units[u]}")
                }
            }
        }

        return sb.toString().trim()
    }
}

object CurrencyUtils {
    private val inrFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))

    fun formatINR(amount: Double): String {
        return try {
            inrFormat.format(amount)
        } catch (e: Exception) {
            "₹${String.format(Locale.ENGLISH, "%.2f", amount)}"
        }
    }
}
