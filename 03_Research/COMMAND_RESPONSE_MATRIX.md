# Command-Response Matrix (`COMMAND_RESPONSE_MATRIX.md`)

All entries below are **source-confirmed** (`M4.*`, `p170m5.b`, `f5.b`, `Y4.*`). **Physical FireBoltt 039 validation via HCI capture is still pending.**

| Feature | Opcode (TX) | Payload & Byte Order | Write Char | RX Char | Response Parser | Protocol Version / Notes | Confidence |
|---|---|---|---|---|---|---|---|
| **Device Info** | `0x15`/`0x25` / GATT | `CRPFunctionInfo` / `180A` (`2A24`,`2A28`,`2A29`) | `FEE2` / Read | `FEE3` / Read | `Y4.E`, `Y4.O` | Standard `FEEA` + `180A` | **CONFIRMED** |
| **Time Sync** | `0x31` (`49`) | `unixSec_GMT8_BE(4B), 0x08(1B)` | `FEE2` | `FEE3` | `f5.b.g()` | `M4.C0.b()` | **CONFIRMED** |
| **Timezone Offset** | `0xBB` (`-69`) | `0x07, 0x00, offsetSec_LE(4B)` | `FEE2` | `FEE3` | `f5.b.g()` | `M4.C0.c()` | **CONFIRMED** |
| **Battery** | GATT Read/Notify | `uint8` percent (`0..100`) | — | `2A19` | `f5.b.s()` -> `g5.c` | SIG `180F` | **CONFIRMED** |
| **Steps (Live)** | — | `3B` LE per field (`steps, cal, dist`) | — | `FEE1` | `f5.b.D1()` -> `Y4.S.b()` | Streamed on `FEE1` | **CONFIRMED** |
| **Steps (Query/Hist)** | `0x32`, `0x33`, `0xBC` | None / `day(1B)` / `[1, day]` | `FEE2` | `FEE3` | `Y4.S` (`3B`/`4B` LE) | `M4.C2678c0`, `M4.o0` | **CONFIRMED** |
| **Heart Rate** | `0x34`–`0x36`, `0x68`, `0x6D`, `0xB9` | Subcommand bytes | `FEE2` | `2A37` / `FEE3` | `f5.b.a()`, `Y4.C2765k`, `cmd.parser.b` | Hybrid `180D` + `FEEA` | **CONFIRMED** |
| **SpO2** | `0xB9` / `0xBC` | Subcommand bytes | `FEE2` | `FEE3` | `CRPBloodOxygenInfo` | Watch capability gated | **PROBABLE** |
| **Sleep** | `0x33`, `0xBC` | `day(1B)` / `[1, day]` | `FEE2` | `FEE3` | `Y4.H` (`CRPSleepInfo`), `Y4.P` | `Y4.H` infers REM | **CONFIRMED** |
| **Notifications** | `0x44`, `0x47`, `0xBB` | `0x44`: `type, UTF-8`; `0x47`: `type, tLen, cLenLE, ...` | `FEE2` | `FEE3` | `p104g5.f` | `M4.C2686g0`, `M4.C2701w` | **CONFIRMED** |
| **Watch Settings** | `0x17`/`0x27`, `0x3B`–`0x3F`, `0xB8`, `0xB9` | Subcommand bytes | `FEE2` | `FEE3` | `Y4.L`, `Y4.C2775v` | `M4.C0`, `M4.y0`, `M4.Q`, `M4.p0` | **CONFIRMED** |
| **Watch Face** | `0x38`, `0x39`, `0x60`, `0xB4`, `0xB7` | `rgb565BE`, `md5(32B)`, file chunks + CRC16 | `FEE2`/`FEE5`/`FEE6` | `FEE3` | `Y4.C2756b`, `Y4.C2755a` | Do NOT test unverified | **CONFIRMED** |
