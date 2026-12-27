# Android Hardware Readiness Audit (`ANDROID_HARDWARE_READINESS_AUDIT.md`)

**Target Project:** `D:\SmartwatchProject\05_AndroidApp\` (`:app:assembleDebug` PASS, zero compile errors).

| Area / Module | Implemented | Unit-Tested | Integration-Tested | Hardware-Tested | Gaps / Blockers |
|---|---|---|---|---|---|
| **Advertisement & Scanning** (`BleScanner.kt`, `CrrepaAdvertisementParser.kt`) | Yes | No | No | No | Parses `0xEA 0xFE` (`BFW`, `PLATFORM_GOODIX`, `chipId`, LE `functionMask`), deduplicates by MAC. Needs live scan test. |
| **GATT Connection & Discovery** (`GattConnectionManager.kt`) | Yes | No | No | No | Maps `FEEA` (`FEE1`–`FEE3`, `FEE7`–`FEE9`), `180A`, `180F`, `180D`, `3802`/`4A02`. No auto-reconnect yet. |
| **CCCD Subscription** (`NotificationManager.kt`) | Yes | No | No | No | Sequential `0x2902` descriptor write queue matching `p093f5.h`. Needs live device test. |
| **MTU Negotiation** (`GattConnectionManager.kt`, `BleWriteQueue.kt`) | Yes | No | No | No | Requests `250`, computes `(min(mtu, 250) - 3) & ~3`, defaults to `20` if unnegotiated. |
| **Write Queue** (`BleWriteQueue.kt`) | Yes | No | No | No | `Mutex`-serialized, 5000 ms timeout, waits on `onCharacteristicWrite`. Not yet cancelled explicitly on disconnect. |
| **Incoming Pipeline** (`WatchProtocol.kt`, `GattConnectionManager.kt`) | Partial | No | No | No | Handles `2A19` battery & logs raw notifications. `CrrepaReassembler` + `FEE1`/`FEE3` opcode dispatch **blocked by missing HCI capture**. |
| **Data Persistence** (`AppDatabase.kt`, `WatchDao.kt`, `Entities.kt`) | Yes | No | No | No | Room `paired_devices` & `daily_snapshots` (with `isMockData` flag). Needs battery/HR history tables. |
| **UI** (`DashboardScreen.kt`, `DeviceInfoScreen.kt`, `MainActivity.kt`) | Yes | No | No | No | Shows permissions, scan, connection state, battery, services, diagnostic log, and clearly labelled **MOCK DATA** preview. |
