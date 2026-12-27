# MTU Validation (`MTU_VALIDATION.md`)

**Status:** **BLOCKED** (no `btsnoop_hci.log` containing `ATT Exchange MTU Request/Response` is available).

## Source-Derived Expectation (Not Yet Hardware-Validated)
- **`p071d5.b` (`03_try/sources/p071d5/b.java:63-114`):**
  - Default MTU: `23` (effective max ATT value length = `20`).
  - Cap: `250` (normal) or `400` (fast).
  - Chunk size formula: `(min(mtu, cap) - 3) & ~3` (rounded down to multiple of 4).
- **Physical Capture Fields Pending:**
  - Client MTU request: *Unavailable*
  - Server MTU response: *Unavailable*
  - Effective ATT MTU (`negotiated - 3`): *Unavailable*
  - Observed `FEE2` write chunk lengths: *Unavailable*
