package com.independent.smartwatch.protocol

import java.util.UUID

/**
 * Verified GATT UUID constants from Da Fit static analysis (G4.a, p170m5.b)
 * and physical FireBoltt 039 GATT discovery.
 */
object CrrepaGattUuids {
    val CCCD: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    // Primary proprietary service & characteristics (feea)
    val SERVICE_FEEA: UUID = UUID.fromString("0000feea-0000-1000-8000-00805f9b34fb")
    val CHAR_FEE1_NOTIFY: UUID = UUID.fromString("0000fee1-0000-1000-8000-00805f9b34fb")
    val CHAR_FEE2_WRITE: UUID = UUID.fromString("0000fee2-0000-1000-8000-00805f9b34fb")
    val CHAR_FEE3_NOTIFY: UUID = UUID.fromString("0000fee3-0000-1000-8000-00805f9b34fb")
    val CHAR_FEE5_WRITE: UUID = UUID.fromString("0000fee5-0000-1000-8000-00805f9b34fb")
    val CHAR_FEE6_WRITE: UUID = UUID.fromString("0000fee6-0000-1000-8000-00805f9b34fb")
    val CHAR_FEE7_NOTIFY: UUID = UUID.fromString("0000fee7-0000-1000-8000-00805f9b34fb")
    val CHAR_FEE8_NOTIFY: UUID = UUID.fromString("0000fee8-0000-1000-8000-00805f9b34fb")
    val CHAR_FEE9_NOTIFY_WRITE: UUID = UUID.fromString("0000fee9-0000-1000-8000-00805f9b34fb")

    // Secondary proprietary service (3802 / 4a02)
    val SERVICE_3802: UUID = UUID.fromString("00003802-0000-1000-8000-00805f9b34fb")
    val CHAR_4A02_NOTIFY_WRITE: UUID = UUID.fromString("00004a02-0000-1000-8000-00805f9b34fb")

    // Standard Bluetooth SIG services
    val SERVICE_DEVICE_INFO: UUID = UUID.fromString("0000180a-0000-1000-8000-00805f9b34fb")
    val CHAR_MODEL_NUMBER: UUID = UUID.fromString("00002a24-0000-1000-8000-00805f9b34fb")
    val CHAR_SERIAL_NUMBER: UUID = UUID.fromString("00002a25-0000-1000-8000-00805f9b34fb")
    val CHAR_HARDWARE_REV: UUID = UUID.fromString("00002a27-0000-1000-8000-00805f9b34fb")
    val CHAR_FIRMWARE_REV: UUID = UUID.fromString("00002a28-0000-1000-8000-00805f9b34fb")
    val CHAR_MANUFACTURER: UUID = UUID.fromString("00002a29-0000-1000-8000-00805f9b34fb")

    val SERVICE_BATTERY: UUID = UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
    val CHAR_BATTERY_LEVEL: UUID = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")

    val SERVICE_HEART_RATE: UUID = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
    val CHAR_HEART_RATE_MEASUREMENT: UUID = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
}

data class HeartRateMeasurement(
    val bpm: Int,
    val is16Bit: Boolean,
    val sensorContactDetected: Boolean?,
    val energyExpendedKj: Int?,
    val rrIntervalsMs: List<Int>
)

data class StepMeasurement(
    val steps: Int,
    val distanceMeters: Int,
    val caloriesKcal: Int,
    val timeMinutes: Int? = null
)

data class BloodPressureMeasurement(
    val systolicMmHg: Int,
    val diastolicMmHg: Int
)

data class SleepSummary(
    val soberMinutes: Int,
    val lightMinutes: Int,
    val deepMinutes: Int,
    val remMinutes: Int,
    val totalMinutes: Int
)

sealed interface ProtocolError {
    data class InvalidPrefix(val raw: ByteArray) : ProtocolError
    data class InvalidLength(val declaredLength: Int, val raw: ByteArray) : ProtocolError
    data class IncompleteFrame(val raw: ByteArray) : ProtocolError
    data class UnknownOpcode(val opcode: Int, val payload: ByteArray, val raw: ByteArray) : ProtocolError
    data class InvalidStandardPayload(val uuid: String, val raw: ByteArray) : ProtocolError
}

