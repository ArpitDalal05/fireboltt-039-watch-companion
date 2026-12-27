# Class Reference (`CLASS_REFERENCE.md`)

| Obfuscated / SDK Class | File Path (relative to `03_try/sources/`) | Role | Confidence |
|---|---|---|---|
| `com.crrepa.ble.CRPBleClient` | `com/crrepa/ble/CRPBleClient.java` | Singleton BLE SDK entry point | **CONFIRMED** |
| `com.crrepa.ble.util.CRPBleHelper` | `com/crrepa/ble/util/CRPBleHelper.java` | Holds `APP_CONTEXT`, `CONNECT_ADDRESS`, `FIRMWARE_VERSION` | **CONFIRMED** |
| `p034c5.a` | `p034c5/a.java` | `BluetoothAdapter` wrapper (`getRemoteDevice`, `getBondedDevices`, `isEnabled`) | **CONFIRMED** |
| `W4.a` | `W4/a.java` | BLE Scan Manager (`startLeScan` / `BluetoothLeScanner`) | **CONFIRMED** |
| `Z4.b` / `Z4.a` | `Z4/b.java`, `Z4/a.java` | `LeScanCallback` / `ScanCallback` implementations | **CONFIRMED** |
| `CRPScanRecordParser` | `com/crrepa/ble/scan/CRPScanRecordParser.java` | Parses `0xEA 0xFE` AD Type `0x16` scan records | **CONFIRMED** |
| `S4.e` / `CRPBleDevice` | *Missing from export* (`classes8.dex`) | `CRPBleDevice` implementation | **CONFIRMED** (in DEX) |
| `p071d5.b` | `p071d5/b.java` | Holds `BluetoothGatt`, negotiated `MTU`, `chunkSize`, `CRPProtocolVersion` | **CONFIRMED** |
| `p170m5.c` | `p170m5/c.java` | Service discovery trigger (`500 ms` delay) & `p170m5.b` factory | **CONFIRMED** |
| `p170m5.b` | `p170m5/b.java` | Maps `feea`, `180a`, `180f`, `180d`, `3802` services & characteristics | **CONFIRMED** |
| `p093f5.h` | `p093f5/h.java` | Sequential CCCD (`0x2902`) notification enabler | **CONFIRMED** |
| `p093f5.g` | `p093f5/g.java` | MTU-chunked GATT writer (`fee2`, `fee5`, `fee6`, `4a02`, `fee9`/`feea`) | **CONFIRMED** |
| `p148k5.c` / `p148k5.a` | `p148k5/c.java`, `p148k5/a.java` | FIFO command queue, timeout/retry, request wrapper | **CONFIRMED** |
| `G4.a` | `G4/a.java` | Master UUID strings/UUIDs and opcode byte constants | **CONFIRMED** |
| `M4.C2696q` | `M4/C2696q.java` | `FE EA [10|20] [len] [cmd] [payload]` packet framer | **CONFIRMED** |
| `M4.*` (84 classes) | `M4/*.java` | Feature-specific command encoders | **CONFIRMED** |
| `Y4.*` (44 classes) | `Y4/*.java` | Feature-specific response parsers | **CONFIRMED** |
| `H4.f` / `H4.e` | `H4/f.java`, `H4/e.java` | Goodix / OTA restore GATT characteristics (`ff01`-`ff04`, `6e40ff02/03`) | **CONFIRMED** |
| `p082e5.a` | `p082e5/a.java` | Classic BT SPP socket client (`FE010000-...` / `00001101-...`) | **CONFIRMED** |
