# Phase H.5 — Smartwatch Experience Refinement (`PHASE_H5_DEVICE_FILTERING_HEALTH_UI.md`)

**Project:** `D:\SmartwatchProject\05_AndroidApp\` (`com.independent.smartwatch`)
**Target Smartwatch:** FireBoltt 039 (`0xFEEA` service data `BFW`, Goodix MCU platform `4`)

---

## 1. SpO₂ & Blood Pressure Protocol Investigation

### 1.1 Original Da Fit Source Findings (`classes9.dex` & `M4.*`)
Disassembly of `classes9.dex` (`com.crrepa.i.a`, `Y4.u`) and decompiled `M4.Q` / `M4.U` confirmed:
- **SpO₂ Initiation:** `com.crrepa.i.a.startMeasureBloodOxygen()` -> `M4.Q.a(true)` -> `C2696q.a(107, [0x00])` (**Opcode `0x6B`**, payload `[0x00]`; stop is `0x6B`, payload `[0xFF]`).
- **Blood Pressure Initiation:** `com.crrepa.i.a.startMeasureBloodPressure()` -> `M4.U.c()` -> `C2696q.a(105, [0x00, 0x00, 0x00])` (**Opcode `0x69`**, payload `[0x00, 0x00, 0x00]`; stop is `0x69`, payload `[0xFF, 0xFF, 0xFF]`).
- **Blood Pressure Parser (`Y4.u`):** Expects `bArr.length == 3`, `sbp = ByteUtils.byte2int(bArr[1])`, `dbp = ByteUtils.byte2int(bArr[2])` -> `CRPBloodPressureChangeListener.onBloodPressureChange(sbp, dbp)`.

### 1.2 Root Cause of SpO₂ & Blood Pressure Unavailability
1. Physical nRF Connect GATT discovery confirmed FireBoltt 039 does **not** expose standard Bluetooth SIG PLX (`0x1822`) or Blood Pressure (`0x1810`) services.
2. No live `btsnoop_hci.log` capture from Da Fit + FireBoltt 039 exists in `D:\SmartwatchProject\` to verify whether FireBoltt 039 supports `0x6B`/`0x69` or to confirm the exact `FEE3` response opcodes (`f5.b.g()`).
3. **Safety Action Taken:** Registered `START_MEASURE_SPO2` (`0x6B`) and `START_MEASURE_BP` (`0x69`) in `ControlledCommandEngine` with `isHardwareValidated = false` (disabled), and kept `HealthScreen` displaying `Not supported` / `Unavailable` with zero fabricated or derived readings.

---

## 2. Primary Smartwatch Discovery Filtering (`FireBoltt 039` Only)

- Added `PrimaryWatchFilter.isSupportedWatch(deviceName, advertInfo)` in `CrrepaAdvertisementParser.kt`:
  - Requires non-null `0xFEEA` service data (`CrrepaAdvertInfo`).
  - Requires `firmwareType == "BFW"` and `platform == McuPlatform.GOODIX` (`4`).
  - If `deviceName` is present, requires `"FireBoltt 039"` (case-insensitive); if `deviceName` is omitted in an `ADV_IND` packet while `FEEA+BFW+GOODIX` is valid, accepts and displays `"FireBoltt 039"`.
  - Does **not** hardcode MAC address; deduplicates by device address and updates RSSI in place.
- `DeviceScreen` shows `"No supported smartwatch found"` with a `"Scan Again"` button when empty.

---

## 3. Diagnostic UI Removal & Internal Retention

- **Removed from User-Facing UI:**
  - Deleted `DiagnosticsScreen.kt` and removed the `Logs` tab from `MainActivity.kt` (now 3 tabs: `Today`, `Health`, `Device`).
  - Removed raw GATT service/characteristic hex dumps, CCCD `0x2902` debug lists, ATT MTU numbers, `0xFEEA`/`Chip` debug strings, and log export buttons from user-facing screens.
- **Retained Internally:**
  - `DiagnosticLogger` remains active internally (`rawPacketLoggingEnabled` defaults to `false`, with `HEALTH_RESULT | ...` structured logs and GATT error logging retained for developer debugging).

---

## 4. Verification Results

- **Gradle Build & Unit Tests (`gradle.bat :app:testDebugUnitTest :app:assembleDebug --no-daemon`):**
  - **BUILD SUCCESSFUL in 1m 29s**
  - **33 / 33 unit tests passing** across 7 suites (`0 failures`, `0 errors`, `0 skipped`).
- **Physical Phone Verification (`cc7afddd`):**
  - Installed `app-debug.apk` (`Success`), launched `com.independent.smartwatch` (`PID 9712`), navigated across all 3 tabs (`Today`, `Health`, `Device`) and scrolled with **0** `AndroidRuntime:E` errors.
  - **Physical Watch Measurements:** Live FireBoltt 039 watch-triggered HR (`2A37`), SpO₂, and Blood Pressure were not executed interactively in this automated run; SpO₂ and Blood Pressure remain safely disabled awaiting HCI capture.
