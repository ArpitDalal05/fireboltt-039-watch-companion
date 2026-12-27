# Independent Android Companion App Architecture (`05_AndroidApp/ARCHITECTURE_PLAN.md`)

**Stack:** Kotlin, Android Studio, Jetpack Compose, Android BLE GATT APIs, Coroutines & Flow, Clean Architecture / MVVM, Room.
*(Note: Do not implement until `classes8.dex` missing classes or passive HCI snoop capture confirms the exact handshake & incoming `fee3` dispatch table.)*

## Planned Modules

1. **`core:ble` (BLE Transport & GATT):**
   - `BleScanner`: `BluetoothLeScanner` + `0xEA 0xFE` (`0xFEEA`) service-data parser (`McuPlatform`, `chipId`, `function` flags).
   - `GattConnectionManager`: `BluetoothGatt` lifecycle, MTU negotiation (`250`/`400` cap, `(min(mtu, cap) - 3) & ~3` chunking), sequential `0x2902` CCCD enabler (`fee3`, `fee1`, `fee7`, `fee8`, `2a37`, `4a02`, `fee9`).
   - `CommandQueue`: Coroutine `Channel` / mutex-serialized FIFO queue waiting on `onCharacteristicWrite` before sending next chunk.
2. **`core:protocol` (Pure Kotlin Codec — UI-independent):**
   - `CrrepaFrameCodec`: `0xFE 0xEA` header framing & reassembly.
   - `CommandEncoder`: Encoders for time, user info (`0x12`), steps (`0x32`/`0x33`/`0x16`), alarms (`0x11`/`0x21`/`0xB9`), weather (`0x42`/`0x43`/`0xB5`), notifications (`0x44`/`0x47`), HR/SpO2/BP, settings.
   - `ResponseDecoder`: Decoders for `CRPStepInfo`, `CRPSleepInfo`, `CRPDeviceInfo`, `CRPAlarmInfo`, `CRPFunctionInfo`, HR/SpO2.
3. **`core:database` (Room):**
   - Entities & DAOs for daily steps, sleep sessions, heart-rate samples, SpO2, workouts, and paired device metadata.
4. **`feature:*` Repositories & Compose UI:**
   - `DeviceSyncRepository`, `HealthRepository`, `SleepRepository`, `SettingsRepository`, `NotificationListenerRepository`, `WatchFaceRepository`.
   - Runtime permission handler (`BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT`, `POST_NOTIFICATIONS`, Notification Listener).
