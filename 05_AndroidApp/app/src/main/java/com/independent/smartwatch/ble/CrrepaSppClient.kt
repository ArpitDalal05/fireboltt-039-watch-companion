package com.independent.smartwatch.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import com.independent.smartwatch.diag.DiagnosticLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

/**
 * Direct Kotlin port of Da Fit's Classic Bluetooth SPP client `p082e5.a`.
 * Uses CRREPA's custom RFCOMM UUID `FE010000-1234-5678-ABCD-00805F9B34FB`
 * with fallback to standard SPP `00001101-0000-1000-8000-00805F9B34FB`.
 */
class CrrepaSppClient(
    private val logger: DiagnosticLogger
) {
    companion object {
        val UUID_CRREPA_SPP: UUID = UUID.fromString("FE010000-1234-5678-ABCD-00805F9B34FB")
        val UUID_STANDARD_SPP: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    private var socket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null
    private var inputStream: InputStream? = null

    val isConnected: Boolean
        get() = socket?.isConnected == true

    @SuppressLint("MissingPermission")
    suspend fun connect(macAddress: String, useStandardUuid: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        close()
        val adapter = BluetoothAdapter.getDefaultAdapter() ?: return@withContext false
        val device: BluetoothDevice = runCatching { adapter.getRemoteDevice(macAddress) }.getOrNull()
            ?: return@withContext false
        runCatching { adapter.cancelDiscovery() }

        val uuids = if (useStandardUuid) {
            listOf(UUID_STANDARD_SPP, UUID_CRREPA_SPP)
        } else {
            listOf(UUID_CRREPA_SPP, UUID_STANDARD_SPP)
        }

        for (uuid in uuids) {
            var candidate: BluetoothSocket? = null
            val connected = runCatching {
                val s = device.createInsecureRfcommSocketToServiceRecord(uuid)
                candidate = s
                s.connect()
                socket = s
                outputStream = s.outputStream
                inputStream = s.inputStream
                logger.ble("SppClient", "Connected Classic BT SPP to $macAddress ($uuid)")
                true
            }.getOrElse { ex ->
                runCatching { candidate?.close() }
                logger.warn("SppClient", "SPP connect failed for $uuid: ${ex.message}")
                false
            }
            if (connected) return@withContext true
        }
        false
    }

    suspend fun write(data: ByteArray): Boolean = withContext(Dispatchers.IO) {
        val out = outputStream ?: return@withContext false
        runCatching {
            out.write(data)
            out.flush()
            true
        }.getOrElse { ex ->
            logger.warn("SppClient", "SPP write failed: ${ex.message}")
            false
        }
    }

    fun close() {
        runCatching { inputStream?.close() }
        runCatching { outputStream?.close() }
        runCatching { socket?.close() }
        inputStream = null
        outputStream = null
        socket = null
    }
}
