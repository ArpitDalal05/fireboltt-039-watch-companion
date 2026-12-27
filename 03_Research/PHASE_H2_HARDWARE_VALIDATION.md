# Phase H.2 Hardware Validation (`PHASE_H2_HARDWARE_VALIDATION.md`)

**Target Device:** `FireBoltt 039 — F9:F8:61:F3:0A:C1`
**Status:** **BLOCKED / NOT TESTED** (no physical watch or Android phone connected to this development PC).
**APK to Install:** `D:\SmartwatchProject\05_AndroidApp\app\build\outputs\apk\debug\app-debug.apk`

| Test | Code / Unit-Test Status | Physical Watch Status | Acceptance Criteria |
|---|---|---|---|
| BLE Scan | Implemented, Build-verified | **NOT TESTED** | `FireBoltt 039` (`F9:F8:61:F3:0A:C1`) & `0xFEEA` decoded |
| GATT Connection | Implemented, Build-verified | **NOT TESTED** | Transitions `CONNECTING` -> `CONNECTED` without hanging |
| Service Discovery | Implemented, Queue unit-tested | **NOT TESTED** | Progresses past `DISCOVERING_SERVICES`; services listed in Device tab |
| MTU Negotiation | Implemented, Formula unit-tested | **NOT TESTED** | Negotiates `247` after discovery without stalling pipeline |
| Device Information (`180A`) | Implemented, Build-verified | **NOT TESTED** | `2A29`, `2A24`, `2A28`, `2A27`, `2A25` read where `PROPERTY_READ` set |
| Battery (`2A19`) | Implemented, Parser unit-tested | **NOT TESTED** | `BatteryStatus.AVAILABLE` with real 0–100% & timestamp |
| Heart Rate (`2A37`) | Implemented, Parser unit-tested | **NOT TESTED** | Real BPM recorded when HR measurement is triggered on watch |
| Disconnect & Reconnect | Implemented, Queue cancel tested | **NOT TESTED** | Clean GATT closure + fresh reconnect without app restart |

## Manual Physical Test Procedure
1. Install `app-debug.apk` on your Android phone (`adb install -r app-debug.apk` or copy APK).
2. Grant Bluetooth permissions -> tap **Scan BLE** -> tap **FireBoltt 039**.
3. Observe state progression to **`READY`** (check Battery %, Device Info tab `180A` fields, and CCCD count).
4. Start a heart-rate measurement on the watch UI to verify `2A37` notifications appear in Health tab.
5. Tap **Disconnect**, then **Reconnect**, and use **Export** on Diagnostics if any GATT error occurs.
