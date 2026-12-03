package com.puneet.soundbox.tv

import android.app.Application
import com.puneet.soundbox.tv.networking.TvServerService

class TVApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // Start local TV WebSocket server foreground service
        TvServerService.startService(this)
    }
}

