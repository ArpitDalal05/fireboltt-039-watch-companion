package com.independent.smartwatch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.independent.smartwatch.permissions.BluetoothPermissionManager
import com.independent.smartwatch.ui.ActivityScreen
import com.independent.smartwatch.ui.CameraShutterScreen
import com.independent.smartwatch.ui.DeviceScreen
import com.independent.smartwatch.ui.HomeScreen
import com.independent.smartwatch.ui.InsightsScreen
import com.independent.smartwatch.ui.NotificationsScreen
import com.independent.smartwatch.ui.ProfileScreen
import com.independent.smartwatch.ui.RecordsScreen
import com.independent.smartwatch.ui.SettingsScreen
import com.independent.smartwatch.ui.SmartwatchViewModel
import com.independent.smartwatch.ui.components.WarmBottomNavBar
import com.independent.smartwatch.ui.theme.AppTokens
import com.independent.smartwatch.ui.theme.ThemePalette
import com.independent.smartwatch.ui.theme.WatchCompanionTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent {
            val context = LocalContext.current
            val vm: SmartwatchViewModel = viewModel()
            val themeMode by vm.prefs.themeMode.collectAsStateWithLifecycle()

            LaunchedEffect(themeMode) {
                val isDark = ThemePalette.forMode(themeMode).isDark
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                    }
                )
            }

            WatchCompanionTheme(themeMode = themeMode) {
                var hasPerms by remember { mutableStateOf(BluetoothPermissionManager.hasAllPermissions(context)) }
                val permLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions()
                ) {
                    hasPerms = BluetoothPermissionManager.hasAllPermissions(context)
                }

                var selectedTab by rememberSaveable { mutableIntStateOf(0) }
                var subScreen by rememberSaveable { mutableStateOf<String?>(null) }

                val isScanning by vm.repository.isScanning.collectAsStateWithLifecycle()
                val devices by vm.repository.discoveredDevices.collectAsStateWithLifecycle()
                val connState by vm.repository.connectionState.collectAsStateWithLifecycle()
                val selectedWatch by vm.repository.selectedWatch.collectAsStateWithLifecycle()
                val battery by vm.repository.batteryPercent.collectAsStateWithLifecycle()
                val batteryUpdatedAt by vm.repository.batteryUpdatedAtMs.collectAsStateWithLifecycle()
                val heartRate by vm.repository.latestHeartRate.collectAsStateWithLifecycle()
                val hrUpdatedAt by vm.repository.latestHeartRateUpdatedAtMs.collectAsStateWithLifecycle()
                val latestSteps by vm.repository.latestSteps.collectAsStateWithLifecycle()
                val deviceInfo by vm.repository.deviceInfo.collectAsStateWithLifecycle()
                val hrHistory by vm.repository.heartRateHistory.collectAsStateWithLifecycle(emptyList())
                val spo2History by vm.repository.spo2History.collectAsStateWithLifecycle(emptyList())
                val bpHistory by vm.repository.bloodPressureHistory.collectAsStateWithLifecycle(emptyList())
                val stepHistory by vm.repository.stepHistory.collectAsStateWithLifecycle(emptyList())
                val syncRecords by vm.repository.syncRecords.collectAsStateWithLifecycle(emptyList())
                val workoutLogs by vm.repository.workoutLogs.collectAsStateWithLifecycle(emptyList())
                val sleepHistory by vm.repository.sleepHistory.collectAsStateWithLifecycle(emptyList())
                val weightHistory by vm.repository.weightHistory.collectAsStateWithLifecycle(emptyList())
                val healthStatuses by vm.repository.healthSessionStatuses.collectAsStateWithLifecycle()
                val actionBanner by vm.actionBanner.collectAsStateWithLifecycle()
                val watchFaceUploadState by vm.watchFaceUploadState.collectAsStateWithLifecycle()
                val backupStatus by vm.backupStatus.collectAsStateWithLifecycle()
                val currentWeightKg by vm.prefs.currentWeightKg.collectAsStateWithLifecycle()
                val savedContactNumbers by vm.prefs.selectedContactNumbers.collectAsStateWithLifecycle()

                val stepGoal by vm.prefs.stepGoal.collectAsStateWithLifecycle()
                val distanceGoalKm by vm.prefs.distanceGoalKm.collectAsStateWithLifecycle()
                val caloriesGoalKcal by vm.prefs.caloriesGoalKcal.collectAsStateWithLifecycle()
                val sleepGoalHours by vm.prefs.sleepGoalHours.collectAsStateWithLifecycle()
                val workoutsGoalWeek by vm.prefs.workoutsGoalWeek.collectAsStateWithLifecycle()
                val targetWeightKg by vm.prefs.targetWeightKg.collectAsStateWithLifecycle()
                val hrMonitoring by vm.prefs.hrMonitoring.collectAsStateWithLifecycle()
                val spo2Monitoring by vm.prefs.spo2Monitoring.collectAsStateWithLifecycle()
                val sleepTracking by vm.prefs.sleepTracking.collectAsStateWithLifecycle()
                val profileImageUri by vm.prefs.profileImageUri.collectAsStateWithLifecycle()
                val metricUnits by vm.prefs.metricUnits.collectAsStateWithLifecycle()
                val notificationsEnabled by vm.prefs.notificationsEnabled.collectAsStateWithLifecycle()
                val selectedWatchFace by vm.prefs.selectedWatchFace.collectAsStateWithLifecycle()

                Scaffold(
                    containerColor = AppTokens.CanvasBg,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        WarmBottomNavBar(
                            selectedIndex = selectedTab,
                            onSelect = {
                                vm.clearActionBanner()
                                subScreen = null
                                selectedTab = it
                            }
                        )
                    }
                ) { padding ->
                    when (subScreen) {
                        "camera" -> CameraShutterScreen(
                            watchTrigger = vm.repository.cameraShutterTrigger,
                            onClose = {
                                vm.closeCameraShutter()
                                subScreen = null
                            },
                            modifier = Modifier.padding(padding)
                        )
                        "notifications" -> NotificationsScreen(
                            notificationsEnabled = notificationsEnabled,
                            syncRecords = syncRecords,
                            onSendTestAlert = { vm.sendNotificationAlert(0x01, "WatchCompanion Test Alert") },
                            onOpenSettings = { subScreen = "settings" },
                            onBack = { subScreen = null },
                            modifier = Modifier.padding(padding)
                        )
                        "records" -> RecordsScreen(
                            workoutLogs = workoutLogs,
                            stepHistory = stepHistory,
                            heartRateHistory = hrHistory,
                            onBack = { subScreen = null },
                            modifier = Modifier.padding(padding)
                        )
                        "settings" -> SettingsScreen(
                            hasPermissions = hasPerms,
                            themeMode = themeMode,
                            metricUnits = metricUnits,
                            notificationsEnabled = notificationsEnabled,
                            deviceInfo = deviceInfo,
                            onSelectTheme = vm::setThemeMode,
                            onSetMetricUnits = vm.prefs::setMetricUnits,
                            onSetNotificationsEnabled = vm.prefs::setNotificationsEnabled,
                            onRequestPermissions = { permLauncher.launch(BluetoothPermissionManager.requiredPermissions()) },
                            onBack = { subScreen = null },
                            modifier = Modifier.padding(padding)
                        )
                        else -> when (selectedTab) {
                            0 -> HomeScreen(
                                hasPermissions = hasPerms,
                                onRequestPermissions = { permLauncher.launch(BluetoothPermissionManager.requiredPermissions()) },
                                connectionState = connState,
                                selectedWatch = selectedWatch,
                                batteryPercent = battery,
                                latestHeartRate = heartRate,
                                latestHeartRateUpdatedAtMs = hrUpdatedAt,
                                latestSpo2 = spo2History.firstOrNull(),
                                latestBp = bpHistory.firstOrNull(),
                                latestSteps = latestSteps,
                                stepHistory = stepHistory,
                                heartRateHistory = hrHistory,
                                spo2History = spo2History,
                                bloodPressureHistory = bpHistory,
                                sleepHistory = sleepHistory,
                                weightHistory = weightHistory,
                                stepGoal = stepGoal,
                                targetWeightKg = targetWeightKg,
                                currentWeightKg = currentWeightKg,
                                onLogWeight = vm::logWeight,
                                onOpenRecords = { subScreen = "records" },
                                onOpenSettings = { subScreen = "settings" },
                                onOpenInsights = { selectedTab = 3 },
                                onOpenActivity = { selectedTab = 1 },
                                onOpenDevice = { selectedTab = 2 },
                                onSyncNow = vm::reconnect,
                                modifier = Modifier.padding(padding)
                            )
                            1 -> ActivityScreen(
                                latestSteps = latestSteps,
                                stepHistory = stepHistory,
                                workoutLogs = workoutLogs,
                                stepGoal = stepGoal,
                                backupStatus = backupStatus,
                                onSaveWorkout = vm::saveWorkoutLog,
                                onOpenNotifications = { subScreen = "notifications" },
                                onOpenRecords = { subScreen = "records" },
                                onOpenSettings = { subScreen = "settings" },
                                modifier = Modifier.padding(padding)
                            )
                            2 -> DeviceScreen(
                                hasPermissions = hasPerms,
                                isScanning = isScanning,
                                connectionState = connState,
                                selectedWatch = selectedWatch,
                                batteryPercent = battery,
                                batteryUpdatedAtMs = batteryUpdatedAt,
                                deviceInfo = deviceInfo,
                                devices = devices,
                                selectedWatchFace = selectedWatchFace,
                                watchFaceUploadState = watchFaceUploadState,
                                actionBanner = actionBanner,
                                onStartScan = vm::startScan,
                                onStopScan = vm::stopScan,
                                onConnect = vm::connect,
                                onReconnect = vm::reconnect,
                                onDisconnect = vm::disconnect,
                                onFindWatch = vm::findWatch,
                                onSetAlarm = vm::setWatchAlarm,
                                onOpenCameraShutter = {
                                    vm.openCameraShutter()
                                    subScreen = "camera"
                                },
                                onSyncAllContacts = vm::syncAllContacts,
                                savedContactNumbers = savedContactNumbers,
                                onSelectWatchFace = vm::selectWatchFace,
                                onOpenNotifications = { subScreen = "notifications" },
                                modifier = Modifier.padding(padding)
                            )
                            3 -> InsightsScreen(
                                sessionStatuses = healthStatuses,
                                heartRateHistory = hrHistory,
                                spo2History = spo2History,
                                bloodPressureHistory = bpHistory,
                                stepHistory = stepHistory,
                                actionBanner = actionBanner,
                                onStartSpO2 = vm::startSpO2Measurement,
                                onStartBp = vm::startBpMeasurement,
                                onOpenRecords = { subScreen = "records" },
                                modifier = Modifier.padding(padding)
                            )
                            else -> ProfileScreen(
                                stepGoal = stepGoal,
                                distanceGoalKm = distanceGoalKm,
                                caloriesGoalKcal = caloriesGoalKcal,
                                sleepGoalHours = sleepGoalHours,
                                workoutsGoalWeek = workoutsGoalWeek,
                                targetWeightKg = targetWeightKg,
                                hrMonitoring = hrMonitoring,
                                spo2Monitoring = spo2Monitoring,
                                sleepTracking = sleepTracking,
                                profileImageUri = profileImageUri,
                                onSetHrMonitoring = vm.prefs::setHrMonitoring,
                                onSetSpo2Monitoring = vm.prefs::setSpo2Monitoring,
                                onSetSleepTracking = vm.prefs::setSleepTracking,
                                onSetProfileImageUri = vm.prefs::setProfileImageUri,
                                onUpdateAllGoals = vm.prefs::setAllGoals,
                                onOpenSettings = { subScreen = "settings" },
                                onOpenNotifications = { subScreen = "notifications" },
                                modifier = Modifier.padding(padding)
                            )
                        }
                    }
                }
            }
        }
    }
}
