# Call Graph (`CALL_GRAPH.md`)

## 1. Scan & Discovery Flow
```mermaid
sequenceDiagram
    participant App as App / UI
    participant Client as CRPBleClient
    participant ScanMgr as W4.a
    participant LeCB as Z4.b (LeScanCallback)
    participant Parser as CRPScanRecordParser

    App->>Client: scanDevice(callback, timeoutMs)
    Client->>ScanMgr: a(callback, timeoutMs)
    ScanMgr->>LeCB: new Z4.b(timeoutMs), startLeScan()
    LeCB->>Parser: parseScanRecord(scanRecord)
    Parser-->>LeCB: CRPScanRecordInfo (0xEA 0xFE -> platform, chipId, func)
    LeCB->>ScanMgr: a(CRPScanDevice)
    ScanMgr-->>App: callback.onScanning(device)
```

## 2. GATT Write Flow
```mermaid
sequenceDiagram
    participant Encoder as M4.* (e.g. C2702x)
    participant Framer as M4.C2696q
    participant Writer as p093f5.g
    participant Queue as p148k5.c
    participant Gatt as BluetoothGatt

    Encoder->>Framer: C2696q.a(opcode, payload)
    Framer-->>Encoder: byte[] [0xFE, 0xEA, 0x10|0x20, len, cmd, ...]
    Encoder->>Writer: g.f().a(bytes) / c(bytes) / e(bytes)
    Writer->>Queue: c.h().a(new k5.a(...))
    Queue->>Writer: a(k5.a) -> k()
    Writer->>Gatt: writeCharacteristic(char[fee2/fee5/fee6/4a02/feea])
    Gatt-->>Writer: onCharacteristicWrite(status) -> next chunk or complete
```
