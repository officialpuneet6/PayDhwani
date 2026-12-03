# PayDhwani Device Pairing Guide

Follow these steps to connect your Phone Companion to your Android TV SoundBox over local Wi-Fi or Supabase Cloud Realtime.

---

## 1. Network Preparation

- Ensure both your Android Phone and Android TV are connected to the **same Wi-Fi network**.
- *Note on Guest Networks*: Ensure AP isolation (client isolation) is turned OFF in your Wi-Fi router settings so local devices can communicate directly.

---

## 2. Pairing Workflow

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant TV as Android TV SoundBox
    participant Phone as Phone Companion

    User->>TV: Launch App & Open "Pairing QR"
    TV->>TV: Start WebSocket Server (:8088)
    TV-->>User: Display Dynamic QR Code + IP & Code
    User->>Phone: Open "TV Pairing" Screen
    alt Option A: QR Code
        User->>Phone: Scan TV Screen QR
    else Option B: Manual Entry
        User->>Phone: Enter TV IP (e.g. 192.168.1.105) & 6-Digit Code
    end
    Phone->>TV: Connect WebSocket & Send Handshake
    TV->>TV: Validate Token & Register Phone
    TV-->>Phone: Handshake Confirmed (Connected)
    Phone-->>User: "TV Connected" (Green Indicator)
```

---

## 3. Step-by-Step Instructions

### On Android TV:
1. Open **PayDhwani TV**.
2. Select **Pairing QR** using your TV remote D-Pad.
3. You will see a large QR Code along with:
   - **TV Local Address**: `ws://192.168.1.xxx:8088`
   - **Pairing Code**: e.g., `A8K2Z9`

### On Android Phone:
1. Open **PayDhwani**.
2. Tap the TV Connection card or go to **TV Pairing**.
3. Point your camera at the TV QR code, or enter the IP Address and Pairing Code shown on the TV.
4. Tap **Connect & Save Pairing**.
5. The TV connection banner on your phone will immediately turn green and read **TV Connected**.

---

## 4. Testing Your Link

Once connected, test the soundbox immediately without real money:
1. On your Phone, tap **Quick Actions > Simulate Demo**.
2. Select an amount (e.g., ₹500) and tap **Dispatch Test Alert**.
3. Within 100 milliseconds:
   - Your Android TV will play the pleasant chime sound effect.
   - A floating popup card will appear on the TV showing: `✓ PAYMENT RECEIVED ₹500.00`.
   - The TV speaker will speak aloud in natural Hindi: *"धन्यवाद! आपको पाँच सौ रुपये प्राप्त हुए हैं।"*

