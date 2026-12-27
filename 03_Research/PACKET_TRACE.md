# Packet Trace (`PACKET_TRACE.md`)

**Status:** **BLOCKED** — No `btsnoop_hci.log` capture is available. No live `FEE2` outgoing frames, `FEE3` incoming frames, or `FEE1` notifications have been captured from FireBoltt 039 yet.

## Framing Checks Pending Live Capture
1. Consistent `FE EA` prefix on `FEE2`/`FEE3`: *Source-confirmed (`M4.C2696q.a`, `f5.b.c2`), live capture pending.*
2. Byte 2 & Byte 3 length encoding (`0x10` vs `0x20`/`0x21`): *Source-confirmed (`f5.b.a(BB)I`), live capture pending.*
3. Byte 4 opcode & payload boundary: *Source-confirmed (`f5.b.g()`), live capture pending.*
4. Multi-write / multi-notification fragmentation: *Supported in `PACKET_DECODER.py`, live capture pending.*
