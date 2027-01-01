package com.independent.smartwatch.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemeMode(val id: String, val label: String) {
    WARM_BONE("warm", "Warm Bone (Default)"),
    NEON_CYBERPUNK("neon", "Neon Cyberpunk"),
    MINIMAL_GLASS("glass", "Minimalist Glass");

    companion object {
        fun fromId(id: String?): AppThemeMode = entries.firstOrNull { it.id == id } ?: WARM_BONE
    }
}

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("watch_companion_prefs", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(AppThemeMode.fromId(prefs.getString("theme_mode", "warm")))
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _hrMonitoring = MutableStateFlow(prefs.getBoolean("hr_monitoring", true))
    val hrMonitoring: StateFlow<Boolean> = _hrMonitoring.asStateFlow()

    private val _spo2Monitoring = MutableStateFlow(prefs.getBoolean("spo2_monitoring", false))
    val spo2Monitoring: StateFlow<Boolean> = _spo2Monitoring.asStateFlow()

    private val _sleepTracking = MutableStateFlow(prefs.getBoolean("sleep_tracking", true))
    val sleepTracking: StateFlow<Boolean> = _sleepTracking.asStateFlow()

    private val _stepGoal = MutableStateFlow(prefs.getInt("step_goal", 10_000))
    val stepGoal: StateFlow<Int> = _stepGoal.asStateFlow()

    private val _profileImageUri = MutableStateFlow(prefs.getString("profile_image_uri", null))
    val profileImageUri: StateFlow<String?> = _profileImageUri.asStateFlow()

    private val _metricUnits = MutableStateFlow(prefs.getBoolean("metric_units", true))
    val metricUnits: StateFlow<Boolean> = _metricUnits.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(prefs.getBoolean("notifications_enabled", true))
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _selectedWatchFace = MutableStateFlow(prefs.getInt("selected_watch_face", 0))
    val selectedWatchFace: StateFlow<Int> = _selectedWatchFace.asStateFlow()

    private val _distanceGoalKm = MutableStateFlow(prefs.getFloat("distance_goal_km", 5.0f))
    val distanceGoalKm: StateFlow<Float> = _distanceGoalKm.asStateFlow()

    private val _caloriesGoalKcal = MutableStateFlow(prefs.getInt("calories_goal_kcal", 300))
    val caloriesGoalKcal: StateFlow<Int> = _caloriesGoalKcal.asStateFlow()

    private val _sleepGoalHours = MutableStateFlow(prefs.getInt("sleep_goal_hours", 8))
    val sleepGoalHours: StateFlow<Int> = _sleepGoalHours.asStateFlow()

    private val _workoutsGoalWeek = MutableStateFlow(prefs.getInt("workouts_goal_week", 4))
    val workoutsGoalWeek: StateFlow<Int> = _workoutsGoalWeek.asStateFlow()

    private val _targetWeightKg = MutableStateFlow(prefs.getFloat("target_weight_kg", 62.0f))
    val targetWeightKg: StateFlow<Float> = _targetWeightKg.asStateFlow()

    private val _currentWeightKg = MutableStateFlow(prefs.getFloat("current_weight_kg", 64.0f))
    val currentWeightKg: StateFlow<Float> = _currentWeightKg.asStateFlow()

    private val _selectedContactNumbers = MutableStateFlow(
        prefs.getStringSet("selected_contact_numbers", emptySet())?.toSet().orEmpty()
    )
    val selectedContactNumbers: StateFlow<Set<String>> = _selectedContactNumbers.asStateFlow()

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString("theme_mode", mode.id).apply()
        _themeMode.value = mode
    }

    fun setHrMonitoring(enabled: Boolean) {
        prefs.edit().putBoolean("hr_monitoring", enabled).apply()
        _hrMonitoring.value = enabled
    }

    fun setSpo2Monitoring(enabled: Boolean) {
        prefs.edit().putBoolean("spo2_monitoring", enabled).apply()
        _spo2Monitoring.value = enabled
    }

    fun setSleepTracking(enabled: Boolean) {
        prefs.edit().putBoolean("sleep_tracking", enabled).apply()
        _sleepTracking.value = enabled
    }

    fun setStepGoal(goal: Int) {
        prefs.edit().putInt("step_goal", goal).apply()
        _stepGoal.value = goal
    }

    fun setProfileImageUri(uri: String?) {
        prefs.edit().putString("profile_image_uri", uri).apply()
        _profileImageUri.value = uri
    }

    fun setMetricUnits(metric: Boolean) {
        prefs.edit().putBoolean("metric_units", metric).apply()
        _metricUnits.value = metric
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("notifications_enabled", enabled).apply()
        _notificationsEnabled.value = enabled
    }

    fun setSelectedWatchFace(index: Int) {
        prefs.edit().putInt("selected_watch_face", index).apply()
        _selectedWatchFace.value = index
    }

    fun setCurrentWeightKg(weightKg: Float) {
        prefs.edit().putFloat("current_weight_kg", weightKg).apply()
        _currentWeightKg.value = weightKg
    }

    fun setSelectedContactNumbers(numbers: Set<String>) {
        val capped = numbers.take(10).toSet()
        prefs.edit().putStringSet("selected_contact_numbers", capped).apply()
        _selectedContactNumbers.value = capped
    }

    fun setAllGoals(
        steps: Int,
        distanceKm: Float,
        caloriesKcal: Int,
        sleepHours: Int,
        workoutsWeek: Int,
        targetWeightKg: Float
    ) {
        prefs.edit()
            .putInt("step_goal", steps)
            .putFloat("distance_goal_km", distanceKm)
            .putInt("calories_goal_kcal", caloriesKcal)
            .putInt("sleep_goal_hours", sleepHours)
            .putInt("workouts_goal_week", workoutsWeek)
            .putFloat("target_weight_kg", targetWeightKg)
            .apply()
        _stepGoal.value = steps
        _distanceGoalKm.value = distanceKm
        _caloriesGoalKcal.value = caloriesKcal
        _sleepGoalHours.value = sleepHours
        _workoutsGoalWeek.value = workoutsWeek
        _targetWeightKg.value = targetWeightKg
    }
}
