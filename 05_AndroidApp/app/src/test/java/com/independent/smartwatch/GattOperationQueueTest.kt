package com.independent.smartwatch

import android.bluetooth.BluetoothGattCharacteristic
import com.independent.smartwatch.ble.GattOpResult
import com.independent.smartwatch.ble.GattOpType
import com.independent.smartwatch.ble.GattOperationQueue
import com.independent.smartwatch.ble.NotificationManager
import com.independent.smartwatch.diag.DiagnosticLogger
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GattOperationQueueTest {
    @Test
    fun queueSerializesOperationsAndMatchesCallbacks() = runTest {
        val queue = GattOperationQueue(DiagnosticLogger())
        val order = mutableListOf<String>()

        val op1 = async {
            queue.enqueue(GattOpType.DISCOVER_SERVICES, "discover", timeoutMs = 2000L) {
                order.add("start_discover")
                true
            }
        }
        delay(20)
        val op2 = async {
            queue.enqueue(GattOpType.REQUEST_MTU, "mtu", timeoutMs = 2000L) {
                order.add("start_mtu")
                true
            }
        }
        delay(20)
        // Only discover should have started so far
        assertEquals(listOf("start_discover"), order)

        // Mismatched callback must be rejected
        assertFalse(queue.completeActive(GattOpType.REQUEST_MTU, 0))
        // Matching callback completes op1 and unblocks op2
        assertTrue(queue.completeActive(GattOpType.DISCOVER_SERVICES, 0))
        assertTrue(op1.await() is GattOpResult.Success)

        delay(20)
        assertEquals(listOf("start_discover", "start_mtu"), order)
        assertTrue(queue.completeActive(GattOpType.REQUEST_MTU, 0))
        assertTrue(op2.await() is GattOpResult.Success)
    }

    @Test
    fun queueHandlesTimeoutAndInitiationFailure() = runTest {
        val queue = GattOperationQueue(DiagnosticLogger())

        val failInit = queue.enqueue(GattOpType.READ_CHARACTERISTIC, "fail", timeoutMs = 500L) { false }
        assertTrue(failInit is GattOpResult.InitiationFailed)

        val timedOut = queue.enqueue(GattOpType.WRITE_DESCRIPTOR, "timeout", timeoutMs = 50L) { true }
        assertTrue(timedOut is GattOpResult.Timeout)
    }

    @Test
    fun queueCancelsPendingOnDisconnect() = runTest {
        val queue = GattOperationQueue(DiagnosticLogger())
        val op = async {
            queue.enqueue(GattOpType.DISCOVER_SERVICES, "discover", timeoutMs = 5000L) { true }
        }
        delay(20)
        queue.cancelAll()
        assertTrue(op.await() is GattOpResult.Cancelled)
    }

    @Test
    fun cccdValueSelectionSupportsNotifyAndIndicate() {
        val notifyOnly = NotificationManager.selectCccdValue(BluetoothGattCharacteristic.PROPERTY_NOTIFY)
        assertArrayEquals(byteArrayOf(0x01, 0x00), notifyOnly)

        val indicateOnly = NotificationManager.selectCccdValue(BluetoothGattCharacteristic.PROPERTY_INDICATE)
        assertArrayEquals(byteArrayOf(0x02, 0x00), indicateOnly)

        assertNull(NotificationManager.selectCccdValue(BluetoothGattCharacteristic.PROPERTY_READ))
    }
}
