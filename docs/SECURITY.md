# PayDhwani Security & Privacy Architecture

**Security Stance**: Zero-Credential Isolation & Local Sovereignty  
**Target Compliance**: RBI UPI Security Guidelines & Google Play Restricted Permissions Guidelines

---

## 1. Zero-Credential Financial Principles

1. **Never Collects Banking Credentials**: PayDhwani strictly contains zero fields, forms, or APIs requesting UPI PINs, Internet Banking passwords, ATM PINs, or Card CVV numbers.
2. **Never Misuses Accessibility Services**: Does not hook accessibility services to inspect or click within banking applications.
3. **Never Scrapes Foreground Screen Buffers**: Does not take screenshots or inspect view hierarchies of payment apps.
4. **Local Subnet Isolation**: No telemetry, payment records, customer names, or transaction amounts are transmitted to third-party cloud servers. All communications occur exclusively over the owner's encrypted local Wi-Fi router.

---

## 2. Input Sanitization & Anti-Leakage Filters

All notifications and SMS messages are treated as completely untrusted data.
Before an event can be passed to the normalization engine:

1. **OTP & Token Filter**:
   Scans the text using regex:
   ```regex
   (?i)\b(otp|one time password|cvv|pin|upi pin|password|secret)\b
   ```
   If match is found, the event is immediately rejected and discarded.
2. **Account Number Masking**:
   Any detected account number is automatically truncated to the last 4 digits (e.g. `XX9812`).
3. **Sender Name Sanitization**:
   Strips control characters, HTML/script injections, and limits string length to 40 characters.

---

## 3. Duplicate Prevention & Fraud Mitigation

To protect merchants from replay attacks or spurious duplicated announcements:
- **Atomic Reference Storage**: The `transaction_references` table maintains a unique index on UTRs.
- **Sliding Window Evaluator**: Retains a 5-minute memory cache of recent hashes.
- **Evidence Verification Hierarchy**:
  - `VERIFIED`: Only assigned to trusted bank confirmation SMS alerts or authenticated gateway webhooks.
  - `UNVERIFIED`: Assigned to standard Android notification listener events. Spoken voice announcement explicitly instructs: *"Payment notification received. Please verify in your bank account."*

