# Dynamic Validation Checklist (`DYNAMIC_VALIDATION_CHECKLIST.md`)

Use this non-destructive, passive observation procedure to validate the static findings against your physical smartwatch.

> **Safety Boundaries:**
> - **DO NOT** send arbitrary or unverified GATT writes to the watch.
> - **DO NOT** initiate firmware updates, OTA, or DFU operations.
> - **DO NOT** bypass pairing, authentication, or security controls.

---

## Phase 1 — Passive Advertisement Observation (nRF Connect)

1. Ensure the watch is **not** connected to Da Fit (or disconnect temporarily).
2. Open **nRF Connect for Mobile** -> **Scanner** -> **Scan**.
3. Locate your smartwatch and tap **RAW** (or expand advertisement details). Record:
   - [ ] **Advertised Local Name** (AD Type `0x09`)
   - [ ] **MAC Address**
   - [ ] **Manufacturer Specific Data** (AD Type `0xFF`, if any)
   - [ ] **Service Data** (AD Type `0x16` / UUID `0xFEEA`):
     - Verify first 2 bytes are `EA FE` (`0xFEEA` LE)
     - Bytes `2..4`: `firmwareType` (3 ASCII chars)
     - Byte `5`: `McuPlatform` (`1`=Nordic, `2`=Huntersun, `3`=Realtek, `4`=Goodix, `5`=Sifli, `6`=Jieli, `7`=Bluetrum, `8`=Hisilicon)
     - Byte `6`: `chipId`
     - Bytes `7..8`: `function` bitmask (LE uint16)
   - [ ] **Advertised Service UUIDs** (AD Types `0x02`/`0x03`/`0x06`/`0x07`)

---

## Phase 2 — GATT Service & Characteristic Inspection (nRF Connect)

1. Connect to the watch in **nRF Connect**.
2. Expand every discovered service and record:
   - [ ] Service `0000feea-0000-1000-8000-00805f9b34fb`:
     - `fee1` properties (expected: Notify)
     - `fee2` properties (expected: Write / Write No Response)
     - `fee3` properties (expected: Notify)
     - Optional `fee5`, `fee6`, `fee7`, `fee8`, `fee9`, `feea` presence & properties
   - [ ] Service `0000180a-...` (Device Info): Read `2a24` (Model), `2a28` (Firmware Rev), `2a29` (Manufacturer)
   - [ ] Service `0000180f-...` (Battery): Read `2a19` (Battery Level)
   - [ ] Service `0000180d-...` (Heart Rate): Check `2a37`
   - [ ] Service `00003802-...`: Check `4a02`

---

## Phase 3 — Android Bluetooth HCI Snoop Capture + Wireshark

1. On your Android phone, enable **Developer Options** -> **Enable Bluetooth HCI snoop log**.
2. Toggle Bluetooth **OFF** then **ON** to start a fresh log.
3. Open **Da Fit**, connect to your watch, and perform one normal sync:
   - Initial connect & time sync
   - Step / heart-rate refresh
   - One test notification (or weather sync)
4. Generate bugreport via ADB:
   ```powershell
   adb bugreport bugreport.zip
   ```
   Extract `FS/data/misc/bluetooth/logs/btsnoop_hci.log` (or `btsnoop_hci.cfa`).
5. Open in **Wireshark** and apply display filter:
   ```
   btatt
   ```
6. Record the following from the capture:
   - [ ] **Negotiated MTU** (`Exchange MTU Request / Response`)
   - [ ] **Protocol Version String** (`MOYOUNG`, `MOYOUNG-V2`, or `MOYOUNG-V3`)
   - [ ] **Post-connect Handshake Sequence** (exact order of `fee2` writes after `0x2902` CCCD writes)
   - [ ] **Watch -> App Response Opcodes** on `fee3` / `fee1` for steps, heart rate, battery, alarms, and device info.
