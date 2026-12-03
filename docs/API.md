# PayDhwani Protocol & API Specification

**Transport**: Local WebSocket (`ws://<tv-ip>:<port>`)  
**Encoding**: UTF-8 JSON (`WebSocketEnvelope`)  
**Default TV Server Port**: `8088`

---

## 1. QR Pairing URI Scheme

The Android TV displays a QR code containing an RFC-compliant URI:

```
puneet-soundbox://pair?id={tvDeviceId}&name={encodedName}&ip={ipAddress}&port={port}&token={pairingToken}&exp={expiryTimestamp}
```

### Parameter Specification
| Parameter | Type | Description |
|-----------|------|-------------|
| `id` | String | Unique hardware or synthetic identifier of TV |
| `name` | String | URL-encoded human-readable label (e.g. `Sony+Bravia+TV`) |
| `ip` | String | IPv4 address on local Wi-Fi router (e.g. `192.168.1.105`) |
| `port` | Integer | WebSocket listening port (default: `8088`) |
| `token` | String | 6-character alphanumeric authentication token |
| `exp` | Long | Expiry epoch milliseconds |

---

## 2. WebSocket Envelope Format

All packets sent across the WebSocket link use the `WebSocketEnvelope` structure:

```json
{
  "messageId": "UUID-v4",
  "type": "MESSAGE_TYPE_ENUM",
  "timestamp": 1731412000000,
  "token": "AUTHENTICATION_TOKEN",
  "payloadJson": "{ serialized_inner_data }"
}
```

---

## 3. Message Types and Lifecycles

### A. Handshake (`HANDSHAKE_REQUEST` / `HANDSHAKE_RESPONSE`)
Sent by the phone immediately upon establishing socket connection.

**Request Payload (`DeviceIdentity`)**:
```json
{
  "deviceId": "SM-S918B",
  "deviceName": "Samsung Galaxy S23 Ultra",
  "deviceType": "PHONE",
  "appVersion": "1.0.0"
}
```

**Response Payload**:
```json
{
  "success": true,
  "tvDevice": {
    "deviceId": "tv_Bravia4K",
    "deviceName": "Sony Android TV",
    "deviceType": "ANDROID_TV",
    "appVersion": "1.0.0"
  }
}
```

### B. Payment Dispatch (`PAYMENT_EVENT_DISPATCH`)
Dispatched by the Companion Phone when payment is validated.

**Inner Payload (`PaymentEvent`)**:
```json
{
  "eventId": "ntf_9e120a32-15a9",
  "source": "PHONEPE",
  "amount": 500.0,
  "currency": "INR",
  "timestamp": 1731412005000,
  "transactionReference": "UPI/432109876543",
  "senderDisplayName": "Rohan Sharma",
  "accountSuffix": "XX1234",
  "evidenceType": "NOTIFICATION_LISTENER",
  "verificationStatus": "VERIFIED",
  "confidence": 0.95,
  "deviceId": "Phone-Companion",
  "rawEventHash": "a9b2c3d4e5f60718",
  "isDemo": false
}
```

### C. Acknowledgment (`PAYMENT_EVENT_ACK`)
Sent by TV upon receiving and queuing payment alert.
- `payloadJson`: Contains the original `messageId` (`eventId`).
- Phone marks `syncedToTv = true` in local Room database.

### D. Heartbeat (`HEARTBEAT_PING` / `HEARTBEAT_PONG`)
Exchanged every 20 seconds to monitor TCP socket health.

