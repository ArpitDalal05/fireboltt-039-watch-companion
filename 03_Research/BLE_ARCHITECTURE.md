# BLE Architecture (`BLE_ARCHITECTURE.md`)

**Target:** `com.crrepa.band.dafit` (`com.crrepa.ble` + obfuscated transport packages `W4`, `Z4`, `p034c5`, `p071d5`, `p093f5`, `p148k5`, `p170m5`, `M4`, `Y4`)

---

## 1. Architecture Overview

Da Fit uses **CRREPA's proprietary BLE SDK** (`com.crrepa.ble`) built directly on top of **Android's native `BluetoothAdapter` / `BluetoothGatt` APIs** for all normal smartwatch communication. It does **not** use `com.realsil.sdk` for normal scanning, GATT connection, or `feea` command transport.

```mermaid
flowchart TD
    App["Da Fit App (com.crrepa.band.my.ble.band.connect.a)"] --> Client["CRPBleClient (com.crrepa.ble.CRPBleClient)"]
    Client --> Adapter["p034c5.a (BluetoothAdapter wrapper)"]
    Client --> ScanMgr["W4.a (BLE Scan Manager)"]
    ScanMgr --> LeScan["Z4.b (BluetoothAdapter.LeScanCallback)"]
    ScanMgr --> LeScanner["Z4.a (android.bluetooth.le.ScanCallback)"]
    LeScan --> RecordParser["CRPScanRecordParser (0xEA 0xFE Service Data)"]
    Client --> Device["S4.e / CRPBleDevice (missing from export; in classes8.dex)"]
    Device --> GattState["p071d5.b (BluetoothGatt holder, MTU, CRPProtocolVersion)"]
    Device --> Services["p170m5.c -> p170m5.b (Service/Characteristic Discovery)"]
    Services --> NotifyMgr["p093f5.h (Sequential CCCD 0x2902 Enabler)"]
    App --> CmdBuilders["M4.* (Command Encoders -> C2696q.a)"]
    CmdBuilders --> Queue["p148k5.c (Command Queue & Timeout/Retry)"]
    Queue --> Writer["p093f5.g (MTU Chunked GATT Writer)"]
    Writer --> Gatt["BluetoothGatt.writeCharacteristic()"]
    Notify["BluetoothGattCallback.onCharacteristicChanged()"] --> Parsers["Y4.* (Response Parsers)"]
```

---

## 2. Key Architectural Findings

### Finding BLE-001: SDK Initialization & Adapter Wrapper
- **Evidence:** `com.crrepa.ble.CRPBleClient` (`CRPBleClient.java:25-49`), `p034c5.a` (`p034c5/a.java:10-34`).
- **Behavior:** `CRPBleClient.create(context)` holds the application context in `CRPBleHelper`, obtains `BluetoothManager` (`context.getSystemService("bluetooth")`), extracts `BluetoothAdapter`, and instantiates `p034c5.a(adapter)` and `W4.a(adapter)`.
- **Confidence:** **CONFIRMED**

### Finding BLE-002: Device Discovery & Watch Identification
- **Evidence:** `W4.a` (`W4/a.java:42-60`), `Z4.b` (`Z4/b.java:65-75`), `com.crrepa.ble.scan.CRPScanRecordParser` (`CRPScanRecordParser.java:28-81`), `com.crrepa.band.my.ble.band.cmd.parser.d` (`d.java:23-69`).
- **Behavior:**
  - `CRPBleClient.scanDevice(callback, duration)` calls `W4.a.a(callback, duration)` -> `W4.a.b(duration)`, which invokes `BluetoothAdapter.startLeScan(Z4.b)` (legacy LE scan callback; `W4.a` also has an unused/alternate `BluetoothLeScanner.startScan` path using `Z4.a`).
  - Compatible CRREPA devices are identified by parsing BLE Advertisement AD Type `0x16` (22, Service Data - 16-bit UUID) looking for magic header **`0xEA 0xFE`** (`-22, -2` — little-endian for 16-bit UUID **`0xFEEA`**).
  - Payload layout of `0xEA 0xFE` service data:
    - Bytes `0..1`: `0xEA, 0xFE`
    - Bytes `2..4`: 3-byte ASCII `firmwareType` (padded with `"0"`)
    - Byte `5`: `McuPlatform` (`1`=Nordic, `2`=Huntersun, `3`=Realtek, `4`=Goodix, `5`=Sifli, `6`=Jieli, `7`=Bluetrum, `8`=Hisilicon)
    - Byte `6`: `chipId`
    - Bytes `7..8`: 2-byte little-endian `function` bitmask (`0x0080`=ScanCodeBinding, `0x0800`=Bond, `0x1000`=Lyric, `0x2000`=Music, `0x4000`=GPS, `0x8000`=Talk)
- **Confidence:** **CONFIRMED**

