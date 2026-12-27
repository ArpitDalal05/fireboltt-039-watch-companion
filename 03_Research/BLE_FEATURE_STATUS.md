# BLE Feature Status (`BLE_FEATURE_STATUS.md`)

| Feature | Implementation Status | Verification Level | Notes |
|---|---|---|---|
| **Runtime BT Permissions** | Implemented | Build-verified | API 31+ & legacy |
| **BLE Scan & `0xFEEA` Adv Parser** | Implemented | Unit-tested (`MtuAndAdvertTest`) | Decodes `BFW`, `GOODIX` (4), `chipId`, LE `functionMask` |
| **GATT Discovery & `0x2902` CCCDs** | Implemented | Build-verified | Sequential CCCD enablement, no hardcoded handles |
| **MTU Negotiation & Chunking** | Implemented | Unit-tested (`MtuAndAdvertTest`) | `(min(mtu, 250) - 3) & ~3`, fallback `20` |
| **Battery (`180F` / `2A19`)** | Implemented | Unit-tested (`StandardBleParsersTest`) | Initial read + notify + Room persistence |
| **Heart Rate (`180D` / `2A37`)** | Implemented | Unit-tested (`StandardBleParsersTest`) | 8-bit/16-bit, contact, energy, RR + Room persistence |
| **Device Info (`180A`)** | Implemented | Build-verified | Sequential reads (`2A29`, `2A24`, `2A28`, `2A27`, `2A25`) |
| **CRREPA Frame Codec & Reassembly** | Implemented | Unit-tested (`CrrepaProtocolAndReassemblerTest`) | Short `0x10`, extended `0x21`, split, multi-frame, error preservation |
| **Controlled Command Engine** | Implemented | Unit-tested (`CrrepaProtocolAndReassemblerTest`) | Explicitly blocks unvalidated proprietary commands |
| **Steps / Sleep / Weather / Notifs** | Awaiting HCI Capture | Source-confirmed only | Disabled until live `btsnoop_hci.log` validates opcodes |
