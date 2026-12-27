# Phase H.3 Crash Root Cause Report (`PHASE_H3_CRASH_ROOT_CAUSE_REPORT.md`)

**Device:** `cc7afddd` (attached via ADB)
**Package:** `com.independent.smartwatch`
**Evidence Source:** `adb -s cc7afddd shell dumpsys dropbox data_app_crash --print` (`12-26 01:04:50.578`)

---

## 1. Exact Captured Exception

```text
ex type: java.lang.IllegalArgumentException
ex msg is java.lang.IllegalArgumentException: Key "2" was already used. If you are using LazyColumn/Row please make sure you provide a unique key for each item.
crash count: 3
```

---

## 2. Root Cause Analysis

In Jetpack Compose `LazyColumn`, every item key within the same `LazyColumn` must be globally unique across all `item` and `items` blocks:

1. **`HealthScreen.kt`:** Both `heartRateHistory` (`HeartRateEntity`) and `batteryHistory` (`BatteryReadingEntity`) used unprefixed `key = { it.id }` (`Long` auto-increment IDs `1, 2, 3...`). As soon as both Room tables had ≥ 2 rows, `LazyColumn` received `key = 2L` twice, throwing `IllegalArgumentException: Key "2" was already used`.
2. **`DeviceInfoScreen.kt`:** `items(services, key = { it.uuid.toString() })` keyed GATT services solely by UUID string, which crashes if a BLE GATT server exposes multiple service instances with the same UUID.
3. **`MainActivity.kt`:** Tab selection used `remember` instead of `rememberSaveable`, losing the active tab on Activity recreation/rotation.
