# PayDhwani Database Architecture

**Database Engine**: Room (SQLite Abstraction)  
**Database File**: `puneet_soundbox_phone.db`

---

## Entity Relational Schema

```mermaid
erDiagram
    PAYMENT_EVENTS ||--o| TRANSACTION_REFERENCES : matches
    DEVICES ||--o{ PAIRINGS : links
    DETECTION_SOURCES ||--o{ PAYMENT_EVENTS : generates
    
    PAYMENT_EVENTS {
        string eventId PK
        string source
        double amount
        string currency
        long timestamp
        string transactionReference
        string senderDisplayName
        string accountSuffix
        string evidenceType
        string verificationStatus
        float confidence
        string deviceId
        string rawEventHash
        boolean isDemo
        boolean syncedToTv
    }

    DEVICES {
        string deviceId PK
        string deviceName
        string deviceType
        string ipAddress
        int port
        long lastSeenTimestamp
        boolean isCurrentlyConnected
    }

    PAIRINGS {
        string pairingId PK
        string tvDeviceId
        string tvDeviceName
        string ipAddress
        int port
        string pairingToken
        long pairedAtTimestamp
        boolean isActive
    }

    DETECTION_SOURCES {
        string sourceId PK
        string displayName
        string packageName
        boolean isEnabled
        boolean isPermissionGranted
        long lastEventTimestamp
        long totalEventsDetected
    }

    TRANSACTION_REFERENCES {
        long id PK
        string referenceNumber UK
        string eventId
        string source
        double amount
        long recordedTimestamp
    }

    AUTOMATION_RULES {
        string ruleKey PK
        boolean isEnabled
        string title
        string description
        string ruleConfigJson
    }

    VOICE_SETTINGS {
        int id PK
        string language
        float speechRate
        float speechPitch
        float announcementVolume
        boolean isVoiceAnnouncementEnabled
    }

    SOUND_SETTINGS {
        int id PK
        float masterVolume
        boolean soundEffectsEnabled
        string selectedSoundEffect
        int repeatCount
    }

    USER_PREFERENCES {
        string key PK
        string value
    }

    EVENT_LOGS {
        long id PK
        long timestamp
        string level
        string tag
        string message
    }
```

---

## 1. `payment_events` Table
Stores normalized payment events collected from permitted sources.
- **Indices**:
  - `Index(value = ["transactionReference"])` for fast duplicate lookups.
  - `Index(value = ["timestamp"])` for fast date-range queries.
  - `Index(value = ["rawEventHash"])` for idempotent hash matching.

## 2. `devices` Table
Tracks known hardware devices on the local subnet (e.g. Android TV, secondary companion phones).

## 3. `pairings` Table
Stores active and historical pairing credentials (IP, Port, ephemeral token) between the Companion Phone and the Android TV.

## 4. `detection_sources` Table
Tracks operational state, permissions, and event counts for individual feeds (PhonePe, GPay, Paytm, BHIM, Bank SMS, Webhooks).

## 5. `transaction_references` Table
Unique index on `referenceNumber` (UTR) guaranteeing atomic duplicate prevention at the database engine level.

## 6. `automation_rules` Table
Configurable automation parameters such as auto-broadcast, auto-reconnect, and silence during specific hours.

## 7. `voice_settings` & `sound_settings` Tables
Singleton settings records storing volume levels, selected language (Hindi/English), pitch, rate, and audio sonification toggles.

## 8. `user_preferences` Table
Key-value store for app state (e.g. onboarding completed flag, current theme).

## 9. `event_logs` Table
Rolling audit log of system operations, connection transitions, and rejected alerts.

