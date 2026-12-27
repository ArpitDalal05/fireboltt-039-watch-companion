# Protocol Version Validation (`PROTOCOL_VERSION_VALIDATION.md`)

**Conclusion:** **Source selection logic found, runtime version not observed.**

## Source-Confirmed Version Selection Logic
1. **Enum (`CRPProtocolVersion.java:5-9`):** `V1`, `V2`, `V3`.
2. **String-to-Enum Mapping (`Y4.B.java:10-24`, `classes9.dex`):**
   - `"MOYOUNG-V2"` -> `CRPProtocolVersion.V2`
   - `"MOYOUNG-V3"` -> `CRPProtocolVersion.V3`
   - `"MOYOUNG"` (or any other string) -> `CRPProtocolVersion.V1`
3. **Runtime Assignment (`classes9.dex`):**
   - `f5.f.d([B)V` (lines `3093459–3093464`) converts a read characteristic byte array to `String` and invokes `J4.i.a(String)`.
   - `J4.i.a(String)` (`J4/i.java:37-45`) invokes `Y4.B.a(str)` and passes the resulting `CRPProtocolVersion` to `J4.c` -> `d5.b.a(CRPProtocolVersion)`.
4. **Effect on Transport (`p093f5.g.k()`, `g.java:316`):**
   - If `d5.b.g()` (`V1`), forces `WRITE_TYPE_NO_RESPONSE` (`1`).

## Physical Correlation
- FireBoltt 039 advertises `BFW`, `McuPlatform = 4`, `chipId = 1`, `function = 0x9500`, and `FEE2`/`FEE5`/`FEE6` with `WRITE_WITHOUT_RESPONSE`. However, `CRPProtocolVersion` is determined at runtime from the watch's response string (`"MOYOUNG*"`), which has **not** yet been observed in an HCI capture or `2A29` read.
