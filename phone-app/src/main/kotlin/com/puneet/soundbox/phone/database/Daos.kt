package com.puneet.soundbox.phone.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentEventDao {
    @Query("SELECT * FROM payment_events ORDER BY timestamp DESC")
    fun getAllEvents(): Flow<List<PaymentEventEntity>>

    @Query("SELECT * FROM payment_events ORDER BY timestamp DESC LIMIT 50")
    fun getRecentEvents(): Flow<List<PaymentEventEntity>>

    @Query("SELECT * FROM payment_events WHERE timestamp >= :startOfDayTimestamp ORDER BY timestamp DESC")
    fun getTodayEvents(startOfDayTimestamp: Long): Flow<List<PaymentEventEntity>>

    @Query("SELECT * FROM payment_events WHERE eventId = :eventId LIMIT 1")
    suspend fun getEventById(eventId: String): PaymentEventEntity?

    @Query("SELECT * FROM payment_events WHERE transactionReference = :ref LIMIT 1")
    suspend fun getEventByReference(ref: String): PaymentEventEntity?

    @Query("SELECT * FROM payment_events WHERE syncedToTv = 0 ORDER BY timestamp ASC")
    suspend fun getUnsyncedEvents(): List<PaymentEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: PaymentEventEntity)

    @Update
    suspend fun updateEvent(event: PaymentEventEntity)

    @Query("UPDATE payment_events SET syncedToTv = 1 WHERE eventId = :eventId")
    suspend fun markSynced(eventId: String)

    @Query("DELETE FROM payment_events WHERE isDemo = 1")
    suspend fun clearDemoEvents()

    @Query("DELETE FROM payment_events")
    suspend fun deleteAllEvents()
}

@Dao
interface DeviceDao {
    @Query("SELECT * FROM devices WHERE isCurrentlyConnected = 1 LIMIT 1")
    fun getConnectedDevice(): Flow<DeviceEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDevice(device: DeviceEntity)

    @Query("UPDATE devices SET isCurrentlyConnected = :connected WHERE deviceId = :deviceId")
    suspend fun setDeviceConnected(deviceId: String, connected: Boolean)
}

@Dao
interface PairingDao {
    @Query("SELECT * FROM pairings WHERE isActive = 1 LIMIT 1")
    fun getActivePairing(): Flow<PairingEntity?>

    @Query("SELECT * FROM pairings WHERE isActive = 1 LIMIT 1")
    suspend fun getActivePairingSync(): PairingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePairing(pairing: PairingEntity)

    @Query("UPDATE pairings SET isActive = 0")
    suspend fun deactivateAllPairings()
}

@Dao
interface DetectionSourceDao {
    @Query("SELECT * FROM detection_sources")
    fun getAllSources(): Flow<List<DetectionSourceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSources(sources: List<DetectionSourceEntity>)

    @Query("UPDATE detection_sources SET isEnabled = :enabled WHERE sourceId = :sourceId")
    suspend fun setSourceEnabled(sourceId: String, enabled: Boolean)

    @Query("UPDATE detection_sources SET lastEventTimestamp = :timestamp, totalEventsDetected = totalEventsDetected + 1 WHERE sourceId = :sourceId")
    suspend fun recordSourceEvent(sourceId: String, timestamp: Long)
}

@Dao
interface TransactionReferenceDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertReference(ref: TransactionReferenceEntity): Long

    @Query("SELECT EXISTS(SELECT 1 FROM transaction_references WHERE referenceNumber = :ref)")
    suspend fun exists(ref: String): Boolean
}

@Dao
interface AutomationRuleDao {
    @Query("SELECT * FROM automation_rules")
    fun getAllRules(): Flow<List<AutomationRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: AutomationRuleEntity)
}

@Dao
interface VoiceSettingsDao {
    @Query("SELECT * FROM voice_settings WHERE id = 1 LIMIT 1")
    fun getVoiceSettings(): Flow<VoiceSettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveVoiceSettings(settings: VoiceSettingsEntity)
}

@Dao
interface SoundSettingsDao {
    @Query("SELECT * FROM sound_settings WHERE id = 1 LIMIT 1")
    fun getSoundSettings(): Flow<SoundSettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSoundSettings(settings: SoundSettingsEntity)
}

@Dao
interface EventLogDao {
    @Insert
    suspend fun insertLog(log: EventLogEntity)

    @Query("SELECT * FROM event_logs ORDER BY timestamp DESC LIMIT 100")
    fun getRecentLogs(): Flow<List<EventLogEntity>>
}
