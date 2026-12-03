package com.puneet.soundbox.shared.validation

import com.puneet.soundbox.shared.models.PaymentEvent
import com.puneet.soundbox.shared.models.VerificationStatus
import java.util.concurrent.ConcurrentHashMap

class DuplicateDetector(
    private val windowMillis: Long = 5 * 60 * 1000L // 5 minute sliding window
) {
    // Map of transactionReference or rawHash -> PaymentEvent
    private val recentEvents = ConcurrentHashMap<String, PaymentEvent>()
    // Track exact eventIds across multiple transports (LAN + Supabase Broadcast + Supabase CDC + MQTT)
    private val seenEventIds = ConcurrentHashMap<String, Long>()

    @Synchronized
    fun evaluate(event: PaymentEvent): DuplicateEvaluation {
        pruneExpired(event.timestamp)

        // 0. Exact eventId deduplication across concurrent transports
        if (seenEventIds.containsKey(event.eventId)) {
            val existing = recentEvents[event.transactionReference]
                ?: recentEvents[event.rawEventHash]
                ?: event
            return DuplicateEvaluation.Duplicate(existing)
        }
        seenEventIds[event.eventId] = event.timestamp

        // 1. If explicit transaction reference (UTR) exists
        if (!event.transactionReference.isNullOrBlank()) {
            val existing = recentEvents[event.transactionReference]
            if (existing != null) {
                // If the existing was UNVERIFIED (e.g. from notification) and this new one is VERIFIED (e.g. from bank API / SMS)
                if (existing.verificationStatus == VerificationStatus.UNVERIFIED &&
                    event.verificationStatus == VerificationStatus.VERIFIED
                ) {
                    val merged = event.copy(
                        eventId = existing.eventId,
                        senderDisplayName = event.senderDisplayName ?: existing.senderDisplayName,
                        accountSuffix = event.accountSuffix ?: existing.accountSuffix
                    )
                    recentEvents[event.transactionReference] = merged
                    return DuplicateEvaluation.UpgradeEvidence(merged)
                }
                return DuplicateEvaluation.Duplicate(existing)
            }
        }

        // 2. Fallback check by amount + accountSuffix + approximate time
        val potentialDuplicates = recentEvents.values.filter { existing ->
            existing.amount == event.amount &&
            existing.currency == event.currency &&
            kotlin.math.abs(existing.timestamp - event.timestamp) <= 120_000L && // 2 minute fuzzy window
            (!existing.accountSuffix.isNullOrBlank() && existing.accountSuffix == event.accountSuffix)
        }

        if (potentialDuplicates.isNotEmpty()) {
            val existing = potentialDuplicates.first()
            if (!event.transactionReference.isNullOrBlank() && existing.transactionReference.isNullOrBlank()) {
                // Update with genuine reference
                recentEvents.remove(existing.rawEventHash)
                recentEvents[event.transactionReference] = event
                return DuplicateEvaluation.UpgradeEvidence(event)
            }
            return DuplicateEvaluation.Duplicate(existing)
        }

        // Register new valid event
        val key = if (!event.transactionReference.isNullOrBlank()) event.transactionReference else event.rawEventHash
        recentEvents[key] = event
        return DuplicateEvaluation.Unique(event)
    }

    private fun pruneExpired(now: Long) {
        val cutoff = now - windowMillis
        recentEvents.entries.removeIf { it.value.timestamp < cutoff }
        seenEventIds.entries.removeIf { it.value < cutoff }
    }

    fun clear() {
        recentEvents.clear()
        seenEventIds.clear()
    }
}

sealed class DuplicateEvaluation {
    data class Unique(val event: PaymentEvent) : DuplicateEvaluation()
    data class UpgradeEvidence(val mergedEvent: PaymentEvent) : DuplicateEvaluation()
    data class Duplicate(val originalEvent: PaymentEvent) : DuplicateEvaluation()
}
