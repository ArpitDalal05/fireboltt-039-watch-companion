package com.independent.smartwatch.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import com.independent.smartwatch.diag.DiagnosticLogger
import com.independent.smartwatch.protocol.CrrepaGattUuids
import com.independent.smartwatch.protocol.WatchProtocol
import com.independent.smartwatch.protocol.WatchProtocolEvent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class ConnectionState {
    DISCONNECTED,
    SCANNING,
    CONNECTING,
    CONNECTED,
    DISCOVERING_SERVICES,
    NEGOTIATING_MTU,
    CONFIGURING_NOTIFICATIONS,
    READING_DEVICE_INFORMATION,
    READING_BATTERY,
    READY,
    DISCONNECTING,
    ERROR
}

enum class BatteryStatus {
    WAITING,
    READING,
    AVAILABLE,
    UNSUPPORTED,
    READ_FAILED,
    STALE
}

data class GattCharacteristicsCache(
    val fee1Notify: BluetoothGattCharacteristic? = null,
    val fee2Write: BluetoothGattCharacteristic? = null,
    val fee3Notify: BluetoothGattCharacteristic? = null,
    val fee5Write: BluetoothGattCharacteristic? = null,
    val fee6Write: BluetoothGattCharacteristic? = null,
    val fee7Notify: BluetoothGattCharacteristic? = null,
    val fee8Notify: BluetoothGattCharacteristic? = null,
    val fee9NotifyWrite: BluetoothGattCharacteristic? = null,
    val char4a02: BluetoothGattCharacteristic? = null,
    val batteryLevel: BluetoothGattCharacteristic? = null,
    val heartRate: BluetoothGattCharacteristic? = null,
    val modelNumber: BluetoothGattCharacteristic? = null,
    val serialNumber: BluetoothGattCharacteristic? = null,
    val hardwareRevision: BluetoothGattCharacteristic? = null,
    val firmwareRevision: BluetoothGattCharacteristic? = null,
    val manufacturerName: BluetoothGattCharacteristic? = null
) {
    fun hasMandatoryCrrepaChars(): Boolean =
        fee1Notify != null && fee2Write != null && fee3Notify != null

    fun notifyList(): List<BluetoothGattCharacteristic> = listOfNotNull(
        batteryLevel, heartRate, fee3Notify, fee1Notify, fee7Notify, fee8Notify, char4a02, fee9NotifyWrite
    )

    fun deviceInfoReadList(): List<BluetoothGattCharacteristic> = listOfNotNull(
        manufacturerName, modelNumber, firmwareRevision, hardwareRevision, serialNumber
    )
}

