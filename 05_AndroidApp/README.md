# Independent FireBoltt 039 Companion App (`05_AndroidApp`)

An independent Kotlin + Jetpack Compose Android companion application for **FireBoltt 039**, communicating directly via Android BLE GATT APIs without depending on Da Fit.

> **Hardware Validation Notice:** Standard BLE features (`180A`, `2A19`, `2A37`) and the `0xFE 0xEA` protocol engine are implemented and unit-tested, **but have not yet been tested against the physical FireBoltt 039**. Unvalidated proprietary commands remain disabled in `ControlledCommandEngine`.

## 1. Build & Test Instructions

```powershell
cd D:\SmartwatchProject\05_AndroidApp
& "C:\Users\Arpit\.gradle\wrapper\dists\gradle-9.5.0-bin\bvnork1r7n8i6kp5cnkibsc9q\gradle-9.5.0\bin\gradle.bat" :app:testDebugUnitTest :app:assembleDebug
```

## 2. Implemented Architecture

- **`permissions/BluetoothPermissionManager.kt`**: Runtime `BLUETOOTH_SCAN`/`BLUETOOTH_CONNECT` (API 31+) & legacy location permissions.
- **`ble/BleScanner.kt` & `CrrepaAdvertisementParser.kt`**: BLE scanning + `0xEA 0xFE` (`0xFEEA`) service-data parser (`BFW`, `McuPlatform`, `chipId`, LE `functionMask`).
- **`ble/GattConnectionManager.kt`, `GattOperationQueue.kt`, `NotificationManager.kt`, `BleWriteQueue.kt`**:
  - Strictly serialized `GattOperationQueue` (fixes concurrent `requestMtu` + `discoverServices` hang), 12-state lifecycle (`DISCOVERING_SERVICES` -> `NEGOTIATING_MTU` -> `CONFIGURING_NOTIFICATIONS` -> `READING_DEVICE_INFORMATION` -> `READING_BATTERY` -> `READY`), stale GATT callback rejection, `BluetoothAdapter` state monitoring, bounded reconnect (`2s/4s/8s`), and `NOTIFY`/`INDICATE` CCCD selection.
- **`protocol/WatchProtocol.kt` & `ControlledCommandEngine.kt`**:
  - Standard `2A19` Battery parser (`0..100`), `2A37` Heart Rate Measurement parser (8-bit/16-bit, sensor contact, energy, RR intervals), `CrrepaFrameReassembler` (`0xFE 0xEA` short/extended/split/multi-frame), and `ControlledCommandEngine` (blocks unvalidated commands).
- **`data/db/*` & `ConnectionRepository.kt`**: Room v2 database (`paired_devices`, `battery_readings`, `heart_rate_readings`, `sync_records`) storing real telemetry only.
- **`ui/DaFitTheme.kt`, `TodayScreen.kt`, `HealthScreen.kt`, `DeviceScreen.kt`, `DiagnosticsScreen.kt`**: Faithful Da Fit-inspired 4-tab Jetpack Compose UI (`Today`, `Health`, `Device`, `Logs`) with real BLE data only, unique `LazyColumn` keys, and `rememberSaveable` tab navigation.
