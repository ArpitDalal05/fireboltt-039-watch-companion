# UI Feature Readiness (`UI_FEATURE_READINESS.md`)

| UI Feature / Screen | Data Source | Status | Notes |
|---|---|---|---|
| **Today — Watch Status Pill** | `GattConnectionManager.state` | **Live BLE** | Reflects real `ConnectionState` |
| **Today — Heart Rate Card** | `2A37` Notify + Room | **Live BLE** | Shows `--` until `2A37` notify arrives |
| **Today — Battery Card** | `2A19` Read/Notify + Room | **Live BLE** | Shows `BatteryStatus` + timestamp |
| **Today — Steps / Sleep / SpO2 / BP** | Proprietary `FEEA` (disabled) | **Unavailable (Honest UI)** | Displays `--` & awaiting HCI validation |
| **Health — HR & Battery History** | Room `heart_rate_readings` / `battery_readings` | **Live Persistence** | Real timestamps & contact status |
| **Device — Scan / Connect / GATT** | `BleScanner`, `GattConnectionManager` | **Live BLE** | No hardcoded ATT handles |
| **Device — 180A Device Info** | `2A29`, `2A24`, `2A28`, `2A27`, `2A25` | **Live BLE** | Shows `"Not read"` if unsupported |
| **Device — Alarms / Notifs / Watch Faces** | Proprietary `FEE2` (disabled) | **Disabled** | Awaiting HCI capture validation |
| **Logs — Diagnostics & Export** | `DiagnosticLogger` | **Live** | Shareable plain-text BLE log |
