# Phase H.3 Crash Repair Report (`PHASE_H3_CRASH_REPAIR_REPORT.md`)

## 1. Repairs Applied

1. **Unique Prefixed `LazyColumn` Keys Across All Screens:**
   - `HealthScreen.kt`: Changed to `key = { "hr_${it.id}" }` and `key = { "bat_${it.id}" }` plus explicit unique string keys for all section `item(...)` blocks.
   - `DeviceScreen.kt`: Changed GATT services to `itemsIndexed(services, key = { idx, svc -> "svc_${idx}_${svc.uuid}" })`, CCCD subscriptions to `"cccd_${idx}_${sub.uuid}"`, scan results to `"scan_${it.address}"`, and saved devices to `"saved_${it.address}"`.
   - `TodayScreen.kt`: Added explicit unique string keys (`"today_header"`, `"card_steps"`, `"card_hr"`, `"card_battery"`, `"card_sleep"`, `"card_spo2"`, etc.).
   - `DiagnosticsScreen.kt`: Changed log entries to `itemsIndexed(recent, key = { idx, e -> "log_${idx}_${e.timestamp}_${e.tag}" })`.
2. **Configuration-Change Safe Navigation:**
   - `MainActivity.kt`: Replaced `remember { mutableIntStateOf(0) }` with `rememberSaveable { mutableIntStateOf(0) }`, while keeping `GattConnectionManager` inside `SmartwatchViewModel` so rotation/navigation never disconnects the watch.
3. **Regression Test Added:**
   - `LazyColumnKeyRegressionTest.kt`: Verifies overlapping Room auto-increment IDs (`1, 2`) produce 4 distinct LazyColumn keys.
4. **BLE Core Preserved:**
   - Zero changes made to `GattConnectionManager`, `GattOperationQueue`, `NotificationManager`, `BleWriteQueue`, or `WatchProtocol`.