sealed interface WatchProtocolEvent {
    data class StandardBattery(val percent: Int) : WatchProtocolEvent
    data class StandardHeartRate(val measurement: HeartRateMeasurement, val raw: ByteArray = byteArrayOf()) : WatchProtocolEvent
    data class StandardDeviceInfoField(val uuid: UUID, val value: String) : WatchProtocolEvent
    data class CrrepaSteps(val measurement: StepMeasurement, val raw: ByteArray) : WatchProtocolEvent
    data class CrrepaFrame(val opcode: Int, val payload: ByteArray, val raw: ByteArray) : WatchProtocolEvent
    data class RawNotification(val characteristicUuid: String, val payload: ByteArray) : WatchProtocolEvent
    data class Error(val error: ProtocolError) : WatchProtocolEvent
}

object StandardBleParsers {
    /**
     * Parses 0x2A19 Battery Level (0..100). Returns null if empty or out of range.
     */
    fun parseBatteryLevel(value: ByteArray): Int? {
        if (value.isEmpty()) return null
        val pct = value[0].toInt() and 0xFF
        return if (pct in 0..100) pct else null
    }

    /**
     * Parses Bluetooth SIG 0x2A37 Heart Rate Measurement according to GATT specification:
     * Bit 0: 0 = UINT8 HR, 1 = UINT16 HR (LE)
     * Bits 1-2: Sensor Contact Status (bit 2 = supported, bit 1 = detected)
     * Bit 3: Energy Expended Present (UINT16 LE)
     * Bit 4: RR-Interval Present (one or more UINT16 LE in 1/1024 s units)
     */
    fun parseHeartRateMeasurement(value: ByteArray): HeartRateMeasurement? {
        if (value.size < 2) return null
        val flags = value[0].toInt() and 0xFF
        val is16Bit = (flags and 0x01) != 0
        var offset = 1

        val bpm = if (is16Bit) {
            if (value.size < offset + 2) return null
            val v = (value[offset].toInt() and 0xFF) or ((value[offset + 1].toInt() and 0xFF) shl 8)
            offset += 2
            v
        } else {
            val v = value[offset].toInt() and 0xFF
            offset += 1
            v
        }
        if (bpm <= 0 || bpm > 350) return null

        val contactSupported = (flags and 0x04) != 0
        val sensorContact = if (contactSupported) (flags and 0x02) != 0 else null

        var energyExpended: Int? = null
        if ((flags and 0x08) != 0) {
            if (value.size < offset + 2) return null
            energyExpended = (value[offset].toInt() and 0xFF) or ((value[offset + 1].toInt() and 0xFF) shl 8)
            offset += 2
        }

        val rrList = mutableListOf<Int>()
        if ((flags and 0x10) != 0) {
            val remaining = value.size - offset
            if (remaining < 2 || remaining % 2 != 0) return null
            while (value.size >= offset + 2) {
                val rawRr = (value[offset].toInt() and 0xFF) or ((value[offset + 1].toInt() and 0xFF) shl 8)
                rrList.add((rawRr * 1000) / 1024)
                offset += 2
            }
        }

        return HeartRateMeasurement(
            bpm = bpm,
            is16Bit = is16Bit,
            sensorContactDetected = sensorContact,
            energyExpendedKj = energyExpended,
            rrIntervalsMs = rrList
        )
    }
}

/**
 * Source-confirmed CRREPA FEE1 step parser matching Y4.S.b(byte[]):
 * 3-byte Little-Endian fields: steps (0..2), distance (3..5), calories (6..8), optional time (9..11).
 * Note: Live FireBoltt 039 FEE1 payload validation is pending HCI capture.
 */
object CrrepaStepParser {
    private fun le24(b: ByteArray, offset: Int): Int {
        return (b[offset].toInt() and 0xFF) or
            ((b[offset + 1].toInt() and 0xFF) shl 8) or
            ((b[offset + 2].toInt() and 0xFF) shl 16)
    }

    fun parseFee1Steps(value: ByteArray): StepMeasurement? {
        if (value.size < 9 || value.size % 3 != 0) return null
        val steps = le24(value, 0)
        val distance = le24(value, 3)
        val calories = le24(value, 6)
        val time = if (value.size >= 12) le24(value, 9) else null
        return StepMeasurement(
            steps = steps,
            distanceMeters = distance,
            caloriesKcal = calories,
            timeMinutes = time
        )
    }
}

