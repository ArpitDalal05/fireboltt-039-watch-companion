# HCI Capture Guide (`HCI_CAPTURE_GUIDE.md`)

## 1. Collecting `btsnoop_hci.log` from Da Fit + FireBoltt 039
1. Enable **Developer Options** -> **Enable Bluetooth HCI snoop log** on your Android phone.
2. Toggle Bluetooth **OFF** and **ON** to start a clean capture.
3. Open **Da Fit**, connect to **FireBoltt 039 (`F9:F8:61:F3:0A:C1`)**, and wait ~15 seconds for initial sync (time, battery, steps, HR).
4. Trigger one step/HR refresh and one test phone notification.
5. Pull the log via ADB:
   ```powershell
   adb bugreport D:\SmartwatchProject\bugreport.zip
   ```
   Extract `FS/data/misc/bluetooth/logs/btsnoop_hci.log` (or `btsnoop_hci.cfa`).

## 2. Wireshark Analysis Procedure
1. Open `btsnoop_hci.log` in **Wireshark**.
2. Filter to ATT traffic:
   ```
   btatt
   ```
3. Inspect each operation:
   - **Connection Establishment:** `HCI_LE_Connection_Complete` (verify peer `F9:F8:61:F3:0A:C1`).
   - **MTU Exchange:** `btatt.opcode == 0x02 || btatt.opcode == 0x03` (record negotiated ATT MTU).
   - **CCCD Configuration:** `btatt.opcode == 0x12` with value `01 00` (record handles for `FEE3`, `FEE1`, `2A37`).
   - **ATT Write Request / Command:** `btatt.opcode == 0x12 || btatt.opcode == 0x52` (TX to `FEE2`/`FEE5`/`FEE6`).
   - **ATT Handle Value Notification / Indication:** `btatt.opcode == 0x1b || btatt.opcode == 0x1d` (RX from `FEE3`/`FEE1`/`2A19`/`2A37`).
4. Export ATT packets as JSON (`File -> Export Packet Dissections -> As JSON...`) and run `PACKET_DECODER.py` to reassemble fragmented `0xFE 0xEA` frames.