### Finding BLE-003: GATT Service & Characteristic Mapping
- **Evidence:** `p170m5.c` (`p170m5/c.java:46-117`), `p170m5.b` (`p170m5/b.java:48-192`).
- **Behavior:**
  - After `discoverServices()` (delayed 500 ms via `p170m5.c.a`), `p170m5.c.c(services)` constructs `p170m5.b(services)`.
  - `p170m5.b.p()` requires `fee1`, `fee2`, and `fee3` (under service `feea`) to be non-null; otherwise it disconnects (`d.a()`). If missing, it checks `BleRestoreDeviceServices` (Goodix OTA recovery mode).
- **Confidence:** **CONFIRMED**

### Finding BLE-004: Sequential Notification Subscription
- **Evidence:** `p093f5.h` (`p093f5/h.java:16-69`), `p170m5.b.h()` (`p170m5/b.java:137-147`).
- **Behavior:**
  - `p170m5.b.h()` collects up to 7 notify characteristics: `fee3`, `2a37`, `fee7`, `fee8`, `fee1`, `4a02`, `fee9` (nulls stripped).
  - `p093f5.h` enables them **one at a time**: calls `gatt.setCharacteristicNotification(char, true)`, writes `ENABLE_NOTIFICATION_VALUE` (`0x01, 0x00`) to CCCD `00002902-0000-1000-8000-00805f9b34fb` (`G4.a.f4560u`), and advances to the next characteristic on `onDescriptorWrite`.
- **Confidence:** **CONFIRMED**

### Finding BLE-005: MTU Negotiation, Chunking & Command Queue
- **Evidence:** `p071d5.b` (`p071d5/b.java:63-114`), `p093f5.g` (`p093f5/g.java:294-354`), `p148k5.c` (`p148k5/c.java`).
- **Behavior:**
  - Default MTU is `23`, giving a default chunk size of `20` bytes (`f76901f`). After MTU negotiation, chunk size = `(min(mtu, cap) - 3)` rounded down to a multiple of 4 (`cap` is `250` or `400`).
  - Outgoing commands are queued in `p148k5.c` (FIFO `ArrayDeque`) and dispatched by `p093f5.g.k()`, which slices payloads into `chunkSize`-byte writes, selecting `WRITE_TYPE_NO_RESPONSE` (`1`) for `V1` or fast-write commands, and `WRITE_TYPE_DEFAULT` (`2`) otherwise.
  - Characteristic selection in `p093f5.g.g()` routes by command/flag `f77177d`: `1`->`fee5`, `2`->`fee6`, `3`->`4a02`, `4`->`feea`/`fee9`, default->`fee2`.
- **Confidence:** **CONFIRMED**
- **Remaining Uncertainties:** Exact `onCharacteristicChanged` -> `Y4.*` dispatch switch table inside `f5.b.c2()` / `f5.b.D1()`.

---

## 3. Physical Device Mapping: FireBoltt 039 (`F9:F8:61:F3:0A:C1`)

- **Advertisement (Physical Observation):**
  - Name: `FireBoltt 039`, Service Data UUID: `FEEA`, Payload: `42 46 57 04 01 00 95`
  - Decoded via `CRPScanRecordParser` (**CONFIRMED**): `firmwareType = "BFW"`, `McuPlatform = 4` (`PLATFORM_GOODIX` per `CRPMcuPlatform.java`), `chipId = 1`, `function = 0x9500` (includes `0x8000` `FUNC_TALK` and `0x1000` `FUNC_LYRIC`).
- **GATT Transport Path (Confirmed Source + Physical Match):**
  - **Primary Write (TX):** `FEE2` (`WRITE_TYPE_NO_RESPONSE` on FireBoltt 039; `p093f5.g.g()` default target). `FEE5` / `FEE6` (`WRITE_WITHOUT_RESPONSE`) are also present for fast/secondary writes (`p093f5.g.l()` / `o()`).
  - **Primary Response / Notification (RX):** `FEE3` (`NOTIFY`) -> routed in `f5.b.a()` to `f5.b.c2()` -> `f5.b.g()`; `FEE1` (`NOTIFY`, `READ`) -> routed to `f5.b.D1()`.
  - **Ignored Services/Chars on FireBoltt 039:** `FEE4` (`READ`) and Service `FEE7` (`FEC7`, `FEC8`, `FEC9`, `FEA1`, `FEA2`) are **not** referenced in `p170m5.b` or `f5.b.a()` (**CONFIRMED**). `FEE7` is a separate subsystem (commonly WeChat/Tencent AirSync; **PROBABLE**, external knowledge) unused by Da Fit's `FEEA` protocol.
  - **Standard Services:** `180F`/`2A19` (Battery) -> `f5.b.s()`; `180D`/`2A37` (Heart Rate) -> `f5.b.a()`; `180A` (`2A28` FW, `2A29` Manufacturer) -> `p170m5.b`. (`181C` User Data, `2A25`, `2A27` are not mapped by `p170m5.b`.)
