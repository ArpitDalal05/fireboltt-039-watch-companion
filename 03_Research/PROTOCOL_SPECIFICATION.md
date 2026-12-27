# Protocol Specification (`PROTOCOL_SPECIFICATION.md`)

**Protocol Family:** CRREPA / MoYoung (`MOYOUNG`, `MOYOUNG-V2`, `MOYOUNG-V3`)

---

## 1. Packet Framing (`M4.C2696q.a`)

- **Finding ID:** `PROT-001`
- **Source:** `M4\C2696q.java` (`C2696q.a(int cmd, byte[] payload)`), lines 12–30.
- **Confidence:** **CONFIRMED**

Every standard command sent over `fee2` (and related `feea` characteristics) uses the following 5-byte header + variable payload:

| Offset | Size | Value / Formula | Meaning |
|---|---|---|---|
| `0` | 1 | `0xFE` (`(byte) -2`) | Start-of-frame magic byte 1 |
| `1` | 1 | `0xEA` (`G4.a.f4423G`, `(byte) -22`) | Start-of-frame magic byte 2 |
| `2` | 1 | `0x10` if `chunkSize == 20`; else `0x20 + (totalLen >> 8)` | Protocol/MTU mode & high length bits |
| `3` | 1 | `(byte) totalLen` (`payload.length + 5`) | Total packet length (low 8 bits) |
| `4` | 1 | `(byte) cmd` | Command Opcode (`0x00`–`0xFF`) |
| `5..N` | `L` | `payload[0..L-1]` | Command payload (0 or more bytes) |

- **Checksum:** None in the `C2696q.a` transport header! (File/watchface transfers via `com.crrepa.n0.d` / `p181n5.a` use CRC-16 CCITT `0x1021` table in `com.crrepa.s.e.d()` at the file-transfer layer).
- **Fragmentation / Reassembly (`p093f5.g.k()`):**
  - `p093f5.g.k()` splits `bArr` into chunks of `p071d5.b.c()` bytes (default `20`, or `(min(mtu, 250|400) - 3)` aligned down to multiple of 4).
  - Each chunk is written sequentially via `BluetoothGatt.writeCharacteristic()`, waiting for `onCharacteristicWrite()` before sending the next chunk.
  - **Write Type:** `WRITE_TYPE_NO_RESPONSE` (`1`) when `CRPProtocolVersion == V1` or `fastWrite == true`; `WRITE_TYPE_DEFAULT` (`2`) otherwise.

---

## 2. Protocol Versions (`Y4.B` & `p071d5.b`)

- **Finding ID:** `PROT-002`
- **Source:** `Y4\B.java:10-24`, `p071d5\b.java:41-55`.
- **Confidence:** **CONFIRMED**

The watch reports a protocol version string (`"MOYOUNG"`, `"MOYOUNG-V2"`, or `"MOYOUNG-V3"`), mapped by `Y4.B.a()` to `CRPProtocolVersion.V1`, `V2`, or `V3`.

---

## 3. Data Encoding Conventions (`com.crrepa.ble.util.ByteUtils`)

- **Multi-byte integers:** Mixed!
  - `ByteUtils.smallBytes2Int` / `twoBytes2int(hi, lo)` / `fourBytes2long`: **Little-endian** (used in `CRPStepInfo`, `CRPSupportAppInfo`, `CRPDeviceInfo`, `CRPJieliWatchFaceConfigInfo`).
  - `ByteUtils.int2twoBytesOfBig` / `long2fourBytesOfBig`: **Big-endian** (used in `C2702x` alarm date, `C2689j` RGB565 text color, `C2693n` PM2.5, `V.java` step goal `0x16`).
- **Strings:** UTF-8 (`StandardCharsets.UTF_8`), with `unicodebigunmarked` (UTF-16BE) used for city names in legacy weather (`M4.C2693n.b`, `0x43`).
- **Color:** 16-bit RGB565 (`RGBUtils.rgb565`) for watch-face text color.

---

## 4. Incoming Notification Routing (`f5.b.a` in `classes9.dex`)

- **Finding ID:** `PROT-003`
- **Source:** `S4.f.onCharacteristicChanged` -> `f5.b.a(BluetoothGattCharacteristic)` (`classes9.dex`).
- **Confidence:** **CONFIRMED**
  - `"fee1"` -> `f5.b.D1(byte[])`
  - `"2a37"` (Heart Rate Measurement) -> `f5.b.a(byte[])`
  - `"fee7"` / `"fee8"` -> `f5.b.j0(byte[])`
  - `"2a19"` (Battery Level) -> `f5.b.s(byte[])`
  - `"4a02"` -> `CRPOfflineVoiceListener.onCertification(byte[])`
  - `"fee9"` -> `f5.b.x0(byte[])`
  - **Default (including `"fee3"` on FireBoltt 039)** -> `f5.b.c2(byte[])` -> `f5.b.g()` (main CRREPA response parser/dispatcher).

## 5. FireBoltt 039 Write-Type Observation
- On FireBoltt 039, `FEE2`, `FEE5`, and `FEE6` advertise **`WRITE WITHOUT RESPONSE`** (`0x04`). This aligns with `p093f5.g.k()` setting `WRITE_TYPE_NO_RESPONSE` (`1`) when `CRPProtocolVersion == V1` or `fastWrite == true`. Actual `CRPProtocolVersion` (`V1`/`V2`/`V3`) and `FEE2` vs `FEE5`/`FEE6` usage on FireBoltt 039 remain to be confirmed via HCI snoop log.
