package com.puneet.soundbox.phone.services

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.puneet.soundbox.phone.detection.NotificationParser
import com.puneet.soundbox.phone.detection.PaymentDetector

class PuneetNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return

        val packageName = sbn.packageName ?: return
        val extras = sbn.notification?.extras ?: return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()

        val fullText = bigText ?: text ?: ""

        val event = NotificationParser.parse(packageName, title, fullText)
        if (event != null) {
            PaymentDetector.getInstance(applicationContext).onNewIncomingEvent(event)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
    }
}
