package com.independent.smartwatch

import com.independent.smartwatch.ble.BleWriteQueue
import com.independent.smartwatch.ble.McuPlatform
import com.independent.smartwatch.diag.DiagnosticLogger
import org.junit.Assert.assertEquals
import org.junit.Test

class MtuAndAdvertTest {
    @Test
    fun mtuChunkCalculationMatchesSourceFormula() {
        val queue = BleWriteQueue(DiagnosticLogger())
        assertEquals(20, queue.chunkSize)
        queue.updateMtu(247) // (247 - 3) & ~3 = 244
        assertEquals(244, queue.chunkSize)
        queue.updateMtu(512, cap = 250) // (250 - 3) = 247 -> 244
        assertEquals(244, queue.chunkSize)
        queue.updateMtu(23) // 20
        assertEquals(20, queue.chunkSize)
    }

    @Test
    fun mcuPlatformDecodingForFireBoltt039() {
        assertEquals(McuPlatform.GOODIX, McuPlatform.fromCode(4))
        assertEquals(McuPlatform.UNKNOWN, McuPlatform.fromCode(99))
    }
}
