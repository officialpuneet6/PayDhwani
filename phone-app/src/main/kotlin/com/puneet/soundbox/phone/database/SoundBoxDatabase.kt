package com.puneet.soundbox.phone.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PaymentEventEntity::class,
        DeviceEntity::class,
        PairingEntity::class,
        DetectionSourceEntity::class,
        TransactionReferenceEntity::class,
        AutomationRuleEntity::class,
        VoiceSettingsEntity::class,
        SoundSettingsEntity::class,
        UserPreferenceEntity::class,
        EventLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SoundBoxDatabase : RoomDatabase() {
    abstract fun paymentEventDao(): PaymentEventDao
    abstract fun deviceDao(): DeviceDao
    abstract fun pairingDao(): PairingDao
    abstract fun detectionSourceDao(): DetectionSourceDao
    abstract fun transactionReferenceDao(): TransactionReferenceDao
    abstract fun automationRuleDao(): AutomationRuleDao
    abstract fun voiceSettingsDao(): VoiceSettingsDao
    abstract fun soundSettingsDao(): SoundSettingsDao
    abstract fun eventLogDao(): EventLogDao

    companion object {
        @Volatile
        private var INSTANCE: SoundBoxDatabase? = null

        fun getDatabase(context: Context): SoundBoxDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SoundBoxDatabase::class.java,
                    "puneet_soundbox_phone.db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
