# Phase G Implementation Roadmap (`PHASE_G_IMPLEMENTATION_ROADMAP.md`)

## Group 1 — Standard BLE Features (Safe to Test First on Physical Watch)
1. **Battery Level (`180F` / `2A19`):** Implement GATT read on connect + notify handling (already wired in `WatchProtocol.kt`).
2. **Device Information (`180A` / `2A24`, `2A28`, `2A29`):** Read `2A29` (Manufacturer Name — may also reveal `"MOYOUNG*"` protocol version), `2A28` (Software Revision), `2A24` (Model).
3. **Heart Rate Measurement (`180D` / `2A37`):** Parse standard SIG HR flags (`UINT8` vs `UINT16` BPM) when watch streams `2A37`.

## Group 2 — Proprietary Read-Only Operations (Enable ONLY After HCI Capture Validation)
- **Preconditions:** Confirm `CRPProtocolVersion`, MTU, and exact `FEE3` response opcodes in `btsnoop_hci.log`.
- **Candidates:**
  - `0x32` (Query Today Steps -> `Y4.S`)
  - `0x33` / `0xBC` (Query Step / Sleep History -> `Y4.S`, `Y4.H`)
  - `0x21` (Query Alarms -> `Y4.C2766l`)
  - Passive `FEE1` stream (`Y4.S.b` 3-byte LE steps)
- **Timeout/Retry:** `5000 ms` write timeout (`BleWriteQueue`), no automatic retry of state-mutating commands.

## Group 3 — High-Risk / Configuration Operations (DO NOT IMPLEMENT OR TRANSMIT)
- OTA / DFU (`com.crrepa.ble.nrf.dfu`, `realsil.sdk.dfu`, `goodix` restore)
- Factory reset, unbind (`0xF8`, `0xFB`), watch-face file transfers (`0x60`, `0xB7`), persistent configuration writes, or unknown opcodes.