/**
 * Exact Da Fit M4.C0.b() (0x31 Time Sync GMT+8 BE) and M4.C0.c() (0xBB Timezone Offset LE).
 */
object CrrepaTimeSyncEncoder {
    fun buildTimeSyncPayload(nowMs: Long = System.currentTimeMillis()): ByteArray {
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
        val localStr = fmt.format(java.util.Date(nowMs))
        fmt.timeZone = java.util.TimeZone.getTimeZone("GMT+8")
        val gmt8Sec = (fmt.parse(localStr)?.time ?: nowMs) / 1000L
        return byteArrayOf(
            ((gmt8Sec shr 24) and 0xFF).toByte(),
            ((gmt8Sec shr 16) and 0xFF).toByte(),
            ((gmt8Sec shr 8) and 0xFF).toByte(),
            (gmt8Sec and 0xFF).toByte(),
            0x08
        )
    }

    fun buildTimezoneOffsetPayload(nowMs: Long = System.currentTimeMillis()): ByteArray {
        val offsetSec = java.util.TimeZone.getDefault().getOffset(nowMs) / 1000
        return byteArrayOf(
            0x07,
            0x00,
            (offsetSec and 0xFF).toByte(),
            ((offsetSec shr 8) and 0xFF).toByte(),
            ((offsetSec shr 16) and 0xFF).toByte(),
            ((offsetSec shr 24) and 0xFF).toByte()
        )
    }
}

/**
 * Source-confirmed CRREPA Blood Pressure parser matching Y4.u (classes9.dex):
 * Expects 3 bytes: [status/tag, sbp, dbp].
 */
object CrrepaBloodPressureParser {
    fun parse(value: ByteArray): BloodPressureMeasurement? {
        if (value.size != 3) return null
        val sbp = value[1].toInt() and 0xFF
        val dbp = value[2].toInt() and 0xFF
        if (sbp !in 50..260 || dbp !in 30..180 || sbp <= dbp) return null
        return BloodPressureMeasurement(systolicMmHg = sbp, diastolicMmHg = dbp)
    }
}

/**
 * Source-confirmed CRREPA Sleep parser matching Y4.P.a(byte[], boolean):
 * 3-byte records: [state (0=sober,1=light,2=deep,3=rem), hour%24, minute].
 */
object CrrepaSleepParser {
    fun parse(value: ByteArray): SleepSummary? {
        if (value.isEmpty() || value.size % 3 != 0) return null
        var prevState = -1
        var prevH = 0
        var prevM = 0
        var sober = 0
        var light = 0
        var deep = 0
        var rem = 0
        for (i in value.indices step 3) {
            val state = value[i].toInt() and 0xFF
            val h = (value[i + 1].toInt() and 0xFF) % 24
            val m = value[i + 2].toInt() and 0xFF
            if (m >= 60) continue
            val delta = ((h * 60 + m) - (prevH * 60 + prevM)).let { if (it < 0) it + 1440 else it }
            if (prevState >= 0 && delta > 0) {
                when (prevState) {
                    0 -> sober += delta
                    1 -> light += delta
                    2 -> deep += delta
                    3 -> rem += delta
                }
            }
            prevState = state
            prevH = h
            prevM = m
        }
        val total = light + deep + rem
        if (total == 0 && sober == 0) return null
        return SleepSummary(
            soberMinutes = sober,
            lightMinutes = light,
            deepMinutes = deep,
            remMinutes = rem,
            totalMinutes = total
        )
    }
}

/**
 * Stateful CRREPA 0xFE 0xEA frame reassembler matching f5.b.c2() and f5.b.a(BB)I.
 * Preserves raw bytes on all malformed/incomplete/unknown packets.
 */
class CrrepaFrameReassembler {
    private val buffer = mutableListOf<Byte>()
    private var expectedLen = 0

    fun calcTotalLength(b2: Byte, b3: Byte): Int {
        val u2 = b2.toInt() and 0xFF
        val u3 = b3.toInt() and 0xFF
        return if (u2 == 0x10) u3 else ((u2 and 0x01) shl 8) or u3
    }

