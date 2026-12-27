package com.independent.smartwatch.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.os.Build
import com.independent.smartwatch.diag.DiagnosticLogger
import com.independent.smartwatch.protocol.CrrepaGattUuids

data class SubscriptionResult(
    val uuid: String,
    val mode: String,
    val success: Boolean,
    val detail: String
)

/**
 * Serialized CCCD (0x2902) notification/indication subscriber.
 * Verifies NOTIFY/INDICATE properties, selects the matching CCCD value,
 * and awaits onDescriptorWrite via GattOperationQueue.
 */
class NotificationManager(
    private val logger: DiagnosticLogger,
    private val queue: GattOperationQueue
) {
    companion object {
        private val ENABLE_NOTIFY_BYTES = byteArrayOf(0x01, 0x00)
        private val ENABLE_INDICATE_BYTES = byteArrayOf(0x02, 0x00)

        fun selectCccdValue(properties: Int): ByteArray? {
            val hasNotify = (properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0
            val hasIndicate = (properties and BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0
            return when {
                hasNotify -> ENABLE_NOTIFY_BYTES.copyOf()
                hasIndicate -> ENABLE_INDICATE_BYTES.copyOf()
                else -> null
            }
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun subscribeAll(
        gatt: BluetoothGatt,
        characteristics: List<BluetoothGattCharacteristic>
    ): List<SubscriptionResult> {
        val results = mutableListOf<SubscriptionResult>()
        for (ch in characteristics) {
            val uuidStr = ch.uuid.toString()
            val cccdValue = selectCccdValue(ch.properties)
            if (cccdValue == null) {
                logger.warn("NotifyMgr", "$uuidStr lacks NOTIFY/INDICATE (props=0x${ch.properties.toString(16)})")
                results.add(SubscriptionResult(uuidStr, "NONE", false, "No NOTIFY/INDICATE property"))
                continue
            }
            val mode = if (cccdValue.contentEquals(BluetoothGattDescriptor.ENABLE_INDICATION_VALUE)) "INDICATE" else "NOTIFY"

            val cccd = ch.getDescriptor(CrrepaGattUuids.CCCD)
            if (cccd == null) {
                logger.warn("NotifyMgr", "No 0x2902 CCCD descriptor on $uuidStr")
                results.add(SubscriptionResult(uuidStr, mode, false, "Missing 0x2902 CCCD"))
                continue
            }

            if (!gatt.setCharacteristicNotification(ch, true)) {
                logger.error("NotifyMgr", "setCharacteristicNotification failed for $uuidStr")
                results.add(SubscriptionResult(uuidStr, mode, false, "setCharacteristicNotification=false"))
                continue
            }

            val opResult = queue.enqueue(
                type = GattOpType.WRITE_DESCRIPTOR,
                label = "CCCD $mode $uuidStr",
                timeoutMs = 5000L
            ) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    gatt.writeDescriptor(cccd, cccdValue) == android.bluetooth.BluetoothStatusCodes.SUCCESS
                } else {
                    @Suppress("DEPRECATION")
                    cccd.value = cccdValue
                    @Suppress("DEPRECATION")
                    gatt.writeDescriptor(cccd)
                }
            }

            val ok = opResult is GattOpResult.Success
            results.add(SubscriptionResult(uuidStr, mode, ok, opResult.toString()))
        }
        return results
    }
}
