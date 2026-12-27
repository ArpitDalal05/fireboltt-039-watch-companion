# Command Catalog (`COMMAND_CATALOG.md`)

Extracted from `M4\*` (`415` `C2696q.a()` calls across `93+` opcodes). All opcodes are wrapped in `FE EA [10|20] [len] [opcode] [payload...]`.

---

## 1. Confirmed Commands (App -> Watch)

| Command Name | Opcode | Payload Layout | Length | Encoding | Source | Confidence |
|---|---|---|---|---|---|---|
| Set Alarm (Legacy) | `0x11` | `id(1), enable(1), mode(1), hour(1), min(1), dateBE(2), repeat(1)` | 8 B | Big-endian date `((Y-2015)<<12)+(M<<8)+D` | `M4.C2702x.b()` (`:39`) | **CONFIRMED** |
| Query Alarms (Legacy) | `0x21` | None | 0 B | — | `M4.C2702x.a()` (`:35`) | **CONFIRMED** |
| Set User Info | `0x12` | `height(1), weight(1), age(1), gender(1)` | 4 B | uint8 | `M4.C2677c` (`:14`) | **CONFIRMED** |
| Set Step Goal (Legacy) | `0x16` | `goal(4)` | 4 B | Big-endian uint32 | `M4.V` (`:9`) | **CONFIRMED** |
| Query Step Goal (Legacy) | `0x26` | None | 0 B | — | `M4.V` (`:13`) | **CONFIRMED** |
| Set Watch Face Layout | `0x38` | `pos(1), top(1), bottom(1), rgb565BE(2), md5(32)` | 37 B | Big-endian RGB565 + ASCII hex | `M4.C2689j.a()` (`:32`) | **CONFIRMED** |
| Query Watch Face Layout | `0x39` | None | 0 B | — | `M4.C2689j.a()` (`:36`) | **CONFIRMED** |
| Query Steps (Today) | `0x32` | None | 0 B | — | `M4.C2678c0.b()` (`:37`) | **CONFIRMED** |
| Query History Steps | `0x33` | `day(1)` (`0..2` or `3`/`4`) | 1 B | uint8 | `M4.C2678c0.a()`, `M4.o0.a()` | **CONFIRMED** |
| Query Heart Rate / Health | `0x34` / `0x35` / `0x36` | `sub(1)` | 1 B | uint8 | `M4.n0` (`:36,44,48`) | **CONFIRMED** |
| Query Future Weather | `0x42` | `7 x [weatherId(1), lowTemp(1), highTemp(1)]` | 21 B | int8/uint8 | `M4.C2693n.a()` (`:51`) | **CONFIRMED** |
| Set Today Weather (Legacy) | `0x43` | `hasPm25(1), weatherId(1), temp(1), [pm25BE(2)], lunar/festival, city(UTF-16BE)` | Var | UTF-16BE city | `M4.C2693n.b()` (`:97`) | **CONFIRMED** |
| Send Notification / Caller | `0x44` | `type(1), text(UTF-8, max 120B)` (or `-1` to clear) | Var | UTF-8 | `M4.C2686g0.a()` (`:25,45`) | **CONFIRMED** |
| Send Custom Notification | `0x47` | `msgType(1), titleLen(1), contentLenLE(2), title(UTF-8), content(UTF-8)` | Var | LE uint16 + UTF-8 | `M4.C2701w.a()` (`:176`) | **CONFIRMED** |
| Set Today Weather (New) | `0xB5` (`-75`) | `0x00, weatherId(1), temp(1), pm25LE(2), srH, srM, ssH, ssM, city(UTF-8, max 25B)` | Var | LE uint16 + UTF-8 | `M4.C2693n.a()` (`:116`) | **CONFIRMED** |
| Extended Settings / Sync | `0xB9` (`-71`) | Subcommands: `0x01` (HR/display), `0x05` (Alarms), `0x0A` (History), `0x11` (HR), `0x14`, `0x1A` | Var | Subcommand-tagged | `M4.C2702x`, `M4.s0`, `M4.C2682e0` | **CONFIRMED** |
| Extended Features / Chat | `0xBB` (`-69`) | Subcommands: `0x16`, `0x22` (Custom Msg), etc. | Var | Subcommand-tagged | `M4.C2701w`, `M4.A`, etc. | **CONFIRMED** |
| History Data Query | `0xBC` (`-68`) | `[0x01, day]` or `[0x01, 0x01, day]` or `[0x00, 0/1/2]` | 2–3 B | uint8 | `M4.C2678c0`, `M4.Z` | **CONFIRMED** |
| File / WatchFace Transfer | `0x60` (`96`) / `0xB7` (`-73`) | File transfer control & abort (`[0x05]`) | Var | CRC-16 CCITT | `p181n5.a`, `com.crrepa.n0.d` | **CONFIRMED** |
| Unbind / Remove Bond | `0xF8` (`-8`) / `0xFB` (`-5`) | None | 0 B | — | `p093f5.g.a()` (`:462,466`) | **CONFIRMED** |

*(Full 93-opcode dump is saved in `03_Research/tools/opcodes_raw.json`.)*
