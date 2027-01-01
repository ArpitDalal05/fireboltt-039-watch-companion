package com.independent.smartwatch.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.independent.smartwatch.data.db.BatteryReadingEntity
import com.independent.smartwatch.data.db.BloodPressureReadingEntity
import com.independent.smartwatch.data.db.HeartRateEntity
import com.independent.smartwatch.data.db.NutritionLogEntity
import com.independent.smartwatch.data.db.SleepReadingEntity
import com.independent.smartwatch.data.db.SpO2ReadingEntity
import com.independent.smartwatch.data.db.StepReadingEntity
import com.independent.smartwatch.data.db.WeightReadingEntity
import com.independent.smartwatch.data.db.WorkoutLogEntity
import com.independent.smartwatch.diag.DiagnosticLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Offline-first Supabase backup manager.
 * Local Room DB is always the primary source of truth.
 * When internet becomes available and Supabase URL + publishable/anon key are configured,
 * local records are automatically backed up via PostgREST upsert (merge-duplicates).
 */
class SupabaseBackupManager(
    context: Context,
    private val logger: DiagnosticLogger,
    private val scope: CoroutineScope,
    private val onNetworkAvailable: () -> Unit = {}
) {
    private val prefs = context.getSharedPreferences("supabase_backup_prefs", Context.MODE_PRIVATE)
    private val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _status = MutableStateFlow("Local DB active")
    val status: StateFlow<String> = _status.asStateFlow()

    private val _lastBackupMs = MutableStateFlow(prefs.getLong("last_backup_ms", 0L))
    val lastBackupMs: StateFlow<Long> = _lastBackupMs.asStateFlow()

    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    companion object {
        const val DEFAULT_URL = "https://nhcwmibsdqivmfxtamao.supabase.co"
        const val DEFAULT_PUBLISHABLE_KEY = "sb_publishable__l-4NhXoT6gL-mL8Q6j5pA_VvtVMSgO"
    }

    fun getUrl(): String = prefs.getString("supabase_url", DEFAULT_URL)?.trim().orEmpty().ifBlank { DEFAULT_URL }
    fun getApiKey(): String = prefs.getString("supabase_key", DEFAULT_PUBLISHABLE_KEY)?.trim().orEmpty().ifBlank { DEFAULT_PUBLISHABLE_KEY }

    fun configure(url: String, apiKey: String) {
        prefs.edit()
            .putString("supabase_url", url.trim().trimEnd('/'))
            .putString("supabase_key", apiKey.trim())
            .apply()
        _status.value = if (isConfigured()) "Ready to auto-backup" else "Local DB only"
    }

    fun isConfigured(): Boolean = getUrl().startsWith("https://") && getApiKey().isNotBlank()

    fun isOnline(): Boolean {
        val cm = connectivity ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun startMonitoring() {
        val cm = connectivity ?: return
        if (networkCallback != null) return
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                logger.info("SupabaseBackup", "Internet available -> triggering auto-backup")
                onNetworkAvailable()
            }
        }
        networkCallback = cb
        runCatching { cm.registerDefaultNetworkCallback(cb) }
        _status.value = when {
            !isConfigured() -> "Local DB active (backup URL not set)"
            !isOnline() -> "Offline (queued on device)"
            else -> "Online backup ready"
        }
    }

    fun stopMonitoring() {
        val cb = networkCallback ?: return
        networkCallback = null
        runCatching { connectivity?.unregisterNetworkCallback(cb) }
    }

    fun backupAllAsync(
        steps: List<StepReadingEntity>,
        workouts: List<WorkoutLogEntity>,
        heartRates: List<HeartRateEntity>,
        spo2s: List<SpO2ReadingEntity>,
        bps: List<BloodPressureReadingEntity>,
        batteries: List<BatteryReadingEntity>,
        nutrition: List<NutritionLogEntity> = emptyList(),
        sleep: List<SleepReadingEntity> = emptyList(),
        weights: List<WeightReadingEntity> = emptyList()
    ) {
        if (!isConfigured()) {
            _status.value = "Local DB active (add Supabase key to backup)"
            return
        }
        if (!isOnline()) {
            _status.value = "Offline — saved on device"
            return
        }
        scope.launch(Dispatchers.IO) {
            _status.value = "Backing up to Supabase..."
            var allOk = true

            if (steps.isNotEmpty()) {
                val arr = JSONArray().apply {
                    steps.forEach { s ->
                        put(JSONObject().apply {
                            put("session_id", s.sessionId)
                            put("device_address", s.deviceAddress)
                            put("steps", s.steps)
                            put("distance_meters", s.distanceMeters)
                            put("calories_kcal", s.caloriesKcal)
                            put("packet_count", s.packetCount)
                            put("timestamp_ms", s.timestampMs)
                        })
                    }
                }
                allOk = postUpsert("step_readings", arr) && allOk
            }
            if (workouts.isNotEmpty()) {
                val arr = JSONArray().apply {
                    workouts.forEach { w ->
                        put(JSONObject().apply {
                            put("local_key", "${w.mode}_${w.timestampMs}")
                            put("mode", w.mode)
                            put("duration_seconds", w.durationSeconds)
                            put("distance_meters", w.distanceMeters)
                            put("calories_kcal", w.caloriesKcal)
                            put("timestamp_ms", w.timestampMs)
                        })
                    }
                }
                allOk = postUpsert("workout_logs", arr) && allOk
            }
            if (heartRates.isNotEmpty()) {
                val arr = JSONArray().apply {
                    heartRates.forEach { h ->
                        put(JSONObject().apply {
                            put("session_id", h.sessionId)
                            put("device_address", h.deviceAddress)
                            put("bpm", h.bpm)
                            put("sensor_contact_detected", h.sensorContactDetected ?: JSONObject.NULL)
                            put("packet_count", h.packetCount)
                            put("timestamp_ms", h.timestampMs)
                        })
                    }
                }
                allOk = postUpsert("heart_rate_readings", arr) && allOk
            }
            if (spo2s.isNotEmpty()) {
                val arr = JSONArray().apply {
                    spo2s.forEach { s ->
                        put(JSONObject().apply {
                            put("session_id", s.sessionId)
                            put("device_address", s.deviceAddress)
                            put("percent", s.percent)
                            put("packet_count", s.packetCount)
                            put("timestamp_ms", s.timestampMs)
                        })
                    }
                }
                allOk = postUpsert("spo2_readings", arr) && allOk
            }
            if (bps.isNotEmpty()) {
                val arr = JSONArray().apply {
                    bps.forEach { b ->
                        put(JSONObject().apply {
                            put("session_id", b.sessionId)
                            put("device_address", b.deviceAddress)
                            put("systolic_mm_hg", b.systolicMmHg)
                            put("diastolic_mm_hg", b.diastolicMmHg)
                            put("packet_count", b.packetCount)
                            put("timestamp_ms", b.timestampMs)
                        })
                    }
                }
                allOk = postUpsert("blood_pressure_readings", arr) && allOk
            }
            if (batteries.isNotEmpty()) {
                val arr = JSONArray().apply {
                    batteries.forEach { b ->
                        put(JSONObject().apply {
                            put("local_key", "${b.deviceAddress}_${b.timestampMs}")
                            put("device_address", b.deviceAddress)
                            put("percent", b.percent)
                            put("timestamp_ms", b.timestampMs)
                        })
                    }
                }
                allOk = postUpsert("battery_readings", arr) && allOk
            }
            if (nutrition.isNotEmpty()) {
                val arr = JSONArray().apply {
                    nutrition.forEach { n ->
                        put(JSONObject().apply {
                            put("local_key", n.localKey)
                            put("meal_name", n.mealName)
                            put("meal_type", n.mealType)
                            put("calories_kcal", n.caloriesKcal)
                            put("protein_g", n.proteinG)
                            put("carbs_g", n.carbsG)
                            put("fat_g", n.fatG)
                            put("fiber_g", n.fiberG)
                            put("serving_size", n.servingSize)
                            put("notes", n.notes)
                            put("timestamp_ms", n.timestampMs)
                        })
                    }
                }
                allOk = postUpsert("nutrition_logs", arr) && allOk
            }
            if (sleep.isNotEmpty()) {
                val arr = JSONArray().apply {
                    sleep.forEach { s ->
                        put(JSONObject().apply {
                            put("session_id", s.sessionId)
                            put("device_address", s.deviceAddress)
                            put("sober_minutes", s.soberMinutes)
                            put("light_minutes", s.lightMinutes)
                            put("deep_minutes", s.deepMinutes)
                            put("rem_minutes", s.remMinutes)
                            put("total_minutes", s.totalMinutes)
                            put("timestamp_ms", s.timestampMs)
                        })
                    }
                }
                allOk = postUpsert("sleep_readings", arr) && allOk
            }
            if (weights.isNotEmpty()) {
                val arr = JSONArray().apply {
                    weights.forEach { w ->
                        put(JSONObject().apply {
                            put("local_key", w.localKey)
                            put("weight_kg", w.weightKg)
                            put("notes", w.notes)
                            put("timestamp_ms", w.timestampMs)
                        })
                    }
                }
                allOk = postUpsert("weight_readings", arr) && allOk
            }

            if (allOk) {
                val now = System.currentTimeMillis()
                _lastBackupMs.value = now
                prefs.edit().putLong("last_backup_ms", now).apply()
                _status.value = "Backed up to Supabase"
                logger.info("SupabaseBackup", "Auto-backup completed successfully")
            } else {
                _status.value = "Backup retry pending"
            }
        }
    }

    private fun postUpsert(table: String, body: JSONArray): Boolean {
        val baseUrl = getUrl()
        val key = getApiKey()
        return runCatching {
            val conn = (URL("$baseUrl/rest/v1/$table").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("apikey", key)
                if (key.startsWith("eyJ")) {
                    setRequestProperty("Authorization", "Bearer $key")
                }
                setRequestProperty("Prefer", "resolution=merge-duplicates,return=minimal")
            }
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            conn.disconnect()
            val ok = code in 200..299
            if (!ok) {
                logger.warn("SupabaseBackup", "Upsert $table returned HTTP $code")
            }
            ok
        }.getOrElse { ex ->
            logger.warn("SupabaseBackup", "Upsert $table failed: ${ex.message}")
            false
        }
    }
}
