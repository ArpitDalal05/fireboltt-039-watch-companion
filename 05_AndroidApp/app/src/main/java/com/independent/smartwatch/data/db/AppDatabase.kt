package com.independent.smartwatch.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        DeviceEntity::class,
        BatteryReadingEntity::class,
        HeartRateEntity::class,
        SpO2ReadingEntity::class,
        BloodPressureReadingEntity::class,
        StepReadingEntity::class,
        SyncRecordEntity::class,
        WorkoutLogEntity::class,
        NutritionLogEntity::class,
        SleepReadingEntity::class,
        WeightReadingEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun watchDao(): WatchDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        /**
         * Non-destructive migration from v4 -> v5: preserves 100% of existing user data
         * and adds nutrition_logs, sleep_readings, and weight_readings.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `nutrition_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `localKey` TEXT NOT NULL,
                        `mealName` TEXT NOT NULL,
                        `mealType` TEXT NOT NULL,
                        `caloriesKcal` INTEGER NOT NULL,
                        `proteinG` REAL NOT NULL,
                        `carbsG` REAL NOT NULL,
                        `fatG` REAL NOT NULL,
                        `fiberG` REAL NOT NULL,
                        `servingSize` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `timestampMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_nutrition_logs_localKey` ON `nutrition_logs` (`localKey`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sleep_readings` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `sessionId` TEXT NOT NULL,
                        `deviceAddress` TEXT NOT NULL,
                        `soberMinutes` INTEGER NOT NULL,
                        `lightMinutes` INTEGER NOT NULL,
                        `deepMinutes` INTEGER NOT NULL,
                        `remMinutes` INTEGER NOT NULL,
                        `totalMinutes` INTEGER NOT NULL,
                        `timestampMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_sleep_readings_sessionId` ON `sleep_readings` (`sessionId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `weight_readings` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `localKey` TEXT NOT NULL,
                        `weightKg` REAL NOT NULL,
                        `notes` TEXT NOT NULL,
                        `timestampMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_weight_readings_localKey` ON `weight_readings` (`localKey`)")
            }
        }

        fun get(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "independent_smartwatch.db"
                ).addMigrations(MIGRATION_4_5).build().also { instance = it }
            }
        }
    }
}
