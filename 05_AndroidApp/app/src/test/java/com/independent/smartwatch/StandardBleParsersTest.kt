package com.independent.smartwatch

import com.independent.smartwatch.protocol.CrrepaBloodPressureParser
import com.independent.smartwatch.protocol.CrrepaSleepParser
import com.independent.smartwatch.protocol.CrrepaStepParser
import com.independent.smartwatch.protocol.StandardBleParsers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StandardBleParsersTest {
    @Test
    fun battery_validRange() {
        assertEquals(0, StandardBleParsers.parseBatteryLevel(byteArrayOf(0x00)))
        assertEquals(85, StandardBleParsers.parseBatteryLevel(byteArrayOf(0x55)))
        assertEquals(100, StandardBleParsers.parseBatteryLevel(byteArrayOf(0x64)))
    }

    @Test
    fun battery_invalidOrEmpty() {
        assertNull(StandardBleParsers.parseBatteryLevel(byteArrayOf()))
        assertNull(StandardBleParsers.parseBatteryLevel(byteArrayOf(101.toByte())))
        assertNull(StandardBleParsers.parseBatteryLevel(byteArrayOf(0xFF.toByte())))
    }

    @Test
    fun heartRate_8bitWithContact() {
        // flags = 0x06 (8-bit, contact supported & detected), bpm = 72
        val hr = StandardBleParsers.parseHeartRateMeasurement(byteArrayOf(0x06, 72))
        requireNotNull(hr)
        assertFalse(hr.is16Bit)
        assertEquals(72, hr.bpm)
        assertEquals(true, hr.sensorContactDetected)
        assertNull(hr.energyExpendedKj)
        assertTrue(hr.rrIntervalsMs.isEmpty())
    }

    @Test
    fun heartRate_16bitWithEnergyAndRr() {
        // flags = 0x19 (16-bit + energy + RR), bpm = 300 (0x2C 0x01), energy = 500 (0xF4 0x01), rr = 1024 (0x00 0x04 -> 1000ms)
        val raw = byteArrayOf(0x19, 0x2C, 0x01, 0xF4.toByte(), 0x01, 0x00, 0x04)
        val hr = StandardBleParsers.parseHeartRateMeasurement(raw)
        requireNotNull(hr)
        assertTrue(hr.is16Bit)
        assertEquals(300, hr.bpm)
        assertNull(hr.sensorContactDetected)
        assertEquals(500, hr.energyExpendedKj)
        assertEquals(listOf(1000), hr.rrIntervalsMs)
    }

    @Test
    fun heartRate_truncatedReturnsNull() {
        assertNull(StandardBleParsers.parseHeartRateMeasurement(byteArrayOf(0x00)))
        assertNull(StandardBleParsers.parseHeartRateMeasurement(byteArrayOf(0x01, 0x48)))
        // Energy expended flag set (0x08) but missing 2 bytes
        assertNull(StandardBleParsers.parseHeartRateMeasurement(byteArrayOf(0x08, 70, 0x01)))
        // RR-interval flag set (0x10) with odd trailing byte
        assertNull(StandardBleParsers.parseHeartRateMeasurement(byteArrayOf(0x10, 70, 0x00)))
        // Zero BPM acquiring/invalid packet
        assertNull(StandardBleParsers.parseHeartRateMeasurement(byteArrayOf(0x00, 0x00)))
    }

    @Test
    fun fee1Steps_valid9And12ByteLe() {
        // steps=1234 (0xD2 0x04 0x00), dist=850 (0x52 0x03 0x00), cal=45 (0x2D 0x00 0x00)
        val raw9 = byteArrayOf(0xD2.toByte(), 0x04, 0x00, 0x52, 0x03, 0x00, 0x2D, 0x00, 0x00)
        val parsed9 = CrrepaStepParser.parseFee1Steps(raw9)
        requireNotNull(parsed9)
        assertEquals(1234, parsed9.steps)
        assertEquals(850, parsed9.distanceMeters)
        assertEquals(45, parsed9.caloriesKcal)
        assertNull(parsed9.timeMinutes)

        // With 3B LE time=18 (0x12 0x00 0x00)
        val raw12 = raw9 + byteArrayOf(0x12, 0x00, 0x00)
        val parsed12 = CrrepaStepParser.parseFee1Steps(raw12)
        requireNotNull(parsed12)
        assertEquals(18, parsed12.timeMinutes)
    }

    @Test
    fun fee1Steps_invalidLengthReturnsNull() {
        assertNull(CrrepaStepParser.parseFee1Steps(byteArrayOf(0x01, 0x02, 0x03)))
        assertNull(CrrepaStepParser.parseFee1Steps(byteArrayOf(0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x08, 0x09, 0x0A)))
    }

    @Test
    fun crrepaBloodPressure_y4u_validAndInvalid() {
        val bp = CrrepaBloodPressureParser.parse(byteArrayOf(0x00, 131.toByte(), 77))
        requireNotNull(bp)
        assertEquals(131, bp.systolicMmHg)
        assertEquals(77, bp.diastolicMmHg)
        assertNull(CrrepaBloodPressureParser.parse(byteArrayOf(0x00, 77, 131.toByte())))
        assertNull(CrrepaBloodPressureParser.parse(byteArrayOf(0x00, 120)))
    }

    @Test
    fun crrepaSleep_y4p_parses3ByteRecords() {
        // 23:00 Light (1), 23:15 Deep (2), 23:25 Sober (0) -> 15m light + 10m deep = 25m total
        val raw = byteArrayOf(
            0x01, 23, 0,
            0x02, 23, 15,
            0x00, 23, 25
        )
        val sleep = CrrepaSleepParser.parse(raw)
        requireNotNull(sleep)
        assertEquals(15, sleep.lightMinutes)
        assertEquals(10, sleep.deepMinutes)
        assertEquals(25, sleep.totalMinutes)
        assertNull(CrrepaSleepParser.parse(byteArrayOf(0x01, 0x02)))
    }
}
