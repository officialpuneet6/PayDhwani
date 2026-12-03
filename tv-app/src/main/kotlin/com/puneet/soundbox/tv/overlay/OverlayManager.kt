package com.puneet.soundbox.tv.overlay

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.puneet.soundbox.shared.models.AnnouncementConfig
import com.puneet.soundbox.shared.models.OverlayPosition
import com.puneet.soundbox.shared.models.PaymentEvent
import com.puneet.soundbox.shared.utilities.CurrencyUtils
import com.puneet.soundbox.tv.MainActivity
import com.puneet.soundbox.tv.R
import java.util.concurrent.ConcurrentLinkedQueue

class OverlayManager(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private val eventQueue = ConcurrentLinkedQueue<PaymentEvent>()
    private var currentPopupView: PaymentPopupView? = null
    private var dismissRunnable: Runnable? = null

    private var config = AnnouncementConfig()

    init {
        createAlertNotificationChannel()
    }

    fun updateConfig(newConfig: AnnouncementConfig) {
        config = newConfig
    }

    fun canDrawOverlays(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                Settings.canDrawOverlays(context)
            } catch (_: Exception) {
                false
            }
        } else {
            true
        }
    }

    fun showPaymentAlert(event: PaymentEvent) {
        mainHandler.post {
            var overlayDisplayed = false

            // 1. First attempt: Direct WindowManager TYPE_APPLICATION_OVERLAY
            if (canDrawOverlays()) {
                try {
                    eventQueue.offer(event)
                    if (currentPopupView == null) {
                        displayNextQueued()
                    }
                    overlayDisplayed = true
                } catch (_: Exception) {
                    overlayDisplayed = false
                }
            }

            // 2. Second attempt: Translucent Floating Alert Activity (Always works over YouTube/Netflix/TV apps!)
            if (!overlayDisplayed || currentPopupView == null) {
                try {
                    TvPaymentAlertActivity.show(context, event)
                } catch (_: Exception) {}
            }

            // 3. Third attempt: High-Priority Heads-Up Banner Notification
            showHeadsUpNotification(event)
        }
    }

    private fun displayNextQueued() {
        val nextEvent = eventQueue.poll() ?: return

        removeCurrentView()

        val layoutParams = WindowManager.LayoutParams().apply {
            width = WindowManager.LayoutParams.WRAP_CONTENT
            height = WindowManager.LayoutParams.WRAP_CONTENT
            type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_SYSTEM_ALERT
            }
            flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON

            format = PixelFormat.TRANSLUCENT

            val marginPx = (32 * context.resources.displayMetrics.density).toInt()
            when (config.overlayPosition) {
                OverlayPosition.TOP_RIGHT -> {
                    gravity = Gravity.TOP or Gravity.END
                    x = marginPx
                    y = marginPx
                }
                OverlayPosition.TOP_LEFT -> {
                    gravity = Gravity.TOP or Gravity.START
                    x = marginPx
                    y = marginPx
                }
                OverlayPosition.BOTTOM_RIGHT -> {
                    gravity = Gravity.BOTTOM or Gravity.END
                    x = marginPx
                    y = marginPx
                }
                OverlayPosition.BOTTOM_LEFT -> {
                    gravity = Gravity.BOTTOM or Gravity.START
                    x = marginPx
                    y = marginPx
                }
            }
        }

        val popup = PaymentPopupView(context, nextEvent) {
            removeCurrentView()
            displayNextQueued()
        }

        try {
            windowManager.addView(popup, layoutParams)
            currentPopupView = popup

            val durationMs = (config.popupDurationSeconds.coerceAtLeast(5)) * 1000L
            dismissRunnable = Runnable {
                popup.dismissWithAnimation()
            }
            mainHandler.postDelayed(dismissRunnable!!, durationMs)
        } catch (_: Exception) {
            currentPopupView = null
            // Fallback to Translucent Activity if WindowManager throws BadTokenException
            TvPaymentAlertActivity.show(context, nextEvent)
            displayNextQueued()
        }
    }

    private fun showHeadsUpNotification(event: PaymentEvent) {
        try {
            val intent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val pi = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val formattedAmt = CurrencyUtils.formatINR(event.amount)
            val sender = event.senderDisplayName ?: "Customer"
            val source = event.source.displayName

            val notification = NotificationCompat.Builder(context, ALERT_CHANNEL_ID)
                .setContentTitle("✓ Payment Received: $formattedAmt")
                .setContentText("From $sender via $source")
                .setSmallIcon(R.drawable.tv_banner)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setFullScreenIntent(pi, true)
                .setAutoCancel(true)
                .setTimeoutAfter(8000)
                .build()

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify((System.currentTimeMillis() % 10000).toInt(), notification)
        } catch (_: Exception) {}
    }

    private fun createAlertNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                ALERT_CHANNEL_ID,
                "Payment Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Popup payment notifications on TV"
                enableVibration(true)
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun removeCurrentView() {
        dismissRunnable?.let { mainHandler.removeCallbacks(it) }
        dismissRunnable = null

        currentPopupView?.let { view ->
            try {
                windowManager.removeViewImmediate(view)
            } catch (_: Exception) {}
            currentPopupView = null
        }
    }

    fun dismissAll() {
        mainHandler.post {
            eventQueue.clear()
            removeCurrentView()
        }
    }

    companion object {
        private const val ALERT_CHANNEL_ID = "puneet_payment_alerts"
    }
}
