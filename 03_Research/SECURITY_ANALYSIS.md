# Security Analysis (`SECURITY_ANALYSIS.md`)

- **Transport Security:** Standard `feea` GATT commands (`M4.C2696q.a`) are **unencrypted** and have **no per-packet MAC/signature** at the `C2696q` layer (**CONFIRMED**).
- **BLE Bonding / Pairing:** Optional per watch (`CRPScanRecordInfo.FUNC_BOND = 0x0800` or `FUNC_SCAN_CODE_BINDING = 0x0080` in `cmd.parser.c`). Standard Android BLE bonding/encryption is handled by the OS Bluetooth stack when requested.
- **OTA Encryption:** `libRtkAesJni.so` is present for Realtek DFU/OTA only.
- **File Transfers:** Watch-face / UI file transfers use CRC-16 CCITT (`0x1021`) in `com.crrepa.s.e.d()` for integrity checking, not encryption.
