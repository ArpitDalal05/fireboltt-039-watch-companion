# Unresolved Questions (`UNRESOLVED_QUESTIONS.md`)

1. **Missing Decompiled Classes (`INV-001`):**
   - `S4.e` (`CRPBleDevice` impl), `CRPBleConnection`, `BandConnectService`, and `com.crrepa.band.my.ble.band.connect.j` exist in `base.apk` (`classes8.dex`) but were not exported into `03_try/sources/`.
   - **Impact:** The exact `onCharacteristicChanged` -> `Y4.*` switch/dispatch table (mapping incoming `fee3` notification bytes to `Y4.S`, `Y4.H`, `Y4.E`, etc.) and the exact post-connect initialization sequence (e.g., time sync + protocol version query order) are not yet directly observed in Java source.
   - **Resolution:** Decompile `classes8.dex` with `jadx` CLI (or `baksmali`) OR capture one normal Da Fit connection in `btsnoop_hci.log`.
2. **Physical Watch Identity & Protocol Version:**
   - Which `McuPlatform` (`1`–`8`), `CRPProtocolVersion` (`V1`/`V2`/`V3`), and `function` flags your physical watch reports.
3. **Time Sync Command Opcode:**
   - Need to verify the exact `M4.*` class/opcode for `sendTime()` (likely inside `M4` or `S4.e`).
4. **Symbolic Opcode Constants:**
   - A few `C2696q.a(...)` calls use JADX-substituted constants (e.g., `PlaybackException.ERROR_CODE_SETUP_REQUIRED`, `p244t2.b.COMPENSATION_MIN_VALUE`); verify their exact byte values.
