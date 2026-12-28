<div align="center">

# ⌚ WatchCompanion — FireBoltt 039

**An independent, offline-first Android companion app for the FireBoltt 039 smartwatch — zero dependency on Da Fit.**

![Version](https://img.shields.io/badge/version-v1.8.0-FC60A8?style=for-the-badge)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-710627?style=for-the-badge&logo=kotlin&logoColor=white)
![BLE](https://img.shields.io/badge/Bluetooth%20LE-GATT%20Verified-38A700?style=for-the-badge&logo=bluetooth&logoColor=white)
![Tests](https://img.shields.io/badge/Unit%20Tests-40%2F40%20Passing-38A700?style=for-the-badge)
![Storage](https://img.shields.io/badge/Room%20DB-Supabase%20Backup-6B6D76?style=for-the-badge&logo=supabase&logoColor=white)

[Features](#-features) • [Screenshots](#-live-screenshots) • [Protocol & Architecture](#-ble-protocol--architecture) • [Build & Setup](#-build--install) • [Supabase Backup](#-optional-supabase-auto-backup) • [Project Summary](PROJECT_SUMMARY.md)

</div>

---

## Why This Project Exists

Smartwatches shouldn't lock your health data or customization behind a closed companion app. **WatchCompanion** replaces **Da Fit** with a clean, open, Android-native app built directly on the **FireBoltt 039** (`MOYOUNG-V2` / `MOY-BFW5-2.3.5`) BLE GATT protocol:

- **100% Independent:** Connects directly to `FireBoltt 039` using native Android BLE GATT APIs — no Da Fit required at runtime.
- **Offline-First Data Ownership:** Every step count, heart-rate reading, workout, SpO₂, blood pressure, and battery log is saved locally in **Room SQLite**, with optional automatic backup to your own **Supabase** Postgres database whenever internet is available.
- **Evidence-Based Protocol:** Every UUID, frame header, endianness rule, CRC-16, and `miniLZO` watch-face pipeline was verified against Da Fit's decompiled bytecode and live physical captures — zero guessed commands or fake telemetry.

---

## ✨ Features

- **Native BLE Connection Lifecycle** — Serialized `GattOperationQueue`, sequential CCCD subscriptions, MTU `247` negotiation (`244`-byte chunks), `FireBoltt 039`-only advertisement filtering (`FEEA` + `BFW` + platform `4`), and bounded reconnects.
- **Full Custom Watch-Face Uploader** — Direct `0x39` layout negotiation (`240×284` main / `140×163` thumb / `LZO`), `libminilzo.so` compression (`L4.e`), chunked streaming over `FEE6` with `15 ms` pacing, `CRC-16` (`0xFEEA`) verification, `0x6E [00 00 00 00]` commit, and `0x38` layout update with MD5 nibbles.
- **14 Clean, Text-Free Watch Faces** — Regenerated cute artwork with **no baked-in `9:30`** so the watch's live clock stays crisp, inside a smooth **scrollable 3-column picker** (`Kid Krishna`, `Bunny Chibi`, `Animated Me`, `Bal Ganesha`, `Cyber Me`, `Sakura Kitty`, `Shiba Cloud`, `Bamboo Panda`, `Astro Cat`, `Ramen Frog`, `Runner Chibi`, `Fit Buddy`, `Coach Chibi`, `Workout Pal`).
- **Real Activity History & Unique Visualizations:**
  - **Today:** `<` / `>` loads real Room records for each calendar date.
  - **Week (`Streak Pillars`):** 7 capsule pillars, dashed daily step-goal line, peak-day dot, `X/7 goal days` badge, and tap-to-inspect day details.
  - **Month (`Activity Heatmap`):** Contribution-style calendar grid colored by % of daily goal with tap-to-inspect day details.
  - **Year (`Orbit Horizon`):** 12-month scaled orb/pillar skyline with best-month highlight and yearly totals.
- **Health & Utilities** — Standard battery (`2A19`), heart rate (`2A37`), live steps (`FEE1`), aggregated single-result health sessions (`HealthMeasurementAggregator`), watch alarms, find device, in-app camera shutter, phone contact sync, custom themes, profile photo picker, and motivational Insights.
- **Offline-First + Auto Cloud Backup** — Room DB on device as primary store; `SupabaseBackupManager` listens for connectivity changes and upserts backups automatically when configured.

---

## 📸 Live Screenshots

Captured directly from a physical Android device (`cc7afddd`, `1080×2400`) connected to **FireBoltt 039**:

| Home | Activity — Today | Activity — Week (Streak Pillars) | Activity — Month (Heatmap) |
|:---:|:---:|:---:|:---:|
| ![Home](screenshots/01_home.png) | ![Activity Today](screenshots/02_activity_today.png) | ![Activity Week](screenshots/03_activity_week.png) | ![Activity Month](screenshots/04_activity_month.png) |

| Activity — Year (Orbit Horizon) | Device & Watch Faces | Insights | Profile & Settings |
|:---:|:---:|:---:|:---:|
| ![Activity Year](screenshots/05_activity_year.png) | ![Device](screenshots/06_device.png) | ![Insights](screenshots/07_insights.png) | ![Profile](screenshots/08_profile.png) |

---

## 🔬 BLE Protocol & Architecture

```mermaid
flowchart LR
    UI["Jetpack Compose UI"] --> VM["SmartwatchViewModel"]
    VM --> Repo["ConnectionRepository"]
    Repo --> Room["Room Local DB (Primary)"]
    Repo --> Supa["SupabaseBackupManager (Auto Backup)"]
    Repo --> GATT["GattConnectionManager"]
    GATT --> FEE2["FEE2: Commands (0xFE 0xEA)"]
    GATT --> FEE6["FEE6: miniLZO Watch Face Chunks"]
    FEE1["FEE1: Live Steps"] --> GATT
    FEE3["FEE3: Frame Responses"] --> GATT
    STD["2A19 Battery / 2A37 HR / 180A Info"] --> GATT
```

### Verified FireBoltt 039 GATT Mapping

| Service | Characteristic | Properties | Verified Role |
|---|---|---|---|
| `FEEA` | `FEE1` | NOTIFY, READ | Live step / distance / calorie telemetry |
| `FEEA` | `FEE2` | WRITE NO RESPONSE | Primary proprietary command TX (`0xFE 0xEA` frames) |
| `FEEA` | `FEE3` | NOTIFY | Primary proprietary response RX (`0x39`, `0x6E`, `0xF1`, health) |
| `FEEA` | `FEE6` | WRITE NO RESPONSE | Watch-face chunk TX (`f5.g.d()` → `bVarB.k()`) |
| `180F` | `2A19` | NOTIFY, READ | Standard battery percentage (`0–100`) |
| `180D` | `2A37` | NOTIFY | Standard heart-rate measurement |
| `180A` | `2A25 / 2A27 / 2A28 / 2A29` | READ | Serial (`b9d2cb04`), HW (`GR240EAO1.8`), FW (`MOY-BFW5-2.3.5`), Mfg (`MOYOUNG-V2`) |

### Watch-Face Upload Flow (Verified on Hardware)
1. Query `0x39` → watch returns big-endian **`240×284`**, thumbnail **`140×163`**, **`CompressionType.LZO (0)`**.
2. Scale image + thumbnail to raw big-endian RGB565 (`wf.bin`), compress with **`MiniLzoHelper.compress`** (`libminilzo.so` → `wf_lzo.bin`).
3. Send `0x6E [size(4B BE)]` on `FEE2` → stream `244`-byte chunks on `FEE6` (`15 ms` pacing) as the watch requests big-endian offsets.
4. On `0x6E [FF FF <crc16>]`, verify CRC-16 (`0xFEEA` init) and send **`0x6E [00 00 00 00]`** to commit.
5. Send `0x38` (`SET_WATCH_FACE_LAYOUT`) with clock position (`Top`/`Bottom`), RGB565 text color, and 32 nibble-encoded MD5 bytes (`ByteUtils.toByte`).

For the full chronological engineering log and every bug fixed from `v1.5.0` → `v1.8.0`, see **[PROJECT_SUMMARY.md](PROJECT_SUMMARY.md)**.

---

## 🛠️ Build & Install

```powershell
# Run all 40 unit tests and assemble the debug APK
Set-Location "D:\SmartwatchProject\05_AndroidApp"
gradle.bat :app:testDebugUnitTest :app:assembleDebug --no-daemon

# Update an already-installed device in-place (preserves local Room data)
adb install -r "D:\SmartwatchProject\05_AndroidApp\app\build\outputs\apk\debug\app-debug.apk"
```

### Repository Layout
```text
├── 05_AndroidApp/              # Kotlin + Jetpack Compose Android project (v1.8.0)
│   ├── app/src/main/jniLibs/   # libminilzo.so (arm64-v8a) for CompressionType.LZO
│   └── supabase_schema.sql     # Ready-to-run Postgres backup schema
├── screenshots/                # 8 live device screenshots (Home, Activity, Device, Insights, Profile)
├── PROJECT_SUMMARY.md          # Complete chronicle, rationale, and root-cause bug table
└── README.md                   # This file
```

---

## ☁️ Optional Supabase Auto-Backup

Room on-device storage works out of the box with zero setup. To enable automatic cloud backups:

1. Create a dedicated Supabase project (or unpause an existing one).
2. Run [`05_AndroidApp/supabase_schema.sql`](05_AndroidApp/supabase_schema.sql) in the Supabase SQL Editor.
3. Configure your project's URL and anon/publishable key via `backupManager.configure(url, key)`.
4. `SupabaseBackupManager` automatically monitors internet connectivity via `ConnectivityManager` and upserts local records when online.

---

## 🧠 Skills Used

- **`brand`** (`C:\Users\Arpit\.gemini\config\skills\brand\SKILL.md`) — Used for voice consistency, visual identity hierarchy, color-matched badge tokens (`#FC60A8`, `#710627`, `#38A700`, `#6B6D76`), and structured messaging in this `README.md`.
- **Android App Design & Engineering Skills (applied across prior UI/UX iterations in this project):** `design-system`, `mobile-design`, `high-end-visual-design`, `design-spells`, `ui-states`, `ui-a11y`.
