# Permissions & Connectivity Troubleshooting Guide

Relay requires zero internet for phone-to-phone communication, but it relies on Android device radios (Bluetooth and Wi-Fi Direct) to discover and exchange packets with adjacent devices.

---

## 1. Required Permissions by Android Version

| Android Version | Required Permissions | Purpose |
|-----------------|----------------------|---------|
| **Android 12+ (API 31+)** | `BLUETOOTH_SCAN`<br>`BLUETOOTH_ADVERTISE`<br>`BLUETOOTH_CONNECT` | Required for nearby device scanning and connection. Configured with `neverForLocation` flag. |
| **Android 13+ (API 33+)** | `NEARBY_WIFI_DEVICES`<br>`POST_NOTIFICATIONS` | High-speed Wi-Fi Direct payload exchange; foreground notification to keep the background mesh alive. |
| **Android 14+ (API 34+)** | `FOREGROUND_SERVICE_CONNECTED_DEVICE`<br>`FOREGROUND_SERVICE_DATA_SYNC` | Foreground service types required for continuous background radio discovery and sync. |
| **All Versions** | `ACCESS_FINE_LOCATION`<br>`ACCESS_COARSE_LOCATION` | Required by the Android OS framework to discover radio signals (Wi-Fi Direct and BLE). |

---

## 2. Common Connectivity Issues & Solutions

### A. "Peers not discovering each other"
1. **Check Bluetooth and Wi-Fi Radios**:
   - Both Bluetooth and Wi-Fi switches must be turned **ON** in Android Quick Settings.
   - Note: You do **not** need an active internet connection or a Wi-Fi router; the Wi-Fi radio itself must simply be powered on for Wi-Fi Direct.
2. **Location Services Enabled**:
   - On Android 11 and below, Location Services (GPS switch) must be turned **ON** in system settings for BLE discovery to function.
3. **Airplane Mode**:
   - Ensure Airplane Mode is turned **OFF**, or re-enable Bluetooth and Wi-Fi while in Airplane Mode.

### B. "Mesh stops working when phone screen turns off"
1. **Battery Optimization Exemption**:
   - Aggressive battery managers (e.g. Xiaomi MIUI/HyperOS, Samsung OneUI, OnePlus OxygenOS) kill background apps.
   - Go to **Settings → Apps → Relay → Battery** and select **Unrestricted**.
2. **Foreground Service Notification**:
   - Ensure the Relay ongoing notification (`Relay Mesh Network Active`) is visible in the status bar.

### C. "Nearby Connections returns STATUS_BLUETOOTH_ERROR"
- Toggle the phone's Bluetooth OFF and ON once in system settings.
- Ensure no other heavy Bluetooth audio streaming is saturating the BLE radio.
