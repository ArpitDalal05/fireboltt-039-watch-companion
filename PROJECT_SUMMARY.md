# FireBoltt 039 Independent Smartwatch Companion App — Complete Project Summary

**Repository:** `https://github.com/ArpitDalal05/fireboltt-039-watch-companion`  
**Android App Package:** `com.independent.smartwatch`  
**Current Version:** `v1.8.0` (`versionCode = 13`)  
**Target Hardware:** FireBoltt 039 (`F9:F8:61:F3:0A:C1`, Classic BT MAC `64:54:E2:F4:49:22`)  
**Verified Phone:** Android device `cc7afddd` (`1080×2400`)

---

## 1. Reason for the Project

The goal of this project is to **replace the proprietary Da Fit Android app** with a completely independent, open, maintainable Kotlin + Jetpack Compose companion application that communicates directly with the physical **FireBoltt 039** smartwatch over native Android BLE GATT APIs:

- **No Da Fit dependency:** Works even when Da Fit is uninstalled or stopped.
- **Data ownership & privacy:** Health and activity records are stored **offline-first on the device** (Room SQLite), with optional automatic backup to a personal **Supabase** Postgres database when internet is available.
- **Evidence-based engineering:** Every BLE UUID, frame header, opcode, compression pipeline, and checksum was verified against Da Fit's decompiled source (`classes6.dex` / `classes9.dex`), physical nRF Connect inspection, and live on-device diagnostic logs — no guessed commands or fake telemetry.
- **Custom experience:** Personalized visual themes, cute text-free watch faces that upload directly to watch flash, live workout tracking, and engaging Week/Month/Year visualizations.

---

## 2. Physical Device & Verified BLE Protocol

| Property | Confirmed Value | Source |
|---|---|---|
| Advertised Name | `FireBoltt 039` | Physical BLE scan |
| BLE Address | `F9:F8:61:F3:0A:C1` | Physical BLE scan |
| Classic BT Audio/Call MAC | `64:54:E2:F4:49:22` | Live `0xF1` response |
| Manufacturer (`2A29`) | `MOYOUNG-V2` → `CRPProtocolVersion.V2` | Live GATT read + `Y4.B.java` |
| Firmware Revision (`2A28`) | `MOY-BFW5-2.3.5` | Live GATT read |
| Hardware Revision (`2A27`) | `GR240EAO1.8` | Live GATT read |
| Serial Number (`2A25`) | `b9d2cb04` | Live GATT read |
| Negotiated ATT MTU | `247` → usable chunk `244` bytes | Live `onMtuChanged` + `p071d5.b` |
| Display Layout (`0x39`) | Main `240×284`, Thumb `140×163`, `CompressionType.LZO (0)` | Live `0x39` + `Y4.C2756b` |

### Verified GATT Mapping
| Service | Characteristic | Properties | Role |
|---|---|---|---|
| `FEEA` | `FEE1` | NOTIFY, READ | Live step/distance/calorie telemetry |
| `FEEA` | `FEE2` | WRITE NO RESPONSE | Primary proprietary command TX (`0xFE 0xEA` frames) |
| `FEEA` | `FEE3` | NOTIFY | Primary proprietary response RX |
| `FEEA` | `FEE6` | WRITE NO RESPONSE | Watch-face / bulk media chunk TX (`f5.g.d()` → `bVarB.k()`) |
| `180F` | `2A19` | NOTIFY, READ | Standard battery percentage |
| `180D` | `2A37` | NOTIFY | Standard heart-rate measurement |
| `180A` | `2A25/27/28/29` | READ | Serial, hardware, firmware, manufacturer |

---

## 3. Everything Done So Far (Chronological)

