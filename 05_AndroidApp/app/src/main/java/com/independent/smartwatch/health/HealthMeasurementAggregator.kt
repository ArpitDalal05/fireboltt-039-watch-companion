package com.independent.smartwatch.health

import com.independent.smartwatch.diag.DiagnosticLogger
import com.independent.smartwatch.protocol.CrrepaBloodPressureParser
import com.independent.smartwatch.protocol.HeartRateMeasurement
import com.independent.smartwatch.protocol.StepMeasurement
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class HealthMetricType {
    HEART_RATE,
    SPO2,
    BLOOD_PRESSURE,
    STEPS
}

enum class MeasurementSessionState {
    IDLE,
    REQUESTED,
    RECEIVING,
    COMPLETED,
    FAILED,
    TIMEOUT
}

sealed interface HealthReading {
    data class HeartRate(
        val bpm: Int,
        val sensorContactDetected: Boolean?,
        val energyExpendedKj: Int?,
        val rrIntervalsMs: List<Int>
    ) : HealthReading

    data class SpO2(val percent: Int) : HealthReading

    data class BloodPressure(val systolicMmHg: Int, val diastolicMmHg: Int) : HealthReading

    data class Steps(
        val steps: Int,
        val distanceMeters: Int,
        val caloriesKcal: Int,
        val timeMinutes: Int?
    ) : HealthReading
}

data class MeasurementSessionStatus(
    val type: HealthMetricType,
    val sessionId: String? = null,
    val state: MeasurementSessionState = MeasurementSessionState.IDLE,
    val packetCount: Int = 0,
    val lastError: String? = null,
    val isProtocolBlocked: Boolean = false,
    val updatedAtMs: Long = 0L
)

data class CompletedHealthResult(
    val sessionId: String,
    val type: HealthMetricType,
    val reading: HealthReading,
    val packetCount: Int,
    val timestampMs: Long
)

/**
 * Dedicated health measurement aggregation layer.
 * Consolidates multiple BLE notifications/samples into one completed measurement
 * per session, enforces lifecycle transitions, rejects duplicate packets/completions,
 * and emits exactly one HEALTH_RESULT log per completed/failed/timed-out session.
 */
