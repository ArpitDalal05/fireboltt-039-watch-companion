package com.independent.smartwatch.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.independent.smartwatch.ui.components.CircularIconButton
import com.independent.smartwatch.ui.components.LinearGoalBar
import com.independent.smartwatch.ui.components.SecondaryBoneButton
import com.independent.smartwatch.ui.components.TintedIconBox
import com.independent.smartwatch.ui.components.WarmCard
import com.independent.smartwatch.ui.components.WarmToggleSwitch
import com.independent.smartwatch.ui.components.WatchIconKind
import com.independent.smartwatch.ui.components.WatchVectorIcon
import com.independent.smartwatch.ui.theme.AppTokens

@Composable
fun ProfileScreen(
    stepGoal: Int,
    distanceGoalKm: Float,
    caloriesGoalKcal: Int,
    sleepGoalHours: Int,
    workoutsGoalWeek: Int,
    targetWeightKg: Float,
    hrMonitoring: Boolean,
    spo2Monitoring: Boolean,
    sleepTracking: Boolean,
    profileImageUri: String?,
    onSetHrMonitoring: (Boolean) -> Unit,
    onSetSpo2Monitoring: (Boolean) -> Unit,
    onSetSleepTracking: (Boolean) -> Unit,
    onSetProfileImageUri: (String?) -> Unit,
    onUpdateAllGoals: (steps: Int, distKm: Float, calKcal: Int, sleepHrs: Int, workoutsWk: Int, weightKg: Float) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var userName by rememberSaveable { mutableStateOf("FireBoltt User") }
    var showEditGoal by remember { mutableStateOf(false) }
    var goalStepsInput by remember(stepGoal) { mutableStateOf(stepGoal.toString()) }
    var goalDistInput by remember(distanceGoalKm) { mutableStateOf(distanceGoalKm.toString()) }
    var goalCalInput by remember(caloriesGoalKcal) { mutableStateOf(caloriesGoalKcal.toString()) }
    var goalSleepInput by remember(sleepGoalHours) { mutableStateOf(sleepGoalHours.toString()) }
    var goalWorkoutsInput by remember(workoutsGoalWeek) { mutableStateOf(workoutsGoalWeek.toString()) }
    var goalWeightInput by remember(targetWeightKg) { mutableStateOf(targetWeightKg.toString()) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            onSetProfileImageUri(uri.toString())
        }
    }

    val avatarBitmap = remember(profileImageUri) {
        profileImageUri?.let { uriStr ->
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AppTokens.CanvasBg)
            .padding(horizontal = AppTokens.Space16),
        verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)
    ) {
        item(key = LazyKeys.profileSection("header")) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = AppTokens.Space16),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Profile", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                    Text("Your fitness journey, your way", fontSize = 12.sp, color = AppTokens.TextSecondary)
                }
                CircularIconButton(
                    icon = WatchIconKind.BELL,
                    onClick = onOpenNotifications,
                    contentDesc = "Notifications",
                    showBadgeDot = true
                )
            }
        }

        // User Card with Add/Change Profile Photo button
        item(key = LazyKeys.profileSection("user_card")) {
            WarmCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppTokens.Space16),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(AppTokens.TintPink)
                            .clickable { imagePicker.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarBitmap != null) {
                            Image(
                                bitmap = avatarBitmap,
                                contentDescription = "Profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            WatchVectorIcon(WatchIconKind.PROFILE, AppTokens.Secondary, 30.dp)
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(userName, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                        Text("171 cm  •  64 kg", fontSize = 13.sp, color = AppTokens.TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(AppTokens.RadiusPill), color = AppTokens.TintPink) {
                                Text(
                                    "Stride: 0.75 m",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = AppTokens.Secondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            SecondaryBoneButton(
                                text = if (avatarBitmap == null) "Add Photo" else "Change Photo",
                                onClick = { imagePicker.launch("image/*") }
                            )
                        }
                    }
                }
            }
        }

        // My Goals Card (3x2 grid)
        item(key = LazyKeys.profileSection("my_goals")) {
            WarmCard {
                Column(verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("My Goals", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                        Text(
                            "Edit >",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppTokens.Primary,
                            modifier = Modifier.clickable { showEditGoal = true }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(AppTokens.Space8)) {
                        GoalMiniTile(WatchIconKind.STEPS, "%,d".format(stepGoal), "Steps / day", 0.72f, Modifier.weight(1f))
                        GoalMiniTile(WatchIconKind.DISTANCE, String.format(java.util.Locale.US, "%.1f", distanceGoalKm), "km / day", 0.60f, Modifier.weight(1f))
                        GoalMiniTile(WatchIconKind.CALORIES, "$caloriesGoalKcal", "kcal / day", 0.65f, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(AppTokens.Space8)) {
                        GoalMiniTile(WatchIconKind.SLEEP, "${sleepGoalHours}h", "Sleep / day", 0.81f, Modifier.weight(1f))
                        GoalMiniTile(WatchIconKind.DUMBBELL, "$workoutsGoalWeek", "Workouts / wk", 0.50f, Modifier.weight(1f))
                        GoalMiniTile(WatchIconKind.WEIGHT, String.format(java.util.Locale.US, "%.0f kg", targetWeightKg), "Target Weight", 0.70f, Modifier.weight(1f))
                    }
                }
            }
        }

        // Health Settings (persisted in SharedPreferences so toggles never auto-reset)
        item(key = LazyKeys.profileSection("health_settings")) {
            WarmCard {
                Column(verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)) {
                    Text("Health Settings", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                    ProfileSwitchRow(
                        icon = WatchIconKind.HEART,
                        title = "Heart Rate Monitoring",
                        subtitle = "Continuous 2A37 monitoring",
                        checked = hrMonitoring,
                        onCheckedChange = onSetHrMonitoring
                    )
                    ProfileSwitchRow(
                        icon = WatchIconKind.SPO2,
                        title = "SpO2 Monitoring",
                        subtitle = "Track blood oxygen levels",
                        checked = spo2Monitoring,
                        onCheckedChange = onSetSpo2Monitoring
                    )
                    ProfileSwitchRow(
                        icon = WatchIconKind.SLEEP,
                        title = "Sleep Tracking",
                        subtitle = "Track your sleep patterns",
                        checked = sleepTracking,
                        onCheckedChange = onSetSleepTracking
                    )
                }
            }
        }

        // Application Settings
        item(key = LazyKeys.profileSection("app_settings")) {
            WarmCard(onClick = onOpenSettings) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TintedIconBox(WatchIconKind.SETTINGS, AppTokens.TintPink, AppTokens.Secondary, 38.dp, 18.dp)
                        Spacer(Modifier.width(AppTokens.Space12))
                        Column {
                            Text("Application Settings", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.TextPrimary)
                            Text("Themes (Neon, Glass, Bone), Units & Permissions", fontSize = 12.sp, color = AppTokens.TextSecondary)
                        }
                    }
                    Text(">", fontSize = 18.sp, color = AppTokens.TextSecondary)
                }
            }
        }

        item(key = LazyKeys.profileSection("bottom_spacer")) {
            Spacer(Modifier.height(AppTokens.Space16))
        }
    }

    if (showEditGoal) {
        AlertDialog(
            onDismissRequest = { showEditGoal = false },
            containerColor = AppTokens.SurfaceCard,
            title = { Text("Edit My Goals", fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = goalStepsInput,
                        onValueChange = { goalStepsInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Steps / day") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = goalDistInput,
                            onValueChange = { goalDistInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("km / day") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = goalCalInput,
                            onValueChange = { goalCalInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("kcal / day") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = goalSleepInput,
                            onValueChange = { goalSleepInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Sleep (hrs)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = goalWorkoutsInput,
                            onValueChange = { goalWorkoutsInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Workouts / wk") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = goalWeightInput,
                        onValueChange = { goalWeightInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Target Weight (kg)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateAllGoals(
                        goalStepsInput.toIntOrNull()?.coerceIn(1000, 50000) ?: stepGoal,
                        goalDistInput.toFloatOrNull()?.coerceIn(0.5f, 100f) ?: distanceGoalKm,
                        goalCalInput.toIntOrNull()?.coerceIn(50, 5000) ?: caloriesGoalKcal,
                        goalSleepInput.toIntOrNull()?.coerceIn(1, 16) ?: sleepGoalHours,
                        goalWorkoutsInput.toIntOrNull()?.coerceIn(1, 21) ?: workoutsGoalWeek,
                        goalWeightInput.toFloatOrNull()?.coerceIn(25f, 250f) ?: targetWeightKg
                    )
                    showEditGoal = false
                }) {
                    Text("Save All", color = AppTokens.Primary, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditGoal = false }) {
                    Text("Cancel", color = AppTokens.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun GoalMiniTile(
    icon: WatchIconKind,
    value: String,
    label: String,
    progress: Float,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = AppTokens.TintPink.copy(alpha = 0.5f)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WatchVectorIcon(icon, AppTokens.Primary, 14.dp)
                Spacer(Modifier.width(4.dp))
                Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary, maxLines = 1)
            }
            Text(label, fontSize = 10.sp, color = AppTokens.TextSecondary, maxLines = 1)
            LinearGoalBar(progress = progress, fillColor = AppTokens.Primary, height = 5.dp)
        }
    }
}

@Composable
private fun ProfileSwitchRow(
    icon: WatchIconKind,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            WatchVectorIcon(icon, AppTokens.Primary, 20.dp)
            Spacer(Modifier.width(AppTokens.Space12))
            Column {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = AppTokens.TextPrimary)
                Text(subtitle, fontSize = 11.sp, color = AppTokens.TextSecondary)
            }
        }
        WarmToggleSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
