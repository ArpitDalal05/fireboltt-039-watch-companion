# Protocol Traceability Table (`PROTOCOL_TRACEABILITY.md`)

**Packet Framing (`M4.C2696q.a`):** `[0xFE, 0xEA, 0x10 | (0x20 + (len >> 8)), len & 0xFF, opcode, ...payload]`
**Write Transport (`p093f5.g`):** Chunked to `p071d5.b.c()` bytes (default `20`, or `(min(mtu, 250|400) - 3) & ~3`).
**Protocol Version Selection (`Y4.B`):** Watch reports `"MOYOUNG"` (`V1`, `WRITE_TYPE_NO_RESPONSE`), `"MOYOUNG-V2"` (`V2`), or `"MOYOUNG-V3"` (`V3`).

---

## Command-to-Parser Traceability Matrix

| Feature | Command Builder (`M4.*`) | Opcode | Payload Serialization | Write Target | Response Parser (`Y4.*`) | Protocol Version / Preconditions | Confidence |
|---|---|---|---|---|---|---|---|
| **Time Sync** | `M4.C0.b()` | `0x31` (`49`) | `unixSec_GMT8_BE(4B), 0x08(1B)` | `fee2` | Watch ACK / `fee3` | Standard `feea` | **CONFIRMED** |
| **Timezone Offset** | `M4.C0.c()` | `0xBB` (`-69`) | `0x07, 0x00, offsetSec_LE(4B)` | `fee2` | — | V2/V3 timezone | **CONFIRMED** |
| **Time Format (12/24h)** | `M4.C0.a(int)` / `a()` | `0x17` / `0x27` | `format(1B)` / None | `fee2` | `M4.C0.a(byte[])` | Standard `feea` | **CONFIRMED** |
| **User Profile** | `M4.C2677c` | `0x12` (`18`) | `height, weight, age, gender` (4B) | `fee2` | — | Standard `feea` | **CONFIRMED** |
| **Step Goal (Legacy)** | `M4.V` | `0x16` / `0x26` | `goal_BE(4B)` / None | `fee2` | `Y4.C` (`CRPDailyGoalsInfo`) | Standard `feea` | **CONFIRMED** |
| **Steps (Today / History)** | `M4.C2678c0`, `M4.o0` | `0x32`, `0x33`, `0xBC` | None / `day(1B)` / `[1, day]` | `fee2` | `Y4.S` (`CRPStepInfo`, 3B/4B LE) | Standard `feea` | **CONFIRMED** |
| **Sleep History** | `M4.C2678c0`, `M4.o0` | `0x33`, `0xBC` | `day(1B)` / `[1, day]` | `fee2` | `Y4.H` (`CRPSleepInfo`), `Y4.P` (Nap) | `Y4.H` infers REM | **CONFIRMED** |
| **Heart Rate** | `M4.n0`, `M4.s0`, `M4.C2682e0` | `0x34`–`0x36`, `0x68`, `0x6D`, `0xB9` | Subcommand bytes | `fee2` | `Y4.C2765k`, `cmd.parser.b`, `2a37` | `180d`/`2a37` or `fee3` | **CONFIRMED** |
| **Alarms (Legacy & New)** | `M4.C2702x` | `0x11`, `0x21`, `0xB9` (`[5, ...]`) | `id, en, mode, H, M, dateBE(2B), rep` | `fee2` | `Y4.C2766l` (`CRPAlarmInfo`) | `0xB9` for extended alarms | **CONFIRMED** |
| **Weather (Today & Future)** | `M4.C2693n` | `0x42`, `0x43`, `0xB5` | `0x43`: UTF-16BE city; `0xB5`: UTF-8 + LE PM2.5 | `fee2` | — | `0xB5` for newer FW | **CONFIRMED** |
| **Notifications / Calls** | `M4.C2686g0`, `M4.C2701w` | `0x44`, `0x47`, `0xBB` (`[34, ...]`) | `0x44`: `type, UTF-8`; `0x47`: `type, tLen, cLenLE, ...` | `fee2` | `p104g5.f` | `0x47` for custom msgs | **CONFIRMED** |
| **Watch Face Layout** | `M4.C2689j`, `M4.r0` | `0x38`, `0x39`, `0xB4` | `pos, top, bot, rgb565BE(2B), md5(32B)` | `fee2` | `Y4.C2756b`, `Y4.C2755a` | Platform-dependent | **CONFIRMED** |
| **Watch Face / File Trans** | `p181n5.a`, `com.crrepa.n0.d` | `0x60`, `0xB7` | File chunks + CRC-16 CCITT (`0x1021`) | `fee2`/`fee5`/`fee6` | `com.crrepa.n0.g` | MTU / `fee5` | **CONFIRMED** |
| **Contacts** | `M4.C` | `0xF2` (`-14`) | Contact structs | `fee2` | `Y4.D` (`CRPContactConfigInfo`) | Watch-dependent | **CONFIRMED** |
| **Unbind / Clear Pairing** | `p093f5.g.a()` | `0xF8` (`-8`), `0xFB` (`-5`) | None | `fee2` | `CRPRemoveBondCallback` | On `onCharacteristicWrite` | **CONFIRMED** |
