# Outgoing Packet Pipeline (`OUTGOING_PACKET_PIPELINE.md`)

**Source Evidence:** `M4.C2696q`, `p071d5.b`, `p148k5.c`, `p148k5.a`, `p093f5.g`, `p170m5.b`.

---

## 1. Packet Construction (`M4.C2696q.a`)
```
[0] = 0xFE
[1] = 0xEA
[2] = (chunkSize == 20) ? 0x10 : (totalLen > 255 ? 0x20 + (totalLen >> 8) : 0x20)
[3] = totalLen & 0xFF        // totalLen = payload.length + 5
[4] = opcode & 0xFF
[5..] = payload
```

## 2. Write Characteristic Selection (`p093f5.g.g()`)

| `f5.g.f77177d` Flag | `p170m5.b` Getter | Characteristic UUID | FireBoltt 039 Status |
|---|---|---|---|
| `1` | `bVarB.l()` | `FEE5` | Present (`WRITE_WITHOUT_RESPONSE`) |
| `2` | `bVarB.k()` | `FEE6` | Present (`WRITE_WITHOUT_RESPONSE`) |
| `3` | `bVarB.m()` | `4A02` | Not present on FireBoltt 039 |
| `4` | `bVarB.f()` | `FEEA` / `FEE9` | Not present on FireBoltt 039 |
| **Default (all others)** | `bVarB.n()` | **`FEE2`** | **Present (`WRITE_WITHOUT_RESPONSE`)** |

## 3. MTU Chunking, Write Type & Queue (`p071d5.b`, `p148k5.c`, `p093f5.g.k()`)
- **Chunk Size (`p071d5.b.k()`):** `(min(mtu, cap) - 3)` rounded down to multiple of `4` (`cap = 250` normal, `400` fast; default `20`).
- **Write Type (`p093f5.g.k()`):** `WRITE_TYPE_NO_RESPONSE` (`1`) when `CRPProtocolVersion == V1` or `fastWrite == true`; `WRITE_TYPE_DEFAULT` (`2`) otherwise.
- **Serialization & Flow Control:**
  - `p148k5.c` maintains a FIFO `ArrayDeque<k5.a>` with a `5000 ms` timeout (`f81949v = 5000`).
  - `p093f5.g.k()` writes one `chunkSize`-byte slice per `BluetoothGatt.writeCharacteristic()` call, tracks pending writes in `ArrayDeque<b>` by `(gatt, writeId)`, and sends the next chunk only on `onCharacteristicWrite(gatt, char, status)`.
  - Post-write inter-command delay (`p093f5.g.c()`): `0 ms` (cmds 1,2), `50 ms` (cmds 4,103), `300 ms` (cmds 17,18,52–55,59,60), `500 ms` (cmd 51), `120 ms` (default).
