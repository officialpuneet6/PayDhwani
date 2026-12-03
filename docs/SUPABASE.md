# PayDhwani — Supabase Backend Configuration Guide

> **Product**: PayDhwani  
> **Creator**: Puneet Rajput  
> **Tagline**: Every Payment. One Smart Dhwani.  
> **Architecture**: Cross-Network Global Synchronization Engine  

---

## 1. Overview

PayDhwani utilizes **Supabase** (PostgreSQL + Realtime Phoenix Channels) as its primary cloud synchronization engine. This allows the **PayDhwani Phone Companion APK** and the **PayDhwani Android TV APK** to communicate seamlessly across the internet:
- Phone on 4G/5G mobile data while TV is on shop or home Wi-Fi.
- Phone in one city and TV in another city.
- Phone switching seamlessly between Wi-Fi and Cellular without losing connection or repeating pairing.
- Automatic fallback to local LAN WebSocket (<5ms) when both devices share a subnet.

---

## 2. Supabase Cloud Credentials

| Parameter | Value |
|---|---|
| **Supabase URL** | `https://ikrujsppkjsctlhvhkqh.supabase.co` |
| **Publishable / Anon Key** | `sb_publishable_nYBkXGtPwUEOzo_cZl7aQg_-61Zn5cS` (Bundled in client APKs) |
| **JWKS Endpoint** | `https://ikrujsppkjsctlhvhkqh.supabase.co/auth/v1/.well-known/jwks.json` |
| **Service Role Key** | `<YOUR_SUPABASE_SERVICE_ROLE_KEY>` (**SECRET** — for server migrations only, **NEVER** package in client APKs) |

---

## 3. Database Schema (`supabase/migrations/20261126_paydhwani_schema.sql`)

The PostgreSQL schema defines six primary tables:

### 1. `profiles`
Stores merchant / user account profiles.
- `id` (UUID, Primary Key)
- `email` (TEXT)
- `phone_number` (TEXT)
- `full_name` (TEXT)
- `business_name` (TEXT)
- `created_at`, `updated_at` (TIMESTAMPTZ)

### 2. `registered_devices`
Keeps track of all authenticated Phone and TV devices paired to an account.
- `id` (UUID, Primary Key)
- `user_id` (UUID, Foreign Key)
- `device_id` (TEXT, Unique)
- `device_name` (TEXT)
- `device_type` (TEXT: `PHONE` or `TV`)
- `fcm_token` (TEXT)
- `last_seen_at` (TIMESTAMPTZ)
- `is_active` (BOOLEAN)
- `created_at` (TIMESTAMPTZ)

### 3. `pairing_sessions`
Temporary, single-use pairing tokens for one-time QR scanning.
- `id` (UUID, Primary Key)
- `pairing_token` (TEXT, Unique)
- `tv_device_id` (TEXT)
- `tv_name` (TEXT)
- `ip_address` (TEXT)
- `port` (INTEGER)
- `status` (TEXT: `PENDING`, `CLAIMED`, `EXPIRED`)
- `user_id` (UUID, Nullable)
- `expires_at` (TIMESTAMPTZ)
- `created_at` (TIMESTAMPTZ)

### 4. `payment_events`
The append-only ledger of received payment events.
- `id` (UUID, Primary Key)
- `event_id` (TEXT, Unique)
- `user_id` (UUID, Nullable)
- `source` (TEXT: `PHONEPE`, `GPAY`, `PAYTM`, `BHIM`, `BANK_SMS`, etc.)
- `amount` (NUMERIC(12,2))
- `currency` (TEXT, Default `INR`)
- `sender_name` (TEXT)
- `transaction_ref` (TEXT)
- `account_suffix` (TEXT)
- `verification_status` (TEXT: `VERIFIED`, `UNVERIFIED`)
- `evidence_type` (TEXT)
- `confidence` (REAL)
- `is_demo` (BOOLEAN)
- `device_id` (TEXT)
- `raw_event_hash` (TEXT)
- `created_at` (TIMESTAMPTZ)

### 5. `device_commands`
Bidirectional command delivery (e.g., test trigger, remote config update, ping).
- `id` (UUID, Primary Key)
- `user_id` (UUID)
- `target_device_id` (TEXT)
- `command` (TEXT)
- `payload` (JSONB)
- `status` (TEXT: `PENDING`, `DELIVERED`, `EXECUTED`)
- `created_at` (TIMESTAMPTZ)

### 6. `user_preferences`
Merchant configuration (speech rate, pitch, audio chimes, popup positions).
- `user_id` (UUID, Primary Key)
- `speech_language` (TEXT, Default `hi`)
- `speech_rate` (REAL, Default 1.0)
- `speech_pitch` (REAL, Default 1.0)
- `overlay_position` (TEXT, Default `TOP_RIGHT`)
- `popup_duration_seconds` (INTEGER, Default 5)
- `sound_effects_enabled` (BOOLEAN, Default true)
- `voice_enabled` (BOOLEAN, Default true)

---

## 4. Realtime Architecture

Realtime updates are delivered via Phoenix Channels WebSocket:
- **WebSocket URL**: `wss://ikrujsppkjsctlhvhkqh.supabase.co/realtime/v1/websocket?apikey=<SUPABASE_PUBLISHABLE_KEY>&vsn=1.0.0`
- **Topic**: `realtime:paydhwani_payments`
- **Protocol**:
  1. `phx_join` payload to join room.
  2. Background heartbeat (`ping`) every 25 seconds to preserve connection across mobile cell-tower handoffs.
  3. `broadcast` message dispatch with `payment_event` payload.
  4. Local deduplication engine on TV suppresses any duplicate broadcasts using UTR and hash sliding window.

---

## 5. Row Level Security (RLS)

All tables enforce strict Row Level Security (RLS) to ensure zero cross-tenant data leakage:
```sql
ALTER TABLE profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE registered_devices ENABLE ROW LEVEL SECURITY;
ALTER TABLE pairing_sessions ENABLE ROW LEVEL SECURITY;
ALTER TABLE payment_events ENABLE ROW LEVEL SECURITY;
ALTER TABLE device_commands ENABLE ROW LEVEL SECURITY;
ALTER TABLE user_preferences ENABLE ROW LEVEL SECURITY;
```
For unauthenticated onboarding and quick device pairing, controlled public policies allow temporary pairing resolution and event ingestion with anonymized tokens.

---

## 6. How to Apply the Migration

1. Log into your [Supabase Dashboard](https://supabase.com/dashboard/project/ikrujsppkjsctlhvhkqh).
2. Navigate to the **SQL Editor** from the left navigation panel.
3. Open `supabase/migrations/20261126_paydhwani_schema.sql` from this repository.
4. Paste the SQL statements into the SQL Editor and click **Run**.
5. Ensure the `supabase_realtime` publication includes `payment_events`, `registered_devices`, and `device_commands`.
