package com.puneet.soundbox.phone.detection

import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.puneet.soundbox.phone.database.DetectionSourceEntity
import com.puneet.soundbox.phone.database.SoundBoxDatabase
import com.puneet.soundbox.shared.models.PaymentSource
import kotlinx.coroutines.flow.Flow

class SourceManager(private val context: Context) {

    private val db = SoundBoxDatabase.getDatabase(context)

    fun getSourcesFlow(): Flow<List<DetectionSourceEntity>> {
        return db.detectionSourceDao().getAllSources()
    }

    suspend fun initializeDefaultSources() {
        val pm = context.packageManager
        val isNotificationAccessGranted = isNotificationServiceEnabled()
        val isSmsGranted = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.RECEIVE_SMS
        ) == PackageManager.PERMISSION_GRANTED

        val defaultList = listOf(
            DetectionSourceEntity(
                sourceId = PaymentSource.PHONEPE.name,
                displayName = "PhonePe UPI",
                packageName = PaymentSource.PHONEPE.packageName,
                isEnabled = true,
                isPermissionGranted = isPackageInstalled(pm, PaymentSource.PHONEPE.packageName) && isNotificationAccessGranted
            ),
            DetectionSourceEntity(
                sourceId = PaymentSource.GOOGLE_PAY.name,
                displayName = "Google Pay",
                packageName = PaymentSource.GOOGLE_PAY.packageName,
                isEnabled = true,
                isPermissionGranted = isPackageInstalled(pm, PaymentSource.GOOGLE_PAY.packageName) && isNotificationAccessGranted
            ),
            DetectionSourceEntity(
                sourceId = PaymentSource.PAYTM.name,
                displayName = "Paytm Payments",
                packageName = PaymentSource.PAYTM.packageName,
                isEnabled = true,
                isPermissionGranted = isPackageInstalled(pm, PaymentSource.PAYTM.packageName) && isNotificationAccessGranted
            ),
            DetectionSourceEntity(
                sourceId = PaymentSource.BHIM.name,
                displayName = "BHIM UPI",
                packageName = PaymentSource.BHIM.packageName,
                isEnabled = true,
                isPermissionGranted = isPackageInstalled(pm, PaymentSource.BHIM.packageName) && isNotificationAccessGranted
            ),
            DetectionSourceEntity(
                sourceId = PaymentSource.BANK_SMS.name,
                displayName = "Bank SMS Credit Alert",
                packageName = null,
                isEnabled = true,
                isPermissionGranted = isSmsGranted
            ),
            DetectionSourceEntity(
                sourceId = PaymentSource.BANK_API.name,
                displayName = "Bank Direct Open API",
                packageName = null,
                isEnabled = false,
                isPermissionGranted = false
            ),
            DetectionSourceEntity(
                sourceId = PaymentSource.OFFICIAL_WEBHOOK.name,
                displayName = "Payment Gateway Webhook",
                packageName = null,
                isEnabled = false,
                isPermissionGranted = false
            )
        )
        db.detectionSourceDao().upsertSources(defaultList)
    }

    private fun isPackageInstalled(pm: PackageManager, packageName: String?): Boolean {
        if (packageName == null) return false
        return try {
            pm.getPackageInfo(packageName, 0)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun isNotificationServiceEnabled(): Boolean {
        val flat = android.provider.Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        )
        return flat != null && flat.contains(context.packageName)
    }
}
