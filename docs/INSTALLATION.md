# PayDhwani Installation Guide

This guide describes how to build, deploy, and configure the PayDhwani ecosystem on an Android Phone and an Android TV.

---

## 1. Prerequisites

- **Android Studio**: Ladybug / Hedgehog or newer (or JDK 17+ with Android SDK Build-Tools 35).
- **Phone Hardware**: Android 8.0 (API 26) or higher.
- **TV Hardware**: Android TV / Google TV / Fire OS box running Android 8.0+ with Wi-Fi connectivity.
- **Local Network**: A shared Wi-Fi router or mobile hotspot connecting both devices.

---

## 2. Building the Project

Open the root project directory in Android Studio:
```bash
cd "c:\Users\offic\Downloads\sound vox"
```

### Build via Gradle Wrapper:
```bash
# Build Phone Companion APK
./gradlew :phone-app:assembleDebug

# Build Android TV APK
./gradlew :tv-app:assembleDebug
```

The compiled APKs will be located at:
- `phone-app/build/outputs/apk/debug/phone-app-debug.apk`
- `tv-app/build/outputs/apk/debug/tv-app-debug.apk`

---

## 3. Installing on Android Phone

1. Transfer `phone-app-debug.apk` to your phone via USB or adb:
   ```bash
   adb install phone-app/build/outputs/apk/debug/phone-app-debug.apk
   ```
2. Launch **PayDhwani** on the phone.
3. Complete the initial Onboarding flow:
   - **Notification Access**: Tap **Enable** and allow PayDhwani in system settings.
   - **Battery Optimization**: Choose **Unrestricted** to prevent Android from killing the listener when locked.

---

## 4. Installing on Android TV

1. Enable Developer Options on your TV (Settings > About > Click 'Android TV OS build' 7 times).
2. Enable **Network Debugging** on the TV.
3. Connect from your PC:
   ```bash
   adb connect 192.168.1.xxx:5555
   adb install tv-app/build/outputs/apk/debug/tv-app-debug.apk
   ```
4. Launch **PayDhwani TV** from your TV apps list or Leanback launcher.
5. In TV Settings > Apps > Special App Access > **Display over other apps**, ensure PayDhwani TV is set to **Allowed** to enable floating payment cards.

