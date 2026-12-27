# Unimplemented Features (`UNIMPLEMENTED_FEATURES.md`)

## 1. Awaiting Live HCI Protocol Validation (Intentionally Disabled)
- **Steps & Daily Activity (`FEE1` stream, `0x32`, `0x33`, `0xBC`)**
- **Sleep History (`0x33`, `0xBC` -> `Y4.H`)**
- **Time Synchronization (`0x31`, `0xBB`)**
- **Alarms (`0x11`, `0x21`, `0xB9`)**
- **Weather Sync (`0x42`, `0x43`, `0xB5`)**
- **Phone Notifications & Calls (`0x44`, `0x47`, `0xBB`)**
- **Watch Settings (`0x17`, `0x3B`–`0x3F`, `0xB8`, `0xB9`)**
- **SpO2 / Blood Pressure (`0xB9` / `0xBC`)**

## 2. Permanently Excluded / High-Risk (Out of Scope)
- **Firmware Updates / OTA / DFU** (Nordic, Realtek, Goodix, Sifli)
- **Factory Reset & Unbinding (`0xF8`, `0xFB`)**
- **Watch-Face File Transfers (`0x60`, `0xB7`)**

## 3. Next Implementation Milestone
1. Capture `btsnoop_hci.log` during a normal Da Fit sync with FireBoltt 039 (`F9:F8:61:F3:0A:C1`).
2. Install `05_AndroidApp` (`app-debug.apk`) on Android and verify Group 1 Standard BLE (`180A`, `2A19`, `2A37`) on live hardware.
3. Enable Group 2 read-only proprietary commands (`0x32`, `0x33`, `0x21`) once confirmed in the HCI capture.
