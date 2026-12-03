# PayDhwani

> **Every Payment. One Smart Dhwani.**
>
> *Created and Designed by Puneet Rajput*

---

## What Is PayDhwani?

**PayDhwani** is a universal, production-ready smart payment announcement ecosystem that turns an ordinary Android phone and an Android TV into an intelligent, connected payment soundbox.

When a customer pays using **PhonePe**, **Google Pay**, **Paytm**, **BHIM**, or sends a direct bank credit — your Android TV instantly:
1. Plays a crisp, pleasant audio chime.
2. Announces the exact amount in natural, fluent Hindi voice (`hi_IN` TextToSpeech).
3. Displays a floating payment alert popup card in the top-right corner of the TV screen over any live running app (YouTube, Netflix, Cable/HDMI, or Live TV).

---

## Global Connectivity (Wi-Fi & Mobile Data Anywhere)

PayDhwani features **Dual-Transport Architecture**:
1. **Supabase Realtime Cloud Synchronization**:
   - Phone on 4G/5G mobile data and TV on home/shop Wi-Fi.
   - Phone and TV on completely different internet providers or different cities.
   - Works across network switches (cellular ↔ Wi-Fi) without needing re-pairing.
2. **Local LAN WebSocket Protocol (Sub-5ms Fallback)**:
   - When both devices are on the same Wi-Fi, low-latency LAN communication operates concurrently with zero cloud roundtrip delay.
3. **Sliding-Window Deduplication**:
   - Ensures that whether an alert arrives via Cloud Realtime or Local LAN, the sound and voice announcement plays exactly **once**.

---

## Supported Payment Sources

| Source | Detection Method | Verification Level |
|---|---|---|
| **PhonePe** | Notification Listener Service | Auto-extracted |
| **Google Pay (GPay)** | Notification Listener Service | Auto-extracted |
| **Paytm for Business / Personal** | Notification Listener Service | Auto-extracted |
| **BHIM UPI** | Notification Listener Service | Auto-extracted |
| **Bank SMS (SBI, HDFC, ICICI, Axis, PNB, etc.)** | Official Bank Credit SMS Reader | **Cryptographically Verified** |
| **Payment Gateway Webhooks** | Authenticated REST Endpoint | **Verified** |

---

## Ecosystem Architecture

```
PayDhwani/
├── shared/           Core domain models, Supabase client, GitHub UpdateManager, deduplication engine
├── phone-app/        Android Phone Companion APK (Jetpack Compose, Supabase Sync, Notification/SMS Parsers)
├── tv-app/           Android TV APK (D-Pad UI, Translucent Floating Overlay, Hindi TTS Synthesizer)
├── apk/              Production-ready compiled APK binaries
├── supabase/         PostgreSQL migrations, Row Level Security (RLS) rules, and Realtime config
└── docs/             Complete guides: SUPABASE.md, ARCHITECTURE.md, PAIRING.md, SECURITY.md
```

---

## One-Time Secure QR Pairing

1. Open **PayDhwani TV** on your Android TV — a high-contrast QR code is generated.
2. Open **PayDhwani** on your Android Phone and scan the QR code.
3. The pairing token is validated and registered in Supabase.
4. Both devices remember each other permanently — persisting across phone restarts, TV reboots, router changes, and mobile data switches.

---

## Automatic In-App Updates (GitHub Releases)

Both the Phone and TV applications include a built-in **Update Center**:
- Queries `https://api.github.com/repos/officialpuneet6/PayDhwani/releases/latest`.
- Compares semantic version codes.
- Downloads update packages directly with an animated progress bar.
- Launches the native Android `PackageInstaller` via secure `FileProvider`.

---

## Pre-Built APK Binaries

The compiled APKs are stored directly in the `apk/` directory:
- **Phone Companion APK**: `apk/PayDhwani-phone.apk`
- **Android TV APK**: `apk/PayDhwani-tv.apk`

---

## Documentation

- [`docs/SUPABASE.md`](docs/SUPABASE.md) — Supabase database schema, Realtime setup, and RLS policies.
- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — System flow, 3-tier overlay fallback, and multi-transport pipeline.
- [`docs/PAIRING.md`](docs/PAIRING.md) — QR pairing flow and token lifecycle.
- [`docs/SECURITY.md`](docs/SECURITY.md) — Zero-credential isolation and privacy architecture.
- [`docs/TESTING.md`](docs/TESTING.md) — Unit and integration test suites.
