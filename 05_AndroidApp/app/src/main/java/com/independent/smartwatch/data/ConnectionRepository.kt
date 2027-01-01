package com.independent.smartwatch.data

import android.bluetooth.BluetoothGattService
import android.graphics.Bitmap
import com.independent.smartwatch.ble.BatteryStatus
import com.independent.smartwatch.ble.BleScanner
import com.independent.smartwatch.ble.ConnectionState
import com.independent.smartwatch.ble.CrrepaSppClient
import com.independent.smartwatch.ble.DiscoveredWatch
import com.independent.smartwatch.ble.GattConnectionManager
import com.independent.smartwatch.ble.SubscriptionResult
import com.independent.smartwatch.data.db.BatteryReadingEntity
import com.independent.smartwatch.data.db.BloodPressureReadingEntity
import com.independent.smartwatch.data.db.DeviceEntity
import com.independent.smartwatch.data.db.HeartRateEntity
import com.independent.smartwatch.data.db.NutritionLogEntity
import com.independent.smartwatch.data.db.SleepReadingEntity
import com.independent.smartwatch.data.db.SpO2ReadingEntity
import com.independent.smartwatch.data.db.StepReadingEntity
import com.independent.smartwatch.data.db.SyncRecordEntity
import com.independent.smartwatch.data.db.WatchDao
import com.independent.smartwatch.data.db.WeightReadingEntity
import com.independent.smartwatch.data.db.WorkoutLogEntity
import com.independent.smartwatch.diag.DiagnosticLogger
import com.independent.smartwatch.health.HealthMeasurementAggregator
import com.independent.smartwatch.health.HealthMetricType
import com.independent.smartwatch.health.HealthReading
import com.independent.smartwatch.health.MeasurementSessionStatus
import com.independent.smartwatch.protocol.CommandResult
import com.independent.smartwatch.protocol.ControlledCommandEngine
import com.independent.smartwatch.protocol.CrrepaGattUuids
import com.independent.smartwatch.protocol.CrrepaTimeSyncEncoder
import com.independent.smartwatch.protocol.CrrepaWatchFaceUploader
import com.independent.smartwatch.protocol.HeartRateMeasurement
import com.independent.smartwatch.protocol.ProtocolError
import com.independent.smartwatch.protocol.StepMeasurement
import com.independent.smartwatch.protocol.WatchFaceUploadState
import com.independent.smartwatch.protocol.WatchProtocolEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class StandardDeviceInfo(
    val manufacturer: String? = null,
    val model: String? = null,
    val firmwareRevision: String? = null,
    val hardwareRevision: String? = null,
    val serialNumber: String? = null
)

