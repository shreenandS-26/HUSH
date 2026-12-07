# Relay: messages that travel with people

Each device runs one Relay node. Messages are stored on the device and copied to any node it connects to, highest priority first. A person walking between areas carries messages across the gap. A gateway node (one with internet or a laptop at a shelter) delivers to remote helpers and takes their replies.

## Run (Node 18+, no installs)
    node relay.js --keygen                       # once; copy authority.pub to every device
    node relay.js --port 3000 --name A           # a normal device
    node relay.js --port 3000 --name G --gateway --official   # gateway + official (needs authority.key)
Open http://localhost:3000 (device UI) and http://localhost:3000/remote on the gateway.
Devices on one Wi-Fi hotspot find each other by UDP broadcast. Or type ip:port under "Nearby devices".

## 3-minute demo on one computer
    ./demo-local.sh      # nodes A:3001, C:3002, G:3003 (gateway+official)
1. On :3001 send "SOS: 6 people stranded on roof, need boat" to remote helpers.
2. Connect :3001 <-> :3002 only. The SOS now sits on C.
3. Disconnect A, connect C <-> G (C "walked" over). Open :3003/remote: the SOS arrived. Press Summarize, then reply to A.
4. Reconnect C <-> A: the reply reaches A.
5. On :3003 issue a signed bulletin; on :3001 press "Inject forged bulletin". Neighbors reject the forgery.

## AI
- Triage (type + urgency) is a rule-based function on each device: `triage()` in relay.js. Swap in a TFLite or on-device model with the same output shape.
- Gateway summary: set `ANTHROPIC_API_KEY` (optional `RELAY_MODEL`) and press "Summarize with AI". Without a key it falls back to a rule-based summary.

## Honest limits / next steps
Android Nearby Connections for real phone-to-phone radio, a cloud relay for remote helpers outside the venue, end-to-end encryption of private messages, and offline translation (ML Kit).
