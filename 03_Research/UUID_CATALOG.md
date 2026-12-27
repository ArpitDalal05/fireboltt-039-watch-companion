# BLE UUID Catalog (`UUID_CATALOG.md`)

All UUIDs below were directly extracted from `03_try\sources\` (`G4\a.java`, `p170m5\b.java`, `H4\f.java`, `p082e5\a.java`, `com\crrepa\ble\sifli\dfu\constants\SerialTrans.java`, `com\realsil\sdk\...`).

---

## 1. Core CRREPA Smartwatch Communication UUIDs (Service `feea`)

| Short / Full UUID | Declaring Class & Field | Role / Type | Properties | Usage & Methods | Classification | Confidence |
|---|---|---|---|---|---|---|
| `feea` (matched via `.contains("feea")`, e.g. `0000feea-0000-1000-8000-00805f9b34fb`) | `G4.a.f4483a` / `f4551r` | **Primary Proprietary Service** | Service | `p170m5.b` constructor (`b.java:53`) | Proprietary | **CONFIRMED** |
| `fee1` (`0000fee1-0000-1000-8000-00805f9b34fb`) | `G4.a.f4499e` | Characteristic (`f82676a`) | **Notify** | `p170m5.b.j()`, `h()` (mandatory) | Proprietary | **CONFIRMED** |
| `fee2` (`0000fee2-0000-1000-8000-00805f9b34fb`) | `G4.a.f4503f` | Characteristic (`f82677b`) | **Write** (Primary TX) | `p170m5.b.n()`, `p093f5.g.g()` default write target | Proprietary | **CONFIRMED** |
| `fee3` (`0000fee3-0000-1000-8000-00805f9b34fb`) | `G4.a.f4507g` | Characteristic (`f82678c`) | **Notify** (Primary RX) | `p170m5.b.g()`, `h()` (mandatory) | Proprietary | **CONFIRMED** |
| `fee5` (`0000fee5-0000-1000-8000-00805f9b34fb`) | `G4.a.f4531m` | Characteristic (`f82683h`) | **Write** | `p170m5.b.l()`, `p093f5.g.l()` (`f77177d == 1`) | Proprietary | **CONFIRMED** |
| `fee6` (`0000fee6-0000-1000-8000-00805f9b34fb`) | `G4.a.f4535n` | Characteristic (`f82684i`) | **Write** | `p170m5.b.k()`, `p093f5.g.o()` (`f77177d == 2`) | Proprietary | **CONFIRMED** |
| `fee7` (`0000fee7-0000-1000-8000-00805f9b34fb`) | `G4.a.f4539o` | Characteristic (`f82685j`) | **Notify** | `p170m5.b.d()`, `h()` | Proprietary | **CONFIRMED** |
| `fee8` (`0000fee8-0000-1000-8000-00805f9b34fb`) | `G4.a.f4543p` | Characteristic (`f82686k`) | **Notify** | `p170m5.b.d()`, `o()`, `h()` | Proprietary | **CONFIRMED** |
| `fee9` (`0000fee9-0000-1000-8000-00805f9b34fb`) | `G4.a.f4547q` | Characteristic (`f82689n`) | **Notify / Write** | `p170m5.b.f()`, `h()` | Proprietary | **CONFIRMED** |
| `feea` (char inside `feea` svc) | literal `"feea"` in `p170m5.b` | Characteristic (`f82690o`) | **Write** (Hisilicon) | `p170m5.b.f()`, `p093f5.g.b()` (`f77177d == 4`) | Proprietary | **CONFIRMED** |
| `fee4` *(FireBoltt 039 physical)* | *Not in `G4.a` / `p170m5.b`* | Characteristic | **Read** (Physical) | Ignored by Da Fit (`p170m5.b` & `f5.b.a`) | Proprietary (Unused) | **CONFIRMED** (Unused) |

---

## 5. FireBoltt 039 Physical Service `FEE7` (Not Used by Da Fit `FEEA` Protocol)

Observed on FireBoltt 039 (`F9:F8:61:F3:0A:C1`). **CONFIRMED** absent from `p170m5.b` and `f5.b.a()`.

| UUID | Physical Properties | Da Fit Source Reference | Notes |
|---|---|---|---|
| `FEE7` (Service) | Primary Service | None in `p170m5.b` | Separate subsystem (external profile: WeChat/Tencent AirSync — **PROBABLE**) |
| `FEC7` | `WRITE` | None | Ignored by Da Fit |
| `FEC8` | `INDICATE` | None | Ignored by Da Fit |
| `FEC9` | `READ` | None | Ignored by Da Fit |
| `FEA1` | `NOTIFY`, `READ` | None | Ignored by Da Fit |
| `FEA2` | `INDICATE`, `READ`, `WRITE` | None | Ignored by Da Fit |

---

## 2. Secondary Proprietary Service (`3802` / `4a02`)

| Short / Full UUID | Declaring Class & Field | Role / Type | Properties | Usage & Methods | Classification | Confidence |
|---|---|---|---|---|---|---|
| `3802` (`00003802-...`) | `G4.a.f4554s` | Secondary Service | Service | `p170m5.b` constructor (`b.java:103`) | Proprietary | **CONFIRMED** |
| `4a02` (`00004a02-...`) | `G4.a.f4557t` | Characteristic (`f82688m`) | **Notify / Write** | `p170m5.b.m()`, `h()`, `p093f5.g.n()` (`f77177d == 3`) | Proprietary | **CONFIRMED** |

---

## 3. Standard Bluetooth SIG Services & Characteristics

| UUID | Declaring Class & Field | Standard Name | Properties | Usage | Confidence |
|---|---|---|---|---|---|
| `00002902-0000-1000-8000-00805f9b34fb` | `G4.a.f4560u` | CCCD (Client Characteristic Config) | Descriptor | `p093f5.h.a()` enables notifications | **CONFIRMED** |
| `180a` | `G4.a.f4487b` | Device Information Service | Service | `p170m5.b` | **CONFIRMED** |
| `2a24` | `G4.a.f4523k` | Model Number String | Read | `p170m5.b.c()` | **CONFIRMED** |
| `2a28` | `G4.a.f4515i` | Software Revision String | Read | `p170m5.b.b()` (Firmware version) | **CONFIRMED** |
| `2a29` | `G4.a.f4519j` | Manufacturer Name String | Read | `p170m5.b.i()` | **CONFIRMED** |
| `180f` | `G4.a.f4491c` | Battery Service | Service | `p170m5.b` | **CONFIRMED** |
| `2a19` | `G4.a.f4511h` | Battery Level | Read / Notify | `p170m5.b.a()` | **CONFIRMED** |
| `180d` | `G4.a.f4495d` | Heart Rate Service | Service | `p170m5.b` | **CONFIRMED** |
| `2a37` | `G4.a.f4527l` | Heart Rate Measurement | Notify | `p170m5.b.e()`, `h()` | **CONFIRMED** |

---

## 4. OTA / DFU / Recovery & Transport-Specific UUIDs (Separate from Normal `feea`)

| UUID | Declaring Class & Field | Purpose | Confidence |
|---|---|---|---|
| `0000ff01-0000-1000-8000-00805f9b34fb` | `G4.a.f4566w` | Goodix / Restore OTA (`H4.f.e()`) | **CONFIRMED** |
| `0000ff02-0000-1000-8000-00805f9b34fb` | `G4.a.f4569x` | Goodix / Restore OTA (`H4.f.f()`) | **CONFIRMED** |
| `0000ff03-0000-1000-8000-00805f9b34fb` | `G4.a.f4405A` | Goodix / Restore OTA (`H4.f.b()`, `H4.e`) | **CONFIRMED** |
| `0000ff04-0000-1000-8000-00805f9b34fb` | `G4.a.f4408B` | Goodix / Restore OTA (`H4.f.c()`) | **CONFIRMED** |
| `6e40ff02-b5a3-f393-e0a9-e50e24dcca9e` | `G4.a.f4572y` | Restore / Nordic-style UART TX (`H4.f.g()`) | **CONFIRMED** |
| `6e40ff03-b5a3-f393-e0a9-e50e24dcca9e` | `G4.a.f4575z` | Restore / Nordic-style UART RX (`H4.f.d()`) | **CONFIRMED** |
| `a6ed0402-d344-460a-8075-b9e8ec90d71b` | `G4.a.f4411C` | Goodix/OTA RX/TX (`G4.a`) | **CONFIRMED** |
| `a6ed0403-d344-460a-8075-b9e8ec90d71b` | `G4.a.f4414D` | Goodix/OTA RX/TX (`G4.a`) | **CONFIRMED** |
| `00000000-0000-0000-6473-5f696c666973` | `SerialTrans.SERIAL_TRAM_SERVICE` | Sifli Serial Transport Service (`"sifli_sd"`) | **CONFIRMED** |
| `00000000-0000-0100-6473-5f696c666973` | `SerialTrans.SERIAL_TRAM_CONFIGURE` | Sifli Configure Char | **CONFIRMED** |
| `00000000-0000-0200-6473-5f696c666973` | `SerialTrans.SERIAL_TRAM_DATA` | Sifli Data Char | **CONFIRMED** |
| `0000d0ff-3c17-d293-8e48-14fe2e4da212` | `com.realsil.sdk.dfu.gatt.GattConfig` | Realtek DFU Service | **CONFIRMED** |
| `00006287-3c17-d293-8e48-14fe2e4da212` | `com.realsil.sdk.dfu.gatt.GattConfig` | Realtek DFU Control/Data | **CONFIRMED** |
| `fe010000-1234-5678-abcd-00805f9b34fb` | `p082e5.a.f76915g` | Classic BT SPP Custom UUID | **CONFIRMED** |
| `00001101-0000-1000-8000-00805f9b34fb` | `p082e5.a.f76916h` | Standard Classic BT SPP UUID | **CONFIRMED** |
