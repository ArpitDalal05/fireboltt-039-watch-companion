package com.independent.smartwatch.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WatchDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDevice(device: DeviceEntity)

    @Query("SELECT * FROM paired_devices ORDER BY lastConnectedMs DESC")
    fun observeDevices(): Flow<List<DeviceEntity>>

    @Insert
    suspend fun insertBattery(reading: BatteryReadingEntity)

    @Query("SELECT * FROM battery_readings ORDER BY timestampMs DESC LIMIT 50")
    fun observeBatteryReadings(): Flow<List<BatteryReadingEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertHeartRate(reading: HeartRateEntity): Long

    @Query("SELECT * FROM heart_rate_readings ORDER BY timestampMs DESC LIMIT 300")
    fun observeHeartRateReadings(): Flow<List<HeartRateEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSpO2(reading: SpO2ReadingEntity): Long

    @Query("SELECT * FROM spo2_readings ORDER BY timestampMs DESC LIMIT 50")
    fun observeSpO2Readings(): Flow<List<SpO2ReadingEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBloodPressure(reading: BloodPressureReadingEntity): Long

    @Query("SELECT * FROM blood_pressure_readings ORDER BY timestampMs DESC LIMIT 50")
    fun observeBloodPressureReadings(): Flow<List<BloodPressureReadingEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSteps(reading: StepReadingEntity): Long

    @Query("SELECT * FROM step_readings ORDER BY timestampMs DESC LIMIT 1000")
    fun observeStepReadings(): Flow<List<StepReadingEntity>>

    @Insert
    suspend fun insertSyncRecord(record: SyncRecordEntity)

    @Query("SELECT * FROM sync_records ORDER BY timestampMs DESC LIMIT 20")
    fun observeSyncRecords(): Flow<List<SyncRecordEntity>>

    @Insert
    suspend fun insertWorkoutLog(log: WorkoutLogEntity)

    @Query("SELECT * FROM workout_logs ORDER BY timestampMs DESC LIMIT 500")
    fun observeWorkoutLogs(): Flow<List<WorkoutLogEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNutritionLog(log: NutritionLogEntity): Long

    @Query("SELECT * FROM nutrition_logs ORDER BY timestampMs DESC LIMIT 500")
    fun observeNutritionLogs(): Flow<List<NutritionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSleepReading(reading: SleepReadingEntity): Long

    @Query("SELECT * FROM sleep_readings ORDER BY timestampMs DESC LIMIT 365")
    fun observeSleepReadings(): Flow<List<SleepReadingEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWeightReading(reading: WeightReadingEntity): Long

    @Query("SELECT * FROM weight_readings ORDER BY timestampMs DESC LIMIT 365")
    fun observeWeightReadings(): Flow<List<WeightReadingEntity>>
}
