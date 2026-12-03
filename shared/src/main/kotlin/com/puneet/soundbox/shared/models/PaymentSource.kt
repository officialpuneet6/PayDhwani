package com.puneet.soundbox.shared.models

import kotlinx.serialization.Serializable

@Serializable
enum class PaymentSource(val displayName: String, val packageName: String?) {
    PHONEPE("PhonePe", "com.phonepe.app"),
    GOOGLE_PAY("Google Pay", "com.google.android.apps.nbu.paisa.user"),
    PAYTM("Paytm", "net.one97.paytm"),
    BHIM("BHIM UPI", "in.org.npci.upiapp"),
    BANK_SMS("Bank SMS", null),
    BANK_API("Bank Integration", null),
    OFFICIAL_WEBHOOK("Payment Gateway Webhook", null),
    MANUAL_DEMO("Demo Simulation", null),
    UNKNOWN("Unknown Provider", null);

    companion object {
        fun fromPackage(pkg: String?): PaymentSource {
            if (pkg == null) return UNKNOWN
            return entries.firstOrNull { it.packageName == pkg } ?: UNKNOWN
        }
    }
}