### Phase A–G: Reverse Engineering & Protocol Verification
- Inventoried and analyzed Da Fit APKs (`base.apk`, `split_config.arm64_v8a.apk`, etc.) and decompiled sources in `D:\SmartwatchProject\03_try\`.
- Recovered key BLE transport and callback classes (`BandConnectService`, `S4.e`, `S4.f`, `f5.b`, `f5.g`, `p093f5.h`, `p170m5.b`, `p071d5.b`).
- Validated the physical GATT database with nRF Connect and matched every characteristic UUID.
- Documented incoming/outgoing packet pipelines (`0xFE 0xEA` framing, length calculation, opcode dispatch, chunking formula `(min(mtu, cap) - 3) & ~3`).

### Phase H–H.5: Core Android App & Stability
- Built the independent Android app (`D:\SmartwatchProject\05_AndroidApp\`) using **Kotlin, Jetpack Compose, Material 3, Coroutines/Flow, MVVM, and Room**.
- Implemented runtime BLE permissions, **FireBoltt-039-only** advertisement filtering (`FEEA` + `BFW` + platform `4`), serialized `GattOperationQueue`, sequential CCCD subscriptions, `BleWriteQueue`, bounded reconnects, and standard `2A19` battery / `2A37` heart-rate / `180A` device info.
- Fixed the Compose `LazyColumn` duplicate key crash (`IllegalArgumentException: Key "2" was already used`) with namespaced `LazyKeys` and regression tests.
- Built `HealthMeasurementAggregator` (`IDLE → REQUESTED → RECEIVING → COMPLETED/FAILED/TIMEOUT`) to consolidate multi-packet health readings into one clean log entry and one Room DB row.
- Added user-facing polish: removed raw diagnostic log tabs from the normal UI, added custom themes, anime motivational Insights, profile photo picker, editable goals, in-app camera shutter, contact sync, and watch alarms.
- Created a GitHub repo and committed project history incrementally.

### Custom Watch-Face Bitmap Upload (`v1.5.0` → `v1.6.1`) — Breakthrough & Every Bug Fixed
Da Fit's `SET_WATCH_FACE_LAYOUT` (`0x38`) only updates clock position (`Top`/`Bottom`), text color, complications, and the 32-char MD5. To upload actual image pixels to the FireBoltt 039 flash, we ported Da Fit's real stack directly from decompiled bytecode (`com.crrepa.n0.b`, `n0.e`, `n0.i`, `com.crrepa.f1.i`, `L4.e`, `R4.b`/`c`, `Y4.C2756b`, `C4.a`, `M4.C2689j`, and `p082e5.a`):

| Version | Root Cause Discovered | Why It Failed Before | Exact Fix Applied |
|---|---|---|---|
| `v1.5.0` | Needed bitmap upload + layout | Only `0x38` metadata was sent | Ported `CrrepaWatchFaceCrc16`, `CrrepaWatchFaceEncoder`, `CrrepaSppClient`, `CrrepaWatchFaceUploader`, unit tests (`fd8fcdf`) |
| `v1.5.1` | 4 protocol mismatches from live trace & source | (1) Wrote chunks to `FEE5` instead of `FEE6`; (2) `0x39` parsed as little-endian instead of big-endian (`240×284`, `140×163`, `LZO`); (3) `C4.a` offset/CRC parsed LE instead of BE; (4) `0x38` MD5 sent as ASCII instead of `0..15` nibbles | Switched to **`FEE6`**, fixed BE parsing in `0x39` & `C4.a`, fixed `0x38` MD5 nibbles (`ByteUtils.toByte`), moved `0x38` after upload, put `0x6E`+`FEE6` first (`159da83`) |
| `v1.5.2` | Vivo phone cleared `logcat` buffer | Couldn't read live BLE traces from `logcat` | Added persistent rotating file log `files/watch_diag.log` inside `DiagnosticLogger` |
| `v1.5.3` | Needed chunk-0 diagnostic framing check | Watch rejected chunk 0 with `FF FF 00 00` in 52 ms | Logged TX chunk 0 hex and added `0xFE` header retry |
| `v1.6.0` | **`L4.e` vs `L4.d` swapped in `com.crrepa.f1.i`** | `classes6.dex` switch table proved `LZO (0)` → **`L4.e`** (`MiniLzoHelper` / `libminilzo.so`), NOT line-table RLE (`L4.d`) | Extracted `libminilzo.so` from `split_config.arm64_v8a.apk`, added `MiniLzoHelper.java`, wired exact `L4.e` pipeline (`a683628`) → **all 447/473 chunks uploaded & CRC-16 matched (`0xfe56 == 0xfe56`, `0x52b5 == 0x52b5`)!** |
| `v1.6.1` | Missing CRC-OK commit packet | After returning `FF FF <crc16>`, watch waited 16.5 s for `com.crrepa.n0.b.b(true)` and then timed out | Sent **`0x6E [0x00, 0x00, 0x00, 0x00]`** immediately on CRC match (`2ab6998`) → **watch commits & displays custom watch faces!** |

### Clean Watch Faces & Scrollable Picker (`v1.7.0`, `843b54f`)
- **Why:** Earlier generated artwork had a static `"9:30"` baked into the image, conflicting with the watch's live clock.
- **What:** Regenerated all 6 originals with zero text/time/numbers (`Kid Krishna`, `Bunny Chibi`, `Animated Me`, `Bal Ganesha`, `Cyber Me`, `Sakura Kitty`), added 8 more cute faces (`Shiba Cloud`, `Bamboo Panda`, `Astro Cat`, `Ramen Frog`, `Runner Chibi`, `Fit Buddy`, `Coach Chibi`, `Workout Pal` — 14 total so far), centralized them in `WatchFaceCatalog.kt`, and upgraded the **Watch Faces** dialog to a scrollable 3-column grid with live clock preview.

### Real Activity History, Unique Charts & Supabase Backup (`v1.8.0`, `61c5435`)
- **Why:** Changing dates (`<` / `>`) and switching between `Today` / `Week` / `Month` / `Year` didn't load historical data or change visualizations, and there was no online backup option.
- **What:**
  - Wired real Room `stepHistory` and `workoutLogs` into `ActivityScreen.kt` with increased DAO limits (`1000` steps / `500` workouts / `300` HR).
  - **Today:** Loads each calendar day's real steps, calories, distance, workout minutes, goal ring %, and workouts.
  - **Week (`Streak Pillars`):** 7 rounded capsule pillars, dashed daily goal line, peak-day indicator dot, `X/7 goal days` pill, and tap-to-inspect day details.
  - **Month (`Activity Heatmap`):** GitHub-style calendar heatmap colored by % of daily goal, legend, active-day count, and tap-to-inspect day details.
  - **Year (`Orbit Horizon`):** 12-month skyline with scaled orbs/pillars, best-month badge, and yearly totals.
  - **Offline-First Room + Supabase Auto-Backup:** Added `SupabaseBackupManager.kt` (`ConnectivityManager.NetworkCallback` + PostgREST upsert), `INTERNET`/`ACCESS_NETWORK_STATE` permissions, and ready-to-run `supabase_schema.sql`. Room remains the default primary store; auto-backup triggers when internet is available and a dedicated Supabase URL/key is configured (active `Rex Mobile Shop` project was intentionally left untouched).

### Live Screenshots (`4f743bc`)
Captured 8 fresh live screenshots directly from `cc7afddd` into `D:\SmartwatchProject\screenshots\`:
- `01_home.png`
- `02_activity_today.png`
- `03_activity_week.png`
- `04_activity_month.png`
- `05_activity_year.png`
- `06_device.png`
- `07_insights.png`
- `08_profile.png`

---

## 4. Verification Status

- **Unit Tests:** `gradle.bat :app:testDebugUnitTest :app:assembleDebug --no-daemon` → `BUILD SUCCESSFUL` (40/40 unit tests passing, including CRC-16, `0x39` big-endian FireBoltt 039 bytes, `C4.a` BE events, RGB565/RLE encoder + `2081` escape, BLE chunk wrapper, GATT queue serialization, health aggregation, and LazyColumn key uniqueness).
- **Physical Device (`cc7afddd` + FireBoltt 039):** Verified live BLE connection, MTU `247`, battery, heart rate, steps (`5,416` live reading), full `miniLZO` watch-face upload over `FEE6` with CRC-16 match and commit, clean text-free watch faces, scrollable picker, real Activity history & charts, and screenshot capture.
