package com.puneet.soundbox.tv.overlay

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import com.puneet.soundbox.shared.models.PaymentEvent
import com.puneet.soundbox.shared.protocol.WebSocketEnvelope

class TvPaymentAlertActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private var dismissRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Make window completely transparent & position in TOP-RIGHT corner
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        window.setGravity(Gravity.TOP or Gravity.END)

        val marginPx = (32 * resources.displayMetrics.density).toInt()
        val lp = window.attributes
        lp.x = marginPx
        lp.y = marginPx
        lp.width = WindowManager.LayoutParams.WRAP_CONTENT
        lp.height = WindowManager.LayoutParams.WRAP_CONTENT
        lp.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        window.attributes = lp

        val json = intent.getStringExtra(EXTRA_PAYMENT_JSON)
        val event = if (!json.isNullOrBlank()) {
            try {
                WebSocketEnvelope.json.decodeFromString(PaymentEvent.serializer(), json)
            } catch (_: Exception) {
                null
            }
        } else null

        if (event == null) {
            finish()
            return
        }

        val root = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val popup = PaymentPopupView(this, event) {
            safeFinish()
        }

        root.addView(popup)
        setContentView(root)

        // Auto-dismiss smoothly after 7 seconds
        dismissRunnable = Runnable {
            popup.dismissWithAnimation()
        }
        handler.postDelayed(dismissRunnable!!, 7000L)
    }

    private fun safeFinish() {
        dismissRunnable?.let { handler.removeCallbacks(it) }
        dismissRunnable = null
        finish()
        overridePendingTransition(0, 0)
    }

    override fun onDestroy() {
        dismissRunnable?.let { handler.removeCallbacks(it) }
        dismissRunnable = null
        super.onDestroy()
    }

    companion object {
        private const val EXTRA_PAYMENT_JSON = "extra_payment_json"

        fun show(context: Context, event: PaymentEvent) {
            try {
                val json = WebSocketEnvelope.json.encodeToString(PaymentEvent.serializer(), event)
                val intent = Intent(context, TvPaymentAlertActivity::class.java).apply {
                    putExtra(EXTRA_PAYMENT_JSON, json)
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION
                    )
                }
                context.startActivity(intent)
            } catch (_: Exception) {}
        }
    }
}
