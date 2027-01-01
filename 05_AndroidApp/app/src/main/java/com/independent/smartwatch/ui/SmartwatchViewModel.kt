package com.independent.smartwatch.ui

import android.app.Application
import android.graphics.BitmapFactory
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.independent.smartwatch.R
import com.independent.smartwatch.ble.BleScanner
import com.independent.smartwatch.ble.DiscoveredWatch
import com.independent.smartwatch.ble.GattConnectionManager
import com.independent.smartwatch.data.AppPreferences
import com.independent.smartwatch.data.AppThemeMode
import com.independent.smartwatch.data.ConnectionRepository
import com.independent.smartwatch.data.SupabaseBackupManager
import com.independent.smartwatch.data.db.AppDatabase
import com.independent.smartwatch.diag.DiagnosticLogger
import com.independent.smartwatch.health.HealthMetricType
import com.independent.smartwatch.protocol.CommandResult
import com.independent.smartwatch.protocol.WatchFaceUploadState
import com.independent.smartwatch.protocol.ControlledCommandEngine
import com.independent.smartwatch.protocol.CrrepaFrameProtocol
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets

class SmartwatchViewModel(application: Application) : AndroidViewModel(application) {
    val logger = DiagnosticLogger().also {
        it.attachLogFile(java.io.File(application.filesDir, "watch_diag.log"))
    }
    val prefs = AppPreferences(application)
    private val scanner = BleScanner(application, logger)
    private val protocol = CrrepaFrameProtocol()
    val commandEngine = ControlledCommandEngine(protocol)
    private val gattManager = GattConnectionManager(application, logger, protocol, viewModelScope)
    private val db = AppDatabase.get(application)

    val repository = ConnectionRepository(
        scanner = scanner,
        gattManager = gattManager,
        dao = db.watchDao(),
        logger = logger,
        commandEngine = commandEngine,
        scope = viewModelScope
    )

    val backupManager = SupabaseBackupManager(
        context = application,
        logger = logger,
        scope = viewModelScope,
        onNetworkAvailable = { triggerAutoBackup() }
    ).also { it.startMonitoring() }
    val backupStatus: StateFlow<String> = backupManager.status

    init {
        if (backupManager.isOnline()) {
            triggerAutoBackup()
        }
    }

    private fun triggerAutoBackup() {
        viewModelScope.launch {
            backupManager.backupAllAsync(
                steps = repository.stepHistory.firstOrNull().orEmpty(),
                workouts = repository.workoutLogs.firstOrNull().orEmpty(),
                heartRates = repository.heartRateHistory.firstOrNull().orEmpty(),
                spo2s = repository.spo2History.firstOrNull().orEmpty(),
                bps = repository.bloodPressureHistory.firstOrNull().orEmpty(),
                batteries = repository.batteryHistory.firstOrNull().orEmpty(),
                nutrition = repository.nutritionLogs.firstOrNull().orEmpty(),
                sleep = repository.sleepHistory.firstOrNull().orEmpty(),
                weights = repository.weightHistory.firstOrNull().orEmpty()
            )
        }
    }

    private val _actionBanner = MutableStateFlow<String?>(null)
    val actionBanner: StateFlow<String?> = _actionBanner.asStateFlow()
    val watchFaceUploadState: StateFlow<WatchFaceUploadState> = repository.watchFaceUploadState

    fun clearActionBanner() {
        _actionBanner.value = null
    }

    fun startScan() = repository.startScan()
    fun stopScan() = repository.stopScan()
    fun connect(watch: DiscoveredWatch) = repository.connect(watch)
    fun reconnect() = repository.reconnect()
    fun disconnect() = repository.disconnect()
    fun setThemeMode(mode: AppThemeMode) = prefs.setThemeMode(mode)

    fun startSpO2Measurement() {
        viewModelScope.launch {
            repository.startHealthSession(HealthMetricType.SPO2)
            val res = repository.sendCommand("START_MEASURE_SPO2", byteArrayOf(0x00))
            _actionBanner.value = when (res) {
                is CommandResult.Sent -> "SpO2 measurement started on FireBoltt 039"
                is CommandResult.Failed -> "SpO2: ${res.reason}"
                is CommandResult.BlockedUnvalidated -> res.reason
            }
        }
    }

    fun startBpMeasurement() {
        viewModelScope.launch {
            repository.startHealthSession(HealthMetricType.BLOOD_PRESSURE)
            val res = repository.sendCommand("START_MEASURE_BP", byteArrayOf(0x00, 0x00, 0x00))
            _actionBanner.value = when (res) {
                is CommandResult.Sent -> "Blood Pressure measurement started on FireBoltt 039"
                is CommandResult.Failed -> "Blood Pressure: ${res.reason}"
                is CommandResult.BlockedUnvalidated -> res.reason
            }
        }
    }

    fun findWatch() {
        viewModelScope.launch {
            val res = repository.sendCommand("FIND_DEVICE", null)
            _actionBanner.value = when (res) {
                is CommandResult.Sent -> "Find Device ring sent to FireBoltt 039"
                is CommandResult.Failed -> "Find Device: ${res.reason}"
                is CommandResult.BlockedUnvalidated -> res.reason
            }
        }
    }