class HealthMeasurementAggregator(
    private val logger: DiagnosticLogger,
    private val scope: CoroutineScope,
    private val hrSettleDelayMs: Long = 2_500L,
    private val requestTimeoutMs: Long = 45_000L,
    private val nowMs: () -> Long = { System.currentTimeMillis() }
) {
    private class ActiveSession(
        val sessionId: String,
        val type: HealthMetricType,
        var state: MeasurementSessionState,
        var packetCount: Int = 0,
        var lastRawPayload: ByteArray? = null,
        var latestValidReading: HealthReading? = null,
        var settled: Boolean = false,
        var settleJob: Job? = null,
        var timeoutJob: Job? = null
    )

    private val sessions = mutableMapOf<HealthMetricType, ActiveSession>()
    private var lastPublishedStepSignature: Triple<Int, Int, Int>? = null

    private val _sessionStatuses = MutableStateFlow(
        mapOf(
            HealthMetricType.HEART_RATE to MeasurementSessionStatus(HealthMetricType.HEART_RATE),
            HealthMetricType.SPO2 to MeasurementSessionStatus(HealthMetricType.SPO2),
            HealthMetricType.BLOOD_PRESSURE to MeasurementSessionStatus(HealthMetricType.BLOOD_PRESSURE),
            HealthMetricType.STEPS to MeasurementSessionStatus(HealthMetricType.STEPS)
        )
    )
    val sessionStatuses: StateFlow<Map<HealthMetricType, MeasurementSessionStatus>> = _sessionStatuses.asStateFlow()

    private val _completedResults = MutableSharedFlow<CompletedHealthResult>(extraBufferCapacity = 32)
    val completedResults: SharedFlow<CompletedHealthResult> = _completedResults.asSharedFlow()

    fun isProtocolSupported(type: HealthMetricType): Boolean = true

    @Synchronized
    fun startSession(type: HealthMetricType): String? {
        if (!isProtocolSupported(type)) {
            val reason = "Protocol unverified (awaiting HCI capture)"
            logger.warn("HealthAgg", "HEALTH_RESULT | type=${type.name} | status=FAILED | reason=$reason | packets=0")
            updateStatus(
                MeasurementSessionStatus(
                    type = type,
                    state = MeasurementSessionState.FAILED,
                    packetCount = 0,
                    lastError = reason,
                    isProtocolBlocked = true,
                    updatedAtMs = nowMs()
                )
            )
            return null
        }

        cancelJobs(sessions[type])
        val sessionId = "${type.name}_${nowMs()}_${UUID.randomUUID().toString().take(8)}"
        val session = ActiveSession(
            sessionId = sessionId,
            type = type,
            state = MeasurementSessionState.REQUESTED
        )
        sessions[type] = session
        session.timeoutJob = scope.launch {
            delay(requestTimeoutMs)
            onSessionTimeout(type, sessionId)
        }
        updateStatus(
            MeasurementSessionStatus(
                type = type,
                sessionId = sessionId,
                state = MeasurementSessionState.REQUESTED,
                packetCount = 0,
                updatedAtMs = nowMs()
            )
        )
        return sessionId
    }

    @Synchronized
    fun onHeartRatePacket(raw: ByteArray, measurement: HeartRateMeasurement?) {
        val session = getOrCreateReceivingSession(HealthMetricType.HEART_RATE)
        if (session.settled) return

        // Reject exact duplicate consecutive packets (e.g. duplicate callback/retransmission)
        if (session.lastRawPayload?.contentEquals(raw) == true) {
            return
        }
        session.lastRawPayload = raw.copyOf()
        session.packetCount += 1

        if (measurement == null || measurement.bpm <= 0) {
            if (session.latestValidReading == null) {
                session.state = MeasurementSessionState.RECEIVING
                updateStatus(
                    MeasurementSessionStatus(
                        type = HealthMetricType.HEART_RATE,
                        sessionId = session.sessionId,
                        state = MeasurementSessionState.RECEIVING,
                        packetCount = session.packetCount,
                        lastError = "Waiting for valid 2A37 BPM sample",
                        updatedAtMs = nowMs()
                    )
                )
            }
            return
        }

        session.timeoutJob?.cancel()
        session.state = MeasurementSessionState.RECEIVING
        session.latestValidReading = HealthReading.HeartRate(
            bpm = measurement.bpm,
            sensorContactDetected = measurement.sensorContactDetected,
            energyExpendedKj = measurement.energyExpendedKj,
            rrIntervalsMs = measurement.rrIntervalsMs
        )

        updateStatus(
            MeasurementSessionStatus(
                type = HealthMetricType.HEART_RATE,
                sessionId = session.sessionId,
                state = MeasurementSessionState.RECEIVING,
                packetCount = session.packetCount,
                updatedAtMs = nowMs()
            )
        )

        scheduleSettleCompletion(session)
    }

    /**
     * Routes incoming FEE3 CRREPA frames to active SpO2 or Blood Pressure measurement sessions.
     */
    @Synchronized
    fun onCrrepaFrame(opcode: Int, payload: ByteArray, raw: ByteArray) {
        val bpSession = sessions[HealthMetricType.BLOOD_PRESSURE]
        if (bpSession != null && !bpSession.settled &&
            (bpSession.state == MeasurementSessionState.REQUESTED || bpSession.state == MeasurementSessionState.RECEIVING)
        ) {
            val bp = CrrepaBloodPressureParser.parse(payload) ?: run {
                if (payload.size == 2) {
                    val sbp = payload[0].toInt() and 0xFF
                    val dbp = payload[1].toInt() and 0xFF
                    if (sbp in 50..260 && dbp in 30..180 && sbp > dbp) {
                        com.independent.smartwatch.protocol.BloodPressureMeasurement(sbp, dbp)
                    } else null
                } else null
            }
            if (bp != null) {
                onBloodPressureSample(raw, bp.systolicMmHg, bp.diastolicMmHg, isFinal = true)
                return
            }
        }
        val spo2Session = sessions[HealthMetricType.SPO2]
        if (spo2Session != null && !spo2Session.settled &&
            (spo2Session.state == MeasurementSessionState.REQUESTED || spo2Session.state == MeasurementSessionState.RECEIVING)
        ) {
            val pct = when {
                payload.size == 1 -> payload[0].toInt() and 0xFF
                payload.size >= 2 && (payload[0].toInt() and 0xFF) in setOf(0, 1, 2) -> payload[1].toInt() and 0xFF
                else -> -1
            }
            if (pct in 50..100) {
                onSpO2Sample(raw, pct, isFinal = true)
                return
            }
        }
    }

    @Synchronized
    fun onInvalidPacket(type: HealthMetricType, reason: String) {
        val session = sessions[type]
        if (session == null || session.settled) {
            logger.warn("HealthAgg", "HEALTH_RESULT | type=${type.name} | status=FAILED | reason=$reason | packets=1")
            updateStatus(
                MeasurementSessionStatus(
                    type = type,
                    state = MeasurementSessionState.FAILED,
                    packetCount = 1,
                    lastError = reason,
                    isProtocolBlocked = !isProtocolSupported(type),
                    updatedAtMs = nowMs()
                )
            )
            return
        }
        session.packetCount += 1
        if (session.latestValidReading == null) {
            session.state = MeasurementSessionState.FAILED
            session.settled = true
            cancelJobs(session)
            logger.warn("HealthAgg", "HEALTH_RESULT | type=${type.name} | status=FAILED | reason=$reason | packets=${session.packetCount}")
            updateStatus(
                MeasurementSessionStatus(
                    type = type,
                    sessionId = session.sessionId,
                    state = MeasurementSessionState.FAILED,
                    packetCount = session.packetCount,
                    lastError = reason,
                    updatedAtMs = nowMs()
                )
            )
        }
    }

    @Synchronized
    fun onSpO2Sample(raw: ByteArray, percent: Int, isFinal: Boolean = true) {
        if (percent !in 50..100) {
            onInvalidPacket(HealthMetricType.SPO2, "SpO2 out of valid range (50..100): $percent")
            return
        }
        val session = getOrCreateReceivingSession(HealthMetricType.SPO2)
        if (session.settled) return
        if (session.lastRawPayload?.contentEquals(raw) == true) return
        session.lastRawPayload = raw.copyOf()
        session.packetCount += 1
        session.state = MeasurementSessionState.RECEIVING
        session.latestValidReading = HealthReading.SpO2(percent)
        if (isFinal) {
            completeSession(HealthMetricType.SPO2)
        } else {
            updateStatus(
                MeasurementSessionStatus(
                    type = HealthMetricType.SPO2,
                    sessionId = session.sessionId,
                    state = MeasurementSessionState.RECEIVING,
                    packetCount = session.packetCount,
                    updatedAtMs = nowMs()
                )
            )
        }
    }

    @Synchronized
    fun onBloodPressureSample(raw: ByteArray, systolicMmHg: Int, diastolicMmHg: Int, isFinal: Boolean = true) {
        if (systolicMmHg !in 50..260 || diastolicMmHg !in 30..180 || systolicMmHg <= diastolicMmHg) {
            onInvalidPacket(HealthMetricType.BLOOD_PRESSURE, "BP out of valid range: $systolicMmHg/$diastolicMmHg")
            return
        }
        val session = getOrCreateReceivingSession(HealthMetricType.BLOOD_PRESSURE)
        if (session.settled) return
        if (session.lastRawPayload?.contentEquals(raw) == true) return
        session.lastRawPayload = raw.copyOf()
        session.packetCount += 1
        session.state = MeasurementSessionState.RECEIVING
        session.latestValidReading = HealthReading.BloodPressure(systolicMmHg, diastolicMmHg)
        if (isFinal) {
            completeSession(HealthMetricType.BLOOD_PRESSURE)
        } else {
            updateStatus(
                MeasurementSessionStatus(
                    type = HealthMetricType.BLOOD_PRESSURE,
                    sessionId = session.sessionId,
                    state = MeasurementSessionState.RECEIVING,
                    packetCount = session.packetCount,
                    updatedAtMs = nowMs()
                )
            )
        }
    }

    @Synchronized
    fun onStepPacket(raw: ByteArray, measurement: StepMeasurement) {
        val signature = Triple(measurement.steps, measurement.distanceMeters, measurement.caloriesKcal)
        if (signature == lastPublishedStepSignature) {
            return
        }
        lastPublishedStepSignature = signature

        val sessionId = "STEPS_${nowMs()}_${UUID.randomUUID().toString().take(8)}"
        val reading = HealthReading.Steps(
            steps = measurement.steps,
            distanceMeters = measurement.distanceMeters,
            caloriesKcal = measurement.caloriesKcal,
            timeMinutes = measurement.timeMinutes
        )
        val ts = nowMs()
        logger.info(
            "HealthAgg",
            "HEALTH_RESULT | type=STEPS | value=${measurement.steps} | unit=steps | status=COMPLETED | packets=1"
        )
        updateStatus(
            MeasurementSessionStatus(
                type = HealthMetricType.STEPS,
                sessionId = sessionId,
                state = MeasurementSessionState.COMPLETED,
                packetCount = 1,
                updatedAtMs = ts
            )
        )
        _completedResults.tryEmit(
            CompletedHealthResult(
                sessionId = sessionId,
                type = HealthMetricType.STEPS,
                reading = reading,
                packetCount = 1,
                timestampMs = ts
            )
        )
    }

    @Synchronized
    fun completeSession(type: HealthMetricType): CompletedHealthResult? {
        val session = sessions[type] ?: return null
        if (session.settled) return null
        cancelJobs(session)
        session.settled = true

        val reading = session.latestValidReading
        if (reading == null) {
            session.state = MeasurementSessionState.FAILED
            val reason = "No valid measurement samples received"
            logger.warn(
                "HealthAgg",
                "HEALTH_RESULT | type=${type.name} | status=FAILED | reason=$reason | packets=${session.packetCount}"
            )
            updateStatus(
                MeasurementSessionStatus(
                    type = type,
                    sessionId = session.sessionId,
                    state = MeasurementSessionState.FAILED,
                    packetCount = session.packetCount,
                    lastError = reason,
                    updatedAtMs = nowMs()
                )
            )
            return null
        }

        session.state = MeasurementSessionState.COMPLETED
        val ts = nowMs()
        val result = CompletedHealthResult(
            sessionId = session.sessionId,
            type = type,
            reading = reading,
            packetCount = session.packetCount,
            timestampMs = ts
        )
        logger.info("HealthAgg", formatResultLog(result))
        updateStatus(
            MeasurementSessionStatus(
                type = type,
                sessionId = session.sessionId,
                state = MeasurementSessionState.COMPLETED,
                packetCount = session.packetCount,
                updatedAtMs = ts
            )
        )
        _completedResults.tryEmit(result)
        return result
    }

    @Synchronized
    fun resetAll() {
        sessions.values.forEach { cancelJobs(it) }
        sessions.clear()
        lastPublishedStepSignature = null
    }

    @Synchronized
    private fun onSessionTimeout(type: HealthMetricType, sessionId: String) {
        val session = sessions[type] ?: return
        if (session.sessionId != sessionId || session.settled) return
        if (session.latestValidReading != null) {
            completeSession(type)
            return
        }
        session.settled = true
        session.state = MeasurementSessionState.TIMEOUT
        val reason = "Timed out waiting for measurement samples"
        logger.warn(
            "HealthAgg",
            "HEALTH_RESULT | type=${type.name} | status=TIMEOUT | reason=$reason | packets=${session.packetCount}"
        )
        updateStatus(
            MeasurementSessionStatus(
                type = type,
                sessionId = session.sessionId,
                state = MeasurementSessionState.TIMEOUT,
                packetCount = session.packetCount,
                lastError = reason,
                updatedAtMs = nowMs()
            )
        )
    }

    private fun getOrCreateReceivingSession(type: HealthMetricType): ActiveSession {
        val existing = sessions[type]
        if (existing != null && !existing.settled) {
            return existing
        }
        val sessionId = "${type.name}_${nowMs()}_${UUID.randomUUID().toString().take(8)}"
        return ActiveSession(
            sessionId = sessionId,
            type = type,
            state = MeasurementSessionState.RECEIVING
        ).also { sessions[type] = it }
    }

    private fun scheduleSettleCompletion(session: ActiveSession) {
        session.settleJob?.cancel()
        val targetId = session.sessionId
        session.settleJob = scope.launch {
            delay(hrSettleDelayMs)
            synchronized(this@HealthMeasurementAggregator) {
                val active = sessions[session.type]
                if (active != null && active.sessionId == targetId && !active.settled) {
                    completeSession(session.type)
                }
            }
        }
    }

    private fun cancelJobs(session: ActiveSession?) {
        session?.settleJob?.cancel()
        session?.timeoutJob?.cancel()
    }

    private fun updateStatus(status: MeasurementSessionStatus) {
        _sessionStatuses.update { current -> current + (status.type to status) }
    }

    private fun formatResultLog(result: CompletedHealthResult): String = when (val r = result.reading) {
        is HealthReading.HeartRate ->
            "HEALTH_RESULT | type=HEART_RATE | value=${r.bpm} | unit=bpm | status=COMPLETED | packets=${result.packetCount}"
        is HealthReading.SpO2 ->
            "HEALTH_RESULT | type=SPO2 | value=${r.percent} | unit=% | status=COMPLETED | packets=${result.packetCount}"
        is HealthReading.BloodPressure ->
            "HEALTH_RESULT | type=BLOOD_PRESSURE | systolic=${r.systolicMmHg} | diastolic=${r.diastolicMmHg} | unit=mmHg | status=COMPLETED | packets=${result.packetCount}"
        is HealthReading.Steps ->
            "HEALTH_RESULT | type=STEPS | value=${r.steps} | unit=steps | status=COMPLETED | packets=${result.packetCount}"
    }
}
