# Complete Connection Flow (`COMPLETE_CONNECTION_FLOW.md`)

Combines static source analysis (`03_try/sources/`) with `classes8.dex` disassembly of `BandConnectService` and `com.crrepa.band.my.ble.band.connect.j`.

```mermaid
sequenceDiagram
    participant App as connect.a / BandConnectService
    participant Mgr as connect.j (Singleton)
    participant Client as CRPBleClient -> S4.e
    participant Gatt as BluetoothGatt / p170m5.c
    participant Notify as p093f5.h (CCCD 0x2902)
    participant Cmd as C2 / M4.* / p093f5.g

    App->>Mgr: startConnectService() -> establishConnection()
    Mgr->>Mgr: canConnect() [BT enabled, not connected/connecting]
    Mgr->>Client: getBleDevice(mac) -> connect()
    Client->>Gatt: connectGatt(LE)
    Gatt-->>Client: onConnectionStateChange(STATE_CONNECTED)
    Client->>Gatt: discoverServices() (500ms delay via p170m5.c.a)
    Gatt-->>Client: onServicesDiscovered() -> p170m5.b(services)
    Note over Client,Gatt: Requires fee1, fee2, fee3 != null
    Client->>Notify: Enable CCCD 0x2902 sequentially (fee3, 2a37, fee7, fee8, fee1, 4a02, fee9)
    Notify-->>Client: All descriptors written -> S4.f.a(gatt) (MTU + f5.b.e() + f5.g.a())
    Gatt-->>Client: onMtuChanged -> d5.b.a(mtu) -> CRPBleConnectionStateListener(CONNECTED)
    Client-->>Mgr: handleConnected()
    Note right of Client: Incoming notifications: S4.f.onCharacteristicChanged() -> f5.b.a(char)
    Mgr->>Cmd: C2.setBleConnection() + BandMeasureManager.setBleConnection()
    Mgr->>Cmd: Query CRPDeviceInfo -> BandInfoManager.saveBandInfo() -> createBond()
    Mgr->>Cmd: sendConnectMessage():
    Note right of Mgr: 1. queryMessagingAppCapability()<br/>2. sendBoundVibration()<br/>3. queryBandBattery()<br/>4. queryBandDfuState()<br/>5. queryBandFirmwareVersion()<br/>6. init()
```

## Error & Reconnect Handling (`connect.j`)
- Connection timeout is tracked via `startConnectionTimeout` / `cancelConnectionTimeout`.
- On GATT error or unexpected disconnect, `connect.j.reconnect()` invokes `closeGatt()` (`CRPBleConnection.close()`), `clearConnectState()`, and `delayConnect()`.
- `p170m5.c.c()` checks `BleRestoreDeviceServices` if `fee1`/`fee2`/`fee3` are missing (indicating the watch is stuck in Goodix OTA recovery mode).
