# Protocol Evidence Register (`PROTOCOL_EVIDENCE_REGISTER.md`)

Classifications: **SOURCE-CONFIRMED**, **PHYSICALLY-OBSERVED**, **CROSS-VALIDATED**, **PROBABLE**, **UNVERIFIED**, **CONTRADICTED**.

| ID | Finding | Source / Physical Evidence | Classification |
|---|---|---|---|
| `EV-01` | FireBoltt 039 (`F9:F8:61:F3:0A:C1`) `0xFEEA` adv `42 46 57 04 01 00 95` -> `BFW`, `PLATFORM_GOODIX` (4), `chipId=1`, `func=0x9500` | nRF Connect adv + `CRPScanRecordParser.java:28-81` + `CRPMcuPlatform.java` | **CROSS-VALIDATED** |
| `EV-02` | `FEEA` service with `FEE1` (Notify/Read), `FEE2` (WriteNoResp), `FEE3` (Notify), `FEE5`/`FEE6` (WriteNoResp) | nRF Connect GATT + `p170m5/b.java:48-192` | **CROSS-VALIDATED** |
| `EV-03` | `FEE4` and `FEE7` (`FEC7`–`FEA2`) exist physically on FireBoltt 039, unused by Da Fit's `FEEA` pipeline | nRF Connect GATT + absent in `p170m5/b.java` & `f5.b.a` (`classes9.dex`) | **CROSS-VALIDATED** |
| `EV-04` | `p093f5.h` enables `0x2902` CCCDs sequentially on `onDescriptorWrite` | `p093f5/h.java:16-69` + `S4.f.onDescriptorWrite` (`classes9.dex`) | **SOURCE-CONFIRMED** |
| `EV-05` | Outgoing framing `FE EA [10\|20+(len>>8)] [len] [cmd] [payload]` & MTU chunking `(min(mtu, 250\|400)-3)&~3` | `M4/C2696q.java:12-30`, `p071d5/b.java:87-94`, `p093f5/g.java:294-354` | **SOURCE-CONFIRMED** |
| `EV-06` | Incoming `f5.b.a` routes `FEE1`->`D1` (`Y4.S.b`), `2A19`->`s`, `2A37`->`a`, `FEE3`->`c2`->`g` | `f5.b` DEX disassembly (`classes9.dex`) | **SOURCE-CONFIRMED** |
| `EV-07` | `CRPProtocolVersion` (`V1`/`V2`/`V3`) set at runtime via `f5.f.d` -> `J4.i.a` -> `Y4.B.a` (`"MOYOUNG*"`) | `Y4/B.java:10-24`, `J4/i.java:37-45`, `f5.f.d` (`classes9.dex`:3093459) | **SOURCE-CONFIRMED** |
| `EV-08` | Time sync `0x31` (`M4.C0.b`), timezone `0xBB` (`M4.C0.c`), steps `0x32`/`0x33`/`0xBC`, alarms `0x11`/`0x21`, weather `0x42`/`0x43`/`0xB5` | `M4/*.java` + `Y4/*.java` | **SOURCE-CONFIRMED** |
| `EV-09` | Live FireBoltt 039 MTU, `CRPProtocolVersion`, ATT handles, and `FEE2`/`FEE3`/`FEE1` runtime payloads | No `btsnoop_hci.log` available | **UNVERIFIED** |
