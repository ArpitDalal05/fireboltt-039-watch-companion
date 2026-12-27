# Project Inventory (`PROJECT_INVENTORY.md`)

**Target Application:** Da Fit (`com.crrepa.band.dafit`)
**Version:** `2.9.28-24-gf2611b7c4f` (`versionCode: 23009`)
**Compile / Target SDK:** `36` (minSdk `23`)
**Workspace:** `D:\SmartwatchProject\`

---

## 1. APK Inventory (`01_APK/`)

| File | Size | Contents |
|---|---|---|
| `base.apk` | 151.45 MB | 4,719 entries; **15 DEX files** (`classes.dex` .. `classes13.dex` + `assets/audience_network/classes.dex`, `classes2.dex`); 0 `.so` files |
| `split_config.arm64_v8a.apk` | 45.73 MB | 46 entries; **41 `.so` native libraries** |
| `split_config.en.apk` | 0.24 MB | 9 entries (English string resources) |
| `split_config.xxhdpi.apk` | 12.20 MB | 1,150 entries (xxhdpi drawable/mipmap resources) |

---

## 2. JADX Project & Decompiled Source (`02_JADX/`, `03_try/`)

- **JADX Project:** `02_JADX\base.apk.jadx` points to `..\01_APK\base.apk` (projectVersion 2).
- **Decompiled Sources (`03_try\sources\`):**
  - Total `.java` files: **42,182**
  - Files with `JADX ERROR` / `Code decompiled incorrectly` / `Method dump skipped`: **68**
  - Files with `JADX WARN`: **2,054**
  - `com.crrepa` package total: **1,922** `.java` files (`com.crrepa.band.my`: 1,390; `com.crrepa.ble.conn`: 364; `com.crrepa.ble.spp`: 43; `com.crrepa.ble.nrf`: 35; `com.crrepa.ble.trans`: 22; `com.crrepa.ble.util`: 16; `com.crrepa.ble.sifli`: 15; `com.crrepa.ble.ota`: 14; `com.crrepa.ble.scan`: 4; etc.).

### Finding INV-001: Incomplete JADX Source Export (Missing Critical Classes)
- **Description:** Several key BLE interface/service classes referenced by `CRPBleClient` and `com.crrepa.band.my.ble.band.connect.a` are present in `base.apk` DEX files (`classes6.dex`–`classes9.dex`) but are **missing** from `03_try\sources\`.
- **Evidence:**
  - `CRPBleClient.java:10, 68`: references `com.crrepa.ble.conn.CRPBleDevice` and `S4.e`. Neither `03_try\sources\com\crrepa\ble\conn\CRPBleDevice.java` nor `03_try\sources\p235s4\e.java` exists.
  - `com.crrepa.band.my.ble.band.connect.a.java:15-43`: references `BandConnectService` and `j` in the same package, neither of which exists in `03_try\sources\com\crrepa\band\my\ble\band\connect\`.
  - Direct binary scan of `base.apk` confirmed `Lcom/crrepa/ble/conn/CRPBleDevice;`, `LS4/e;`, `Lcom/crrepa/band/my/ble/band/connect/BandConnectService;`, and `Lcom/crrepa/band/my/ble/band/connect/j;` exist in `classes8.dex` (and `classes6/7/9.dex`).
  - `com.crrepa.ble.nrf.dfu.UuidHelper` does **not** exist in `03_try\sources\`.
- **Confidence:** **CONFIRMED**
- **Remaining Uncertainties:** Why JADX skipped exporting those specific files (likely JADX export abort or decompilation failure on those classes); re-exporting `classes8.dex`/`classes9.dex` with `jadx-cli` or inspecting via `dexdump`/`baksmali` would recover them.

---

## 3. Available Static Analysis Tools

- Python `3.14` (`C:\Python314\python.exe`) — used for `03_Research\tools\` scripts.
- Java `21` (`java.exe`) & Android `adb` (`platform-tools\adb.exe`).
- `jadx`, `apktool`, `rg` (ripgrep): **Not installed** in PATH.
