package com.independent.smartwatch

import com.independent.smartwatch.diag.DiagnosticLogger
import com.independent.smartwatch.health.CompletedHealthResult
import com.independent.smartwatch.health.HealthMeasurementAggregator
import com.independent.smartwatch.health.HealthMetricType
import com.independent.smartwatch.health.HealthReading
import com.independent.smartwatch.health.MeasurementSessionState
import com.independent.smartwatch.protocol.StandardBleParsers
import com.independent.smartwatch.protocol.StepMeasurement
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthMeasurementAggregatorTest {

    @Test
    fun heartRateSession_consolidatesMultiplePacketsAndDeduplicatesIntoOneResult() = runBlocking {
        val logger = DiagnosticLogger()
        val aggregator = HealthMeasurementAggregator(
            logger = logger,
            scope = this,
            hrSettleDelayMs = 80L,
            requestTimeoutMs = 500L
        )
        val emitted = mutableListOf<CompletedHealthResult>()
        val collectJob = launch(start = CoroutineStart.UNDISPATCHED) { aggregator.completedResults.collect { emitted.add(it) } }

        val p1 = byteArrayOf(0x06, 71)
        val p2Dup = byteArrayOf(0x06, 71)
        val p3 = byteArrayOf(0x06, 74)

        aggregator.onHeartRatePacket(p1, StandardBleParsers.parseHeartRateMeasurement(p1))
        aggregator.onHeartRatePacket(p2Dup, StandardBleParsers.parseHeartRateMeasurement(p2Dup))
        aggregator.onHeartRatePacket(p3, StandardBleParsers.parseHeartRateMeasurement(p3))

        delay(150L)

        // Duplicate manual complete must not emit a second result
        assertNull(aggregator.completeSession(HealthMetricType.HEART_RATE))

        assertEquals(1, emitted.size)
        val res = emitted.first()
        assertEquals(HealthMetricType.HEART_RATE, res.type)
        assertEquals(2, res.packetCount) // p2Dup rejected
        assertEquals(74, (res.reading as HealthReading.HeartRate).bpm)

        val resultLogs = logger.logs.value.filter { it.message.startsWith("HEALTH_RESULT | type=HEART_RATE") }
        assertEquals(1, resultLogs.size)
        assertTrue(resultLogs.first().message.contains("value=74 | unit=bpm | status=COMPLETED | packets=2"))
        collectJob.cancel()
    }

    @Test
    fun heartRateSession_timeoutEmitsSingleTimeoutLog() = runBlocking {
        val logger = DiagnosticLogger()
        val aggregator = HealthMeasurementAggregator(
            logger = logger,
            scope = this,
            hrSettleDelayMs = 80L,
            requestTimeoutMs = 80L
        )
        val sessionId = aggregator.startSession(HealthMetricType.HEART_RATE)
        assertNotNull(sessionId)

        delay(160L)

        val status = aggregator.sessionStatuses.value[HealthMetricType.HEART_RATE]
        assertEquals(MeasurementSessionState.TIMEOUT, status?.state)
        val timeoutLogs = logger.logs.value.filter { it.message.contains("type=HEART_RATE | status=TIMEOUT") }
        assertEquals(1, timeoutLogs.size)
    }

    @Test
    fun spo2AndBloodPressure_sessionsDecodeCrrepaFramesWithoutFabrication() = runBlocking {
        val logger = DiagnosticLogger()
        val aggregator = HealthMeasurementAggregator(logger = logger, scope = this, requestTimeoutMs = 500L)
        val emitted = mutableListOf<CompletedHealthResult>()
        val collectJob = launch(start = CoroutineStart.UNDISPATCHED) { aggregator.completedResults.collect { emitted.add(it) } }

        assertTrue(aggregator.isProtocolSupported(HealthMetricType.SPO2))
        assertTrue(aggregator.isProtocolSupported(HealthMetricType.BLOOD_PRESSURE))

        assertNotNull(aggregator.startSession(HealthMetricType.SPO2))
        aggregator.onCrrepaFrame(0x6B, byteArrayOf(0x00, 98), byteArrayOf())

        assertNotNull(aggregator.startSession(HealthMetricType.BLOOD_PRESSURE))
        aggregator.onCrrepaFrame(0x69, byteArrayOf(0x00, 122, 78), byteArrayOf())

        delay(50L)

        assertEquals(2, emitted.size)
        assertEquals(98, (emitted[0].reading as HealthReading.SpO2).percent)
        val bp = emitted[1].reading as HealthReading.BloodPressure
        assertEquals(122, bp.systolicMmHg)
        assertEquals(78, bp.diastolicMmHg)
        collectJob.cancel()
    }

    @Test
    fun syntheticFixtures_spo2AndBloodPressureLogFormatsAndRangeValidation() = runBlocking {
        val logger = DiagnosticLogger()
        val aggregator = HealthMeasurementAggregator(logger = logger, scope = this)
        val emitted = mutableListOf<CompletedHealthResult>()
        val collectJob = launch(start = CoroutineStart.UNDISPATCHED) { aggregator.completedResults.collect { emitted.add(it) } }

        // Synthetic test fixture: SpO2 98%
        aggregator.onSpO2Sample(byteArrayOf(0x62), percent = 98, isFinal = true)
        // Synthetic test fixture: BP 118/76 mmHg
        aggregator.onBloodPressureSample(byteArrayOf(0x76, 0x4C), systolicMmHg = 118, diastolicMmHg = 76, isFinal = true)
        // Invalid BP (systolic <= diastolic)
        aggregator.onBloodPressureSample(byteArrayOf(0x46, 0x50), systolicMmHg = 70, diastolicMmHg = 80, isFinal = true)

        delay(50L)

        assertEquals(2, emitted.size)
        val logs = logger.logs.value.map { it.message }
        assertTrue(logs.any { it == "HEALTH_RESULT | type=SPO2 | value=98 | unit=% | status=COMPLETED | packets=1" })
        assertTrue(logs.any { it == "HEALTH_RESULT | type=BLOOD_PRESSURE | systolic=118 | diastolic=76 | unit=mmHg | status=COMPLETED | packets=1" })
        assertTrue(logs.any { it.contains("type=BLOOD_PRESSURE | status=FAILED") })
        collectJob.cancel()
    }

    @Test
    fun fee1Steps_deduplicatesIdenticalPayloads() = runBlocking {
        val logger = DiagnosticLogger()
        val aggregator = HealthMeasurementAggregator(logger = logger, scope = this)
        val emitted = mutableListOf<CompletedHealthResult>()
        val collectJob = launch(start = CoroutineStart.UNDISPATCHED) { aggregator.completedResults.collect { emitted.add(it) } }

        val s1 = StepMeasurement(steps = 500, distanceMeters = 350, caloriesKcal = 20)
        aggregator.onStepPacket(byteArrayOf(1), s1)
        aggregator.onStepPacket(byteArrayOf(1), s1) // duplicate
        aggregator.onStepPacket(byteArrayOf(2), s1.copy(steps = 510))

        delay(50L)

        assertEquals(2, emitted.size)
        collectJob.cancel()
    }

    @Test
    fun rawPacketLogging_suppressedByDefaultAndEnabledOnToggle() {
        val logger = DiagnosticLogger()
        logger.rawPacket("GattMgr", "RX 2A37: 06 48")
        assertTrue(logger.logs.value.isEmpty())

        logger.setRawPacketLogging(true)
        logger.rawPacket("GattMgr", "RX 2A37: 06 48")
        assertTrue(logger.logs.value.any { it.message.contains("RX 2A37: 06 48") })
    }
}
