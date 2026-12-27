# Phase H.3 Compose Duplicate-Key Crash Fix (`PHASE_H3_COMPOSE_CRASH_FIX.md`)

## 1. Original Crash & Offending Locations
- **Exception (captured from `cc7afddd`):**
  `java.lang.IllegalArgumentException: Key "2" was already used. If you are using LazyColumn/Row please make sure you provide a unique key for each item.`
- **Offending Locations:**
  1. `HealthScreen.kt`: `items(heartRateHistory, key = { it.id })` and `items(batteryHistory, key = { it.id })` — both Room tables auto-increment `id` from `1, 2, ...` inside the same `LazyColumn`, colliding on `2L`.
  2. `DeviceInfoScreen.kt` (legacy): `items(services, key = { it.uuid.toString() })` — collided if multiple GATT services shared a UUID.
  3. `DiagnosticsScreen.kt`: `itemsIndexed(recent, key = { idx, e -> "log_${idx}_..." })` — index shifted when the 250-entry ring buffer rotated.

## 2. Corrected Implementation
- **Created `ui/LazyKeys.kt`:** Centralized namespaced key helpers (`todaySection`, `healthSection`, `heartRate`, `battery`, `deviceSection`, `scanDevice`, `cccd`, `gattService`, `savedDevice`, `logEntry`).
- **Updated `diag/DiagnosticLogger.kt`:** Added monotonic `AtomicLong` `id` to `LogEntry` so `DiagnosticsScreen.kt` uses `LazyKeys.logEntry(it.id)` (stable across ring-buffer shifts and reordering).
- **Cleaned Legacy Files:** Removed unused `DashboardScreen.kt` and `DeviceInfoScreen.kt`.
- **BLE Core Untouched:** Zero changes to `GattConnectionManager`, `GattOperationQueue`, `NotificationManager`, `BleWriteQueue`, or `WatchProtocol`.

## 3. Audited Lazy Layouts
- `TodayScreen.kt`: 1 `LazyColumn`, all 9 `item(key = ...)` blocks uniquely keyed.
- `HealthScreen.kt`: 1 `LazyColumn`, section `item`s + `"hr_${it.id}"` + `"bat_${it.id}"`.
- `DeviceScreen.kt`: 1 `LazyColumn`, section `item`s + `"scan_${it.address}"` + `"cccd_${idx}_${sub.uuid}"` + `"svc_${idx}_${svc.uuid}"` + `"saved_${it.address}"`.
- `DiagnosticsScreen.kt`: 1 `LazyColumn`, section `item`s + `LazyKeys.logEntry(it.id)`.

## 4. Regression Tests & Gradle Verification
- `LazyColumnKeyRegressionTest.kt` (5 tests: dashboard sections, overlapping Room IDs, duplicate GATT service UUIDs, dynamic log insertion/reordering, empty lists) + 16 existing tests = **21 / 21 unit tests PASS**.
- `gradle.bat :app:testDebugUnitTest :app:assembleDebug --no-daemon`: **`BUILD SUCCESSFUL` in 1m 17s**.

## 5. Physical Device Verification (`cc7afddd`)
- Installed `app-debug.apk` (`Success`), cleared logcat, launched via `monkey -p com.independent.smartwatch 1`.
- Executed vertical scroll up/down on Today, switched across all 4 tabs (`Health`, `Device`, `Logs`, `Today`) with scrolling on each.
- **`logcat -d -s AndroidRuntime:E`:** **Empty (0 exceptions)**; app remained running at PID `24566`.
