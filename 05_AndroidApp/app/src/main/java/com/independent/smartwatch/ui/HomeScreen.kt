package com.independent.smartwatch.ui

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.independent.smartwatch.ble.ConnectionState
import com.independent.smartwatch.ble.DiscoveredWatch
import com.independent.smartwatch.data.db.BloodPressureReadingEntity
import com.independent.smartwatch.data.db.HeartRateEntity
import com.independent.smartwatch.data.db.SleepReadingEntity
import com.independent.smartwatch.data.db.SpO2ReadingEntity
import com.independent.smartwatch.data.db.StepReadingEntity
import com.independent.smartwatch.data.db.WeightReadingEntity
import com.independent.smartwatch.protocol.HeartRateMeasurement
import com.independent.smartwatch.protocol.StepMeasurement
import com.independent.smartwatch.ui.components.CircularGoalRing
import com.independent.smartwatch.ui.components.CircularIconButton
import com.independent.smartwatch.ui.components.DateNavigatorBar
import com.independent.smartwatch.ui.components.HourlyBarChart
import com.independent.smartwatch.ui.components.LinearGoalBar
import com.independent.smartwatch.ui.components.MiniTrendAreaChart
import com.independent.smartwatch.ui.components.SecondaryBoneButton
import com.independent.smartwatch.ui.components.SleepStageBarcode
import com.independent.smartwatch.ui.components.TintedIconBox
import com.independent.smartwatch.ui.components.WarmCard
import com.independent.smartwatch.ui.components.WatchIconKind
import com.independent.smartwatch.ui.components.WatchVectorIcon
import com.independent.smartwatch.ui.theme.AppTokens
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    hasPermissions: Boolean,
    onRequestPermissions: () -> Unit,
    connectionState: ConnectionState,
    selectedWatch: DiscoveredWatch?,
    batteryPercent: Int?,
    latestHeartRate: HeartRateMeasurement?,
    latestHeartRateUpdatedAtMs: Long?,
    latestSpo2: SpO2ReadingEntity?,
    latestBp: BloodPressureReadingEntity?,
    latestSteps: StepMeasurement?,
    stepHistory: List<StepReadingEntity>,
    heartRateHistory: List<HeartRateEntity>,
    spo2History: List<SpO2ReadingEntity> = emptyList(),
    bloodPressureHistory: List<BloodPressureReadingEntity> = emptyList(),
    sleepHistory: List<SleepReadingEntity> = emptyList(),
    weightHistory: List<WeightReadingEntity> = emptyList(),
    stepGoal: Int,
    targetWeightKg: Float,
    currentWeightKg: Float,
    onLogWeight: (weightKg: Float, notes: String) -> Unit = { _, _ -> },
    onOpenRecords: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenDevice: () -> Unit,
    onSyncNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dayOffset by rememberSaveable { mutableIntStateOf(0) }
    var waterLiters by rememberSaveable { mutableFloatStateOf(0.0f) }
    var showWeightDialog by remember { mutableStateOf(false) }

    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
    val dateLabel = SimpleDateFormat("EEE, d MMM yyyy", Locale.US).format(cal.time)
    val dayKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val selectedDayKey = dayKeyFmt.format(cal.time)
    val todayDayKey = dayKeyFmt.format(Date())
    val timeFmt = SimpleDateFormat("h:mm a", Locale.US)

    // Filter real Room records by selected calendar day
    val dayStepsRecords = stepHistory.filter { dayKeyFmt.format(Date(it.timestampMs)) == selectedDayKey }
    val dayBestStep = dayStepsRecords.maxByOrNull { it.steps }
    val displaySteps = if (dayOffset == 0 && latestSteps != null && (dayBestStep == null || latestSteps.steps >= dayBestStep.steps)) {
        latestSteps
    } else {
        dayBestStep?.let { StepMeasurement(it.steps, it.distanceMeters, it.caloriesKcal) }
    }

    val dayHrRecords = heartRateHistory.filter { dayKeyFmt.format(Date(it.timestampMs)) == selectedDayKey }
    val hrSamples = dayHrRecords.take(12).reversed().map { it.bpm.toFloat() }
    val minHr = dayHrRecords.minOfOrNull { it.bpm }
    val maxHr = dayHrRecords.maxOfOrNull { it.bpm }
    val displayHrBpm = if (dayOffset == 0) latestHeartRate?.bpm ?: dayHrRecords.firstOrNull()?.bpm else dayHrRecords.firstOrNull()?.bpm
    val displayHrTs = if (dayOffset == 0) latestHeartRateUpdatedAtMs ?: dayHrRecords.firstOrNull()?.timestampMs else dayHrRecords.firstOrNull()?.timestampMs

    val displaySpo2 = if (dayOffset == 0 && selectedDayKey == todayDayKey) {
        spo2History.firstOrNull { dayKeyFmt.format(Date(it.timestampMs)) == selectedDayKey } ?: latestSpo2?.takeIf { dayKeyFmt.format(Date(it.timestampMs)) == selectedDayKey }
    } else {
        spo2History.firstOrNull { dayKeyFmt.format(Date(it.timestampMs)) == selectedDayKey }
    }

    val displayBp = if (dayOffset == 0 && selectedDayKey == todayDayKey) {
        bloodPressureHistory.firstOrNull { dayKeyFmt.format(Date(it.timestampMs)) == selectedDayKey } ?: latestBp?.takeIf { dayKeyFmt.format(Date(it.timestampMs)) == selectedDayKey }
    } else {
        bloodPressureHistory.firstOrNull { dayKeyFmt.format(Date(it.timestampMs)) == selectedDayKey }
    }

    val displaySleep = sleepHistory.firstOrNull { dayKeyFmt.format(Date(it.timestampMs)) == selectedDayKey }
    val displayWeightKg = weightHistory
        .firstOrNull { dayKeyFmt.format(Date(it.timestampMs)) <= selectedDayKey }
        ?.weightKg?.toFloat() ?: currentWeightKg

    val stepCount = displaySteps?.steps
    val stepPct = if (stepCount != null && stepGoal > 0) (stepCount.toFloat() / stepGoal).coerceIn(0f, 1f) else null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(AppTokens.TintPink.copy(alpha = 0.65f), AppTokens.CanvasBg, AppTokens.CanvasBg)
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = AppTokens.Space16),
            verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)
        ) {
            // Header
            item(key = LazyKeys.homeSection("header")) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = AppTokens.Space16),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Good Morning!",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppTokens.TextPrimary
                        )
                        Text(
                            text = "Stay healthy, stay active",
                            fontSize = 13.sp,
                            color = AppTokens.TextSecondary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(AppTokens.Space8)) {
                        CircularIconButton(
                            icon = WatchIconKind.CALENDAR,
                            onClick = onOpenRecords,
                            contentDesc = "Open Health Records"
                        )
                        CircularIconButton(
                            icon = WatchIconKind.SETTINGS,
                            onClick = onOpenSettings,
                            contentDesc = "Open Settings"
                        )
                    }
                }
            }

            if (!hasPermissions) {
                item(key = LazyKeys.homeSection("perm_banner")) {
                    WarmCard(containerColor = AppTokens.TintPink) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Bluetooth Permission Needed", fontWeight = FontWeight.Bold, color = AppTokens.Secondary)
                                Text("Allow Bluetooth to connect FireBoltt 039", fontSize = 12.sp, color = AppTokens.TextSecondary)
                            }
                            SecondaryBoneButton(
                                text = "Grant",
                                textColor = Color.White,
                                containerColor = AppTokens.Primary,
                                onClick = onRequestPermissions
                            )
                        }
                    }
                }
            }

            // Date Navigator
            item(key = LazyKeys.homeSection("date_nav")) {
                DateNavigatorBar(
                    dateText = dateLabel,
                    onPrev = { dayOffset -= 1 },
                    onNext = { if (dayOffset < 0) dayOffset += 1 }
                )
            }

            // Steps Hero Card
            item(key = LazyKeys.homeSection("steps_hero")) {
                WarmCard(onClick = onOpenActivity, contentDesc = "Steps summary") {
                    Column(verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TintedIconBox(
                                    kind = WatchIconKind.STEPS,
                                    tintBg = AppTokens.TintPink,
                                    iconColor = AppTokens.Primary,
                                    boxSize = 48.dp,
                                    iconSize = 24.dp
                                )
                                Spacer(Modifier.width(AppTokens.Space12))
                                Column {
                                    Text("Steps", fontSize = 13.sp, color = AppTokens.TextSecondary)
                                    Text(
                                        text = stepCount?.let { "%,d".format(it) } ?: "--",
                                        fontSize = 30.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AppTokens.TextPrimary
                                    )
                                    Text(
                                        text = "/ %,d steps".format(stepGoal),
                                        fontSize = 12.sp,
                                        color = AppTokens.TextSecondary
                                    )
                                }
                            }
                            CircularGoalRing(
                                progress = stepPct,
                                valueText = stepPct?.let { "${(it * 100).toInt()}%" } ?: "--%",
                                size = 82.dp
                            )
                        }
                        val hourlyBuckets = FloatArray(24)
                        if (stepCount != null && stepCount > 0 && dayStepsRecords.isNotEmpty()) {
                            val calHour = Calendar.getInstance()
                            dayStepsRecords.forEach { rec ->
                                calHour.timeInMillis = rec.timestampMs
                                val hr = calHour.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
                                hourlyBuckets[hr] = maxOf(hourlyBuckets[hr], rec.steps.toFloat())
                            }
                            val maxBucket = hourlyBuckets.maxOrNull()?.coerceAtLeast(1f) ?: 1f
                            for (i in 0 until 24) {
                                hourlyBuckets[i] = (hourlyBuckets[i] / maxBucket).coerceIn(0f, 1f)
                            }
                        }
                        HourlyBarChart(
                            values = hourlyBuckets.toList(),
                            accentColor = AppTokens.Primary
                        )
                    }
                }
            }

            // 3-Column Row: Distance | Calories | Sleep
            item(key = LazyKeys.homeSection("row_3col")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppTokens.Space8)
                ) {
                    WarmCard(modifier = Modifier.weight(1f), contentPadding = AppTokens.Space12, onClick = onOpenActivity) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TintedIconBox(WatchIconKind.DISTANCE, AppTokens.TintPink, AppTokens.Primary, 30.dp, 15.dp)
                                Spacer(Modifier.width(6.dp))
                                Text("Distance", fontSize = 12.sp, color = AppTokens.TextPrimary, fontWeight = FontWeight.Medium)
                            }
                            Text(
                                text = displaySteps?.let { String.format(Locale.US, "%.1f km", it.distanceMeters / 1000f) } ?: "-- km",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppTokens.TextPrimary
                            )
                            Text(if (displaySteps != null) "Synced" else "No log", fontSize = 10.sp, color = AppTokens.TextSecondary)
                            MiniTrendAreaChart(samples = emptyList(), lineColor = AppTokens.Primary, height = 26.dp)
                        }
                    }

                    WarmCard(modifier = Modifier.weight(1f), contentPadding = AppTokens.Space12, onClick = onOpenActivity) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TintedIconBox(WatchIconKind.CALORIES, AppTokens.TintPink, AppTokens.Secondary, 30.dp, 15.dp)
                                Spacer(Modifier.width(6.dp))
                                Text("Calories", fontSize = 12.sp, color = AppTokens.TextPrimary, fontWeight = FontWeight.Medium)
                            }
                            Text(
                                text = displaySteps?.let { "${it.caloriesKcal} kcal" } ?: "-- kcal",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppTokens.TextPrimary
                            )
                            Text(if (displaySteps != null) "Synced" else "No log", fontSize = 10.sp, color = AppTokens.TextSecondary)
                            MiniTrendAreaChart(samples = emptyList(), lineColor = AppTokens.Secondary, height = 26.dp)
                        }
                    }

                    WarmCard(modifier = Modifier.weight(1f), contentPadding = AppTokens.Space12, onClick = onOpenInsights) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TintedIconBox(WatchIconKind.SLEEP, AppTokens.TintBone, AppTokens.TextSecondary, 30.dp, 15.dp)
                                Spacer(Modifier.width(6.dp))
                                Text("Sleep", fontSize = 12.sp, color = AppTokens.TextPrimary, fontWeight = FontWeight.Medium)
                            }
                            Text(
                                text = displaySleep?.let { "${it.totalMinutes / 60}h ${it.totalMinutes % 60}m" } ?: "--",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppTokens.TextPrimary
                            )
                            Text(if (displaySleep != null) "Logged" else "Unavailable", fontSize = 10.sp, color = AppTokens.TextSecondary)
                            SleepStageBarcode(stages = emptyList())
                        }
                    }
                }
            }

            // 2-Column Row: Heart Rate | BP
            item(key = LazyKeys.homeSection("row_hr_bp")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppTokens.Space12)
                ) {
                    WarmCard(modifier = Modifier.weight(1f), contentPadding = AppTokens.Space12, onClick = onOpenInsights) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TintedIconBox(WatchIconKind.HEART, AppTokens.TintPink, AppTokens.Primary, 34.dp, 17.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Heart Rate", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = AppTokens.TextPrimary)
                            }
                            Text(
                                text = displayHrBpm?.let { "$it BPM" } ?: "-- BPM",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppTokens.TextPrimary
                            )
                            Text(
                                text = if (minHr != null && maxHr != null) "Min: $minHr • Max: $maxHr"
                                else (displayHrTs?.let { "Last: ${timeFmt.format(Date(it))}" } ?: if (dayOffset < 0) "No log for day" else "Waiting for watch"),
                                fontSize = 11.sp,
                                color = AppTokens.TextSecondary
                            )
                            MiniTrendAreaChart(samples = hrSamples, lineColor = AppTokens.Primary, height = 28.dp)
                        }
                    }

                    WarmCard(modifier = Modifier.weight(1f), contentPadding = AppTokens.Space12, onClick = onOpenInsights) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TintedIconBox(WatchIconKind.BP, AppTokens.TintGreen, AppTokens.SemanticSuccess, 34.dp, 17.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("BP", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = AppTokens.TextPrimary)
                            }
                            Text(
                                text = displayBp?.let { "${it.systolicMmHg} / ${it.diastolicMmHg} mmHg" } ?: "-- / -- mmHg",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppTokens.TextPrimary
                            )
                            Text(
                                text = displayBp?.let { "Last: ${timeFmt.format(Date(it.timestampMs))}" } ?: if (dayOffset < 0) "No log for day" else "Tap to measure",
                                fontSize = 11.sp,
                                color = AppTokens.TextSecondary
                            )
                            MiniTrendAreaChart(samples = emptyList(), lineColor = AppTokens.TextSecondary, height = 28.dp)
                        }
                    }
                }
            }

            // 2-Column Row: Blood Oxygen | Weight
            item(key = LazyKeys.homeSection("row_spo2_weight")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppTokens.Space12)
                ) {
                    WarmCard(modifier = Modifier.weight(1f), contentPadding = AppTokens.Space12, onClick = onOpenInsights) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TintedIconBox(WatchIconKind.SPO2, AppTokens.TintPink, AppTokens.Secondary, 34.dp, 17.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Blood Oxygen", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = AppTokens.TextPrimary)
                            }
                            Text(
                                text = displaySpo2?.let { "${it.percent}%" } ?: "-- %",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppTokens.TextPrimary
                            )
                            Text(
                                text = displaySpo2?.let { "Last: ${timeFmt.format(Date(it.timestampMs))}" } ?: if (dayOffset < 0) "No log for day" else "Tap to measure",
                                fontSize = 11.sp,
                                color = AppTokens.TextSecondary
                            )
                            MiniTrendAreaChart(samples = emptyList(), lineColor = AppTokens.Secondary, height = 26.dp)
                        }
                    }

                    WarmCard(
                        modifier = Modifier.weight(1f),
                        contentPadding = AppTokens.Space12,
                        onClick = { showWeightDialog = true }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TintedIconBox(WatchIconKind.WEIGHT, AppTokens.TintGreen, AppTokens.SemanticSuccess, 34.dp, 17.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Weight", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = AppTokens.TextPrimary)
                                }
                                Text("+ Log", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AppTokens.Primary)
                            }
                            Text(
                                String.format(Locale.US, "%.1f kg", displayWeightKg),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppTokens.TextPrimary
                            )
                            Text(
                                String.format(Locale.US, "Goal: %.1f kg", targetWeightKg),
                                fontSize = 11.sp,
                                color = AppTokens.TextSecondary
                            )
                            LinearGoalBar(
                                progress = (targetWeightKg / currentWeightKg.coerceAtLeast(1f)).coerceIn(0f, 1f),
                                fillColor = AppTokens.SemanticSuccess
                            )
                        }
                    }
                }
            }

            // Recent Exercise Card
            item(key = LazyKeys.homeSection("recent_exercise")) {
                WarmCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            TintedIconBox(WatchIconKind.DUMBBELL, AppTokens.TintPink, AppTokens.Secondary, 40.dp, 20.dp)
                            Spacer(Modifier.width(AppTokens.Space12))
                            Column {
                                Text("Recent Exercise", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.TextPrimary)
                                Text("Tap View All to start a workout", fontSize = 12.sp, color = AppTokens.TextSecondary)
                            }
                        }
                        Surface(
                            modifier = Modifier.clickable { onOpenActivity() },
                            shape = RoundedCornerShape(AppTokens.RadiusPill),
                            color = AppTokens.SurfaceElevated
                        ) {
                            Text(
                                "View All ->",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = AppTokens.TextPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Water Intake & Achievements Row
            item(key = LazyKeys.homeSection("water_achievements")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppTokens.Space12)
                ) {
                    WarmCard(
                        modifier = Modifier.weight(1f),
                        contentPadding = AppTokens.Space12,
                        onClick = { waterLiters = ((waterLiters + 0.25f) % 2.25f) }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TintedIconBox(WatchIconKind.WATER, AppTokens.TintPink, AppTokens.Primary, 32.dp, 16.dp)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("Water Intake", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = AppTokens.TextPrimary)
                                    Text(String.format(Locale.US, "%.1f / 2.0 L", waterLiters), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                                }
                            }
                            LinearGoalBar(progress = waterLiters / 2.0f, fillColor = AppTokens.Secondary)
                        }
                    }

                    WarmCard(
                        modifier = Modifier.weight(1f),
                        contentPadding = AppTokens.Space12,
                        onClick = onOpenRecords
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TintedIconBox(WatchIconKind.TROPHY, AppTokens.TintBone, AppTokens.Secondary, 32.dp, 16.dp)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text("Records", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = AppTokens.TextPrimary)
                                    Text("${heartRateHistory.size} HR logs", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                                }
                            }
                            Text("Tap to view history", fontSize = 11.sp, color = AppTokens.TextSecondary)
                        }
                    }
                }
            }

            // Sync Status Banner
            item(key = LazyKeys.homeSection("sync_banner")) {
                val isConnected = connectionState == ConnectionState.READY
                WarmCard(
                    containerColor = if (isConnected) AppTokens.TintGreen else AppTokens.SurfaceElevated,
                    contentPadding = AppTokens.Space12
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(if (isConnected) AppTokens.SemanticSuccess else AppTokens.TextSecondary),
                                contentAlignment = Alignment.Center
                            ) {
                                WatchVectorIcon(WatchIconKind.CHECK, Color.White, 16.dp)
                            }
                            Spacer(Modifier.width(AppTokens.Space12))
                            Column {
                                Text(
                                    text = when {
                                        isConnected -> "Connected — ${selectedWatch?.name ?: "FireBoltt 039"}"
                                        connectionState == ConnectionState.DISCONNECTED -> "Watch Disconnected"
                                        else -> "Status: ${connectionState.name}"
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppTokens.TextPrimary
                                )
                                Text(
                                    text = batteryPercent?.let { "Battery: $it%" } ?: "Tap Sync Now to connect",
                                    fontSize = 11.sp,
                                    color = AppTokens.TextSecondary
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.clickable {
                                if (selectedWatch == null) onOpenDevice() else onSyncNow()
                            },
                            shape = RoundedCornerShape(AppTokens.RadiusPill),
                            color = AppTokens.SurfaceCard,
                            border = androidx.compose.foundation.BorderStroke(1.dp, AppTokens.BorderHairline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                WatchVectorIcon(WatchIconKind.SYNC, AppTokens.TextPrimary, 14.dp)
                                Spacer(Modifier.width(6.dp))
                                Text("Sync Now", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.TextPrimary)
                            }
                        }
                    }
                }
            }

            item(key = LazyKeys.homeSection("bottom_spacer")) {
                Spacer(Modifier.height(AppTokens.Space16))
            }
        }
    }

    if (showWeightDialog) {
        var weightInput by remember { mutableStateOf(String.format(Locale.US, "%.1f", currentWeightKg)) }
        var weightNote by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showWeightDialog = false },
            containerColor = AppTokens.SurfaceCard,
            title = { Text("Log Weight", fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = weightInput,
                        onValueChange = { weightInput = it },
                        label = { Text("Weight (kg)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = weightNote,
                        onValueChange = { weightNote = it },
                        label = { Text("Note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val parsed = weightInput.trim().toFloatOrNull()
                    if (parsed != null && parsed in 20f..300f) {
                        onLogWeight(parsed, weightNote.trim())
                        showWeightDialog = false
                    }
                }) {
                    Text("Save", color = AppTokens.Primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWeightDialog = false }) {
                    Text("Cancel", color = AppTokens.TextSecondary)
                }
            }
        )
    }
}
