package com.independent.smartwatch.ble

import android.bluetooth.le.ScanRecord
import android.os.ParcelUuid
import java.nio.ByteBuffer
import java.nio.ByteOrder

enum class McuPlatform(val code: Int, val label: String) {
    UNKNOWN(0, "Unknown"),
    NORDIC(1, "Nordic"),
    HUNTERSUN(2, "Huntersun"),
    REALTEK(3, "Realtek"),
    GOODIX(4, "Goodix"),
    SIFLI(5, "Sifli"),
    JIELI(6, "Jieli"),
    BLUETRUM(7, "Bluetrum"),
    HISILICON(8, "Hisilicon");

    companion object {
        fun fromCode(code: Int): McuPlatform = entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}

data class CrrepaAdvertInfo(
    val firmwareType: String,
    val platform: McuPlatform,
    val chipId: Int,
    val functionMask: Int
)

object CrrepaAdvertisementParser {
    private val FEEA_PARCEL_UUID = ParcelUuid.fromString("0000feea-0000-1000-8000-00805f9b34fb")

    /**
     * Parses BLE AD Type 0x16 (Service Data 16-bit UUID 0xFEEA -> bytes 0xEA, 0xFE)
     * as verified in CRPScanRecordParser & com.crrepa.band.my.ble.band.cmd.parser.d.
     */
    fun parse(scanRecord: ScanRecord?): CrrepaAdvertInfo? {
        if (scanRecord == null) return null
        val bytes = scanRecord.bytes ?: return null
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        while (buf.remaining() > 2) {
            val len = buf.get().toInt() and 0xFF
            if (len == 0) break
            val type = buf.get().toInt() and 0xFF
            val payloadLen = len - 1
            if (payloadLen <= 0 || buf.remaining() < payloadLen) break
            if (type == 0x16 && payloadLen >= 8) {
                val data = ByteArray(payloadLen)
                buf.get(data)
                if (data[0] == 0xEA.toByte() && data[1] == 0xFE.toByte()) {
                    val fwType = String(data, 2, 3, Charsets.US_ASCII)
                    val platform = McuPlatform.fromCode(data[5].toInt() and 0xFF)
                    val chipId = data[6].toInt() and 0xFF
                    val funcMask = if (payloadLen > 8) {
                        ((data[8].toInt() and 0xFF) shl 8) or (data[7].toInt() and 0xFF)
                    } else {
                        data[7].toInt() and 0xFF
                    }
                    return CrrepaAdvertInfo(fwType, platform, chipId, funcMask)
                }
            } else {
                buf.position(buf.position() + payloadLen)
            }
        }
        // Fallback check on parsed serviceData map
        val svcData = scanRecord.getServiceData(FEEA_PARCEL_UUID)
        if (svcData != null && svcData.size >= 6) {
            val fwType = String(svcData, 0, 3, Charsets.US_ASCII)
            val platform = McuPlatform.fromCode(svcData[3].toInt() and 0xFF)
            val chipId = svcData[4].toInt() and 0xFF
            val funcMask = if (svcData.size >= 7) {
                ((svcData[6].toInt() and 0xFF) shl 8) or (svcData[5].toInt() and 0xFF)
            } else {
                svcData[5].toInt() and 0xFF
            }
            return CrrepaAdvertInfo(fwType, platform, chipId, funcMask)
        }
        return null
    }
}

/**
 * Validates whether a scanned BLE peripheral matches the primary supported smartwatch
 * (FireBoltt 039: 0xFEEA service data with "BFW" firmware prefix and Goodix MCU platform 4).
 */
object PrimaryWatchFilter {
    const val EXPECTED_DEVICE_NAME = "FireBoltt 039"
    const val EXPECTED_FIRMWARE_TYPE = "BFW"

    fun isSupportedWatch(deviceName: String?, advertInfo: CrrepaAdvertInfo?): Boolean {
        if (advertInfo == null) return false
        if (advertInfo.firmwareType != EXPECTED_FIRMWARE_TYPE) return false
        if (advertInfo.platform != McuPlatform.GOODIX) return false
        if (!deviceName.isNullOrBlank() && !deviceName.equals(EXPECTED_DEVICE_NAME, ignoreCase = true)) {
            return false
        }
        return true
    }
}
