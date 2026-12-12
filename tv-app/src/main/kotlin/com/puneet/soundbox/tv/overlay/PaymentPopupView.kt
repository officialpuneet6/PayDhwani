package com.puneet.soundbox.tv.overlay

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.puneet.soundbox.shared.models.PaymentEvent
import com.puneet.soundbox.shared.models.VerificationStatus
import com.puneet.soundbox.shared.utilities.CurrencyUtils
import com.puneet.soundbox.shared.utilities.HindiSpeechSynthesizerHelper

class PaymentPopupView(
    context: Context,
    val event: PaymentEvent,
    private val onDismissRequested: () -> Unit
) : FrameLayout(context) {

    private val cardContainer: LinearLayout

    init {
        // Root container styling
        layoutParams = LayoutParams(
            LayoutParams.WRAP_CONTENT,
            LayoutParams.WRAP_CONTENT
        )

        cardContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = dpToPx(20)
            setPadding(pad, pad, pad, pad)
            val bgDrawable = GradientDrawable().apply {
                setColor(Color.parseColor("#182235")) // DarkSurface
                cornerRadius = dpToPx(16).toFloat()
                val borderColor = when (event.verificationStatus) {
                    VerificationStatus.VERIFIED -> Color.parseColor("#22C55E")
                    VerificationStatus.UNVERIFIED -> Color.parseColor("#F59E0B")
                    VerificationStatus.PENDING -> Color.parseColor("#3B82F6")
                    else -> Color.parseColor("#EF4444")
                }
                setStroke(dpToPx(2), borderColor)
            }
            background = bgDrawable
            elevation = dpToPx(12).toFloat()
        }

        buildViewHierarchy()
        addView(cardContainer)

        // Slide-in animation from top/side
        alpha = 0f
        translationY = -dpToPx(40).toFloat()
        animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(350)
            .start()

        // Allow manual click to dismiss
        setOnClickListener {
            dismissWithAnimation()
        }
    }

    private fun buildViewHierarchy() {
        val accentColor = when (event.verificationStatus) {
            VerificationStatus.VERIFIED -> Color.parseColor("#22C55E")
            VerificationStatus.UNVERIFIED -> Color.parseColor("#F59E0B")
            VerificationStatus.PENDING -> Color.parseColor("#3B82F6")
            else -> Color.parseColor("#EF4444")
        }

        // Top Status Header: [Icon] [TITLE] [DEMO BADGE if demo]
        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val statusText = TextView(context).apply {
            text = when (event.verificationStatus) {
                VerificationStatus.VERIFIED -> "Payment Received"
                VerificationStatus.UNVERIFIED -> "Payment Notification"
                VerificationStatus.PENDING -> "Payment Pending"
                else -> "Payment Rejected"
            }
            setTextColor(accentColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        headerRow.addView(statusText)

        if (event.isDemo) {
            val demoBadge = TextView(context).apply {
                text = "DEMO"
                setTextColor(Color.parseColor("#F59E0B"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                val padH = dpToPx(6)
                val padV = dpToPx(2)
                setPadding(padH, padV, padH, padV)
                val bg = GradientDrawable().apply {
                    setColor(Color.parseColor("#78350F"))
                    cornerRadius = dpToPx(4).toFloat()
                }
                background = bg
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginStart = dpToPx(8)
                }
                layoutParams = lp
            }
            headerRow.addView(demoBadge)
        }

        cardContainer.addView(headerRow)

        // Amount Display: ₹500.00
        val amountView = TextView(context).apply {
            text = CurrencyUtils.formatINR(event.amount)
            setTextColor(Color.parseColor("#F9FAFB"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 36f)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dpToPx(8)
            }
            layoutParams = lp
        }
        cardContainer.addView(amountView)

        // Subtitle (Hindi / English spoken phrase)
        val subtitleView = TextView(context).apply {
            text = HindiSpeechSynthesizerHelper.generateAnnouncementText(event, "hi")
            setTextColor(Color.parseColor("#9CA3AF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dpToPx(4)
            }
            layoutParams = lp
        }
        cardContainer.addView(subtitleView)

        // Footer Meta: Source & Verification Status
        val footerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dpToPx(14)
            }
            layoutParams = lp
        }

        val metaView = TextView(context).apply {
            val sender = event.senderDisplayName?.let { "from $it" } ?: ""
            text = "Source: ${event.source.displayName} $sender".trim()
            setTextColor(Color.parseColor("#6B7280"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        footerRow.addView(metaView)

        val badgeView = TextView(context).apply {
            text = event.verificationStatus.name
            setTextColor(accentColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        footerRow.addView(badgeView)

        cardContainer.addView(footerRow)

        // Sponsored Ad Strip inside Popup
        val divider = View(context).apply {
            setBackgroundColor(Color.parseColor("#25324A"))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dpToPx(1)
            ).apply {
                topMargin = dpToPx(12)
                bottomMargin = dpToPx(10)
            }
        }
        cardContainer.addView(divider)

        val sponsorRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val sponsorTag = TextView(context).apply {
            text = "SPONSORED"
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(dpToPx(6), dpToPx(2), dpToPx(6), dpToPx(2))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1E293B"))
                cornerRadius = dpToPx(4).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = dpToPx(8)
            }
        }
        sponsorRow.addView(sponsorTag)

        val sponsorText = TextView(context).apply {
            text = "Powered by Jack To Jeans Garments • Aap Ke Aapne Dukan"
            setTextColor(Color.parseColor("#E2E8F0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            )
        }
        sponsorRow.addView(sponsorText)

        cardContainer.addView(sponsorRow)
    }

    fun dismissWithAnimation() {
        animate()
            .alpha(0f)
            .translationY(-dpToPx(30).toFloat())
            .setDuration(300)
            .setListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    onDismissRequested()
                }
            })
            .start()
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * context.resources.displayMetrics.density).toInt()
    }
}

