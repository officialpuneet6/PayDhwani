package com.puneet.soundbox.shared

import com.puneet.soundbox.shared.models.EvidenceType
import com.puneet.soundbox.shared.models.PaymentEvent
import com.puneet.soundbox.shared.models.PaymentSource
import com.puneet.soundbox.shared.models.VerificationStatus
import com.puneet.soundbox.shared.protocol.PairingPayload
import com.puneet.soundbox.shared.utilities.HindiSpeechSynthesizerHelper
import com.puneet.soundbox.shared.validation.DuplicateDetector
import com.puneet.soundbox.shared.validation.DuplicateEvaluation
import com.puneet.soundbox.shared.validation.PaymentValidator
import com.puneet.soundbox.shared.validation.ValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedModuleTestSuite {

    @Test
    fun testPaymentValidation_validAmount() {
        val event = PaymentEvent(
            eventId = "evt-1",
            source = PaymentSource.PHONEPE,
            amount = 500.0,
            transactionReference = "UPI/324567891234",
            senderDisplayName = "Rohan Sharma"
        )
        val result = PaymentValidator.validateEvent(event)
        assertTrue(result is ValidationResult.Valid)
    }

    @Test
    fun testPaymentValidation_rejectsZeroOrNegative() {
        try {
            val event = PaymentEvent(
                eventId = "evt-2",
                source = PaymentSource.GOOGLE_PAY,
                amount = -50.0
            )
            val result = PaymentValidator.validateEvent(event)
            assertTrue(result is ValidationResult.Invalid)
        } catch (e: IllegalArgumentException) {
            // Expected from require in init block
            assertTrue(true)
        }
    }

    @Test
    fun testPaymentValidation_rejectsSensitiveOtpLeak() {
        val event = PaymentEvent(
            eventId = "evt-3",
            source = PaymentSource.BANK_SMS,
            amount = 1500.0,
            transactionReference = "Your OTP is 492193 for transaction",
            senderDisplayName = "SBI Alert"
        )
        val result = PaymentValidator.validateEvent(event)
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun testDuplicateDetection_preventsDuplicateWithinWindow() {
        val detector = DuplicateDetector(windowMillis = 60_000)

        val event1 = PaymentEvent(
            eventId = "evt-100",
            source = PaymentSource.PAYTM,
            amount = 250.0,
            transactionReference = "UTR11223344",
            timestamp = System.currentTimeMillis()
        )
        val eval1 = detector.evaluate(event1)
        assertTrue(eval1 is DuplicateEvaluation.Unique)

        // Exact same UTR arriving again 5 seconds later
        val event2 = event1.copy(eventId = "evt-101", timestamp = System.currentTimeMillis() + 5000)
        val eval2 = detector.evaluate(event2)
        assertTrue(eval2 is DuplicateEvaluation.Duplicate)
    }

    @Test
    fun testDuplicateDetection_upgradesUnverifiedToVerified() {
        val detector = DuplicateDetector(windowMillis = 60_000)

        val unverifiedEvent = PaymentEvent(
            eventId = "evt-201",
            source = PaymentSource.PHONEPE,
            amount = 1000.0,
            transactionReference = "UTR99887766",
            verificationStatus = VerificationStatus.UNVERIFIED,
            timestamp = System.currentTimeMillis()
        )
        val eval1 = detector.evaluate(unverifiedEvent)
        assertTrue(eval1 is DuplicateEvaluation.Unique)

        // Same UTR arriving from Bank API as VERIFIED
        val verifiedEvent = unverifiedEvent.copy(
            eventId = "evt-202",
            source = PaymentSource.BANK_API,
            evidenceType = EvidenceType.BANK_DIRECT_API,
            verificationStatus = VerificationStatus.VERIFIED,
            timestamp = System.currentTimeMillis() + 2000
        )
        val eval2 = detector.evaluate(verifiedEvent)
        assertTrue(eval2 is DuplicateEvaluation.UpgradeEvidence)
        val upgraded = (eval2 as DuplicateEvaluation.UpgradeEvidence).mergedEvent
        assertEquals(VerificationStatus.VERIFIED, upgraded.verificationStatus)
    }

    @Test
    fun testHindiNumberConversion() {
        assertEquals("पाँच सौ", HindiSpeechSynthesizerHelper.convertNumberToHindiWords(500))
        assertEquals("एक हज़ार", HindiSpeechSynthesizerHelper.convertNumberToHindiWords(1000))
        assertEquals("दो हज़ार पाँच सौ", HindiSpeechSynthesizerHelper.convertNumberToHindiWords(2500))
        assertEquals("दस हज़ार", HindiSpeechSynthesizerHelper.convertNumberToHindiWords(10000))
    }

    @Test
    fun testPairingProtocol_qrEncodingAndDecoding() {
        val payload = PairingPayload(
            tvDeviceId = "tv_living_room_1",
            tvDeviceName = "Sony Bravia Android TV",
            ipAddress = "192.168.1.150",
            port = 8088,
            pairingToken = "SEC9921AZ",
            expiresAt = System.currentTimeMillis() + 300_000
        )
        val qrUri = payload.toQrString()
        assertTrue(qrUri.startsWith("puneet-soundbox://pair?"))

        val parsed = PairingPayload.fromQrString(qrUri)
        assertNotNull(parsed)
        assertEquals(payload.tvDeviceId, parsed?.tvDeviceId)
        assertEquals(payload.tvDeviceName, parsed?.tvDeviceName)
        assertEquals(payload.ipAddress, parsed?.ipAddress)
        assertEquals(payload.port, parsed?.port)
        assertEquals(payload.pairingToken, parsed?.pairingToken)
    }

    @Test
    fun testGitHubRelease_assetSelectionForPhoneAndTv() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val sampleReleaseJson = """
            {
                "tag_name": "v1.1.0",
                "name": "PayDhwani v1.1.0",
                "body": "Bug fixes and performance improvements",
                "assets": [
                    {
                        "name": "PayDhwani-phone.apk",
                        "browser_download_url": "https://github.com/PuneetRajput/PayDhwani/releases/download/v1.1.0/PayDhwani-phone.apk",
                        "size": 13369344
                    },
                    {
                        "name": "PayDhwani-tv.apk",
                        "browser_download_url": "https://github.com/PuneetRajput/PayDhwani/releases/download/v1.1.0/PayDhwani-tv.apk",
                        "size": 12582912
                    }
                ]
            }
        """.trimIndent()

        val release = json.decodeFromString(com.puneet.soundbox.shared.updater.GitHubRelease.serializer(), sampleReleaseJson)
        assertEquals("v1.1.0", release.tag_name)
        assertEquals(2, release.assets.size)

        // Test Phone Asset Selection
        val phoneAsset = release.assets.find { it.name.contains("phone", ignoreCase = true) && it.name.endsWith(".apk") }
        assertNotNull(phoneAsset)
        assertEquals("PayDhwani-phone.apk", phoneAsset?.name)

        // Test TV Asset Selection
        val tvAsset = release.assets.find { it.name.contains("tv", ignoreCase = true) && it.name.endsWith(".apk") }
        assertNotNull(tvAsset)
        assertEquals("PayDhwani-tv.apk", tvAsset?.name)
    }
}
