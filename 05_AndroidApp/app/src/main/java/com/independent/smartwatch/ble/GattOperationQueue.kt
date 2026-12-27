package com.independent.smartwatch.ble

import com.independent.smartwatch.diag.DiagnosticLogger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

enum class GattOpType {
    DISCOVER_SERVICES,
    REQUEST_MTU,
    WRITE_DESCRIPTOR,
    READ_CHARACTERISTIC,
    WRITE_CHARACTERISTIC
}

sealed interface GattOpResult {
    data class Success(val status: Int = 0) : GattOpResult
    data class GattError(val status: Int) : GattOpResult
    data class InitiationFailed(val reason: String) : GattOpResult
    data class Timeout(val timeoutMs: Long) : GattOpResult
    data object Cancelled : GattOpResult
}

/**
 * Strictly serialized Android BLE GATT operation queue.
 * Ensures only one GATT operation is in flight at any time, matches callbacks by operation type,
 * enforces bounded timeouts, and supports clean cancellation on disconnect.
 */
class GattOperationQueue(private val logger: DiagnosticLogger) {
    private val mutex = Mutex()

    @Volatile
    private var activeType: GattOpType? = null

    @Volatile
    private var activeDeferred: CompletableDeferred<Int>? = null

    @Volatile
    private var activeGeneration: Long = 0L

    suspend fun enqueue(
        type: GattOpType,
        label: String,
        timeoutMs: Long = 5000L,
        initiate: () -> Boolean
    ): GattOpResult = mutex.withLock {
        val gen = ++activeGeneration
        val deferred = CompletableDeferred<Int>()
        activeType = type
        activeDeferred = deferred
        logger.ble("GattQueue", "ENQUEUE+EXEC [$type] $label (timeout=${timeoutMs}ms)")

        val started = try {
            initiate()
        } catch (t: Throwable) {
            logger.error("GattQueue", "INIT_EXCEPTION [$type] $label: ${t.message}")
            clearIfMatching(gen)
            return@withLock GattOpResult.InitiationFailed(t.message ?: "Exception")
        }

        if (!started) {
            logger.warn("GattQueue", "INIT_FALSE [$type] $label")
            clearIfMatching(gen)
            return@withLock GattOpResult.InitiationFailed("BluetoothGatt returned false")
        }

        val status = withTimeoutOrNull(timeoutMs) {
            try {
                deferred.await()
            } catch (_: kotlinx.coroutines.CancellationException) {
                Int.MIN_VALUE
            }
        }

        clearIfMatching(gen)

        return@withLock when (status) {
            null -> {
                logger.error("GattQueue", "TIMEOUT [$type] $label after ${timeoutMs}ms")
                GattOpResult.Timeout(timeoutMs)
            }
            Int.MIN_VALUE -> {
                logger.warn("GattQueue", "CANCELLED [$type] $label")
                GattOpResult.Cancelled
            }
            0 -> {
                logger.ble("GattQueue", "SUCCESS [$type] $label")
                GattOpResult.Success(0)
            }
            else -> {
                logger.warn("GattQueue", "GATT_ERROR [$type] $label status=$status")
                GattOpResult.GattError(status)
            }
        }
    }

    fun completeActive(type: GattOpType, status: Int): Boolean {
        val expected = activeType
        val deferred = activeDeferred
        if (expected == null || deferred == null) {
            logger.warn("GattQueue", "Ignored callback [$type] status=$status (no active op)")
            return false
        }
        if (expected != type) {
            logger.warn("GattQueue", "Mismatched callback [$type] while waiting for [$expected]")
            return false
        }
        deferred.complete(status)
        return true
    }

    fun cancelAll() {
        activeGeneration++
        activeType = null
        activeDeferred?.cancel()
        activeDeferred = null
        logger.ble("GattQueue", "Cancelled all pending GATT operations")
    }

    private fun clearIfMatching(gen: Long) {
        if (activeGeneration == gen) {
            activeType = null
            activeDeferred = null
        }
    }
}
