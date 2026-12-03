package com.puneet.soundbox.tv.overlay

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import com.puneet.soundbox.shared.models.AnnouncementConfig
import com.puneet.soundbox.shared.models.PaymentEvent
import com.puneet.soundbox.shared.protocol.WebSocketEnvelope

class OverlayService : Service() {

    private lateinit var overlayManager: OverlayManager

    override fun onCreate() {
        super.onCreate()
        overlayManager = OverlayManager(this)
        instance = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SHOW_POPUP -> {
                val json = intent.getStringExtra(EXTRA_EVENT_JSON)
                if (!json.isNullOrBlank()) {
                    try {
                        val event = WebSocketEnvelope.json.decodeFromString(PaymentEvent.serializer(), json)
                        overlayManager.showPaymentAlert(event)
                    } catch (e: Exception) {
                        // Ignore decode error
                    }
                }
            }
            ACTION_UPDATE_CONFIG -> {
                val json = intent.getStringExtra(EXTRA_CONFIG_JSON)
                if (!json.isNullOrBlank()) {
                    try {
                        val config = WebSocketEnvelope.json.decodeFromString(AnnouncementConfig.serializer(), json)
                        overlayManager.updateConfig(config)
                    } catch (e: Exception) {
                        // Ignore decode error
                    }
                }
            }
            ACTION_DISMISS_ALL -> {
                overlayManager.dismissAll()
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        overlayManager.dismissAll()
        instance = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_SHOW_POPUP = "com.puneet.soundbox.tv.SHOW_POPUP"
        const val ACTION_UPDATE_CONFIG = "com.puneet.soundbox.tv.UPDATE_CONFIG"
        const val ACTION_DISMISS_ALL = "com.puneet.soundbox.tv.DISMISS_ALL"

        const val EXTRA_EVENT_JSON = "extra_event_json"
        const val EXTRA_CONFIG_JSON = "extra_config_json"

        @Volatile
        private var instance: OverlayService? = null

        fun showEvent(context: Context, event: PaymentEvent) {
            val inst = instance
            if (inst != null) {
                inst.overlayManager.showPaymentAlert(event)
            } else {
                val intent = Intent(context, OverlayService::class.java).apply {
                    action = ACTION_SHOW_POPUP
                    putExtra(EXTRA_EVENT_JSON, WebSocketEnvelope.json.encodeToString(PaymentEvent.serializer(), event))
                }
                context.startService(intent)
            }
        }
    }
}