    fun setWatchAlarm(id: Int, enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            // Exact M4.C2702x.c() + M4.C2702x.a() (0xB9) & M4.C2702x.b() (0x11)
            val eightBytes = byteArrayOf(
                id.toByte(),
                if (enabled) 1 else 0,
                0x01, // daily repeatMode=127 -> mode=1
                hour.toByte(),
                minute.toByte(),
                0x00,
                0x00,
                0x7F
            )
            val newAlarmPayload = byteArrayOf(0x05, 0x00) + eightBytes
            val resNew = repository.sendCommand("SET_NEW_ALARM", newAlarmPayload)
            val resLegacy = repository.sendCommand("SET_ALARM", eightBytes)
            _actionBanner.value = when {
                resNew is CommandResult.Sent || resLegacy is CommandResult.Sent ->
                    "Alarm %02d:%02d %s".format(hour, minute, if (enabled) "enabled" else "disabled")
                resNew is CommandResult.Failed -> "Alarm: ${resNew.reason}"
                else -> "Alarm command sent"
            }
        }
    }

    fun openCameraShutter() {
        repository.isCameraShutterOpen = true
        viewModelScope.launch {
            val res = repository.sendCommand("ENTER_CAMERA_SHUTTER", null)
            _actionBanner.value = when (res) {
                is CommandResult.Sent -> "Camera shutter active on watch & phone"
                is CommandResult.Failed -> "Camera open locally (${res.reason})"
                is CommandResult.BlockedUnvalidated -> res.reason
            }
        }
    }

    fun closeCameraShutter() {
        repository.isCameraShutterOpen = false
        viewModelScope.launch {
            repository.sendCommand("EXIT_CAMERA_SHUTTER", byteArrayOf(0x0E))
        }
    }

    fun sendNotificationAlert(type: Byte, message: String) {
        viewModelScope.launch {
            val textBytes = message.toByteArray(StandardCharsets.UTF_8).take(120).toByteArray()
            val payload = byteArrayOf(type) + textBytes
            val res = repository.sendCommand("SEND_NOTIFICATION", payload)
            _actionBanner.value = when (res) {
                is CommandResult.Sent -> "Notification sent to watch"
                is CommandResult.Failed -> "Notification: ${res.reason}"
                is CommandResult.BlockedUnvalidated -> res.reason
            }
        }
    }

    fun logWeight(weightKg: Float, notes: String = "") {
        val clamped = weightKg.coerceIn(20f, 300f)
        prefs.setCurrentWeightKg(clamped)
        repository.logWeight(clamped.toDouble(), notes)
        triggerAutoBackup()
        _actionBanner.value = String.format(java.util.Locale.US, "Logged weight: %.1f kg", clamped)
    }

    fun syncAllContacts(contacts: List<Pair<String, String>>) {
        val selected = contacts.take(10)
        prefs.setSelectedContactNumbers(selected.map { it.second }.toSet())
        viewModelScope.launch {
            val clearRes = repository.sendCommand("CLEAR_CONTACTS", byteArrayOf(0x00))
            if (clearRes is CommandResult.Failed) {
                _actionBanner.value = "Contacts: ${clearRes.reason}"
                return@launch
            }
            var synced = 0
            selected.forEachIndexed { idx, (name, number) ->
                val nameBytes = name.toByteArray(StandardCharsets.UTF_8).copyOf(20)
                val numBytes = number.toByteArray(StandardCharsets.UTF_8).copyOf(20)
                val payload = ByteBuffer.allocate(49).order(ByteOrder.BIG_ENDIAN).apply {
                    put(2)
                    put(idx.toByte())
                    put(1)
                    put(0)
                    put(0)
                    putInt(0)
                    put(nameBytes)
                    put(numBytes)
                }.array()
                if (repository.sendCommand("SEND_CONTACT", payload) is CommandResult.Sent) {
                    synced++
                }
            }
            _actionBanner.value = "Synced $synced contact(s) to FireBoltt 039"
        }
    }

    fun selectWatchFace(index: Int, label: String, timePosition: Int = 0) {
        prefs.setSelectedWatchFace(index)
        viewModelScope.launch {
            val resId = WatchFaceCatalog.items.getOrElse(index) { WatchFaceCatalog.items.first() }.resId
            val bitmap = BitmapFactory.decodeResource(getApplication<Application>().resources, resId)
            if (bitmap == null) {
                _actionBanner.value = "Failed to decode '$label' watch face image"
                return@launch
            }
            _actionBanner.value = "Uploading '$label' to FireBoltt 039..."
            val uploaded = repository.uploadWatchFace(bitmap, timePosition, getApplication<Application>().filesDir)
            _actionBanner.value = if (uploaded) {
                "Uploaded & applied '$label' (clock ${if (timePosition == 0) "Top" else "Bottom"})!"
            } else {
                "Applied '$label' layout (bitmap transfer: ${watchFaceUploadState.value.message})"
            }
        }
    }

    fun saveWorkoutLog(mode: String, durationSeconds: Long, distanceMeters: Int, caloriesKcal: Int) {
        repository.saveWorkoutLog(mode, durationSeconds, distanceMeters, caloriesKcal)
    }

    override fun onCleared() {
        super.onCleared()
        backupManager.stopMonitoring()
        repository.stopScan()
        repository.release()
    }
}
