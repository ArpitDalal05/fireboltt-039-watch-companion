# Research Summary (`RESEARCH_SUMMARY.md`)

## Executive Summary

Static reverse engineering of Da Fit (`com.crrepa.band.dafit` v`2.9.28-24-gf2611b7c4f`) has **successfully uncovered the core BLE architecture, GATT UUIDs, packet framing, and 93+ command opcodes**:

1. **BLE Stack:** Da Fit uses CRREPA's custom Java BLE SDK (`com.crrepa.ble` + `W4/Z4/p034c5/p071d5/p093f5/p148k5/p170m5`) directly over Android's native `BluetoothAdapter` / `BluetoothGatt` APIs. `com.realsil.sdk` is only bundled for Realtek DFU/OTA, not normal communication.
2. **Device Discovery:** Advertisements carry `0xEA 0xFE` (`0xFEEA`) in AD Type `0x16` (Service Data), encoding `firmwareType`, `McuPlatform` (1–8), `chipId`, and `function` bitmask.
3. **GATT Transport:** Primary service is `feea` (mandatory: `fee1` Notify, `fee2` Write, `fee3` Notify; optional: `fee5`–`feea`), alongside standard `180a` (Device Info), `180f` (Battery), `180d` (Heart Rate), and `3802`/`4a02`. Notifications are enabled sequentially via CCCD `0x2902`.
4. **Packet Protocol (`M4.C2696q`):** `[0xFE, 0xEA, 0x10|0x20+(len>>8), len&0xFF, opcode, ...payload]`, chunked by `p093f5.g` into `chunkSize` (default 20, or `(min(mtu, 250|400) - 3) & ~3`) bytes per GATT write.
5. **Gap Identified (`INV-001`):** `S4.e` (`CRPBleDevice`), `BandConnectService`, and `connect.j` are present in `base.apk` (`classes8.dex`) but missing from the `03_try/sources/` JADX export.
