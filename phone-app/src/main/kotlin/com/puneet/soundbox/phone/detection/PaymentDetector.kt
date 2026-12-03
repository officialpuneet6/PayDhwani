package com.puneet.soundbox.phone.detection

import android.content.Context
import com.puneet.soundbox.phone.database.EventLogEntity
import com.puneet.soundbox.phone.database.PaymentEventEntity
import com.puneet.soundbox.phone.database.SoundBoxDatabase
import com.puneet.soundbox.phone.services.PhoneConnectionService
import com.puneet.soundbox.shared.models.PaymentEvent
import com.puneet.soundbox.shared.validation.DuplicateDetector
import com.puneet.soundbox.shared.validation.DuplicateEvaluation
import com.puneet.soundbox.shared.validation.PaymentValidator
import com.puneet.soundbox.shared.validation.ValidationResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PaymentDetector private constructor(private val context: Context) {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val database = SoundBoxDatabase.getDatabase(context)
    private val duplicateDetector = DuplicateDetector()

    fun onNewIncomingEvent(rawEvent: PaymentEvent) {
        scope.launch {
            // 1. Validation
            val validation = PaymentValidator.validateEvent(rawEvent)
            if (validation is ValidationResult.Invalid) {
                database.eventLogDao().insertLog(
                    EventLogEntity(
                        level = "WARN",
                        tag = "PaymentDetector",
                        message = "Rejected invalid event: ${validation.reason}"
                    )
                )
                return@launch
            }

            // 2. Duplicate detection & evidence upgrade
            when (val evaluation = duplicateDetector.evaluate(rawEvent)) {
                is DuplicateEvaluation.Duplicate -> {
                    database.eventLogDao().insertLog(
                        EventLogEntity(
                            level = "INFO",
                            tag = "PaymentDetector",
                            message = "Ignored duplicate transaction ref: ${rawEvent.transactionReference}"
                        )
                    )
                }
                is DuplicateEvaluation.UpgradeEvidence -> {
                    val merged = evaluation.mergedEvent
                    saveAndDispatch(merged)
                    database.eventLogDao().insertLog(
                        EventLogEntity(
                            level = "INFO",
                            tag = "PaymentDetector",
                            message = "Upgraded evidence for transaction ${merged.transactionReference} to ${merged.verificationStatus}"
                        )
                    )
                }
                is DuplicateEvaluation.Unique -> {
                    saveAndDispatch(rawEvent)
                }
            }
        }
    }

    private suspend fun saveAndDispatch(event: PaymentEvent) {
        val entity = PaymentEventEntity(
            eventId = event.eventId,
            source = event.source.name,
            amount = event.amount,
            currency = event.currency,
            timestamp = event.timestamp,
            transactionReference = event.transactionReference,
            senderDisplayName = event.senderDisplayName,
            accountSuffix = event.accountSuffix,
            evidenceType = event.evidenceType.name,
            verificationStatus = event.verificationStatus.name,
            confidence = event.confidence,
            deviceId = event.deviceId,
            rawEventHash = event.rawEventHash,
            isDemo = event.isDemo,
            syncedToTv = false
        )
        database.paymentEventDao().insertEvent(entity)
        database.detectionSourceDao().recordSourceEvent(event.source.name, event.timestamp)

        database.eventLogDao().insertLog(
            EventLogEntity(
                level = "INFO",
                tag = "PaymentDetector",
                message = "Recorded payment: ₹${event.amount} via ${event.source.displayName} [${event.verificationStatus}]"
            )
        )

        // Dispatch via active WebSocket connection service to Android TV
        PhoneConnectionService.dispatchPaymentEvent(context, event)
    }

    companion object {
        @Volatile
        private var INSTANCE: PaymentDetector? = null

        fun getInstance(context: Context): PaymentDetector {
            return INSTANCE ?: synchronized(this) {
                val instance = PaymentDetector(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }
}
