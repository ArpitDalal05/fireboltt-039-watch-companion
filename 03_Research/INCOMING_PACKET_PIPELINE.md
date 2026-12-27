# Incoming Packet Pipeline (`INCOMING_PACKET_PIPELINE.md`)

**Source Evidence:** `S4.f.onCharacteristicChanged` -> `f5.b.a(BluetoothGattCharacteristic)` (`classes9.dex`).

---

## 1. Characteristic UUID Routing (`f5.b.a(BluetoothGattCharacteristic)`)

`f5.b.a` converts `characteristic.getUuid().toString().toLowerCase()`, logs `"onCharacteristicChanged: <uuid>"` and `"onCharacteristicChanged: <hex>"`, and routes by UUID substring:

| UUID Match | Target Method | Behavior | Confidence |
|---|---|---|---|
| `"fee1"` | `f5.b.D1(byte[])` | Parses `Y4.S.b(byte[])` (`CRPStepInfo`, 3-byte LE) -> `CRPStepChangeListener.onStepChange()` | **CONFIRMED** |
| `"2a37"` | `f5.b.a(byte[])` | Standard Heart Rate Measurement parser -> `CRPHeartRateChangeListener` | **CONFIRMED** |
| `"fee7"` / `"fee8"` | `f5.b.j0(byte[])` | Secondary notification stream | **CONFIRMED** |
| `"2a19"` | `f5.b.s(byte[])` | `ByteUtils.byte2int(b[0])` -> `g5.c.a().a(percent)` (`CRPDeviceBatteryListener`) | **CONFIRMED** |
| `"4a02"` | Direct listener | `CRPOfflineVoiceListener.onCertification(byte[])` | **CONFIRMED** |
| `"fee9"` | `f5.b.x0(byte[])` | Extended / Hisilicon notification handler | **CONFIRMED** |
| **Default (incl. `"fee3"`)** | `f5.b.c2(byte[])` -> `f5.b.g()` | **Main CRREPA `0xFE 0xEA` packet reassembly & opcode dispatch** | **CONFIRMED** |

---

## 2. Fragment Reassembly & Header Validation (`f5.b.c2` & `f5.b.a(BB)I`)

`f5.b` maintains reassembly state: `a: boolean` (`isReassembling`), `b: int` (`expectedTotalLen`), `c: int` (`offset`), `d: byte[]` (`buffer`).

1. **Empty check:** `if (ByteUtils.isEmpty(value)) return false;`
2. **First fragment (`!isReassembling`):**
   - Requires `value.length >= 4` (else logs `"packet header is incomplete"`).
   - Validates `value[0] == 0xFE (-2)` and `value[1] == 0xEA (-22)` (else logs `"cmd format error!"`).
   - Computes `expectedTotalLen = f5.b.a(value[2], value[3])`:
     - If `value[2] == 0x10`: `expectedTotalLen = value[3] & 0xFF`
     - Else: `expectedTotalLen = ((value[2] & 0x01) << 8) | (value[3] & 0xFF)`
   - Requires `expectedTotalLen >= 5` (else logs `"invalid packet length: "` and resets via `f5.b.m()`).
   - Allocates `d = new byte[expectedTotalLen]`, copies `value` into `d[0..]`, sets `c = value.length`.
3. **Subsequent fragments (`isReassembling`):**
   - Appends `value` into `d[c..]` and increments `c += value.length`.
4. **Completion:**
   - While `c < b`: sets `isReassembling = true`, returns `false`.
   - When `c >= b`: sets `isReassembling = false`, returns `true` -> `S4.f` / `f5.b.a()` invokes **`f5.b.g()`**.

---

## 3. Opcode Extraction & Dispatch (`f5.b.g()`)

- Opcode is `d[4]`, payload is `d[5 .. expectedTotalLen - 1]`.
- `f5.b.g()` uses `packed-switch` / `sparse-switch` over `d[4]` to invoke `Y4.*` parsers (`Y4.S`, `Y4.H`, `Y4.P`, `Y4.E`, `Y4.O`, `Y4.b0`, `Y4.w`, `Y4.T`, `Y4.L`, `Y4.J`, `Y4.r`, etc.) and deliver results to registered `CRP*Listener` / `CRP*Callback` instances.
- Duplicate/unexpected packets without a registered listener are safely ignored (`if (listener != null)` guards throughout `f5.b`).
