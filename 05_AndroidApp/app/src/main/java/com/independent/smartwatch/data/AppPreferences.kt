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
}
