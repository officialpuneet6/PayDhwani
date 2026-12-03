package com.puneet.soundbox.shared.security

import java.security.SecureRandom

object TokenGenerator {
    private const val ALPHANUMERIC = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ" // unambiguous characters
    private val secureRandom = SecureRandom()

    fun generatePairingCode(length: Int = 6): String {
        return (1..length)
            .map { ALPHANUMERIC[secureRandom.nextInt(ALPHANUMERIC.length)] }
            .joinToString("")
    }

    fun generateSessionToken(): String {
        val bytes = ByteArray(24)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

object Sanitizer {
    fun maskAccountNumber(account: String?): String? {
        if (account == null) return null
        val digits = account.filter { it.isDigit() }
        return if (digits.length >= 4) {
            "XX" + digits.takeLast(4)
        } else {
            "XXXX"
        }
    }

    fun sanitizeSenderName(name: String?): String? {
        if (name == null) return null
        // Limit length and remove any control characters or suspicious script tokens
        return name.filter { it.isLetterOrDigit() || it.isWhitespace() || it == '.' || it == '-' }
            .trim()
            .take(40)
    }
}
