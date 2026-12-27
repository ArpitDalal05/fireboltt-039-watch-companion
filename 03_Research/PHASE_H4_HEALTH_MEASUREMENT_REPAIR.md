# Phase H.4 — Health Measurement Pipeline Repair (`PHASE_H4_HEALTH_MEASUREMENT_REPAIR.md`)

**Project:** `D:\SmartwatchProject\05_AndroidApp\` (`com.independent.smartwatch`)
**Target Smartwatch:** FireBoltt 039 (`F9:F8:61:F3:0A:C1`)

---

## 1. Root Cause Analysis

### 1.1 Root Cause of Missing / Fragmented Measurements
1. **No Measurement Session Aggregation Layer:** Every incoming `0x2A37` Heart Rate notification in `ConnectionRepository` was immediately treated as a final reading and inserted directly into Room (`dao.insertHeartRate`), with no session lifecycle (`IDLE -> REQUESTED -> RECEIVING -> COMPLETED / FAILED / TIMEOUT`), no debounce/settle consolidation, and no duplicate packet rejection.
2. **Heart Rate `0x2A37` Parser Edge Cases (`WatchProtocol.kt`):**
   - Did not reject `bpm <= 0` (sensor-acquiring / zero-value packets) or `bpm > 350`.
   - Silently skipped truncated Energy Expended (`flags & 0x08`) and odd-length/truncated RR-Interval (`flags & 0x10`) payloads instead of returning `null` and reporting `ProtocolError.InvalidStandardPayload`.
3. **`FEE1` Step Stream Unwired (`WatchProtocol.kt`):** `CrrepaFrameProtocol.onCharacteristicChanged()` did not route `CrrepaGattUuids.CHAR_FEE1_NOTIFY` to `Y4.S.b()`'s 3-byte Little-Endian parser, falling through to `RawNotification`.
4. **SpO₂ and Blood Pressure:** Physical nRF Connect GATT inspection confirmed FireBoltt 039 exposes no standard Bluetooth SIG PLX (`0x1822`) or Blood Pressure (`0x1810`) services. In Da Fit (`M4.n0`, `CRPBloodOxygenInfo`, `CRPBloodPressureInfo`), SpO₂ and Blood Pressure use proprietary `FEEA` (`FEE2`/`FEE3`) commands whose exact FireBoltt 039 subcommands and response opcodes are unverified without a live `btsnoop_hci.log` capture.

### 1.2 Root Cause of Duplicate / Repetitive Logs
1. `GattConnectionManager.handleIncoming()` unconditionally called `logger.ble("GattMgr", "RX ${characteristic.uuid}: $hex")` on **every** BLE notification packet.
2. `ConnectionRepository` unconditionally logged every `CrrepaFrame` (`logger.ble`) and `RawNotification` (`logger.info`) on every packet.
3. No `HEALTH_RESULT | ...` session-level summary log existed; streaming 1 Hz notifications produced continuous per-packet logs and repeated Room inserts.

---

## 2. Relevant UUIDs & Protocol Opcodes

| Metric | Service / Char | Protocol / Source Evidence | Status |
|---|---|---|---|
| **Heart Rate** | `180D` / `2A37` (Notify) | Bluetooth SIG Heart Rate Measurement (`f5.b.a`) | **Implemented & Unit-Tested** |
| **Steps (Passive)** | `FEEA` / `FEE1` (Notify) | `f5.b.D1()` -> `Y4.S.b()` (3B LE `steps`, `distance`, `calories`, optional `time`) | **Source-Confirmed; Awaiting Live Watch Payload** |
| **Steps (Active Query)** | `FEEA` / `FEE2` TX `0x32` | `M4.C2678c0.b()` | **Disabled (Awaiting HCI Capture)** |
| **SpO₂** | `FEEA` / `FEE2` TX -> `FEE3` RX | `M4.n0`, `M4.C2682e0`, `CRPBloodOxygenInfo` (`0xB9`/`0xBC`) | **BLOCKED (Unverified — Awaiting HCI Capture)** |
| **Blood Pressure** | `FEEA` / `FEE2` TX -> `FEE3` RX | `M4.n0`, `M4.C2682e0`, `CRPBloodPressureInfo` (`0xB9`/`0xBC`) | **BLOCKED (Unverified — Awaiting HCI Capture)** |

---

## 3. Implemented Repairs

1. **`HealthMeasurementAggregator` (`health/HealthMeasurementAggregator.kt`):**
   - Enforces explicit session lifecycle: `IDLE -> REQUESTED -> RECEIVING -> COMPLETED / FAILED / TIMEOUT`.
   - Deduplicates consecutive identical raw `2A37` payloads and identical `FEE1` step tuples.
   - Consolidates `2A37` stream samples using a 2500 ms settle window (or explicit `completeSession()`), publishing one `CompletedHealthResult` per session and rejecting duplicate completions.
   - Emits **one** structured result log per session:
     - `HEALTH_RESULT | type=HEART_RATE | value=<bpm> | unit=bpm | status=COMPLETED | packets=<count>`
     - `HEALTH_RESULT | type=STEPS | value=<steps> | unit=steps | status=COMPLETED | packets=<count>`
     - `HEALTH_RESULT | type=SPO2 | value=<percent> | unit=% | status=COMPLETED | packets=<count>`
     - `HEALTH_RESULT | type=BLOOD_PRESSURE | systolic=<sbp> | diastolic=<dbp> | unit=mmHg | status=COMPLETED | packets=<count>`
   - Refuses `startSession(SPO2)` and `startSession(BLOOD_PRESSURE)` cleanly with `isProtocolBlocked = true` and zero fabricated readings.
2. **Parsers (`protocol/WatchProtocol.kt`):**
   - Repaired `StandardBleParsers.parseHeartRateMeasurement()` for 8/16-bit BPM, sensor contact, truncated Energy Expended, odd/truncated RR-Interval, and `bpm <= 0 || bpm > 350`.
   - Added `CrrepaStepParser.parseFee1Steps()` matching `Y4.S.b()` (`size >= 9 && size % 3 == 0`).
3. **Logging Gate (`diag/DiagnosticLogger.kt`, `DiagnosticsScreen.kt`):**
   - Added `rawPacketLoggingEnabled` (`StateFlow<Boolean>`, default `false`) and `rawPacket()` so per-packet hex dumps are suppressed unless explicitly enabled in the Diagnostics tab.
4. **Idempotent Room Persistence (`Entities.kt`, `WatchDao.kt`, `AppDatabase.kt` v3):**
   - Added unique `sessionId` indices and `OnConflictStrategy.IGNORE` on `HeartRateEntity`, `SpO2ReadingEntity`, `BloodPressureReadingEntity`, and `StepReadingEntity`.
5. **UI (`TodayScreen.kt`, `HealthScreen.kt`):**
   - Displays latest verified reading, unit, timestamp, session status, and honest `UNSUPPORTED / BLOCKED` states for SpO₂ and Blood Pressure.

---

## 4. Verification Results

- **Gradle Build & Unit Tests (`gradle.bat :app:testDebugUnitTest :app:assembleDebug --no-daemon`):**
  - **BUILD SUCCESSFUL in 56s**
  - **29 / 29 unit tests passing** across 6 test suites (`0 failures`, `0 errors`, `0 skipped`):
    - `CrrepaProtocolAndReassemblerTest`: 5/5
    - `GattOperationQueueTest`: 4/4
    - `HealthMeasurementAggregatorTest`: 6/6
    - `LazyColumnKeyRegressionTest`: 5/5
    - `MtuAndAdvertTest`: 2/2
    - `StandardBleParsersTest`: 7/7
- **Android Device Verification (`cc7afddd`):**
  - Installed `app-debug.apk` (`Success`), launched `com.independent.smartwatch` (`PID 5483`), navigated across tabs and scrolled with **0** `AndroidRuntime:E` errors.
  - **Physical FireBoltt 039 watch measurement:** Not triggered interactively in this session; live `2A37` HR and `FEE1` Steps remain ready for interactive watch testing.
