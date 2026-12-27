# Phase H.2 Implementation Report (`PHASE_H2_IMPLEMENTATION_REPORT.md`)

## 1. Original Failure & Root Cause
See [PHASE_H2_ROOT_CAUSE_REPORT.md](file:///D:/SmartwatchProject/03_Research/PHASE_H2_ROOT_CAUSE_REPORT.md). `GattConnectionManager.onConnectionStateChange` invoked `gatt.requestMtu(250)` and `gatt.discoverServices()` concurrently, causing Android's GATT busy lock to drop `discoverServices()` while `onMtuChanged(247)` succeeded, leaving the UI stuck in `DISCOVERING_SERVICES`.

## 2. Source Files Changed / Created
- **Created:** `ble/GattOperationQueue.kt` — `Mutex`-serialized GATT operation queue (`DISCOVER_SERVICES`, `REQUEST_MTU`, `WRITE_DESCRIPTOR`, `READ_CHARACTERISTIC`, `WRITE_CHARACTERISTIC`) with bounded timeouts (`10s` discovery, `5s` others) and `cancelAll()`.
- **Updated:** `ble/NotificationManager.kt` — checks `PROPERTY_NOTIFY` / `PROPERTY_INDICATE`, selects `0x01 0x00` vs `0x02 0x00`, and executes `writeDescriptor` through `GattOperationQueue`.
- **Updated:** `ble/GattConnectionManager.kt` — 12-state lifecycle (`DISCONNECTED` -> `SCANNING` -> `CONNECTING` -> `CONNECTED` -> `DISCOVERING_SERVICES` -> `NEGOTIATING_MTU` -> `CONFIGURING_NOTIFICATIONS` -> `READING_DEVICE_INFORMATION` -> `READING_BATTERY` -> `READY` / `DISCONNECTING` / `ERROR`), `500 ms` settle delay, stale `BluetoothGatt` callback rejection, duplicate connect guard, `BluetoothAdapter.ACTION_STATE_CHANGED` receiver, `BatteryStatus` tracking, and bounded auto-reconnect (`2s/4s/8s`, max 3 attempts).
- **Updated:** `diag/DiagnosticLogger.kt`, `data/ConnectionRepository.kt`, `ui/SmartwatchViewModel.kt`, `ui/DashboardScreen.kt`, `MainActivity.kt` — `BatteryStatus` + timestamp, `lastError` banner, CCCD summary, and `Export` log share intent.

## 3. Before / After Connection Lifecycle
- **Before:** `STATE_CONNECTED` -> `requestMtu(250)` + `discoverServices()` concurrently -> `discoverServices()` dropped -> stuck in `DISCOVERING_SERVICES`.
- **After:** `STATE_CONNECTED` -> `500 ms` settle -> `DISCOVER_SERVICES` (10s) -> `REQUEST_MTU(250)` (5s) -> `CONFIGURING_NOTIFICATIONS` (sequential `0x2902` writes) -> `READING_DEVICE_INFORMATION` (`180A`) -> `READING_BATTERY` (`2A19`) -> `READY`.
