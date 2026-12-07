# Security & Privacy Model: Relay

This document details the cryptographic design, privacy properties, and known security considerations of Relay.

---

## 1. Official Emergency Bulletins (Cryptographic Trust)

Official bulletins use **Ed25519 digital signatures** to guarantee authenticity and integrity:

- **Canonical Payload**: `Buffer.from("${bulletinId}|${body}")` encoded in UTF-8.
- **Authority Key Management**:
  - The authority private key (`authority.key`) is kept strictly offline on authorized emergency management hardware.
  - The authority public key (`authority.pub`) is embedded directly into the app (`assets/authority.pub`).
- **Tamper Protection**:
  - If any character of the message body, alert ID, or metadata is altered by an intermediate device or malicious actor, signature verification fails.
  - Bulletins failing verification are **dropped immediately** and never surfaced in the verified alerts feed.
  - Every rejected forgery attempt increments the local diagnostic counter (`rejectedBulletinsCount`).

---

## 2. Store-and-Forward Mesh Limitations (Prototype)

In accordance with the PRD specification:

1. **Plaintext Messages**:
   - Ordinary mesh messages (`kind = "msg"`) are currently stored and carried in plaintext by intermediary nodes.
   - Devices forwarding messages across gaps can technically read message bodies.
   - **Recommendation**: Do not broadcast highly sensitive personal secrets or private credentials.
2. **Sender Display Name Spoofing**:
   - Unauthenticated display names should be treated as informational labels, not cryptographic proof of identity.
3. **Denial of Service & Flood Mitigation**:
   - Bounded queues: At most 5 messages are transferred per 2-second synchronization round.
   - Hop limit: Messages are permanently dropped once `hopCount > 12` to prevent infinite routing loops.
   - Duplicate suppression: Unique message IDs prevent the same message from being stored or re-forwarded twice.
   - Body length cap: Bodies are strictly truncated to 500 characters.

---

## 3. Production Roadmap

- **F19 End-to-End Encryption (E2EE)**: Implementation of X3DH (Extended Triple Diffie-Hellman) and Double Ratchet algorithm for private person-to-person chats so carriers cannot read contents.
- **F15 Crowd Corroboration**: Unverified reports flagged until multiple distinct physical device IDs corroborate the same report.
