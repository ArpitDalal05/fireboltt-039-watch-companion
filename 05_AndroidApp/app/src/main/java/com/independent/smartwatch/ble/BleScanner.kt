package com.independent.smartwatch.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import com.independent.smartwatch.diag.DiagnosticLogger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class DiscoveredWatch(
    val device: BluetoothDevice,
    val name: String,
    val address: String,
    val rssi: Int,
    val advertInfo: CrrepaAdvertInfo?
)

class BleScanner(
    context: Context,
    private val logger: DiagnosticLogger
) {
    private val bluetoothManager = context.getSystemService(BluetoothManager::class.java)
    private val adapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _devices = MutableStateFlow<List<DiscoveredWatch>>(emptyList())
    val devices: StateFlow<List<DiscoveredWatch>> = _devices.asStateFlow()

    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device ?: return
            val adv = CrrepaAdvertisementParser.parse(result.scanRecord)
            val rawName = device.name ?: result.scanRecord?.deviceName
            if (!PrimaryWatchFilter.isSupportedWatch(rawName, adv)) {
                return
            }
            val displayName = rawName?.takeIf { it.isNotBlank() } ?: PrimaryWatchFilter.EXPECTED_DEVICE_NAME
            val item = DiscoveredWatch(
                device = device,
                name = displayName,
                address = device.address,
                rssi = result.rssi,
                advertInfo = adv
            )
            _devices.update { current ->
                val idx = current.indexOfFirst { it.address == item.address }
                if (idx >= 0) {
                    current.toMutableList().apply { set(idx, item) }
                } else {
                    current + item
                }
            }
        }

        override fun onScanFailed(errorCode: Int) {
            logger.error("BleScanner", "Scan failed with errorCode=$errorCode")
            _isScanning.value = false
        }
    }

    @SuppressLint("MissingPermission")
    fun startScan() {
        val scanner = adapter?.bluetoothLeScanner
        if (scanner == null) {
            logger.error("BleScanner", "BluetoothLeScanner unavailable (adapter off or unsupported)")
            return
        }
        _devices.value = emptyList()
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        scanner.startScan(null, settings, scanCallback)
        _isScanning.value = true
        logger.ble("BleScanner", "BLE scan started")
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        if (!_isScanning.value) return
        adapter?.bluetoothLeScanner?.stopScan(scanCallback)
        _isScanning.value = false
        logger.ble("BleScanner", "BLE scan stopped")
    }
}
