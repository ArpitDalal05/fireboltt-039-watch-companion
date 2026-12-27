package com.independent.smartwatch.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.os.Build
import com.independent.smartwatch.diag.DiagnosticLogger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Serialized, MTU-chunked GATT write queue matching Da Fit's p093f5.g / p148k5.c pattern.
 */
class BleWriteQueue(private val logger: DiagnosticLogger) {
    private val writeMutex = Mutex()
    private var pendingWrite: CompletableDeferred<Int>? = null

    var chunkSize: Int = 20
        private set

    fun updateMtu(mtu: Int, cap: Int = 250) {
        val usable = minOf(mtu, cap) - 3
        chunkSize = if (usable <= 0) 20 else usable - (usable % 4)
        logger.ble("BleWriteQueue", "Updated MTU=$mtu -> chunkSize=$chunkSize")
    }

    fun resetMtu() {
        chunkSize = 20
    }

    fun cancelPending() {
        pendingWrite?.cancel()
        pendingWrite = null
    }

    @SuppressLint("MissingPermission")
    suspend fun writePacket(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        data: ByteArray,
        writeType: Int = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
    ): Boolean = writeMutex.withLock {
        var offset = 0
        while (offset < data.size) {
            val len = minOf(chunkSize, data.size - offset)
            val chunk = data.copyOfRange(offset, offset + len)
            val deferred = CompletableDeferred<Int>()
            pendingWrite = deferred

            val initiated = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeCharacteristic(characteristic, chunk, writeType) ==
                    android.bluetooth.BluetoothStatusCodes.SUCCESS
            } else {
                @Suppress("DEPRECATION")
                characteristic.value = chunk
                characteristic.writeType = writeType
                @Suppress("DEPRECATION")
                gatt.writeCharacteristic(characteristic)
            }

            if (!initiated) {
                pendingWrite = null
                logger.error("BleWriteQueue", "writeCharacteristic failed to initiate at offset=$offset")
                return@withLock false
            }

            val status = withTimeoutOrNull(5000L) { deferred.await() }
            if (status != BluetoothGatt.GATT_SUCCESS) {
                pendingWrite = null
                logger.error("BleWriteQueue", "writeCharacteristic callback error status=$status")
                return@withLock false
            }
            offset += len
        }
        true
    }

    fun onCharacteristicWrite(status: Int) {
        pendingWrite?.complete(status)
        pendingWrite = null
    }
}
