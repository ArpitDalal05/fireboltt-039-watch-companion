package com.independent.smartwatch.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.independent.smartwatch.data.AppThemeMode
import com.independent.smartwatch.data.StandardDeviceInfo
import com.independent.smartwatch.ui.components.SecondaryBoneButton
import com.independent.smartwatch.ui.components.WarmCard
import com.independent.smartwatch.ui.components.WarmToggleSwitch
import com.independent.smartwatch.ui.components.WatchIconKind
import com.independent.smartwatch.ui.components.WatchVectorIcon
import com.independent.smartwatch.ui.theme.AppTokens

@Composable
fun SettingsScreen(
    hasPermissions: Boolean,
    themeMode: AppThemeMode,
    metricUnits: Boolean,
    notificationsEnabled: Boolean,
    deviceInfo: StandardDeviceInfo,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSetMetricUnits: (Boolean) -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onRequestPermissions: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AppTokens.CanvasBg)
            .padding(horizontal = AppTokens.Space16),
        verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)
    ) {
        item(key = LazyKeys.settingsSection("header")) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = AppTokens.Space16),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Settings", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                    Text("Themes, Units & Watch Preferences", fontSize = 12.sp, color = AppTokens.TextSecondary)
                }
                SecondaryBoneButton(text = "Back", onClick = onBack)
            }
        }

        // Theme Selector (Warm Bone / Neon Cyberpunk / Minimalist Glass)
        item(key = LazyKeys.settingsSection("themes")) {
            WarmCard {
                Column(verticalArrangement = Arrangement.spacedBy(AppTokens.Space8)) {
                    Text("Application Theme", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                    AppThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectTheme(mode) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(mode.label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = AppTokens.TextPrimary)
                            RadioButton(
                                selected = themeMode == mode,
                                onClick = { onSelectTheme(mode) },
                                colors = RadioButtonDefaults.colors(selectedColor = AppTokens.Primary)
                            )
                        }
                    }
                }
            }
        }

        item(key = LazyKeys.settingsSection("app_prefs")) {
            WarmCard {
                Column(verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)) {
                    Text("Application Settings", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            WatchVectorIcon(WatchIconKind.UNITS, AppTokens.Secondary, 18.dp)
                            Spacer(Modifier.width(AppTokens.Space12))
                            Column {
                                Text("Metric Units", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = AppTokens.TextPrimary)
                                Text(if (metricUnits) "kg, km, cm" else "lb, mi, in", fontSize = 11.sp, color = AppTokens.TextSecondary)
                            }
                        }
                        WarmToggleSwitch(checked = metricUnits, onCheckedChange = onSetMetricUnits)
                    }
                    HorizontalDivider(color = AppTokens.BorderHairline)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            WatchVectorIcon(WatchIconKind.BELL, AppTokens.Secondary, 18.dp)
                            Spacer(Modifier.width(AppTokens.Space12))
                            Column {
                                Text("Notifications", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = AppTokens.TextPrimary)
                                Text("Health & connection alerts", fontSize = 11.sp, color = AppTokens.TextSecondary)
                            }
                        }
                        WarmToggleSwitch(checked = notificationsEnabled, onCheckedChange = onSetNotificationsEnabled)
                    }
                    HorizontalDivider(color = AppTokens.BorderHairline)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !hasPermissions, onClick = onRequestPermissions),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            WatchVectorIcon(WatchIconKind.SHIELD, AppTokens.Secondary, 18.dp)
                            Spacer(Modifier.width(AppTokens.Space12))
                            Column {
                                Text("Bluetooth & Location Permissions", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = AppTokens.TextPrimary)
                                Text(if (hasPermissions) "Granted" else "Tap to grant", fontSize = 11.sp, color = AppTokens.TextSecondary)
                            }
                        }
                        Text(if (hasPermissions) "OK" else "Grant >", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.SemanticSuccess)
                    }
                }
            }
        }

        item(key = LazyKeys.settingsSection("watch_info")) {
            WarmCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Connected Watch Information", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                    Text("Manufacturer: ${deviceInfo.manufacturer ?: "Unavailable"}", fontSize = 13.sp, color = AppTokens.TextSecondary)
                    Text("Model: ${deviceInfo.model ?: "Unavailable"}", fontSize = 13.sp, color = AppTokens.TextSecondary)
                    Text("Firmware: ${deviceInfo.firmwareRevision ?: "Unavailable"}", fontSize = 13.sp, color = AppTokens.TextSecondary)
                    Text("Hardware: ${deviceInfo.hardwareRevision ?: "Unavailable"}", fontSize = 13.sp, color = AppTokens.TextSecondary)
                }
            }
        }

        item(key = LazyKeys.settingsSection("bottom_spacer")) {
            Spacer(Modifier.height(AppTokens.Space16))
        }
    }
}
