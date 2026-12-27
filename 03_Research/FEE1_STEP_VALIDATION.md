# FEE1 Step Validation (`FEE1_STEP_VALIDATION.md`)

**Status:** **NOT TESTED / BLOCKED** (no live `FEE1` notification payloads captured from FireBoltt 039).

## Source-Confirmed Behavior
- `f5.b.a(BluetoothGattCharacteristic)` (`classes9.dex`) routes `"fee1"` notifications to `f5.b.D1(byte[])`.
- `f5.b.D1(byte[])` (`classes9.dex`) calls `Y4.S.b(byte[])` (`Y4/S.java:32-50`), which expects `bArr.length % 3 == 0` and parses 3-byte Little-Endian fields (`steps`, `calories`, `distance`, optional `time`) into `CRPStepInfo`.

## How to Trigger Naturally During Capture
During `btsnoop_hci.log` capture, connect Da Fit normally to FireBoltt 039, walk 10–20 steps or pull-to-refresh the Today Steps card on the Da Fit home screen, and inspect `ATT Handle Value Notification` packets on `FEE1`'s value handle.
