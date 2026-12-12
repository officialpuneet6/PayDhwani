package com.puneet.soundbox.phone.services

import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.service.notification.NotificationListenerService
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class ConnectionWatchdogWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        try {
            PhoneConnectionService.startService(applicationContext)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                NotificationListenerService.requestRebind(
                    ComponentName(applicationContext, PuneetNotificationListener::class.java)
                )
            }
        } catch (_: Exception) {}
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "paydhwani_connection_watchdog"

        fun schedule(context: Context) {
            try {
                val request = PeriodicWorkRequestBuilder<ConnectionWatchdogWorker>(
                    15, TimeUnit.MINUTES
                ).build()
                WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            } catch (_: Exception) {}
        }
    }
}
