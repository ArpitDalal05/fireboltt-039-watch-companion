# Phase H.2 Root Cause Report (`PHASE_H2_ROOT_CAUSE_REPORT.md`)

**Observed Symptom on Physical FireBoltt 039 (`F9:F8:61:F3:0A:C1`):**
- UI remained stuck at `Connection: DISCOVERING_SERVICES`
- `ATT MTU: 247`
- `Battery (2A19): Waiting for live read/notify`
- `Heart Rate (2A37): Waiting for live notify`

---

## 1. Primary Root Cause

In `GattConnectionManager.kt` (`onConnectionStateChange`, `STATE_CONNECTED` branch), two asynchronous Android `BluetoothGatt` operations were launched **simultaneously without serialization**:

```kotlin
_state.value = ConnectionState.DISCOVERING_SERVICES
gatt.requestMtu(250)
gatt.discoverServices()
```

1. Android's `BluetoothGatt` enforces a single-operation-in-flight lock (`mDeviceBusy`).
2. `gatt.requestMtu(250)` acquired the lock and sent the `ATT Exchange MTU Request` (which succeeded and returned `onMtuChanged(mtu = 247)`).
3. `gatt.discoverServices()` was invoked immediately while `requestMtu(250)` was still in flight, so the Android Bluetooth stack rejected/dropped `discoverServices()` (its `Boolean` return value was also unchecked).
4. Consequently, `onServicesDiscovered()` **never fired**, leaving `_state` permanently stuck in `ConnectionState.DISCOVERING_SERVICES` while `ATT MTU: 247` updated.

---

## 2. Secondary Contributing Defects Found in Audit

1. **No Unified GATT Operation Queue:** `requestMtu`, `discoverServices`, `writeDescriptor`, and `readCharacteristic` had no shared serialization queue or bounded per-operation timeouts.
2. **Stale GATT Callbacks Not Filtered:** `BluetoothGattCallback` did not verify `gatt === activeGatt`, risking state corruption from obsolete GATT instances.
3. **NotificationManager `INDICATE` & Error Handling Gaps:** `NotificationManager` always used `ENABLE_NOTIFICATION_VALUE` without checking `PROPERTY_INDICATE` vs `PROPERTY_NOTIFY`, and a `writeDescriptor()` failure could stall remaining subscriptions.
4. **No `BluetoothAdapter` State Monitoring:** Turning Bluetooth off/on did not automatically clean up active GATT state.
5. **No Explicit `BatteryStatus` Distinction:** UI could not distinguish `WAITING`, `READING`, `AVAILABLE`, `UNSUPPORTED`, `READ_FAILED`, or `STALE`.
