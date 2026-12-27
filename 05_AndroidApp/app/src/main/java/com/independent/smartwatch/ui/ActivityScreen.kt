package com.independent.smartwatch.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.independent.smartwatch.data.db.WorkoutLogEntity
import com.independent.smartwatch.protocol.StepMeasurement
import com.independent.smartwatch.ui.components.CircularGoalRing
import com.independent.smartwatch.ui.components.CircularIconButton
import com.independent.smartwatch.ui.components.DateNavigatorBar
import com.independent.smartwatch.ui.components.LinearGoalBar
import com.independent.smartwatch.ui.components.PrimaryPinkButton
import com.independent.smartwatch.ui.components.TintedIconBox
import com.independent.smartwatch.ui.components.WarmCard
import com.independent.smartwatch.ui.components.WarmToggleSwitch
import com.independent.smartwatch.ui.components.WatchIconKind
import com.independent.smartwatch.ui.components.WatchVectorIcon
import com.independent.smartwatch.ui.theme.AppTokens
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ActivityScreen(
    latestSteps: StepMeasurement?,
    workoutLogs: List<WorkoutLogEntity>,
    stepGoal: Int,
    onSaveWorkout: (mode: String, durationSeconds: Long, distanceMeters: Int, caloriesKcal: Int) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenRecords: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var periodIdx by rememberSaveable { mutableIntStateOf(0) }
    var dayOffset by rememberSaveable { mutableIntStateOf(0) }
    var selectedModeIdx by rememberSaveable { mutableIntStateOf(1) } // Running
    var workoutActive by rememberSaveable { mutableStateOf(false) }
    var workoutSeconds by rememberSaveable { mutableLongStateOf(0L) }
    var reminderEnabled by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(workoutActive) {
        while (workoutActive) {
            delay(1000L)
            workoutSeconds += 1L
        }
    }

    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
    val dateText = SimpleDateFormat("EEE, d MMM yyyy", Locale.US).format(cal.time)
    val fmt = SimpleDateFormat("EEE, MMM d • h:mm a", Locale.US)

    // Removed "More" per request
    val modes = listOf(
        "Walking" to WatchIconKind.STEPS,
        "Running" to WatchIconKind.ACTIVITY,
        "Cycling" to WatchIconKind.DISTANCE,
        "Workout" to WatchIconKind.DUMBBELL,
        "Yoga" to WatchIconKind.PROFILE
    )

    val stepsVal = latestSteps?.steps
    val pct = if (stepsVal != null && stepGoal > 0) (stepsVal.toFloat() / stepGoal).coerceIn(0f, 1f) else null

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AppTokens.CanvasBg)
            .padding(horizontal = AppTokens.Space16),
        verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)
    ) {
        item(key = LazyKeys.activitySection("header")) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = AppTokens.Space16),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Activity", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                    Text("Track workouts, stay active and reach your goals", fontSize = 12.sp, color = AppTokens.TextSecondary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(AppTokens.Space8)) {
                    CircularIconButton(WatchIconKind.BELL, onClick = onOpenNotifications, contentDesc = "Notifications")
                    CircularIconButton(WatchIconKind.SETTINGS, onClick = onOpenSettings, contentDesc = "Settings")
                }
            }
        }

        // Period Selector
        item(key = LazyKeys.activitySection("period_tabs")) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(AppTokens.RadiusPill),
                color = AppTokens.SurfaceElevated,
                border = BorderStroke(1.dp, AppTokens.BorderHairline)
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf("Today", "Week", "Month", "Year").forEachIndexed { idx, lbl ->
                        val selected = periodIdx == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 38.dp)
                                .clip(RoundedCornerShape(AppTokens.RadiusPill))
                                .background(if (selected) AppTokens.Secondary else Color.Transparent)
                                .clickable { periodIdx = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                lbl,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color.White else AppTokens.TextPrimary
                            )
                        }
                    }
                }
            }
        }

        item(key = LazyKeys.activitySection("date_nav")) {
            DateNavigatorBar(
                dateText = dateText,
                onPrev = { dayOffset -= 1 },
                onNext = { if (dayOffset < 0) dayOffset += 1 }
            )
        }

        // Daily Activity Card
        item(key = LazyKeys.activitySection("daily_activity")) {
            WarmCard {
                Column(verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)) {
                    Text("Daily Activity", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(AppTokens.Space12)) {
                                ActivityStatTile(
                                    icon = WatchIconKind.STEPS,
                                    tint = AppTokens.TintPink,
                                    iconColor = AppTokens.Primary,
                                    value = stepsVal?.let { "%,d".format(it) } ?: "--",
                                    label = "Steps",
                                    modifier = Modifier.weight(1f)
                                )
                                ActivityStatTile(
                                    icon = WatchIconKind.CALORIES,
                                    tint = AppTokens.TintPink,
                                    iconColor = AppTokens.Secondary,
                                    value = latestSteps?.let { "${it.caloriesKcal} kcal" } ?: "-- kcal",
                                    label = "Calories",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(AppTokens.Space12)) {
                                ActivityStatTile(
                                    icon = WatchIconKind.DISTANCE,
                                    tint = AppTokens.TintBone,
                                    iconColor = AppTokens.TextSecondary,
                                    value = latestSteps?.let { String.format(Locale.US, "%.1f km", it.distanceMeters / 1000f) } ?: "-- km",
                                    label = "Distance",
                                    modifier = Modifier.weight(1f)
                                )
                                ActivityStatTile(
                                    icon = WatchIconKind.CLOCK,
                                    tint = AppTokens.TintGreen,
                                    iconColor = AppTokens.SemanticSuccess,
                                    value = latestSteps?.timeMinutes?.let { "$it min" } ?: "-- min",
                                    label = "Active Min",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(Modifier.width(AppTokens.Space12))
                        CircularGoalRing(
                            progress = pct,
                            valueText = pct?.let { "${(it * 100).toInt()}%" } ?: "--%",
                            subLabel = "of goal",
                            size = 96.dp,
                            strokeWidth = 9.dp
                        )
                    }
                }
            }
        }

        // Workout Modes Card (5 modes, no "More", no BPM)
        item(key = LazyKeys.activitySection("workout_modes")) {
            WarmCard {
                Column(verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Workout Modes", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                        Text(
                            "Records >",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppTokens.Secondary,
                            modifier = Modifier.clickable { onOpenRecords() }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        modes.forEachIndexed { idx, (label, icon) ->
                            val selected = selectedModeIdx == idx
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 62.dp)
                                    .clickable { selectedModeIdx = idx },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) AppTokens.Secondary else AppTokens.SurfaceElevated
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    WatchVectorIcon(icon, if (selected) Color.White else AppTokens.TextPrimary, 18.dp)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (selected) Color.White else AppTokens.TextPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    if (workoutActive) {
                        val mins = workoutSeconds / 60
                        val secs = workoutSeconds % 60
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AppTokens.TintPink,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${modes[selectedModeIdx].first} in progress",
                                    fontWeight = FontWeight.Bold,
                                    color = AppTokens.Secondary
                                )
                                Text(
                                    "%02d:%02d".format(mins, secs),
                                    fontWeight = FontWeight.Bold,
                                    color = AppTokens.Primary
                                )
                            }
                        }
                    }

                    PrimaryPinkButton(
                        text = if (workoutActive) "Stop & Save Workout" else "Start Workout",
                        onClick = {
                            if (workoutActive) {
                                val modeName = modes[selectedModeIdx].first
                                val mins = (workoutSeconds / 60).coerceAtLeast(1)
                                val estCal = (mins * 7).toInt()
                                onSaveWorkout(modeName, workoutSeconds, 0, estCal)
                                workoutActive = false
                                workoutSeconds = 0L
                            } else {
                                workoutActive = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Recent Workouts (e.g. "Running • 12 min", "Workout • 20 min", NO BPM)
        item(key = LazyKeys.activitySection("recent_workouts_title")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("RECENT WORKOUTS (${workoutLogs.size})", fontSize = 11.sp, letterSpacing = 0.8.sp, color = AppTokens.TextSecondary)
                Text("View All ->", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.Primary, modifier = Modifier.clickable { onOpenRecords() })
            }
        }

        if (workoutLogs.isEmpty()) {
            item(key = LazyKeys.activitySection("recent_workouts_empty")) {
                WarmCard {
                    Text("No workouts logged yet. Tap Start Workout above to record your session.", fontSize = 13.sp, color = AppTokens.TextSecondary)
                }
            }
        } else {
            items(workoutLogs.take(5), key = { "act_w_${it.id}" }) { w ->
                val mins = (w.durationSeconds / 60).coerceAtLeast(1)
                WarmCard(contentPadding = AppTokens.Space12) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TintedIconBox(WatchIconKind.ACTIVITY, AppTokens.TintPink, AppTokens.Primary, 36.dp, 18.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("${w.mode} • $mins min", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                                Text(fmt.format(Date(w.timestampMs)), fontSize = 11.sp, color = AppTokens.TextSecondary)
                            }
                        }
                        Text("${w.caloriesKcal} kcal", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.Secondary)
                    }
                }
            }
        }

        // Fitness Goals Card
        item(key = LazyKeys.activitySection("fitness_goals")) {
            WarmCard {
                Column(verticalArrangement = Arrangement.spacedBy(AppTokens.Space8)) {
                    Text("Fitness Goals", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Daily Steps", fontSize = 12.sp, color = AppTokens.TextPrimary)
                        Text("${stepsVal ?: 0} / %,d".format(stepGoal), fontSize = 12.sp, color = AppTokens.TextSecondary)
                    }
                    LinearGoalBar(progress = pct ?: 0f, fillColor = AppTokens.SemanticSuccess)
                }
            }
        }

        // Workout Reminder
        item(key = LazyKeys.activitySection("reminder")) {
            WarmCard(containerColor = AppTokens.TintPink.copy(alpha = 0.6f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        TintedIconBox(WatchIconKind.BELL, AppTokens.SurfaceCard, AppTokens.Secondary, 38.dp, 18.dp)
                        Spacer(Modifier.width(AppTokens.Space12))
                        Column {
                            Text("Workout Reminder", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.TextPrimary)
                            Text("Daily reminder at 6:00 AM", fontSize = 12.sp, color = AppTokens.TextSecondary)
                        }
                    }
                    WarmToggleSwitch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                }
            }
        }

        item(key = LazyKeys.activitySection("bottom_spacer")) {
            Spacer(Modifier.height(AppTokens.Space16))
        }
    }
}

@Composable
private fun ActivityStatTile(
    icon: WatchIconKind,
    tint: Color,
    iconColor: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        TintedIconBox(icon, tint, iconColor, 34.dp, 16.dp)
        Spacer(Modifier.width(8.dp))
        Column {
            Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
            Text(label, fontSize = 11.sp, color = AppTokens.TextSecondary)
        }
    }
}
