# Phase F Status (`PHASE_F_STATUS.md`)

## 1. Completed Static & DEX Reconstruction
- **`INCOMING_PACKET_PIPELINE.md`:** Recovered `f5.b.a(BluetoothGattCharacteristic)`, `f5.b.c2(byte[])`, `f5.b.a(BB)I`, `f5.b.g()`, `f5.b.D1(byte[])`, and `f5.b.s(byte[])` from `classes9.dex`.
- **`OUTGOING_PACKET_PIPELINE.md`:** Verified `M4.C2696q.a`, `p093f5.g.g()`/`k()`, `p071d5.b.k()`, and `p148k5.c` queue/timeout behavior.
- **`COMMAND_RESPONSE_MATRIX.md`:** Documented TX opcodes, payload byte order, write/notify characteristics, and `Y4.*` parsers.
- **`HCI_CAPTURE_GUIDE.md` & `tools/PACKET_DECODER.py`:** Ready for `btsnoop_hci.log` Wireshark analysis and automated `0xFE 0xEA` fragment reassembly.

## 2. Android App (`05_AndroidApp`) Readiness Review
- **Confirmed Implemented & Building (`:app:assembleDebug` PASS):**
  - BLE permissions (`BluetoothPermissionManager`), scan lifecycle (`BleScanner` + `0xEA 0xFE` parser), GATT lifecycle & MTU (`GattConnectionManager`), sequential CCCD `0x2902` (`NotificationManager`), serialized MTU-chunked write queue (`BleWriteQueue`), Room persistence, diagnostic logger, and Compose UI.
- **Minor Gap to Close During Live Integration:**
  - `GattConnectionManager` currently receives `onCharacteristicChanged`; once `FEE3` response opcodes are validated from HCI capture, wire `CrrepaReassembler` (matching `f5.b.c2` + `f5.b.a(BB)I`) and `FEE1` (`Y4.S.b` 3-byte LE steps) into `CrrepaFrameProtocol`.
  - Add explicit auto-reconnect policy in `ConnectionRepository` if desired after live stability testing.
  - **No unverified proprietary commands are transmitted in the current build.**
