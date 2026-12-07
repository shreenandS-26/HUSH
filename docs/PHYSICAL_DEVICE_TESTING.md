# Physical Device Testing Guide: Relay Mesh

This guide explains how to test the Relay store-and-forward mesh network using 2 or 3 physical Android smartphones without an internet connection.

---

## Prerequisites

1. **At least two Android devices** running Android 8.0 (API 26) or higher.
2. Enable **Bluetooth** and **Wi-Fi** on all test devices.
3. Install `app-debug.apk` on each device:
   ```bash
   adb -s <DEVICE_SERIAL_A> install -r app/build/outputs/apk/debug/app-debug.apk
   adb -s <DEVICE_SERIAL_B> install -r app/build/outputs/apk/debug/app-debug.apk
   ```

---

## Test Scenarios

### Scenario 1: Phone-to-Phone Offline Messaging (2 Devices)

**Goal**: Verify that Device A can send a message to Device B without Wi-Fi routers, cellular signal, or internet.

1. **Device Setup**:
   - Turn **OFF** Mobile Data and disconnect from any Wi-Fi Access Point on both Device A and Device B.
   - Keep **Bluetooth** and **Wi-Fi** radios **ON** (Nearby Connections uses Wi-Fi Direct and BLE).
2. **Launch & Start Mesh**:
   - Open **Relay** on both phones.
   - Tap **Start Mesh** on both devices.
   - Grant the requested Bluetooth, Nearby Devices, and Location permissions.
3. **Observation**:
   - Navigate to the **Mesh** tab.
   - Within 5–10 seconds, Device A will discover Device B and vice versa.
   - The status indicator turns **Active** (green dot) with peer count = 1.
4. **Send Message**:
   - On Device A, tap **Compose**.
   - Select recipient: **Everyone (Nearby Broadcast)**.
   - Enter text: `"Bridge is flooded on north road, need drinking water"`.
   - Observe live triage badge: Category = `Food & Water`, Urgency = `2` (Urgent).
   - Tap **Store & Broadcast Message**.
5. **Verification**:
   - On Device A: The message is stored in `Inbox` with status `Queued locally` / `Carried / Forwarded`.
   - On Device B: Within 2 seconds (the synchronization period), the message arrives and appears in Device B's **Inbox**.
   - Check hop counter on Device B: `1 hop(s)`.

---

### Scenario 2: Physical Muling / Gap Crossing (3 Devices)

**Goal**: Demonstrate how people walking between disconnected areas carry messages across gaps.

1. **Topology**:
   - Device A is located at **Shelter 1** (far out of radio range from Shelter 2).
   - Device C is located at **Shelter 2** (Gateway location).
   - Device B is the **Carrier / Mule** (volunteer walking between shelters).
2. **Step 1: Outbox at Shelter 1**:
   - Device A composes an urgent request to **Remote Helper (via Gateway)**:
     `"Need insulin and doctor assistance at Shelter 1"`.
   - Device B approaches Device A.
   - Devices A and B connect. Device B receives and persists Device A's report (Hop count = 1).
3. **Step 2: Disconnection & Movement**:
   - Device B walks away from Device A (radio connection drops).
   - Device A and Device B are now disconnected.
4. **Step 3: Arrival at Shelter 2**:
   - Device B arrives in radio range of Device C (Gateway phone).
   - Device B and Device C automatically discover each other and synchronize.
   - Device C receives the message from Device B (Hop count = 2).
   - The message appears in Device C's **Gateway Desk** with Category `Medical` and Urgency `3` (Critical).

---

### Scenario 3: Remote Helper Reply Return Path

**Goal**: Verify that a helper's reply travels back across the mesh to the originator.

1. On Device C (Gateway Desk):
   - Locate the report from Device A: `"Need insulin and doctor assistance"`.
   - Tap **Reply**.
   - Enter reply text: `"Medical team dispatched with insulin, ETA 45 mins"`.
   - Tap **Send Reply via Mesh**.
2. Return carriage:
   - Device C hands the reply to Device B (Carrier).
   - Device B walks back to Shelter 1 in radio range of Device A.
   - Device B synchronizes with Device A.
3. Verification:
   - Open Device A's inbox / conversation.
   - The reply from `REMOTE-HELPER` appears with timestamp and delivery status confirmed.

---

### Scenario 4: Official Bulletin Verification & Forgery Rejection

**Goal**: Prove cryptographic verification works offline and prevents rumors from spreading.

1. **Issue Valid Official Alert**:
   - On Device C (or Authority node), navigate to **Bulletins**.
   - Tap **Sign Official Alert**.
   - Title: `"Official Evacuation Order: Zone 3"`.
   - Instructions: `"Proceed to Community High School for food rations and dry shelter."`.
   - Tap **Sign & Distribute**.
   - The bulletin is signed with the authority Ed25519 key and broadcast to nearby peers.
2. **Verify on Receiving Phone**:
   - On Device A and Device B, open **Bulletins**.
   - The bulletin appears with a bright green **Verified Official Alert** badge.
3. **Inject Forged Alert (Attack Simulation)**:
   - On any phone, tap **Inject Forgery** (or simulate an attacker node broadcasting a fake alert signed with an untrusted key).
   - Check the receiving device's **Diagnostics & Settings** screen:
     - The forgery is rejected instantly.
     - The **Forged / Tampered Bulletins Rejected** counter increments by 1.
     - The fake alert does **not** appear in the verified bulletins feed.
