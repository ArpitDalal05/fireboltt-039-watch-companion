# Feature Analysis (`FEATURE_ANALYSIS.md`)

**Important:** Presence of a feature in Da Fit's SDK does **not** guarantee that a specific physical watch model supports it; the watch advertises capabilities via `CRPScanRecordInfo.function` and `CRPFunctionInfo` (`Y4.O`).

| # | Feature | Encoder (`M4.*`) | Parser (`Y4.*`) / Listener | Opcode(s) | Status in Code | Confidence |
|---|---|---|---|---|---|---|
| 1 | Device Pairing & Sync | `M4.C2677c`, `p093f5.g` | `Y4.B` (protocol ver), `Y4.E` (device info) | `0x12`, `0xF8`, `0xFB` | Implemented | **CONFIRMED** |
| 2 | Step Counting & Daily Activity | `M4.C2678c0`, `M4.o0`, `M4.V` | `Y4.S` (`CRPStepInfo`), `Y4.C` (goals) | `0x32`, `0x33`, `0x16`, `0x26`, `0xBC` | Implemented | **CONFIRMED** |
| 3 | Distance & Calories | Computed/returned in `CRPStepInfo` | `Y4.S` (`steps`, `distance/10000`, `calories/100`) | `0x32`, `0x33` | Implemented | **CONFIRMED** |
| 4 | Heart Rate (Live & History) | `M4.n0`, `M4.s0`, `M4.C2682e0` | `Y4.C2765k`, `cmd.parser.b`, `2a37` | `0x34`-`0x36`, `0x68`, `0x6D`, `0xB9` | Implemented | **CONFIRMED** |
| 5 | Blood Oxygen (SpO2) | `M4.C2682e0` / `M4.n0` | `com.crrepa.ble.conn.bean.CRPBloodOxygenInfo` | `0xB9` / `0xBC` | Implemented | **PROBABLE** |
| 6 | Sleep Tracking | `M4.C2678c0`, `M4.o0` | `Y4.H` (`CRPSleepInfo` w/ REM), `Y4.P` (Nap) | `0x33`, `0xBC` | Implemented | **CONFIRMED** |
| 7 | Blood Pressure | `M4.n0` / `M4.C2682e0` | `CRPBloodPressureInfo` | `0xB9` / `0xBC` | Implemented | **PROBABLE** |
| 8 | Exercise / Sports Modes | `M4.F0`, `M4.G0` | `Y4.a0` (`CRPTrainingInfo`), `p104g5.g` | `0x57`, `0xB2`, `0xB9` | Implemented | **CONFIRMED** |
| 9 | Weather Sync | `M4.C2693n` | — | `0x42`, `0x43`, `0xB5` | Implemented | **CONFIRMED** |
| 10 | Phone Notifications & Calls | `M4.C2686g0`, `M4.C2701w` | `p104g5.f` | `0x44`, `0x47`, `0xBB` | Implemented | **CONFIRMED** |
| 11 | Contacts | `M4.C` | `Y4.D` (`CRPContactConfigInfo`) | `0xF2` | Implemented | **CONFIRMED** |
| 12 | Alarms | `M4.C2702x` | `Y4.C2766l` (`CRPAlarmInfo`) | `0x11`, `0x21`, `0xB9` | Implemented | **CONFIRMED** |
| 13 | Reminders / Sedentary / Drink | `M4.S`, `M4.C2703y`, `M4.C2704z`, `M4.C2684f0` | `Y4.J`, `Y4.I`, `Y4.C2779z`, `Y4.V` | `0x73/83`, `0x77/87`, `0xAA` | Implemented | **CONFIRMED** |
| 14 | Camera Remote & Music Control | `M4.C2695p` / `M4.U` / `M4.Q` | `CRPBleConnection` listeners | `0x1C`, `0x2C`, `0x69`, `0x6B` | Implemented | **PROBABLE** |
| 15 | Watch Settings | `M4.Q`, `M4.U`, `M4.y0`, `M4.p0`, `M4.D0` | `Y4.O`, `Y4.C2775v` | `0x3B`-`0x3F`, `0x7E`, `0x8E`, `0xB8`, `0xB9` | Implemented | **CONFIRMED** |
| 16 | Watch Faces (Select & Transfer) | `M4.C2689j`, `M4.r0`, `p181n5.a` | `Y4.C2755a`, `Y4.C2756b`, `Y4.C2764j` | `0x38`, `0x39`, `0x60`, `0xB4`, `0xB7` | Implemented | **CONFIRMED** |
| 17 | Device Info / Battery / FW | GATT Read `180a`, `180f` | `Y4.E`, `p104g5.c`, `p170m5.b`, `f5.b.s()` | `2a19` (read/notify), `2a24`, `2a28`, `2a29` | Implemented (Hybrid: SIG `2a19`/`2a37` + `feea` cmds) | **CONFIRMED** |
| 18 | Firmware Updates (DFU/OTA) | `com.crrepa.ble.nrf.dfu`, `realsil.sdk.dfu`, `sifli`, `goodix` | `DfuCallback`, `RestoreFirmwareController` | Vendor-specific | Implemented (Do not trigger!) | **CONFIRMED** |
