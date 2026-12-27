# ATT Handle Mapping (`ATT_HANDLE_MAPPING.md`)

**Status:** **BLOCKED** (no `btsnoop_hci.log` capture available to extract ATT attribute handles).

Physical GATT services and characteristics were observed via nRF Connect (see [UUID_CATALOG.md](file:///D:/SmartwatchProject/03_Research/UUID_CATALOG.md)), but ATT declaration handles, value handles, and CCCD handles (`0x2902`) are connection-specific and require GATT discovery records from an HCI capture.

| Service UUID | Service Handle Range | Characteristic UUID | Decl Handle | Value Handle | CCCD Handle | Properties (Physical) | Source Packets |
|---|---|---|---|---|---|---|---|
| `0000FEEA-...` | *Pending HCI* | `FEE1` | *Pending* | *Pending* | *Pending* | `NOTIFY, READ` | *Pending* |
| `0000FEEA-...` | *Pending HCI* | `FEE2` | *Pending* | *Pending* | N/A | `WRITE_WITHOUT_RESPONSE` | *Pending* |
| `0000FEEA-...` | *Pending HCI* | `FEE3` | *Pending* | *Pending* | *Pending* | `NOTIFY` | *Pending* |
| `0000FEEA-...` | *Pending HCI* | `FEE4` | *Pending* | *Pending* | N/A | `READ` | *Pending* |
| `0000FEEA-...` | *Pending HCI* | `FEE5` | *Pending* | *Pending* | N/A | `WRITE_WITHOUT_RESPONSE` | *Pending* |
| `0000FEEA-...` | *Pending HCI* | `FEE6` | *Pending* | *Pending* | N/A | `WRITE_WITHOUT_RESPONSE` | *Pending* |
| `0000180F-...` | *Pending HCI* | `2A19` | *Pending* | *Pending* | *Pending* | `NOTIFY, READ` | *Pending* |
| `0000180D-...` | *Pending HCI* | `2A37` | *Pending* | *Pending* | *Pending* | `NOTIFY` | *Pending* |
| `0000180A-...` | *Pending HCI* | `2A28`, `2A29` | *Pending* | *Pending* | N/A | `READ` | *Pending* |
