package com.independent.smartwatch.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "paired_devices")
data class DeviceEntity(
    @PrimaryKey val address: String,
    val name: String,
    val firmwareType: String?,
    val mcuPlatform: Int?,
    val chipId: Int?,
    val functionMask: Int?,
    val manufacturer: String? = null,
    val model: String? = null,
    val firmwareRevision: String? = null,
    val lastConnectedMs: Long
)

@Entity(tableName = "battery_readings")
data class BatteryReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceAddress: String,
    val percent: Int,
    val timestampMs: Long
)

@Entity(
    tableName = "heart_rate_readings",
    indices = [Index(value = ["sessionId"], unique = true)]
)
data class HeartRateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val deviceAddress: String,
    val bpm: Int,
    val sensorContactDetected: Boolean?,
    val packetCount: Int = 1,
    val timestampMs: Long
)

@Entity(
    tableName = "spo2_readings",
    indices = [Index(value = ["sessionId"], unique = true)]
)
data class SpO2ReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val deviceAddress: String,
    val percent: Int,
    val packetCount: Int = 1,
    val timestampMs: Long
)

@Entity(
    tableName = "blood_pressure_readings",
    indices = [Index(value = ["sessionId"], unique = true)]
)
data class BloodPressureReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val deviceAddress: String,
    val systolicMmHg: Int,
    val diastolicMmHg: Int,
    val packetCount: Int = 1,
    val timestampMs: Long
)

@Entity(
    tableName = "step_readings",
    indices = [Index(value = ["sessionId"], unique = true)]
)
data class StepReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val deviceAddress: String,
    val steps: Int,
    val distanceMeters: Int,
    val caloriesKcal: Int,
    val packetCount: Int = 1,
    val timestampMs: Long
)

@Entity(tableName = "sync_records")
data class SyncRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceAddress: String,
    val status: String,
    val timestampMs: Long
)

@Entity(tableName = "workout_logs")
data class WorkoutLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String,
    val durationSeconds: Long,
    val distanceMeters: Int,
    val caloriesKcal: Int,
    val timestampMs: Long
)