class ConnectionRepository(
    private val scanner: BleScanner,
    private val gattManager: GattConnectionManager,
    private val dao: WatchDao,
    private val logger: DiagnosticLogger,
    private val commandEngine: ControlledCommandEngine,
    private val scope: CoroutineScope
) {
    val healthAggregator = HealthMeasurementAggregator(logger = logger, scope = scope)
    private val sppClient = CrrepaSppClient(logger = logger)
    private val watchFaceUploader = CrrepaWatchFaceUploader(logger = logger, sppClient = sppClient)
    val watchFaceUploadState: StateFlow<WatchFaceUploadState> = watchFaceUploader.state

    @Volatile
    private var classicBtMac: String? = null

    val isScanning: StateFlow<Boolean> = scanner.isScanning
    val discoveredDevices: StateFlow<List<DiscoveredWatch>> = scanner.devices
    val connectionState: StateFlow<ConnectionState> = gattManager.state
    val lastError: StateFlow<String?> = gattManager.lastError
    val batteryStatus: StateFlow<BatteryStatus> = gattManager.batteryStatus
    val negotiatedMtu: StateFlow<Int> = gattManager.negotiatedMtu
    val discoveredServices: StateFlow<List<BluetoothGattService>> = gattManager.discoveredServices
    val subscriptionResults: StateFlow<List<SubscriptionResult>> = gattManager.subscriptionResults
    val healthSessionStatuses: StateFlow<Map<HealthMetricType, MeasurementSessionStatus>> = healthAggregator.sessionStatuses
    val rawPacketLoggingEnabled: StateFlow<Boolean> = logger.rawPacketLoggingEnabled

    private val _selectedWatch = MutableStateFlow<DiscoveredWatch?>(null)
    val selectedWatch: StateFlow<DiscoveredWatch?> = _selectedWatch.asStateFlow()

    private val _batteryPercent = MutableStateFlow<Int?>(null)
    val batteryPercent: StateFlow<Int?> = _batteryPercent.asStateFlow()

    private val _batteryUpdatedAtMs = MutableStateFlow<Long?>(null)
    val batteryUpdatedAtMs: StateFlow<Long?> = _batteryUpdatedAtMs.asStateFlow()

    private val _latestHeartRate = MutableStateFlow<HeartRateMeasurement?>(null)
    val latestHeartRate: StateFlow<HeartRateMeasurement?> = _latestHeartRate.asStateFlow()

    private val _latestHeartRateUpdatedAtMs = MutableStateFlow<Long?>(null)
    val latestHeartRateUpdatedAtMs: StateFlow<Long?> = _latestHeartRateUpdatedAtMs.asStateFlow()

    private val _latestSteps = MutableStateFlow<StepMeasurement?>(null)
    val latestSteps: StateFlow<StepMeasurement?> = _latestSteps.asStateFlow()

    private val _latestStepsUpdatedAtMs = MutableStateFlow<Long?>(null)
    val latestStepsUpdatedAtMs: StateFlow<Long?> = _latestStepsUpdatedAtMs.asStateFlow()

    private val _deviceInfo = MutableStateFlow(StandardDeviceInfo())
    val deviceInfo: StateFlow<StandardDeviceInfo> = _deviceInfo.asStateFlow()

    val savedDevices: Flow<List<DeviceEntity>> = dao.observeDevices()
    val batteryHistory: Flow<List<BatteryReadingEntity>> = dao.observeBatteryReadings()
    val heartRateHistory: Flow<List<HeartRateEntity>> = dao.observeHeartRateReadings()
    val spo2History: Flow<List<SpO2ReadingEntity>> = dao.observeSpO2Readings()
    val bloodPressureHistory: Flow<List<BloodPressureReadingEntity>> = dao.observeBloodPressureReadings()
    val stepHistory: Flow<List<StepReadingEntity>> = dao.observeStepReadings()
    val syncRecords: Flow<List<SyncRecordEntity>> = dao.observeSyncRecords()
    val workoutLogs: Flow<List<WorkoutLogEntity>> = dao.observeWorkoutLogs()
    val nutritionLogs: Flow<List<NutritionLogEntity>> = dao.observeNutritionLogs()
    val sleepHistory: Flow<List<SleepReadingEntity>> = dao.observeSleepReadings()
    val weightHistory: Flow<List<WeightReadingEntity>> = dao.observeWeightReadings()

    private val _cameraShutterTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    val cameraShutterTrigger: SharedFlow<Unit> = _cameraShutterTrigger.asSharedFlow()

    @Volatile
    var isCameraShutterOpen: Boolean = false

    init {
        scope.launch {
            gattManager.state.collect { st ->
                if (st == ConnectionState.READY) {
                    // Da Fit post-connect handshake: createBond/HFP + 0x31 Time Sync + 0xBB Timezone + 0xF1 + 0x87
                    gattManager.ensureBondIfNeeded()
                    sendCommand("TIME_SYNC", CrrepaTimeSyncEncoder.buildTimeSyncPayload())
                    sendCommand("TIMEZONE_SYNC", CrrepaTimeSyncEncoder.buildTimezoneOffsetPayload())
                    sendCommand("QUERY_BT_ADDRESS", byteArrayOf(0x00))
                    sendCommand("SEND_BOND_STATE", byteArrayOf(0x04, 0x01))
                    logger.info("ConnRepo", "Post-connect handshake (bond/HFP + 0x31 + 0xBB + 0xF1 + 0x87) sent")
                }
            }
        }
        scope.launch {
            gattManager.events.collect { event ->
                val addr = _selectedWatch.value?.address ?: return@collect
                val now = System.currentTimeMillis()
                when (event) {
                    is WatchProtocolEvent.StandardBattery -> {
                        if (_batteryPercent.value != event.percent) {
                            _batteryPercent.value = event.percent
                            _batteryUpdatedAtMs.value = now
                            dao.insertBattery(BatteryReadingEntity(deviceAddress = addr, percent = event.percent, timestampMs = now))
                        } else {
                            _batteryUpdatedAtMs.value = now
                        }
                    }
                    is WatchProtocolEvent.StandardHeartRate -> {
                        healthAggregator.onHeartRatePacket(event.raw, event.measurement)
                    }
                    is WatchProtocolEvent.CrrepaSteps -> {
                        healthAggregator.onStepPacket(event.raw, event.measurement)
                    }
                    is WatchProtocolEvent.StandardDeviceInfoField -> {
                        _deviceInfo.value = when (event.uuid) {
                            CrrepaGattUuids.CHAR_MANUFACTURER -> _deviceInfo.value.copy(manufacturer = event.value)
                            CrrepaGattUuids.CHAR_MODEL_NUMBER -> _deviceInfo.value.copy(model = event.value)
                            CrrepaGattUuids.CHAR_FIRMWARE_REV -> _deviceInfo.value.copy(firmwareRevision = event.value)
                            CrrepaGattUuids.CHAR_HARDWARE_REV -> _deviceInfo.value.copy(hardwareRevision = event.value)
                            CrrepaGattUuids.CHAR_SERIAL_NUMBER -> _deviceInfo.value.copy(serialNumber = event.value)
                            else -> _deviceInfo.value
                        }
                    }
                    is WatchProtocolEvent.CrrepaFrame -> {
                        logger.rawPacket("ConnRepo", "CRREPA RX opcode=0x${event.opcode.toString(16)} len=${event.raw.size}")
                        if (event.opcode == 0xF1 && event.payload.size >= 6) {
                            val mac = event.payload.take(6).joinToString(":") { "%02X".format(it) }
                            classicBtMac = mac
                            logger.ble("ConnRepo", "Watch Classic BT MAC = $mac")
                            runCatching {
                                val adapter = gattManager.let {
                                    android.bluetooth.BluetoothAdapter.getDefaultAdapter()
                                }
                                val classicDev = adapter?.getRemoteDevice(mac)
                                if (classicDev != null) {
                                    if (classicDev.bondState == android.bluetooth.BluetoothDevice.BOND_NONE) {
                                        classicDev.createBond()
                                    }
                                    gattManager.connectClassicHeadset(classicDev)
                                }
                            }
                        }
                        if (event.opcode == 0x39) {
                            logger.ble("ConnRepo", "RX 0x39 layout (${event.payload.size}B): ${event.payload.joinToString(" ") { "%02X".format(it) }}")
                            watchFaceUploader.onWatchFaceLayoutResponse(event.payload)
                        }
                        if (event.opcode == 0x6E || event.opcode == 0xB7 || event.opcode == 0x38) {
                            val shouldLog = event.opcode != 0x6E || event.payload.size != 2 ||
                                (event.payload[0] == 0.toByte() && event.payload[1] == 0.toByte()) ||
                                (event.payload[1].toInt() and 0xFF) % 100 == 0
                            if (shouldLog) {
                                logger.ble("ConnRepo", "RX 0x${event.opcode.toString(16)} (${event.payload.size}B): ${event.payload.joinToString(" ") { "%02X".format(it) }}")
                            }
                            watchFaceUploader.onFileTransEvent(event.opcode, event.payload)
                        }
                        healthAggregator.onCrrepaFrame(event.opcode, event.payload, event.raw)
                        if (isCameraShutterOpen && event.opcode in setOf(0x66, 0x65, 0x53)) {
                            _cameraShutterTrigger.tryEmit(Unit)
                        }
                    }
                    is WatchProtocolEvent.RawNotification -> {
                        logger.rawPacket("ConnRepo", "Raw notify ${event.characteristicUuid} (${event.payload.size}B)")
                    }
                    is WatchProtocolEvent.Error -> {
                        val err = event.error
                        if (err is ProtocolError.InvalidStandardPayload) {
                            when (err.uuid) {
                                CrrepaGattUuids.CHAR_HEART_RATE_MEASUREMENT.toString() ->
                                    healthAggregator.onInvalidPacket(HealthMetricType.HEART_RATE, "Invalid 2A37 payload (${err.raw.size}B)")
                                CrrepaGattUuids.CHAR_FEE1_NOTIFY.toString() ->
                                    healthAggregator.onInvalidPacket(HealthMetricType.STEPS, "Invalid FEE1 payload (${err.raw.size}B)")
                            }
                        }
                        logger.warn("ConnRepo", "Protocol error: $err")
                    }
                }
            }
        }

        scope.launch {
            healthAggregator.completedResults.collect { result ->
                val addr = _selectedWatch.value?.address ?: return@collect
                when (val r = result.reading) {
                    is HealthReading.HeartRate -> {
                        _latestHeartRate.value = HeartRateMeasurement(
                            bpm = r.bpm,
                            is16Bit = r.bpm > 255,
                            sensorContactDetected = r.sensorContactDetected,
                            energyExpendedKj = r.energyExpendedKj,
                            rrIntervalsMs = r.rrIntervalsMs
                        )
                        _latestHeartRateUpdatedAtMs.value = result.timestampMs
                        dao.insertHeartRate(
                            HeartRateEntity(
                                sessionId = result.sessionId,
                                deviceAddress = addr,
                                bpm = r.bpm,
                                sensorContactDetected = r.sensorContactDetected,
                                packetCount = result.packetCount,
                                timestampMs = result.timestampMs
                            )
                        )
                    }
                    is HealthReading.SpO2 -> {
                        dao.insertSpO2(
                            SpO2ReadingEntity(
                                sessionId = result.sessionId,
                                deviceAddress = addr,
                                percent = r.percent,
                                packetCount = result.packetCount,
                                timestampMs = result.timestampMs
                            )
                        )
                    }
                    is HealthReading.BloodPressure -> {
                        dao.insertBloodPressure(
                            BloodPressureReadingEntity(
                                sessionId = result.sessionId,
                                deviceAddress = addr,
                                systolicMmHg = r.systolicMmHg,
                                diastolicMmHg = r.diastolicMmHg,
                                packetCount = result.packetCount,
                                timestampMs = result.timestampMs
                            )
                        )
                    }
                    is HealthReading.Steps -> {
                        _latestSteps.value = StepMeasurement(
                            steps = r.steps,
                            distanceMeters = r.distanceMeters,
                            caloriesKcal = r.caloriesKcal,
                            timeMinutes = r.timeMinutes
                        )
                        _latestStepsUpdatedAtMs.value = result.timestampMs
                        dao.insertSteps(
                            StepReadingEntity(
                                sessionId = result.sessionId,
                                deviceAddress = addr,
                                steps = r.steps,
                                distanceMeters = r.distanceMeters,
                                caloriesKcal = r.caloriesKcal,
                                packetCount = result.packetCount,
                                timestampMs = result.timestampMs
                            )
                        )
                    }
                }
            }
        }
    }

    fun startScan() {
        scanner.startScan()
        gattManager.onScanStateChanged(scanner.isScanning.value)
    }

    fun stopScan() {
        scanner.stopScan()
        gattManager.onScanStateChanged(false)
    }

    fun connect(watch: DiscoveredWatch) {
        stopScan()
        healthAggregator.resetAll()
        _selectedWatch.value = watch
        _batteryPercent.value = null
        _batteryUpdatedAtMs.value = null
        _latestHeartRate.value = null
        _latestHeartRateUpdatedAtMs.value = null
        _latestSteps.value = null
        _latestStepsUpdatedAtMs.value = null
        _deviceInfo.value = StandardDeviceInfo()
        gattManager.connect(watch.device)
        scope.launch {
            val now = System.currentTimeMillis()
            dao.upsertDevice(
                DeviceEntity(
                    address = watch.address,
                    name = watch.name,
                    firmwareType = watch.advertInfo?.firmwareType,
                    mcuPlatform = watch.advertInfo?.platform?.code,
                    chipId = watch.advertInfo?.chipId,
                    functionMask = watch.advertInfo?.functionMask,
                    lastConnectedMs = now
                )
            )
            dao.insertSyncRecord(SyncRecordEntity(deviceAddress = watch.address, status = "CONNECT_INITIATED", timestampMs = now))
        }
    }

    suspend fun uploadWatchFace(bitmap: Bitmap, timePosition: Int, workDir: java.io.File? = null): Boolean {
        return watchFaceUploader.uploadWatchFace(
            sourceBitmap = bitmap,
            timePosition = timePosition,
            classicBtMac = classicBtMac,
            bleMac = _selectedWatch.value?.address,
            currentMtu = gattManager.currentChunkSize + 3,
            workDir = workDir,
            sendBleCommand = { cmdId, payload -> sendCommand(cmdId, payload) },
            writeMediaBytes = { bytes -> gattManager.writeCrrepaMediaBytes(bytes) }
        )
    }

    fun startHealthSession(type: HealthMetricType) = healthAggregator.startSession(type)
    fun completeHealthSession(type: HealthMetricType) = healthAggregator.completeSession(type)
    fun setRawPacketLogging(enabled: Boolean) = logger.setRawPacketLogging(enabled)

    suspend fun sendCommand(commandId: String, payload: ByteArray? = null): CommandResult {
        val connected = connectionState.value == ConnectionState.READY
        return commandEngine.execute(
            commandId = commandId,
            payload = payload,
            chunkSize = gattManager.currentChunkSize,
            isConnected = connected,
            writer = { bytes -> gattManager.writeCrrepaBytes(bytes) }
        )
    }

    fun saveWorkoutLog(mode: String, durationSeconds: Long, distanceMeters: Int, caloriesKcal: Int) {
        scope.launch {
            dao.insertWorkoutLog(
                WorkoutLogEntity(
                    mode = mode,
                    durationSeconds = durationSeconds,
                    distanceMeters = distanceMeters,
                    caloriesKcal = caloriesKcal,
                    timestampMs = System.currentTimeMillis()
                )
            )
        }
    }

    fun logWeight(weightKg: Double, notes: String = "") {
        scope.launch {
            val now = System.currentTimeMillis()
            dao.insertWeightReading(
                WeightReadingEntity(
                    localKey = "weight_$now",
                    weightKg = weightKg,
                    notes = notes,
                    timestampMs = now
                )
            )
        }
    }

    fun logNutrition(
        mealName: String,
        mealType: String,
        caloriesKcal: Int,
        proteinG: Double = 0.0,
        carbsG: Double = 0.0,
        fatG: Double = 0.0,
        fiberG: Double = 0.0,
        servingSize: String = "1 serving",
        notes: String = ""
    ) {
        scope.launch {
            val now = System.currentTimeMillis()
            dao.insertNutritionLog(
                NutritionLogEntity(
                    localKey = "meal_${now}_${mealName.hashCode()}",
                    mealName = mealName,
                    mealType = mealType,
                    caloriesKcal = caloriesKcal,
                    proteinG = proteinG,
                    carbsG = carbsG,
                    fatG = fatG,
                    fiberG = fiberG,
                    servingSize = servingSize,
                    notes = notes,
                    timestampMs = now
                )
            )
        }
    }

    fun logSyncEvent(status: String) {
        val addr = _selectedWatch.value?.address ?: "FireBoltt 039"
        scope.launch {
            dao.insertSyncRecord(SyncRecordEntity(deviceAddress = addr, status = status, timestampMs = System.currentTimeMillis()))
        }
    }

    fun reconnect() = gattManager.reconnect()
    fun disconnect() {
        healthAggregator.resetAll()
        gattManager.disconnect()
    }
    fun release() {
        healthAggregator.resetAll()
        gattManager.release()
    }
}
