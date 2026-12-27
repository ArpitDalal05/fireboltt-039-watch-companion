# Phase H.6 — Da Fit Health Data Synchronization & Pixel-Perfect UI (`PHASE_H6_DAFIT_HEALTH_PARITY.md`)

**Project:** `D:\SmartwatchProject\05_AndroidApp\` (`com.independent.smartwatch`)
**Original Source:** `D:\SmartwatchProject\03_try\sources\` & `base.apk` (`classes9.dex`)

---

## 1. Da Fit Reverse-Engineering Findings (SpO₂, Blood Pressure, Sleep)

| Feature | Da Fit SDK Entry (`com.crrepa.i.a` / `classes9.dex`) | Command Builder & Opcode | TX / RX Char | Response Parser & Model | Independent App Status |
|---|---|---|---|---|---|
| **Heart Rate** | `2A37` Notify + `queryTodayHeartRate(1)` | `0x35` `[0x00]` | `180D/2A37` & `FEE2->FEE3` | `StandardBleParsers.parseHeartRateMeasurement()` | **Implemented, Unit-Tested, Room-Persisted** |
| **Steps (Live)** | `f5.b.D1()` | Passive stream | `FEE1` Notify | `Y4.S.b()` -> `CrrepaStepParser.parseFee1Steps()` | **Implemented, Unit-Tested, Awaiting Live Watch Capture** |
| **SpO₂** | `startMeasureBloodOxygen()` / `queryHistoryBloodOxygen()` | `M4.Q.a(true)` (`0x6B` `[0x00]`), `0xAB` `[0x02]`, `M4.C2682e0` (`0xB9` `[26, ...]`) | `FEE2 -> FEE3` | `CRPBloodOxygenInfo` | **Source-Confirmed, Gated (`isHardwareValidated = false`) pending HCI capture** |
| **Blood Pressure** | `startMeasureBloodPressure()` / `queryHistoryBloodPressure()` | `M4.U.c()` (`0x69` `[0x00, 0x00, 0x00]`), `0xAB` `[0x01]` | `FEE2 -> FEE3` | `Y4.u` (`3B`: `[?, sbp, dbp]`) -> `CrrepaBloodPressureParser.parse()` | **Parser & Gated Commands Implemented, Unit-Tested, Awaiting HCI capture** |
| **Sleep** | `querySleepTime()` / `queryHistorySleep()` | `0xB8` `[0x03]`, `M4.C2678c0` (`0x33` `[3/4]`, `0xBC` `[1, day]`) | `FEE2 -> FEE3` | `Y4.P.a()` (`3B` `[state, h, m]`) -> `CrrepaSleepParser.parse()` | **Parser & Gated Commands Implemented, Unit-Tested, Awaiting HCI capture** |

---

## 2. Source-to-Kotlin Mapping & Missing Physical Evidence

- **Implemented in Kotlin:**
  - `CrrepaBloodPressureParser.parse()` (`Y4.u` 3-byte `[?, sbp, dbp]` with physiological bounds) in `WatchProtocol.kt`.
  - `CrrepaSleepParser.parse()` (`Y4.P.a` 3-byte `[state, hour, min]` sober/light/deep/REM duration accumulator) in `WatchProtocol.kt`.
  - Registered `START_MEASURE_SPO2` (`0x6B`), `START_MEASURE_BP` (`0x69`), `QUERY_HISTORY_SPO2` (`0xAB`), `QUERY_HISTORY_BP` (`0xAB`), `QUERY_SLEEP_TIME` (`0xB8`), `QUERY_SLEEP_HISTORY` (`0x33`), and `QUERY_TODAY_HR` (`0x35`) in `ControlledCommandEngine.kt` with `isHardwareValidated = false`.
- **Missing Evidence:** No `btsnoop_hci.log` capture from a Da Fit + FireBoltt 039 (`F9:F8:61:F3:0A:C1`) sync session is present in the workspace to confirm which `FEE3` response opcodes FireBoltt 039 emits for `0x6B`, `0x69`, `0xAB`, `0xB8`, and `0x33`. Per safety rules, these proprietary TX commands remain disabled until observed in a live HCI capture, and absence of notifications is never treated as zero sleep.

---

## 3. Pixel-Perfect 5-Color Design System & Logo

- **Palette (`Tokens.kt`, `Theme.kt`):** Hot Pink `#FC60A8`, Dark Amaranth `#710627`, Dim Grey `#6B6D76`, Bone `#E7DECD` (+ Warm Cream `#FAF6EE` & White `#FFFFFF` cards), Bright Fern `#38A700`.
- **Redesigned App Logo:** `watchcompanion_icon_1798406731424.jpg` installed into `mipmap-xxxhdpi/ic_launcher.jpg` & `ic_launcher_round.jpg`.
- **Screens Implemented:** `HomeScreen`, `ActivityScreen`, `DeviceScreen`, `InsightsScreen`, `RecordsScreen`, `ProfileScreen`, `SettingsScreen` (zero empty endpoints; all interactive controls wired).

---

## 4. Verification Results

- **Unit Tests:** **35 / 35 passing** across 7 suites (`CrrepaProtocolAndReassemblerTest`: 5, `GattOperationQueueTest`: 4, `HealthMeasurementAggregatorTest`: 6, `LazyColumnKeyRegressionTest`: 5, `MtuAndAdvertTest`: 2, `PrimaryWatchFilterTest`: 4, `StandardBleParsersTest`: 9).
- **Gradle Build:** `gradle.bat :app:testDebugUnitTest :app:assembleDebug --no-daemon` — **BUILD SUCCESSFUL**.
- **Physical Phone (`cc7afddd`):** APK installed, launched (`PID 10103`), screenshots captured and visually verified across `Home`, `Activity`, `Device`, and `Profile` with **0** `AndroidRuntime:E` errors.
