package com.puneet.soundbox.phone.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.puneet.soundbox.phone.detection.PaymentDetector
import com.puneet.soundbox.phone.detection.SmsParser

class PuneetSmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent?.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        for (sms in messages) {
            val sender = sms.displayOriginatingAddress
            val body = sms.displayMessageBody

            val event = SmsParser.parse(sender, body)
            if (event != null) {
                PaymentDetector.getInstance(context).onNewIncomingEvent(event)
            }
        }
    }
}
