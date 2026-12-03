# PayDhwani System Architecture

**Product Owner**: Puneet Rajput  
**Tagline**: Every Payment. One Smart Dhwani.  
**Platform**: Android Phone + Android TV  
**Architecture Pattern**: Clean Architecture + MVVM + Event-Driven Multiplatform Engine

---

## 1. High-Level System Flow

```mermaid
flowchart TD
    subgraph Phone ["Android Phone Companion APK"]
        NL["Notification Listener (PhonePe / GPay / Paytm / BHIM)"] --> PD["Hybrid Payment Detector"]
        SMS["Bank SMS Receiver (SBI / HDFC / ICICI / Axis)"] --> PD
        DEMO["Demo Payment Simulator"] --> PD
        PD --> VAL["Payment Validator (Sanitization & Thresholds)"]
        VAL --> DUP["Duplicate Detector (5-Min Sliding Window)"]
        DUP --> ROOM["Room Database (10 Tables)"]
        DUP --> PCS["PhoneConnectionService (Foreground Service)"]
        PCS --> WSC["OkHttp WebSocket Client"]
    end

    subgraph TV ["Android TV APK"]
        WSS["Embedded WebSocket Server (:8088)"] --> TSS["TvServerService (Foreground Service)"]
        TSS --> SM["SoundManager (Sonification Chime)"]
        TSS --> VM["VoiceManager (Hindi TTS 'Dhanyavaad...')"]
        TSS --> OM["OverlayManager (Queue & LifeCycle)"]
        OM --> OVS["OverlayService (SYSTEM_ALERT_WINDOW)"]
        OVS --> POP["Floating Payment Popup (TYPE_APPLICATION_OVERLAY)"]
    end

    WSC <== "Secure Local Wi-Fi (JSON Envelopes)" ==> WSS
```

---

## 2. Architectural Layers

### Presentation Layer
- **Android Phone Companion**:
  - Built with Jetpack Compose and Material 3 adhering to a Financial Technology Dark Theme (`#0B1220`).
  - 11 dedicated screens: Splash, Onboarding, Permission Setup, Dashboard, Payment Sources, TV Pairing, Transaction History, Automation Settings, Sound & Voice Settings, Privacy & Security, About.
- **Android TV App**:
  - 16:9 D-pad remote-control navigable interface built with Android TV Compose.
  - Large focusable target components (`TvFocusableCard`), high-contrast focus rings, high readability from 10 feet.

### Domain & Processing Layer
- **Payment Normalization**: Ingests heterogeneous data formats from various apps and parses them into a standardized `PaymentEvent`.
- **Payment Validation**: Performs threshold checks, currency validation (`INR`), and scans for sensitive token/OTP leakage to prevent security compromises.
- **Duplicate Prevention**: Implements a sliding-window cache that tracks UTRs/transaction references and fuzzy metrics (amount + account suffix + time window) to prevent duplicate audio announcements.
- **Evidence Upgrade**: If an unverified notification arrives followed by an official verified Bank SMS or Webhook for the same UTR, the event evidence is safely merged and upgraded to `VERIFIED` without duplicate speech.

### Networking & Transport Layer
- **Decentralized LAN Communication**: The Android TV runs an embedded WebSocket server listening on port `8088`.
- **Zero Cloud Relay Dependency**: Payment notifications and announcements never leave the user's local Wi-Fi network, ensuring zero latency, zero cloud subscription fees, and complete data sovereignty.
- **Heartbeat & Resiliency**: Periodic ping/pong health checks (every 15–20 seconds) detect router restarts or Wi-Fi drops, triggering automatic exponential backoff reconnection.

### Audio & Overlay Engine
- **Android WindowManager**: Utilizes `TYPE_APPLICATION_OVERLAY` with `FLAG_NOT_FOCUSABLE` and `FLAG_NOT_TOUCH_MODAL` so users watching television programs or streaming content are alerted without losing app focus or audio playback.
- **Sequential Display Queue**: Multiple back-to-back customer payments queue gracefully without visual overlap.
- **Bilingual TTS Engine**: Generates natural spoken Hindi statements ("धन्यवाद! आपको [राशि] रुपये प्राप्त हुए हैं") and natural English fallbacks.

