package com.puneet.soundbox.tv.networking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class TvBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            try {
                TvServerService.startService(context.applicationContext)
            } catch (_: Exception) {}
        }
    }
}
