# Relay — Connected When It Matters

**Relay** is an offline-first emergency communication and epidemic store-and-forward mesh network Android application built with Kotlin, Jetpack Compose, Room (SQLite), Google Nearby Connections, and Ed25519 digital cryptography.

Designed for natural disasters, network blackouts, infrastructure collapses, and internet disruptions, Relay turns everyday smartphones into carrying nodes—delivering text messages without cell towers, Wi-Fi routers, or internet access.

---

## Key Features

1. **True Offline Store-and-Forward Mesh**:
   - Uses Google Play Services **Nearby Connections API** (`Strategy.P2P_CLUSTER`) over Bluetooth LE and Wi-Fi Direct.
   - Synchronizes every 2 seconds with connected peers using versioned manifest exchanges.
   - Enforces a deterministic **12-hop TTL limit** and **duplicate suppression** to prevent routing loops.
   - Transfers up to 5 highest-priority messages per round.

2. **Keyword-Based Emergency Triage**:
   - Deterministic offline classification engine mapping reports to 5 categories (`Medical`, `Rescue`, `Food & Water`, `Shelter`, `Information`) and Urgencies (0 to 3).
   - Life-safety boosts (`sos`, `urgent`, `bleeding`, `cannot breathe`).
   - Senders can review and override classification before dispatching. Classification never delays sending.

3. **Cryptographically Verified Official Bulletins**:
   - Digital signatures using **Ed25519** via Bouncy Castle.
   - Pre-installed authority public key (`authority.pub`).
   - Tampered alerts and unauthorized keys are dropped instantly and recorded in diagnostic counters.

4. **Gateway & Remote Helper Integration**:
   - Bridges the offline mesh to external coordinators when internet connectivity is available.
   - Remote helpers can reply directly into the mesh; replies travel back across physical carriers.
   - Offline rule-based incident summary grouping with optional AI summarization.

5. **Emergency SOS & Survival Guidance**:
   - High-contrast emergency SOS button with accidental-activation confirmation.
   - One-tap "I am safe" check-in broadcast.
   - Preloaded offline first-aid and water purification survival guides.

6. **Android Foreground Service**:
   - Persistent notification (`RelayMeshService`) showing real-time peer count and sync status.
   - Explicit "Start Mesh" and "Stop Mesh" controls.

---

## Tech Stack

- **Platform**: Native Android (Min SDK 26, Target SDK 35, Compile SDK 35)
- **Language**: Kotlin 2.0.21
- **UI Toolkit**: Jetpack Compose with Material 3 (Calm deep navy palette)
- **Local Database**: Room 2.6.1 (SQLite) with StateFlow
- **P2P Radios**: Google Nearby Connections (`com.google.android.gms:play-services-nearby:19.3.0`)
- **Cryptography**: Bouncy Castle Ed25519 (`bcprov-jdk18on:1.79`)
- **Build System**: Gradle 8.13 with Version Catalogs (`libs.versions.toml`)

---

## Building and Running the App

### 1. Opening in Android Studio
1. Launch Android Studio (Ladybug / Koala / Hedgehog).
2. Select **Open** and choose `D:\HUSH`.
3. Wait for Gradle to sync dependencies automatically.

### 2. Building the Debug APK via Command Line
Run the included Gradle launcher:
```cmd
cd D:\HUSH
gradlew.bat assembleDebug
```
The compiled APK will be generated at:
```
app/build/outputs/apk/debug/app-debug.apk
```

### 3. Running Automated Unit Tests
```cmd
cd D:\HUSH
gradlew.bat testDebugUnitTest
```
All 20 unit tests covering keyword triage, hop counts, priority scheduling, packet codecs, and Ed25519 verification run and pass.

---

## Running the Companion Gateway Backend

A lightweight Node.js gateway server is included in `gateway-server/`:
```bash
cd D:\HUSH\gateway-server
node relay.js --port 3000 --gateway
```
- Open `http://localhost:3000/remote` to access the Remote Helper Desk.
- When an Android device with internet connectivity bridges to the gateway, messages addressed to `REMOTE` synchronize with this desk.

---

## Documentation

- [Physical Device Testing Guide](docs/PHYSICAL_DEVICE_TESTING.md) — Step-by-step instructions for testing with 2 or 3 Android devices.
- [Permissions & Connectivity Troubleshooting](docs/PERMISSIONS_TROUBLESHOOTING.md) — Radio setup and Android permission details.
- [Security & Privacy Model](docs/SECURITY_LIMITATIONS.md) — Cryptographic design and limitations.
