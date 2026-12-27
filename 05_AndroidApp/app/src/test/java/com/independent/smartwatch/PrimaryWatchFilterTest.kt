package com.independent.smartwatch

import com.independent.smartwatch.ble.CrrepaAdvertInfo
import com.independent.smartwatch.ble.McuPlatform
import com.independent.smartwatch.ble.PrimaryWatchFilter
import com.independent.smartwatch.protocol.CommandResult
import com.independent.smartwatch.protocol.ControlledCommandEngine
import com.independent.smartwatch.protocol.CrrepaFrameProtocol
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrimaryWatchFilterTest {

    private val fireBolttAdvert = CrrepaAdvertInfo(
        firmwareType = "BFW",
        platform = McuPlatform.GOODIX,
        chipId = 1,
        functionMask = 0x9500
    )

    @Test
    fun acceptsValidFireBoltt039Advertisement() {
        assertTrue(PrimaryWatchFilter.isSupportedWatch("FireBoltt 039", fireBolttAdvert))
        // Also accepts ADV_IND without device name when FEEA+BFW+GOODIX is validated
        assertTrue(PrimaryWatchFilter.isSupportedWatch(null, fireBolttAdvert))
    }

    @Test
    fun rejectsInvalidPrefixOrWrongPlatform() {
        assertFalse(
            PrimaryWatchFilter.isSupportedWatch(
                "FireBoltt 039",
                fireBolttAdvert.copy(firmwareType = "XYZ")
            )
        )
        assertFalse(
            PrimaryWatchFilter.isSupportedWatch(
                "FireBoltt 039",
                fireBolttAdvert.copy(platform = McuPlatform.NORDIC)
            )
        )
    }

    @Test
    fun rejectsUnrelatedBleDevicesAndWrongNames() {
        assertFalse(PrimaryWatchFilter.isSupportedWatch("Pixel Buds", null))
        assertFalse(PrimaryWatchFilter.isSupportedWatch("FireBoltt 039", null))
        assertFalse(PrimaryWatchFilter.isSupportedWatch("Other Band", fireBolttAdvert))
    }

    @Test
    fun spo2BpAndFindDeviceCommandsEncodeWhenConnectedAndFailWhenDisconnected() = runBlocking {
        val engine = ControlledCommandEngine(CrrepaFrameProtocol())
        val spo2Res = engine.execute("START_MEASURE_SPO2", byteArrayOf(0x00), isConnected = true) { true }
        val bpRes = engine.execute("START_MEASURE_BP", byteArrayOf(0x00, 0x00, 0x00), isConnected = true) { true }
        val findRes = engine.execute("FIND_DEVICE", null, isConnected = false) { true }
        assertTrue(spo2Res is CommandResult.Sent)
        assertTrue(bpRes is CommandResult.Sent)
        assertTrue(findRes is CommandResult.Failed)
    }
}