    @Synchronized
    fun feed(chunk: ByteArray): List<WatchProtocolEvent> {
        val events = mutableListOf<WatchProtocolEvent>()
        if (chunk.isEmpty()) return events
        chunk.forEach { buffer.add(it) }

        while (buffer.isNotEmpty()) {
            if (expectedLen == 0) {
                if (buffer[0] != 0xFE.toByte() || (buffer.size >= 2 && buffer[1] != 0xEA.toByte())) {
                    val raw = buffer.toByteArray()
                    buffer.clear()
                    events.add(WatchProtocolEvent.Error(ProtocolError.InvalidPrefix(raw)))
                    break
                }
                if (buffer.size < 4) {
                    break
                }
                val totalLen = calcTotalLength(buffer[2], buffer[3])
                if (totalLen < 5) {
                    val raw = buffer.toByteArray()
                    buffer.clear()
                    expectedLen = 0
                    events.add(WatchProtocolEvent.Error(ProtocolError.InvalidLength(totalLen, raw)))
                    break
                }
                expectedLen = totalLen
            }

            if (buffer.size < expectedLen) {
                break
            }

            val frame = ByteArray(expectedLen) { idx -> buffer[idx] }
            repeat(expectedLen) { buffer.removeAt(0) }
            expectedLen = 0

            val opcode = frame[4].toInt() and 0xFF
            val payload = frame.copyOfRange(5, frame.size)
            events.add(WatchProtocolEvent.CrrepaFrame(opcode = opcode, payload = payload, raw = frame))
        }
        return events
    }

    @Synchronized
    fun reset(): ByteArray? {
        if (buffer.isEmpty()) return null
        val leftover = buffer.toByteArray()
        buffer.clear()
        expectedLen = 0
        return leftover
    }
}

interface WatchProtocol {
    fun encodeFrame(opcode: Int, payload: ByteArray?, chunkSize: Int): ByteArray
    fun onCharacteristicChanged(uuid: UUID, value: ByteArray): List<WatchProtocolEvent>
    fun resetReassembly()
}

class CrrepaFrameProtocol : WatchProtocol {
    private val fee3Reassembler = CrrepaFrameReassembler()

    override fun encodeFrame(opcode: Int, payload: ByteArray?, chunkSize: Int): ByteArray {
        val len = payload?.size ?: 0
        val totalLen = len + 5
        val frame = ByteArray(totalLen)
        frame[0] = 0xFE.toByte()
        frame[1] = 0xEA.toByte()
        frame[2] = when {
            chunkSize == 20 -> 0x10.toByte()
            totalLen > 255 -> ((totalLen shr 8) + 0x20).toByte()
            else -> 0x20.toByte()
        }
        frame[3] = (totalLen and 0xFF).toByte()
        frame[4] = (opcode and 0xFF).toByte()
        if (payload != null && len > 0) {
            payload.copyInto(frame, destinationOffset = 5)
        }
        return frame
    }

    override fun onCharacteristicChanged(uuid: UUID, value: ByteArray): List<WatchProtocolEvent> {
        return when (uuid) {
            CrrepaGattUuids.CHAR_BATTERY_LEVEL -> {
                val pct = StandardBleParsers.parseBatteryLevel(value)
                if (pct != null) listOf(WatchProtocolEvent.StandardBattery(pct))
                else listOf(WatchProtocolEvent.Error(ProtocolError.InvalidStandardPayload(uuid.toString(), value)))
            }
            CrrepaGattUuids.CHAR_HEART_RATE_MEASUREMENT -> {
                val hr = StandardBleParsers.parseHeartRateMeasurement(value)
                if (hr != null) listOf(WatchProtocolEvent.StandardHeartRate(hr, value))
                else listOf(WatchProtocolEvent.Error(ProtocolError.InvalidStandardPayload(uuid.toString(), value)))
            }
            CrrepaGattUuids.CHAR_FEE1_NOTIFY -> {
                val steps = CrrepaStepParser.parseFee1Steps(value)
                if (steps != null) listOf(WatchProtocolEvent.CrrepaSteps(steps, value))
                else listOf(WatchProtocolEvent.Error(ProtocolError.InvalidStandardPayload(uuid.toString(), value)))
            }
            CrrepaGattUuids.CHAR_FEE3_NOTIFY -> fee3Reassembler.feed(value)
            else -> listOf(WatchProtocolEvent.RawNotification(uuid.toString(), value))
        }
    }

    override fun resetReassembly() {
        fee3Reassembler.reset()
    }
}
