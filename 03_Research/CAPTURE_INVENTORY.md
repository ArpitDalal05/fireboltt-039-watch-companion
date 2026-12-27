# Capture Inventory (`CAPTURE_INVENTORY.md`)

| Field | Value |
|---|---|
| **Capture File Name** | *None found* (`btsnoop_hci.log`, `.cfa`, `.pcap`, `.pcapng`, `bugreport*.zip` absent from `D:\SmartwatchProject\`) |
| **Capture Source** | N/A (no Android device attached via `adb devices`; `tshark`/`wireshark` not installed in PATH) |
| **File Size** | N/A |
| **Capture Time Range** | N/A |
| **Relevant Bluetooth Connection** | Target: **FireBoltt 039** (`F9:F8:61:F3:0A:C1`) |
| **Missing Information** | Live `btsnoop_hci.log` containing LE connection establishment, GATT discovery, MTU exchange, `0x2902` CCCD writes, and normal Da Fit sync traffic |
| **Capture Quality Assessment** | **UNAVAILABLE** |
| **Can Live Analysis Proceed?** | **NO — BLOCKED** until user provides a `btsnoop_hci.log` (or exported `btatt` JSON) from a normal Da Fit sync |

## Required Capture Procedure
Follow [HCI_CAPTURE_GUIDE.md](file:///D:/SmartwatchProject/03_Research/HCI_CAPTURE_GUIDE.md) to capture a clean `btsnoop_hci.log` via Android Developer Options + `adb bugreport`, without triggering OTA/DFU or factory reset.
