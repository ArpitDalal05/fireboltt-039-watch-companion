# Application Architecture (`APPLICATION_ARCHITECTURE.md`)

**Package:** `com.crrepa.band.dafit` (`2.9.28-24-gf2611b7c4f`, `versionCode: 23009`)

---

## 1. Layered Architecture

1. **UI / Feature Modules (`com.crrepa.band.my.device.*`, `health.*`, `home.*`, `training.*`):**
   - Feature controllers (alarms, watch faces, weather, push messages, OTA, AI, etc.) call into the band connection layer.
2. **Band Connection Orchestrator (`com.crrepa.band.my.ble.band.connect.*`):**
   - `a.java` (`connect()`, `disconnect()`, `startConnectService()`, `stopConnectService()`), `d.java` (connection/init state), `BandConnectService` & `j` (in `classes8.dex`).
   - `com.crrepa.band.my.ble.band.cmd.*`: Application-level command dispatchers, callbacks, and scan-record parser (`parser.d`).
3. **CRREPA BLE SDK (`com.crrepa.ble.*` + obfuscated `W4`, `Z4`, `p034c5`, `p071d5`, `p093f5`, `p148k5`, `p170m5`, `M4`, `Y4`):**
   - Public facade: `CRPBleClient` -> `CRPBleDevice` (`S4.e`).
   - Transport: `p148k5.c` (queue) -> `p093f5.g` (chunked writer) -> `p093f5.h` (notify enabler) -> `p170m5.b` (GATT characteristic cache).
   - Protocol: `M4.*` (`C2696q.a` framing) and `Y4.*` (response decoders).
4. **Vendor OTA & Transport Modules:**
   - Nordic DFU (`com.crrepa.ble.nrf.dfu.*`), Realtek DFU (`com.realsil.sdk.*`), Goodix Restore (`com.crrepa.ble.ota.goodix.*`, `H4.*`), Sifli (`com.crrepa.ble.sifli.*`, `com.sifli.*`), Classic BT SPP (`p082e5.a`, `com.crrepa.ble.spp.*`).
