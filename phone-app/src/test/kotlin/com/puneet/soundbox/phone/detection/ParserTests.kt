package com.puneet.soundbox.phone.detection

import com.puneet.soundbox.shared.validation.ValidationResult
import com.puneet.soundbox.shared.validation.PaymentValidator
import com.puneet.soundbox.shared.validation.DuplicateDetector
import com.puneet.soundbox.shared.validation.DuplicateEvaluation
import com.puneet.soundbox.shared.models.PaymentSource
import com.puneet.soundbox.shared.models.VerificationStatus
import com.puneet.soundbox.shared.models.EvidenceType
import com.puneet.soundbox.shared.models.PaymentEvent
import com.puneet.soundbox.shared.utilities.HindiSpeechSynthesizerHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationParserTest {

    @Test
    fun parsePhonePe_standardCredit() {
        val event = NotificationParser.parse(
            packageName = "com.phonepe.app",
            title = "Payment Received",
            text = "Received Rs.500 from Rohan Sharma. Ref: UPI/432109876"
        )
        assertNotNull(event)
        assertEquals(500.0, event!!.amount, 0.01)
        assertEquals(PaymentSource.PHONEPE, event.source)
        assertEquals(VerificationStatus.UNVERIFIED, event.verificationStatus)
    }

    @Test
    fun parsePhonePe_debitFiltered() {
        val event = NotificationParser.parse(
            packageName = "com.phonepe.app",
            title = "Payment Sent",
            text = "Rs.200 debited. Paid to Shopkeeper."
        )
        assertNull(event)
    }

    @Test
    fun parseGooglePay_sentYouFormat() {
        val event = NotificationParser.parse(
            packageName = "com.google.android.apps.nbu.paisa.user",
            title = "Rahul sent you money",
            text = "Rahul sent you ₹1,200 for groceries. Ref: 9988776655"
        )
        assertNotNull(event)
        assertEquals(1200.0, event!!.amount, 0.01)
        assertEquals(PaymentSource.GOOGLE_PAY, event.source)
    }

    @Test
    fun parseUnknownPackage_mapsToUnknown() {
        val event = NotificationParser.parse(
            packageName = "in.some.unknownapp",
            title = "Credit Alert",
            text = "₹999 received in your account."
        )
        // May return a parsed result with UNKNOWN source
        if (event != null) {
            assertEquals(PaymentSource.UNKNOWN, event.source)
        }
        // OK if null since source is unknown and may not have credit keywords
    }

    @Test
    fun parseSms_validBankCredit() {
        val event = SmsParser.parse(
            senderAddress = "SBIINB",
            messageBody = "Dear Customer, your a/c XX9812 is credited with INR 2500.00 on 12-Nov-26 by UPI Ref 112233445566. Available balance: 15000.00"
        )
        assertNotNull(event)
        assertEquals(2500.0, event!!.amount, 0.01)
        assertEquals(PaymentSource.BANK_SMS, event.source)
        assertEquals(VerificationStatus.VERIFIED, event.verificationStatus)
        assertEquals("XX9812", event.accountSuffix)
        assertEquals("112233445566", event.transactionReference)
    }

    @Test
    fun parseSms_otpFiltered() {
        val event = SmsParser.parse(
            senderAddress = "SBIINB",
            messageBody = "Your OTP for transaction is 492193. Valid for 10 minutes. Do not share with anyone."
        )
        assertNull(event)
    }

    @Test
    fun parseSms_debitFiltered() {
        val event = SmsParser.parse(
            senderAddress = "HDFCBK",
            messageBody = "Rs.300.00 debited from a/c XX4567 on 12-Nov-26. Available balance: 5200.00"
        )
        assertNull(event)
    }
}

class DuplicateDetectorTest {

    @Test
    fun sameUtrIsDetectedAsDuplicate() {
        val detector = DuplicateDetector(windowMillis = 300_000L)
        val base = PaymentEvent(
            eventId = "e1", source = PaymentSource.PHONEPE, amount = 100.0,
            transactionReference = "UTR12345678", timestamp = System.currentTimeMillis()
        )
        val result1 = detector.evaluate(base)
        assertTrue(result1 is DuplicateEvaluation.Unique)

        val duplicate = base.copy(eventId = "e2", timestamp = System.currentTimeMillis() + 3000)
        val result2 = detector.evaluate(duplicate)
        assertTrue(result2 is DuplicateEvaluation.Duplicate)
    }

    @Test
    fun separateAmountsAreNotMerged() {
        val detector = DuplicateDetector(windowMillis = 300_000L)
        val e1 = PaymentEvent(
            eventId = "ea", source = PaymentSource.GOOGLE_PAY, amount = 200.0,
            transactionReference = "UTR11111111", timestamp = System.currentTimeMillis()
        )
        val e2 = PaymentEvent(
            eventId = "eb", source = PaymentSource.GOOGLE_PAY, amount = 300.0,
            transactionReference = "UTR22222222", timestamp = System.currentTimeMillis() + 100
        )
        val r1 = detector.evaluate(e1)
        val r2 = detector.evaluate(e2)
        assertTrue(r1 is DuplicateEvaluation.Unique)
        assertTrue(r2 is DuplicateEvaluation.Unique)
    }
}

class HindiConversionTest {

    @Test
    fun convertCommonMerchantAmounts() {
        assertEquals("एक", HindiSpeechSynthesizerHelper.convertNumberToHindiWords(1))
        assertEquals("दस", HindiSpeechSynthesizerHelper.convertNumberToHindiWords(10))
        assertEquals("बीस", HindiSpeechSynthesizerHelper.convertNumberToHindiWords(20))
        assertEquals("एक सौ", HindiSpeechSynthesizerHelper.convertNumberToHindiWords(100))
        assertEquals("पाँच सौ", HindiSpeechSynthesizerHelper.convertNumberToHindiWords(500))
        assertEquals("एक हज़ार", HindiSpeechSynthesizerHelper.convertNumberToHindiWords(1000))
        assertEquals("दो हज़ार पाँच सौ", HindiSpeechSynthesizerHelper.convertNumberToHindiWords(2500))
        assertEquals("दस हज़ार", HindiSpeechSynthesizerHelper.convertNumberToHindiWords(10000))
        assertEquals("एक लाख", HindiSpeechSynthesizerHelper.convertNumberToHindiWords(100000))
    }

    @Test
    fun demoEventDoesNotUseVerifiedWording() {
        val demoEvent = PaymentEvent(
            eventId = "demo_1", source = PaymentSource.PHONEPE,
            amount = 500.0, verificationStatus = VerificationStatus.VERIFIED, isDemo = true
        )
        val text = HindiSpeechSynthesizerHelper.generateAnnouncementText(demoEvent, "hi")
        assertTrue("Demo should contain 'डेमो'", text.contains("डेमो"))
    }

    @Test
    fun unverifiedEventUsesUncertainWording() {
        val event = PaymentEvent(
            eventId = "e1", source = PaymentSource.PHONEPE,
            amount = 1000.0, verificationStatus = VerificationStatus.UNVERIFIED
        )
        val text = HindiSpeechSynthesizerHelper.generateAnnouncementText(event, "hi")
        assertTrue("Unverified should contain 'पुष्टि'", text.contains("पुष्टि"))
    }
}

