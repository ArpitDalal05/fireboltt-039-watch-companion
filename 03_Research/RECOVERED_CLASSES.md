# Recovered Missing Classes (`RECOVERED_CLASSES.md`)

Extracted from `D:\SmartwatchProject\01_APK\base.apk` (`classes8.dex` / `classes9.dex`) using `dexdump.exe` (Android SDK `build-tools\35.0.0`) without modifying any original APK or JADX export.

---

## 1. `com.crrepa.band.my.ble.band.connect.BandConnectService` (`classes8.dex`)

- **Superclass:** `android.app.Service`
- **Channel ID:** `"band_connect_service_channel"`
- **Recovered Lifecycle & Methods:**
  - `onCreate()`: calls `makeServiceForeground()` (`buildConnectServiceNotification()` -> `createConnectServiceNotificationChannel()`) and `registerReceiver()` (Bluetooth state, phone state, screen status, time change, volume change, SMS observer, calendar observer).
  - `onStartCommand(Intent, int, int)`: calls `shouldStopStickyRestart()`, `makeServiceForeground()`, `updateStepsNotification()`, and then **`j.getInstance().establishConnection()`**.
  - `onDestroy()`: calls `stopServiceForeground()`, `unregisterEventBus()`, `hideStepsNotification()`, `unregisterReceiver()`.
- **Confidence:** **CONFIRMED** (directly disassembled from `classes8.dex`)

---

## 2. `com.crrepa.band.my.ble.band.connect.j` (`classes8.dex`)

- **Role:** Application-level BLE connection & reconnection state machine (singleton `getInstance()`).
- **Recovered Methods & Call Paths:**
  - `<init>()`: initializes `d` (connection/init state tracker), `LS1/a;.getBleClient():CRPBleClient`, and `RestoreFirmwareController.getInstance().setRestoreDeviceChangeListener(...)`.
  - `canConnect()`: checks `isBluetoothEnable()`, `!isConnected()`, `!isConnecting()`.
  - `establishConnection()`: creates callbacks `j$a`, `j$b`, `j$c`, starts connection timeout (`startConnectionTimeout`), obtains `CRPBleDevice` from `CRPBleClient.getBleDevice(address)`, and initiates GATT connection.
  - `setBleConnection()`: binds `CRPBleConnection` to `C2.setBleConnection(context, conn)` and `BandMeasureManager.setBleConnection(conn, ...)`.
  - `lambda$handleConnected$1(CRPDeviceInfo)`: saves `CRPDeviceInfo` via `BandInfoManager.saveBandInfo(info)`, stops query timer, and calls `createBond(...)`.
  - `sendConnectMessage()`: runs the post-connection handshake:
    1. `queryMessagingAppCapability()`
    2. `sendBoundVibration(boolean)`
    3. `queryBandBattery()`
    4. `queryBandDfuState()` -> `C2.queryBandDfuStatus(...)`
    5. `queryBandFirmwareVersion()`
    6. `init()`
  - `reconnect()` / `closeGatt()`: calls `CRPBleConnection.close()`, `clearConnectState()`, and `delayConnect()`.
  - `disconnect()`: clears connect state and disconnects `CRPBleDevice` (`CRPBleDevice.disconnect()`).
- **Confidence:** **CONFIRMED** (directly disassembled from `classes8.dex`)

---

## 3. `S4.e` (`CRPBleDevice` impl) & `S4.f` (`BluetoothGattCallback`) (`classes9.dex`)

Extracted from `classes9.dump.txt` (`LS4/e;`, `LS4/f;`, `LS4/f$a;`):

- **`S4.e` (`CRPBleDevice` implementation):**
  - `connect()`: calls `CRPBleHelper.setConnectAddress(mac)` and `O1.a.a(new S4.f(...))`, returning `CRPBleConnection`.
  - `connectRestore()`: instantiates `BleRestoreGattCallback` for Goodix OTA recovery.
  - `isConnected()`: delegates to `BluetoothManager.getConnectionState(device, GATT)`.
- **`S4.f` (`extends android.bluetooth.BluetoothGattCallback`):**
  - `onServicesDiscovered(gatt, status)`: calls `m5.c.c(gatt.getServices())` -> `m5.b.h()` -> `f5.h.a(notifyChars)` -> `f5.h.a(gatt)`.
  - `onDescriptorWrite(gatt, descriptor, status)`: removes written characteristic via `f5.h.a(char)`, enables next via `f5.h.a(gatt)`, and when complete calls `S4.f.a(gatt)` (MTU / handshake).
  - `onMtuChanged(gatt, mtu, status)`: updates `d5.b.a(mtu)`, notifies `CRPMtuChangeCallback.onMtuChange(mtu)`, calls `f5.b.e()`, sends initial handshake packet via `f5.g.f().a(...)`, and fires `CRPBleConnectionStateListener.onConnectionStateChange(...)`.
  - `onCharacteristicChanged(gatt, char)`: delegates directly to **`f5.b.a(BluetoothGattCharacteristic)`** (the incoming notification/response dispatcher in `classes9.dex`).
  - `onReadRemoteRssi(gatt, rssi, status)`: forwards to `CRPDeviceRssiListener.onDeviceRssi(rssi)`.
- **Confidence:** **CONFIRMED** (directly disassembled from `classes9.dex`)
