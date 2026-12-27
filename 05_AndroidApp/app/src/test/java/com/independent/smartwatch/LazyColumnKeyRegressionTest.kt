package com.independent.smartwatch

import com.independent.smartwatch.data.db.BatteryReadingEntity
import com.independent.smartwatch.data.db.DeviceEntity
import com.independent.smartwatch.data.db.HeartRateEntity
import com.independent.smartwatch.diag.DiagnosticLogger
import com.independent.smartwatch.ui.LazyKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LazyColumnKeyRegressionTest {
    @Test
    fun dashboardSectionsProduceUniqueKeys() {
        val keys = listOf(
            "today_header", "perm_banner", "error_banner",
            "card_steps", "card_hr", "card_battery", "card_sleep", "card_spo2", "today_bottom_spacer"
        ).map { LazyKeys.todaySection(it) }
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun overlappingRoomIdsInHealthRecordsProduceUniqueKeys() {
        val hrItems = listOf(
            HeartRateEntity(id = 1L, sessionId = "hr_1", deviceAddress = "AA:BB", bpm = 70, sensorContactDetected = true, timestampMs = 1L),
            HeartRateEntity(id = 2L, sessionId = "hr_2", deviceAddress = "AA:BB", bpm = 72, sensorContactDetected = true, timestampMs = 2L)
        )
        val batItems = listOf(
            BatteryReadingEntity(id = 1L, deviceAddress = "AA:BB", percent = 85, timestampMs = 1L),
            BatteryReadingEntity(id = 2L, deviceAddress = "AA:BB", percent = 84, timestampMs = 2L)
        )

        val keys = listOf(
            LazyKeys.healthSection("header"),
            LazyKeys.healthSection("prop_notice"),
            LazyKeys.healthSection("hr_title"),
            LazyKeys.healthSection("bat_title")
        ) + hrItems.map { LazyKeys.heartRate(it.id) } + batItems.map { LazyKeys.battery(it.id) }

        assertEquals(8, keys.toSet().size)
    }

    @Test
    fun deviceSettingsAndDuplicateGattServiceUuidsProduceUniqueKeys() {
        val duplicateServiceUuids = listOf(
            "00001801-0000-1000-8000-00805f9b34fb",
            "00001801-0000-1000-8000-00805f9b34fb",
            "0000feea-0000-1000-8000-00805f9b34fb"
        )
        val saved = listOf(
            DeviceEntity("F9:F8:61:F3:0A:C1", "FireBoltt 039", "BFW", 4, 1, 0x9500, lastConnectedMs = 1L),
            DeviceEntity("11:22:33:44:55:66", "FireBoltt 039", "BFW", 4, 1, 0x9500, lastConnectedMs = 2L)
        )
        val keys = duplicateServiceUuids.mapIndexed { idx, uuid -> LazyKeys.gattService(idx, uuid) } +
            saved.map { LazyKeys.savedDevice(it.address) }
        assertEquals(5, keys.toSet().size)
    }

    @Test
    fun dynamicLogInsertionAndReorderingMaintainUniqueStableKeys() {
        val logger = DiagnosticLogger()
        logger.info("Tag", "First")
        logger.info("Tag", "Second")
        logger.info("Tag", "Third")

        val entries = logger.logs.value
        val reversed = entries.reversed()
        val keysForward = entries.map { LazyKeys.logEntry(it.id) }
        val keysReversed = reversed.map { LazyKeys.logEntry(it.id) }

        assertEquals(3, keysForward.toSet().size)
        assertEquals(keysForward.toSet(), keysReversed.toSet())
        assertNotEquals(keysForward, keysReversed)
    }

    @Test
    fun emptyListsProduceNoDuplicateKeys() {
        val hrEmpty = emptyList<HeartRateEntity>()
        val batEmpty = emptyList<BatteryReadingEntity>()
        val keys = hrEmpty.map { LazyKeys.heartRate(it.id) } + batEmpty.map { LazyKeys.battery(it.id) }
        assertTrue(keys.isEmpty())
    }
}
