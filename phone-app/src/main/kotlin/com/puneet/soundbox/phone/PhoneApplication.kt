package com.puneet.soundbox.phone

import android.app.Application
import com.puneet.soundbox.phone.detection.SourceManager
import com.puneet.soundbox.phone.services.ConnectionWatchdogWorker
import com.puneet.soundbox.phone.services.PhoneConnectionService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PhoneApplication : Application() {

    val applicationScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            val sourceManager = SourceManager(this@PhoneApplication)
            sourceManager.initializeDefaultSources()
        }
        // Start persistent connection service & 15-min watchdog
        PhoneConnectionService.startService(this)
        ConnectionWatchdogWorker.schedule(this)
    }
}
