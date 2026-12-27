# Data Models (`DATA_MODELS.md`)

Key verified binary-to-model mappings from `Y4.*` and `com.crrepa.ble.scan`:

1. **`CRPScanRecordInfo` (`CRPScanRecordParser.java`):**
   - `firmwareType`: 3-byte ASCII at service data `[2..4]`
   - `platform`: `McuPlatform` enum from byte `[5]` (`1`=Nordic .. `8`=Hisilicon)
   - `chipId`: byte `[6]`
   - `function`: uint16 LE at `[7..8]`
2. **`CRPStepInfo` (`Y4.S.java`):**
   - 4-byte-per-field format (`bArr.length % 4 == 0`): `steps` (LE32), `distance` (`LE32 / 10000`), `calories` (`LE32 / 100`), optional `time` (LE32).
   - 3-byte-per-field format (`bArr.length % 3 == 0`): `steps`, `calories`, `distance`, optional `time` (24-bit LE).
3. **`CRPDeviceInfo` (`Y4.E.java`):**
   - `firmwareType` (3B ASCII `[1..3]`), `platform` (`[4]`), `chipId` (`[5]`), `function` (`[6..]` LE16/uint8).
4. **`CRPAlarmInfo` (`M4.C2702x.java`):**
   - `id(1B)`, `enable(1B)`, `mode(1B: 0=once, 1=daily/127, 2=weekly)`, `hour(1B)`, `minute(1B)`, `dateBE(2B: ((Y-2015)<<12)+(M<<8)+D)`, `repeatMask(1B)`.
5. **`CRPSleepInfo` (`Y4.H.java`):**
   - List of `DetailBean` (`type`: `1`=light, `2`=deep, `3`=REM inferred by `Y4.H.a()`, `startTime`, `endTime`, `totalTime`).
