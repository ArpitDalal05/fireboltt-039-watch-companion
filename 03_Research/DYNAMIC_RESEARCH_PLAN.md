# Dynamic Research Plan (`DYNAMIC_RESEARCH_PLAN.md`)

Because static analysis cannot confirm which exact `McuPlatform`, `CRPProtocolVersion` (`V1`/`V2`/`V3`), and optional characteristics (`fee5`–`feea`, `4a02`) your physical smartwatch uses, follow this **passive, non-destructive** validation plan:

1. **Passive Advertisement Observation (nRF Connect) — COMPLETED for FireBoltt 039 (`F9:F8:61:F3:0A:C1`):**
   - Verified `0xFEEA` service data `42 46 57 04 01 00 95` -> `firmwareType="BFW"`, `McuPlatform=4` (`PLATFORM_GOODIX`), `chipId=1`, `function=0x9500`.
2. **GATT Service Discovery (nRF Connect) — COMPLETED for FireBoltt 039:**
   - Confirmed `FEEA` (`FEE1`–`FEE6`), `180A`, `180F` (`2A19`), `180D` (`2A37`), `181C`, and `FEE7` (`FEC7`–`FEA2`, unused by Da Fit).
   - **Next:** Read `2A28` (Software Revision), `2A29` (Manufacturer), and `2A19` (Battery) passively in nRF Connect.
3. **Android Bluetooth HCI Snoop Log + Wireshark:**
   - Enable *Bluetooth HCI snoop log* in Android Developer Options.
   - Perform normal pairing and sync in Da Fit (time sync, steps, HR, weather, one notification).
   - Pull `btsnoop_hci.log` via `adb bugreport` and filter in Wireshark (`btatt`) to confirm:
     - Exact handshake sequence right after `0x2902` CCCD writes.
     - Exact `MOYOUNG` / `MOYOUNG-V2` / `MOYOUNG-V3` string and negotiated MTU.
     - Exact `onCharacteristicChanged` response opcodes on `fee3`/`fee1` for your watch's firmware.

**Safety Rules:** Do NOT send arbitrary writes, do NOT initiate OTA/DFU, and do NOT modify/bypass pairing controls.