class GattConnectionManager(
    private val context: Context,
    private val logger: DiagnosticLogger,
    private val protocol: WatchProtocol,
    private val scope: CoroutineScope,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val gattQueue = GattOperationQueue(logger)
    private val writeQueue = BleWriteQueue(logger)
    private val notificationManager = NotificationManager(logger, gattQueue)

    @Volatile
    private var activeGatt: BluetoothGatt? = null
    private var lastDevice: BluetoothDevice? = null
    private var userInitiatedDisconnect = false
    private var reconnectAttempt = 0
    private var pipelineJob: Job? = null
    private var connectTimeoutJob: Job? = null
    private var charsCache = GattCharacteristicsCache()

    private val _state = MutableStateFlow(ConnectionState.DISCONNECTED)
    val state: StateFlow<ConnectionState> = _state.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val _batteryStatus = MutableStateFlow(BatteryStatus.WAITING)
    val batteryStatus: StateFlow<BatteryStatus> = _batteryStatus.asStateFlow()

    private val _negotiatedMtu = MutableStateFlow(23)
    val negotiatedMtu: StateFlow<Int> = _negotiatedMtu.asStateFlow()

    private val _discoveredServices = MutableStateFlow<List<BluetoothGattService>>(emptyList())
    val discoveredServices: StateFlow<List<BluetoothGattService>> = _discoveredServices.asStateFlow()

    private val _subscriptionResults = MutableStateFlow<List<SubscriptionResult>>(emptyList())
    val subscriptionResults: StateFlow<List<SubscriptionResult>> = _subscriptionResults.asStateFlow()

    private val _events = MutableSharedFlow<WatchProtocolEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<WatchProtocolEvent> = _events.asSharedFlow()

    private val btStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == BluetoothAdapter.ACTION_STATE_CHANGED) {
                val btState = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                logger.ble("GattMgr", "BluetoothAdapter state changed: $btState")
                if (btState == BluetoothAdapter.STATE_OFF || btState == BluetoothAdapter.STATE_TURNING_OFF) {
                    userInitiatedDisconnect = true
                    cleanupGatt("Bluetooth adapter turned off")
                }
            }
        }
    }

    init {
        runCatching {
            context.registerReceiver(btStateReceiver, IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED))
        }
    }

    fun release() {
        runCatching { context.unregisterReceiver(btStateReceiver) }
        disconnect()
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (gatt !== activeGatt) {
                logger.warn("GattMgr", "Ignored stale onConnectionStateChange (status=$status, newState=$newState)")
                return
            }
            connectTimeoutJob?.cancel()
            logger.ble("GattMgr", "onConnectionStateChange status=$status newState=$newState")

            if (status != BluetoothGatt.GATT_SUCCESS) {
                val msg = "GATT connection error status=$status"
                logger.error("GattMgr", msg)
                _lastError.value = msg
                cleanupGatt(msg, isError = true)
                scheduleBoundedReconnect()
                return
            }

            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    reconnectAttempt = 0
                    _lastError.value = null
                    _state.value = ConnectionState.CONNECTED
                    startPostConnectPipeline(gatt)
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    cleanupGatt("Disconnected (state=$newState)")
                    if (!userInitiatedDisconnect) {
                        scheduleBoundedReconnect()
                    }
                }
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (gatt !== activeGatt) {
                logger.warn("GattMgr", "Ignored stale onServicesDiscovered status=$status")
                return
            }
            gattQueue.completeActive(GattOpType.DISCOVER_SERVICES, status)
        }

        override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
            if (gatt !== activeGatt) {
                logger.warn("GattMgr", "Ignored stale onMtuChanged mtu=$mtu status=$status")
                return
            }
            if (status == BluetoothGatt.GATT_SUCCESS) {
                _negotiatedMtu.value = mtu
                writeQueue.updateMtu(mtu)
            } else {
                logger.warn("GattMgr", "MTU change failed status=$status; keeping 23")
            }
            gattQueue.completeActive(GattOpType.REQUEST_MTU, status)
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int
        ) {
            if (gatt !== activeGatt) {
                logger.warn("GattMgr", "Ignored stale onDescriptorWrite ${descriptor.characteristic.uuid}")
                return
            }
            gattQueue.completeActive(GattOpType.WRITE_DESCRIPTOR, status)
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            @Suppress("DEPRECATION")
            val value = characteristic.value ?: byteArrayOf()
            handleCharacteristicRead(gatt, characteristic, value, status)
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int
        ) {
            handleCharacteristicRead(gatt, characteristic, value, status)
        }

        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (gatt !== activeGatt) return
            writeQueue.onCharacteristicWrite(status)
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            @Suppress("DEPRECATION")
            val value = characteristic.value ?: return
            handleIncoming(gatt, characteristic, value)
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            handleIncoming(gatt, characteristic, value)
        }
    }

    @SuppressLint("MissingPermission")
    private fun startPostConnectPipeline(gatt: BluetoothGatt) {
        pipelineJob?.cancel()
        pipelineJob = scope.launch(dispatcher) {
            // Brief settle delay before service discovery (matches Da Fit p170m5.c.a)
            delay(500L)
            if (gatt !== activeGatt) return@launch

            // 1. Discover Services (serialized, 10s timeout)
            _state.value = ConnectionState.DISCOVERING_SERVICES
            val discResult = gattQueue.enqueue(GattOpType.DISCOVER_SERVICES, "discoverServices", 10_000L) {
                gatt.discoverServices()
            }
            if (discResult !is GattOpResult.Success || gatt !== activeGatt) {
                val msg = "Service discovery failed: $discResult"
                logger.error("GattMgr", msg)
                _lastError.value = msg
                _state.value = ConnectionState.ERROR
                return@launch
            }

            val services = gatt.services.orEmpty()
            _discoveredServices.value = services
            charsCache = mapServices(services)
            logDiscoveredDatabase(services)

            // 2. Negotiate MTU (serialized AFTER discovery, 5s timeout, non-fatal if rejected)
            _state.value = ConnectionState.NEGOTIATING_MTU
            gattQueue.enqueue(GattOpType.REQUEST_MTU, "requestMtu(250)", 5_000L) {
                gatt.requestMtu(250)
            }
            if (gatt !== activeGatt) return@launch

            // 3. Configure Notifications sequentially (2A19, 2A37, FEE3, FEE1, ...)
            _state.value = ConnectionState.CONFIGURING_NOTIFICATIONS
            val subResults = notificationManager.subscribeAll(gatt, charsCache.notifyList())
            _subscriptionResults.value = subResults
            if (gatt !== activeGatt) return@launch

            // 4. Read Standard Device Information (180A)
            _state.value = ConnectionState.READING_DEVICE_INFORMATION
            for (ch in charsCache.deviceInfoReadList()) {
                if (gatt !== activeGatt) return@launch
                if ((ch.properties and BluetoothGattCharacteristic.PROPERTY_READ) == 0) {
                    logger.warn("GattMgr", "${ch.uuid} lacks PROPERTY_READ; skipping")
                    continue
                }
                gattQueue.enqueue(GattOpType.READ_CHARACTERISTIC, "Read ${ch.uuid}", 5_000L) {
                    gatt.readCharacteristic(ch)
                }
            }

            // 5. Read Standard Battery Level (2A19)
            _state.value = ConnectionState.READING_BATTERY
            val batChar = charsCache.batteryLevel
            if (batChar == null || (batChar.properties and BluetoothGattCharacteristic.PROPERTY_READ) == 0) {
                _batteryStatus.value = BatteryStatus.UNSUPPORTED
                logger.warn("GattMgr", "2A19 Battery Level unsupported for READ")
            } else {
                _batteryStatus.value = BatteryStatus.READING
                val batRes = gattQueue.enqueue(GattOpType.READ_CHARACTERISTIC, "Read 2A19 Battery", 5_000L) {
                    gatt.readCharacteristic(batChar)
                }
                if (batRes !is GattOpResult.Success) {
                    _batteryStatus.value = BatteryStatus.READ_FAILED
                }
            }

            if (gatt === activeGatt) {
                _state.value = ConnectionState.READY
                logger.info("GattMgr", "BLE lifecycle complete -> READY")
            }
        }
    }

    private fun handleCharacteristicRead(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        value: ByteArray,
        status: Int
    ) {
        if (gatt !== activeGatt) return
        if (status == BluetoothGatt.GATT_SUCCESS) {
            if (characteristic.uuid == CrrepaGattUuids.CHAR_BATTERY_LEVEL) {
                val events = protocol.onCharacteristicChanged(characteristic.uuid, value)
                if (events.any { it is WatchProtocolEvent.StandardBattery }) {
                    _batteryStatus.value = BatteryStatus.AVAILABLE
                } else {
                    _batteryStatus.value = BatteryStatus.READ_FAILED
                }
                events.forEach { _events.tryEmit(it) }
            } else {
                val text = String(value, Charsets.UTF_8).trim('\u0000', ' ')
                logger.ble("GattMgr", "Read ${characteristic.uuid} = $text")
                _events.tryEmit(WatchProtocolEvent.StandardDeviceInfoField(characteristic.uuid, text))
            }
        } else {
            logger.warn("GattMgr", "Read failed ${characteristic.uuid} status=$status")
        }
        gattQueue.completeActive(GattOpType.READ_CHARACTERISTIC, status)
    }

    private fun handleIncoming(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        value: ByteArray
    ) {
        if (gatt !== activeGatt) return
        val hex = value.joinToString(" ") { "%02X".format(it) }
        logger.rawPacket("GattMgr", "RX ${characteristic.uuid}: $hex")
        val events = protocol.onCharacteristicChanged(characteristic.uuid, value)
        if (characteristic.uuid == CrrepaGattUuids.CHAR_BATTERY_LEVEL &&
            events.any { it is WatchProtocolEvent.StandardBattery }
        ) {
            _batteryStatus.value = BatteryStatus.AVAILABLE
        }
        events.forEach { _events.tryEmit(it) }
    }

    @SuppressLint("MissingPermission")
    fun connect(device: BluetoothDevice) {
        val current = _state.value
        if (lastDevice?.address == device.address &&
            current != ConnectionState.DISCONNECTED &&
            current != ConnectionState.ERROR
        ) {
            logger.warn("GattMgr", "Duplicate connect ignored for ${device.address} in state=$current")
            return
        }
        cleanupGatt("Starting new connection")
        userInitiatedDisconnect = false
        lastDevice = device
        _lastError.value = null
        _batteryStatus.value = BatteryStatus.WAITING
        _state.value = ConnectionState.CONNECTING
        logger.ble("GattMgr", "connectGatt(LE) -> ${device.address}")

        val newGatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        activeGatt = newGatt
        if (newGatt == null) {
            _lastError.value = "connectGatt returned null"
            _state.value = ConnectionState.ERROR
            return
        }

        connectTimeoutJob?.cancel()
        connectTimeoutJob = scope.launch(dispatcher) {
            delay(15_000L)
            if (_state.value == ConnectionState.CONNECTING && activeGatt === newGatt) {
                val msg = "Connection timeout after 15000ms"
                logger.error("GattMgr", msg)
                _lastError.value = msg
                cleanupGatt(msg, isError = true)
            }
        }
    }

    fun reconnect(): Boolean {
        val dev = lastDevice ?: return false
        userInitiatedDisconnect = false
        reconnectAttempt = 0
        connect(dev)
        return true
    }

    val currentChunkSize: Int get() = writeQueue.chunkSize

    @SuppressLint("MissingPermission")
    fun ensureBondIfNeeded() {
        val dev = activeGatt?.device ?: lastDevice ?: return
        if (dev.bondState == BluetoothDevice.BOND_NONE) {
            logger.ble("GattMgr", "Initiating createBond() for ${dev.address}")
            runCatching { dev.createBond() }
        }
        connectClassicHeadset(dev)
    }

    @SuppressLint("MissingPermission")
    fun connectClassicHeadset(targetDevice: BluetoothDevice? = activeGatt?.device ?: lastDevice) {
        val dev = targetDevice ?: return
        val adapter = context.getSystemService(android.bluetooth.BluetoothManager::class.java)?.adapter ?: return
        runCatching {
            adapter.getProfileProxy(context, object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                    if (profile == BluetoothProfile.HEADSET) {
                        runCatching {
                            val connectMethod = proxy.javaClass.getMethod("connect", BluetoothDevice::class.java)
                            connectMethod.invoke(proxy, dev)
                            logger.ble("GattMgr", "Requested HFP Headset connect -> ${dev.address}")
                        }
                        adapter.closeProfileProxy(BluetoothProfile.HEADSET, proxy)
                    }
                }
                override fun onServiceDisconnected(profile: Int) = Unit
            }, BluetoothProfile.HEADSET)
        }
    }

    suspend fun writeCrrepaBytes(bytes: ByteArray): Boolean {
        val gatt = activeGatt ?: return false
        val ch = charsCache.fee2Write ?: return false
        val writeType = if ((ch.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0) {
            BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        } else {
            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
        }
        return writeQueue.writePacket(gatt, ch, bytes, writeType)
    }

    /**
     * Writes raw watch-face / media payload to FEE6 (Da Fit `f5.g.d(byte[])` -> `bVarB.k()` -> `f82684i` -> `G4.a.f4535n` = "fee6"),
     * falling back to FEE5 or FEE2 only if FEE6 is absent.
     */
    suspend fun writeCrrepaMediaBytes(bytes: ByteArray): Boolean {
        val gatt = activeGatt ?: return false
        val ch = charsCache.fee6Write ?: charsCache.fee5Write ?: charsCache.fee2Write ?: return false
        val writeType = if ((ch.properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0) {
            BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        } else {
            BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
        }
        return writeQueue.writePacket(gatt, ch, bytes, writeType)
    }

    private fun scheduleBoundedReconnect() {
        val dev = lastDevice ?: return
        if (userInitiatedDisconnect || reconnectAttempt >= 3) return
        val attempt = ++reconnectAttempt
        val backoffMs = 2000L * (1 shl (attempt - 1)) // 2s, 4s, 8s
        logger.ble("GattMgr", "Scheduling bounded reconnect #$attempt in ${backoffMs}ms")
        scope.launch(dispatcher) {
            delay(backoffMs)
            if (!userInitiatedDisconnect && _state.value in setOf(ConnectionState.DISCONNECTED, ConnectionState.ERROR)) {
                connect(dev)
            }
        }
    }

    fun disconnect() {
        userInitiatedDisconnect = true
        _state.value = ConnectionState.DISCONNECTING
        cleanupGatt("User disconnect")
    }

    @SuppressLint("MissingPermission")
    private fun cleanupGatt(reason: String, isError: Boolean = false) {
        logger.ble("GattMgr", "cleanupGatt: $reason")
        connectTimeoutJob?.cancel()
        pipelineJob?.cancel()
        gattQueue.cancelAll()
        writeQueue.cancelPending()
        writeQueue.resetMtu()
        protocol.resetReassembly()

        val oldGatt = activeGatt
        activeGatt = null
        oldGatt?.let {
            runCatching { it.disconnect() }
            runCatching { it.close() }
        }

        _negotiatedMtu.value = 23
        _discoveredServices.value = emptyList()
        _subscriptionResults.value = emptyList()
        if (_batteryStatus.value == BatteryStatus.AVAILABLE) {
            _batteryStatus.value = BatteryStatus.STALE
        }
        _state.value = if (isError) ConnectionState.ERROR else ConnectionState.DISCONNECTED
    }

    fun onScanStateChanged(scanning: Boolean) {
        if (scanning && _state.value == ConnectionState.DISCONNECTED) {
            _state.value = ConnectionState.SCANNING
        } else if (!scanning && _state.value == ConnectionState.SCANNING) {
            _state.value = ConnectionState.DISCONNECTED
        }
    }

    private fun logDiscoveredDatabase(services: List<BluetoothGattService>) {
        logger.ble("GattDB", "Discovered ${services.size} services:")
        for (svc in services) {
            logger.ble("GattDB", "  Service ${svc.uuid}")
            for (ch in svc.characteristics) {
                val descs = ch.descriptors.joinToString(",") { it.uuid.toString().substring(4, 8) }
                logger.ble("GattDB", "    Char ${ch.uuid} props=0x${ch.properties.toString(16)} descs=[$descs]")
            }
        }
    }

    private fun mapServices(services: List<BluetoothGattService>): GattCharacteristicsCache {
        var cache = GattCharacteristicsCache()
        for (svc in services) {
            for (ch in svc.characteristics) {
                when (ch.uuid) {
                    CrrepaGattUuids.CHAR_FEE1_NOTIFY -> cache = cache.copy(fee1Notify = ch)
                    CrrepaGattUuids.CHAR_FEE2_WRITE -> cache = cache.copy(fee2Write = ch)
                    CrrepaGattUuids.CHAR_FEE3_NOTIFY -> cache = cache.copy(fee3Notify = ch)
                    CrrepaGattUuids.CHAR_FEE5_WRITE -> cache = cache.copy(fee5Write = ch)
                    CrrepaGattUuids.CHAR_FEE6_WRITE -> cache = cache.copy(fee6Write = ch)
                    CrrepaGattUuids.CHAR_FEE7_NOTIFY -> cache = cache.copy(fee7Notify = ch)
                    CrrepaGattUuids.CHAR_FEE8_NOTIFY -> cache = cache.copy(fee8Notify = ch)
                    CrrepaGattUuids.CHAR_FEE9_NOTIFY_WRITE -> cache = cache.copy(fee9NotifyWrite = ch)
                    CrrepaGattUuids.CHAR_4A02_NOTIFY_WRITE -> cache = cache.copy(char4a02 = ch)
                    CrrepaGattUuids.CHAR_BATTERY_LEVEL -> cache = cache.copy(batteryLevel = ch)
                    CrrepaGattUuids.CHAR_HEART_RATE_MEASUREMENT -> cache = cache.copy(heartRate = ch)
                    CrrepaGattUuids.CHAR_MODEL_NUMBER -> cache = cache.copy(modelNumber = ch)
                    CrrepaGattUuids.CHAR_SERIAL_NUMBER -> cache = cache.copy(serialNumber = ch)
                    CrrepaGattUuids.CHAR_HARDWARE_REV -> cache = cache.copy(hardwareRevision = ch)
                    CrrepaGattUuids.CHAR_FIRMWARE_REV -> cache = cache.copy(firmwareRevision = ch)
                    CrrepaGattUuids.CHAR_MANUFACTURER -> cache = cache.copy(manufacturerName = ch)
                }
            }
        }
        return cache
    }
}
