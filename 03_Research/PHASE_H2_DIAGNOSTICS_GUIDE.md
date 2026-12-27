# Phase H.2 Diagnostics Guide (`PHASE_H2_DIAGNOSTICS_GUIDE.md`)

- **In-App Diagnostics:** The Dashboard screen displays live timestamped `BLE` / `INFO` / `WARN` / `ERROR` entries from `GattMgr`, `GattQueue`, `NotifyMgr`, `GattDB`, and `BleScanner`.
- **Log Export:** Tap **Export** in the Diagnostics header on the Dashboard screen to share the full plain-text log via Android's share sheet (`ACTION_SEND`).
- **Key Tags to Inspect:**
  - `GattQueue`: `ENQUEUE+EXEC`, `SUCCESS`, `TIMEOUT`, `GATT_ERROR`, `CANCELLED`
  - `GattDB`: Full enumerated services, characteristic UUIDs, properties (`props=0x...`), and descriptor UUIDs
  - `NotifyMgr`: `CCCD NOTIFY` / `CCCD INDICATE` subscription results
  - `GattMgr`: Connection state transitions, stale callback rejections, MTU, and disconnect reasons
