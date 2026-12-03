# PayDhwani — Testing Guide

## Unit Tests

All unit tests are located in `src/test/` within each module.

### Shared Module Tests (`shared/src/test/`)
- `SharedModuleTestSuite.kt`
  - `testPaymentValidation_validAmount` — Accepts clean ₹500 PhonePe event.
  - `testPaymentValidation_rejectsZeroOrNegative` — Rejects negative amounts.
  - `testPaymentValidation_rejectsSensitiveOtpLeak` — Rejects events containing OTP strings.
  - `testDuplicateDetection_preventsDuplicateWithinWindow` — Verifies 5-min duplicate window.
  - `testDuplicateDetection_upgradesUnverifiedToVerified` — Merges Notification → Bank API evidence.
  - `testHindiNumberConversion` — Verifies 500→पाँच सौ, 1000→एक हज़ार, etc.
  - `testPairingProtocol_qrEncodingAndDecoding` — Verifies QR URI encode/decode round-trip.

### Phone Module Tests (`phone-app/src/test/`)
- `ParserTests.kt`
  - `NotificationParserTest` — Tests PhonePe/GPay notifications with real message patterns.
  - `DuplicateDetectorTest` — Tests identical UTR rejection and amount isolation.
  - `HindiConversionTest` — Tests demo wording, unverified wording, and numeral conversion.

### Running All Tests
```bash
cd "c:\Users\offic\Downloads\sound vox"
.\gradlew test
```

---

## Demo Payment Generator

A test payment can be dispatched from the **Phone Companion App** at any time:

1. From Dashboard → tap **Simulate Demo**.
2. Select Amount (₹50, ₹100, ₹500, ₹1200).
3. Select UPI App (PhonePe, Google Pay, Paytm).
4. Tap **Dispatch Test Alert**.

**Demo events** are:
- Clearly labelled with a `DEMO` badge in the UI.
- Excluded from verified-credit statistics.
- Excluded from production CSV exports (filtered by `isDemo = true`).
- Stored in Room database with `isDemo = true` and can be cleared separately.

---

## Edge Cases Tested

| Scenario | Expected Behavior |
|---|---|
| OTP SMS received | Silently discarded by `SmsParser` keyword filter |
| Debit notification received | Silently discarded by `NotificationParser` debit keyword filter |
| Same UTR received twice (5 min) | Second event marked `DUPLICATE`, no second announcement |
| Notification arrives, then Bank SMS for same UTR | Evidence upgraded to `VERIFIED`, single announcement |
| TV disconnected during payment | Event queued in `pendingQueue`, dispatched on reconnect |
| Wi-Fi switched mid-session | WebSocket `onFailure` triggers exponential backoff reconnect |
| Hindi TTS unavailable | Falls back to English locale automatically |
| Overlay permission denied on TV | Overlay silently skipped, voice + chime still play |
| Amount ₹0 or negative | Rejected by `PaymentValidator` before processing |
| Amount > ₹10,00,000 | Rejected as exceeding UPI safety threshold |

