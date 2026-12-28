package com.independent.smartwatch.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.independent.smartwatch.data.db.StepReadingEntity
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

private data class DailyActivityAggregate(
    val dayKey: String,
    val steps: Int,
    val distanceMeters: Int,
    val caloriesKcal: Int,
    val workouts: List<WorkoutLogEntity>
)

private fun toDayKey(timestampMs: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(timestampMs))

private fun calToDayKey(cal: Calendar): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)

@Composable
fun ActivityScreen(
    latestSteps: StepMeasurement?,
    stepHistory: List<StepReadingEntity>,
    workoutLogs: List<WorkoutLogEntity>,
    stepGoal: Int,
    backupStatus: String = "Local DB active",
    onSaveWorkout: (mode: String, durationSeconds: Long, distanceMeters: Int, caloriesKcal: Int) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenRecords: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var periodIdx by rememberSaveable { mutableIntStateOf(0) } // 0=Today, 1=Week, 2=Month, 3=Year
    var dayOffset by rememberSaveable { mutableIntStateOf(0) }
    var weekOffset by rememberSaveable { mutableIntStateOf(0) }
    var monthOffset by rememberSaveable { mutableIntStateOf(0) }
    var yearOffset by rememberSaveable { mutableIntStateOf(0) }
    var selectedWeekDayIdx by rememberSaveable { mutableIntStateOf(-1) }
    var selectedMonthDay by rememberSaveable { mutableIntStateOf(-1) }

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

    val todayKey = remember { toDayKey(System.currentTimeMillis()) }

    // Aggregate real Room history per calendar day (max cumulative reading per day, matching FireBoltt 039)
    val dailyMap = remember(stepHistory, workoutLogs, latestSteps, todayKey) {
        val stepsByDay = mutableMapOf<String, StepReadingEntity>()
        for (s in stepHistory) {
            val k = toDayKey(s.timestampMs)
            val prev = stepsByDay[k]
            if (prev == null || s.steps > prev.steps || (s.steps == prev.steps && s.timestampMs > prev.timestampMs)) {
                stepsByDay[k] = s
            }
        }
        val workoutsByDay = workoutLogs.groupBy { toDayKey(it.timestampMs) }
        val keys = (stepsByDay.keys + workoutsByDay.keys + todayKey).toSet()
        keys.associateWith { k ->
            val st = stepsByDay[k]
            val liveOverride = if (k == todayKey && latestSteps != null && (st == null || latestSteps.steps >= st.steps)) {
                latestSteps
            } else null
            DailyActivityAggregate(
                dayKey = k,
                steps = liveOverride?.steps ?: st?.steps ?: 0,
                distanceMeters = liveOverride?.distanceMeters ?: st?.distanceMeters ?: 0,
                caloriesKcal = liveOverride?.caloriesKcal ?: st?.caloriesKcal ?: 0,
                workouts = workoutsByDay[k].orEmpty()
            )
        }
    }

    // Current date range label & navigation handlers per period
    val cal = Calendar.getInstance().apply {
        when (periodIdx) {
            0 -> add(Calendar.DAY_OF_YEAR, dayOffset)
            1 -> add(Calendar.WEEK_OF_YEAR, weekOffset)
            2 -> add(Calendar.MONTH, monthOffset)
            else -> add(Calendar.YEAR, yearOffset)
        }
    }

    val dateText = when (periodIdx) {
        0 -> SimpleDateFormat("EEE, d MMM yyyy", Locale.US).format(cal.time)
        1 -> {
            val start = (cal.clone() as Calendar).apply {
                firstDayOfWeek = Calendar.MONDAY
                set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            }
            val end = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 6) }
            val df = SimpleDateFormat("d MMM", Locale.US)
            "${df.format(start.time)} – ${df.format(end.time)}"
        }
        2 -> SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)
        else -> SimpleDateFormat("yyyy", Locale.US).format(cal.time)
    }

    val selectedDayKey = calToDayKey(cal)
    val selectedDayAgg = dailyMap[selectedDayKey]
    val fmt = SimpleDateFormat("EEE, MMM d • h:mm a", Locale.US)

    val modes = listOf(
        "Walking" to WatchIconKind.STEPS,
        "Running" to WatchIconKind.ACTIVITY,
        "Cycling" to WatchIconKind.DISTANCE,
        "Workout" to WatchIconKind.DUMBBELL,
        "Yoga" to WatchIconKind.PROFILE
    )

    val stepsVal = selectedDayAgg?.steps ?: 0
    val pct = if (stepGoal > 0) (stepsVal.toFloat() / stepGoal).coerceIn(0f, 1f) else 0f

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
                    Text(backupStatus, fontSize = 11.sp, color = AppTokens.TextSecondary)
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
                onPrev = {
                    when (periodIdx) {
                        0 -> dayOffset -= 1
                        1 -> { weekOffset -= 1; selectedWeekDayIdx = -1 }
                        2 -> { monthOffset -= 1; selectedMonthDay = -1 }
                        else -> yearOffset -= 1
                    }
                },
                onNext = {
                    when (periodIdx) {
                        0 -> if (dayOffset < 0) dayOffset += 1
                        1 -> if (weekOffset < 0) { weekOffset += 1; selectedWeekDayIdx = -1 }
                        2 -> if (monthOffset < 0) { monthOffset += 1; selectedMonthDay = -1 }
                        else -> if (yearOffset < 0) yearOffset += 1
                    }
                }
            )
        }

        when (periodIdx) {
            // ==================== TODAY (REAL DATE-FILTERED VIEW) ====================
            0 -> {
                item(key = LazyKeys.activitySection("daily_activity")) {
                    WarmCard {
                        Column(verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (dayOffset == 0) "Daily Activity" else "History • $dateText",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppTokens.TextPrimary
                                )
                                if (dayOffset < 0 && selectedDayAgg == null) {
                                    Text("No log", fontSize = 11.sp, color = AppTokens.TextSecondary)
                                }
                            }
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
                                            value = "%,d".format(stepsVal),
                                            label = "Steps",
                                            modifier = Modifier.weight(1f)
                                        )
                                        ActivityStatTile(
                                            icon = WatchIconKind.CALORIES,
                                            tint = AppTokens.TintPink,
                                            iconColor = AppTokens.Secondary,
                                            value = "${selectedDayAgg?.caloriesKcal ?: 0} kcal",
                                            label = "Calories",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(AppTokens.Space12)) {
                                        ActivityStatTile(
                                            icon = WatchIconKind.DISTANCE,
                                            tint = AppTokens.TintBone,
                                            iconColor = AppTokens.TextSecondary,
                                            value = String.format(Locale.US, "%.1f km", (selectedDayAgg?.distanceMeters ?: 0) / 1000f),
                                            label = "Distance",
                                            modifier = Modifier.weight(1f)
                                        )
                                        val activeMins = (selectedDayAgg?.workouts?.sumOf { it.durationSeconds } ?: 0L) / 60L
                                        ActivityStatTile(
                                            icon = WatchIconKind.CLOCK,
                                            tint = AppTokens.TintGreen,
                                            iconColor = AppTokens.SemanticSuccess,
                                            value = "$activeMins min",
                                            label = "Workout Min",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(AppTokens.Space12))
                                CircularGoalRing(
                                    progress = pct,
                                    valueText = "${(pct * 100).toInt()}%",
                                    subLabel = "of goal",
                                    size = 96.dp,
                                    strokeWidth = 9.dp
                                )
                            }
                        }
                    }
                }
            }

            // ==================== WEEK (UNIQUE "STREAK PILLARS") ====================
            1 -> {
                item(key = LazyKeys.activitySection("week_pillars")) {
                    val weekStart = (cal.clone() as Calendar).apply {
                        firstDayOfWeek = Calendar.MONDAY
                        set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                    }
                    val labels = listOf("M", "T", "W", "T", "F", "S", "S")
                    val fullNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                    val weekDays = (0..6).map { i ->
                        val d = (weekStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, i) }
                        val key = calToDayKey(d)
                        Triple(labels[i], fullNames[i], dailyMap[key] ?: DailyActivityAggregate(key, 0, 0, 0, emptyList()))
                    }
                    val totalWeekSteps = weekDays.sumOf { it.third.steps }
                    val totalWeekKcal = weekDays.sumOf { it.third.caloriesKcal }
                    val totalWeekKm = weekDays.sumOf { it.third.distanceMeters } / 1000f
                    val totalWorkouts = weekDays.sumOf { it.third.workouts.size }
                    val maxSteps = maxOf(stepGoal, weekDays.maxOfOrNull { it.third.steps } ?: stepGoal).coerceAtLeast(1)
                    val peakIdx = weekDays.indexOfFirst { it.third.steps > 0 && it.third.steps == (weekDays.maxOfOrNull { d -> d.third.steps } ?: 0) }
                    val goalDays = weekDays.count { it.third.steps >= stepGoal && stepGoal > 0 }
                    val activeDay = if (selectedWeekDayIdx in 0..6) weekDays[selectedWeekDayIdx] else null

                    WarmCard {
                        Column(verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Streak Pillars", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                                Surface(
                                    shape = RoundedCornerShape(AppTokens.RadiusPill),
                                    color = if (goalDays > 0) AppTokens.TintGreen else AppTokens.TintPink
                                ) {
                                    Text(
                                        "$goalDays/7 goal days",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (goalDays > 0) AppTokens.SemanticSuccess else AppTokens.Secondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Box(modifier = Modifier.fillMaxWidth().height(172.dp)) {
                                // Subtle dashed goal line
                                val goalYFraction = (1f - (stepGoal.toFloat() / maxSteps)).coerceIn(0.08f, 0.92f)
                                Canvas(modifier = Modifier.fillMaxSize().padding(bottom = 26.dp, top = 14.dp)) {
                                    val y = size.height * goalYFraction
                                    drawLine(
                                        color = Color(0xFF38A700).copy(alpha = 0.45f),
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = 3f,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    weekDays.forEachIndexed { idx, (shortLbl, _, agg) ->
                                        val frac = (agg.steps.toFloat() / maxSteps).coerceIn(0.05f, 1f)
                                        val hitGoal = agg.steps >= stepGoal && stepGoal > 0
                                        val isPeak = idx == peakIdx
                                        val isSelected = idx == selectedWeekDayIdx
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { selectedWeekDayIdx = if (isSelected) -1 else idx },
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier.height(14.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isPeak) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(8.dp)
                                                            .clip(CircleShape)
                                                            .background(AppTokens.SemanticSuccess)
                                                    )
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .width(24.dp)
                                                    .height(126.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(AppTokens.SurfaceElevated)
                                                    .then(
                                                        if (isSelected) Modifier.border(2.dp, AppTokens.Secondary, RoundedCornerShape(12.dp))
                                                        else Modifier
                                                    ),
                                                contentAlignment = Alignment.BottomCenter
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .fillMaxHeight(if (agg.steps > 0) frac else 0.04f)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(
                                                            when {
                                                                hitGoal -> Brush.verticalGradient(listOf(AppTokens.SemanticSuccess, Color(0xFF2B8000)))
                                                                agg.steps > 0 -> Brush.verticalGradient(listOf(AppTokens.Primary, AppTokens.Secondary))
                                                                else -> Brush.verticalGradient(listOf(AppTokens.BorderHairline, AppTokens.BorderHairline))
                                                            }
                                                        )
                                                )
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                shortLbl,
                                                fontSize = 11.sp,
                                                fontWeight = if (isSelected || isPeak) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) AppTokens.Primary else AppTokens.TextSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            // Interactive day detail pill
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AppTokens.TintPink.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (activeDay != null) {
                                        Text("${activeDay.second} • ${activeDay.third.dayKey}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppTokens.Secondary)
                                        Text("%,d steps • ${activeDay.third.caloriesKcal} kcal".format(activeDay.third.steps), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.TextPrimary)
                                    } else {
                                        Text("Tap any pillar to inspect day", fontSize = 11.sp, color = AppTokens.TextSecondary)
                                        Text("%,d steps total".format(totalWeekSteps), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                                    }
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MiniSummaryBox("%,d".format(totalWeekSteps), "Steps", Modifier.weight(1f))
                                MiniSummaryBox(String.format(Locale.US, "%.1f km", totalWeekKm), "Distance", Modifier.weight(1f))
                                MiniSummaryBox("$totalWeekKcal", "kcal", Modifier.weight(1f))
                                MiniSummaryBox("$totalWorkouts", "Workouts", Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // ==================== MONTH (UNIQUE "CALENDAR HEATMAP") ====================
            2 -> {
                item(key = LazyKeys.activitySection("month_heatmap")) {
                    val monthStart = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
                    val daysInMonth = monthStart.getActualMaximum(Calendar.DAY_OF_MONTH)
                    val firstDayOfWeek = monthStart.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2..Sat=7
                    val leadingEmpty = (firstDayOfWeek + 5) % 7 // Mon=0..Sun=6
                    val monthPrefix = SimpleDateFormat("yyyy-MM", Locale.US).format(monthStart.time)

                    val monthAggs = (1..daysInMonth).map { day ->
                        val k = "%s-%02d".format(monthPrefix, day)
                        day to (dailyMap[k] ?: DailyActivityAggregate(k, 0, 0, 0, emptyList()))
                    }
                    val totalMonthSteps = monthAggs.sumOf { it.second.steps }
                    val activeDaysCount = monthAggs.count { it.second.steps > 0 }
                    val cells = List(leadingEmpty) { null } + monthAggs
                    val inspected = if (selectedMonthDay in 1..daysInMonth) monthAggs[selectedMonthDay - 1].second else null

                    WarmCard {
                        Column(verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Activity Heatmap", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                                Text("$activeDaysCount active days", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.Secondary)
                            }
                            Row(modifier = Modifier.fillMaxWidth()) {
                                listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                                    Text(d, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                                }
                            }
                            cells.chunked(7).forEach { weekRow ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    weekRow.forEach { cell ->
                                        if (cell == null) {
                                            Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                                        } else {
                                            val (dayNum, agg) = cell
                                            val ratio = if (stepGoal > 0) agg.steps.toFloat() / stepGoal else 0f
                                            val tileColor = when {
                                                agg.steps <= 0 -> AppTokens.SurfaceElevated
                                                ratio >= 1f -> AppTokens.SemanticSuccess
                                                ratio >= 0.65f -> AppTokens.Primary
                                                ratio >= 0.30f -> AppTokens.Primary.copy(alpha = 0.55f)
                                                else -> AppTokens.TintPink
                                            }
                                            val isSelected = selectedMonthDay == dayNum
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(tileColor)
                                                    .then(
                                                        if (isSelected) Modifier.border(2.dp, AppTokens.Secondary, RoundedCornerShape(8.dp))
                                                        else Modifier
                                                    )
                                                    .clickable { selectedMonthDay = if (isSelected) -1 else dayNum },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    "$dayNum",
                                                    fontSize = 10.sp,
                                                    fontWeight = if (agg.steps > 0 || isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (ratio >= 0.65f) Color.White else AppTokens.TextPrimary
                                                )
                                            }
                                        }
                                    }
                                    repeat(7 - weekRow.size) {
                                        Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                                    }
                                }
                            }
                            // Legend
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Less", fontSize = 10.sp, color = AppTokens.TextSecondary)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf(
                                        AppTokens.SurfaceElevated,
                                        AppTokens.TintPink,
                                        AppTokens.Primary.copy(alpha = 0.55f),
                                        AppTokens.Primary,
                                        AppTokens.SemanticSuccess
                                    ).forEach { c ->
                                        Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(c))
                                    }
                                }
                                Text("Goal!", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = AppTokens.SemanticSuccess)
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AppTokens.TintBone.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    if (inspected != null) {
                                        Text(inspected.dayKey, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppTokens.Secondary)
                                        Text("%,d steps • ${inspected.workouts.size} workout(s)".format(inspected.steps), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.TextPrimary)
                                    } else {
                                        Text("Month total", fontSize = 12.sp, color = AppTokens.TextSecondary)
                                        Text("%,d steps".format(totalMonthSteps), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ==================== YEAR (UNIQUE "12-MONTH ORBIT HORIZON") ====================
            else -> {
                item(key = LazyKeys.activitySection("year_orbit")) {
                    val yearInt = cal.get(Calendar.YEAR)
                    val monthShort = listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")
                    val monthFull = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
                    val monthlyTotals = (0..11).map { m ->
                        val prefix = "%04d-%02d".format(yearInt, m + 1)
                        val matching = dailyMap.values.filter { it.dayKey.startsWith(prefix) }
                        Triple(monthShort[m], monthFull[m], matching.sumOf { it.steps })
                    }
                    val yearSteps = monthlyTotals.sumOf { it.third }
                    val yearActiveDays = dailyMap.values.count { it.dayKey.startsWith("$yearInt-") && it.steps > 0 }
                    val yearWorkouts = workoutLogs.count { toDayKey(it.timestampMs).startsWith("$yearInt-") }
                    val yearKcal = dailyMap.values.filter { it.dayKey.startsWith("$yearInt-") }.sumOf { it.caloriesKcal }
                    val maxMonthSteps = (monthlyTotals.maxOfOrNull { it.third } ?: 1).coerceAtLeast(1)
                    val bestMonth = monthlyTotals.filter { it.third > 0 }.maxByOrNull { it.third }

                    WarmCard {
                        Column(verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Orbit Horizon $yearInt", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                                if (bestMonth != null) {
                                    Surface(shape = RoundedCornerShape(AppTokens.RadiusPill), color = AppTokens.TintGreen) {
                                        Text(
                                            "Best: ${bestMonth.second}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppTokens.SemanticSuccess,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().height(144.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                monthlyTotals.forEach { (shortLbl, fullLbl, steps) ->
                                    val frac = if (steps > 0) (steps.toFloat() / maxMonthSteps).coerceIn(0.12f, 1f) else 0f
                                    val isBest = bestMonth?.second == fullLbl
                                    val orbSize = if (steps > 0) (8 + (frac * 12)).dp else 5.dp
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Bottom
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(orbSize)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        isBest -> AppTokens.SemanticSuccess
                                                        steps > 0 -> AppTokens.Primary
                                                        else -> AppTokens.BorderHairline
                                                    }
                                                )
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height((frac * 86f).coerceAtLeast(6f).dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(if (isBest) AppTokens.SemanticSuccess else if (steps > 0) AppTokens.Secondary.copy(alpha = 0.7f) else AppTokens.BorderHairline.copy(alpha = 0.5f))
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(shortLbl, fontSize = 10.sp, fontWeight = if (isBest) FontWeight.Bold else FontWeight.Normal, color = if (isBest) AppTokens.SemanticSuccess else AppTokens.TextSecondary)
                                    }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MiniSummaryBox("%,d".format(yearSteps), "Steps", Modifier.weight(1f))
                                MiniSummaryBox("$yearActiveDays", "Active Days", Modifier.weight(1f))
                                MiniSummaryBox("$yearKcal", "kcal", Modifier.weight(1f))
                                MiniSummaryBox("$yearWorkouts", "Workouts", Modifier.weight(1f))
                            }
                        }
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
                                Text("${modes[selectedModeIdx].first} in progress", fontWeight = FontWeight.Bold, color = AppTokens.Secondary)
                                Text("%02d:%02d".format(mins, secs), fontWeight = FontWeight.Bold, color = AppTokens.Primary)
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

        // Filtered Workouts list (by selected day/period!)
        val displayedWorkouts = if (periodIdx == 0) selectedDayAgg?.workouts.orEmpty() else workoutLogs.take(5)
        item(key = LazyKeys.activitySection("recent_workouts_title")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (periodIdx == 0) "WORKOUTS ON $dateText (${displayedWorkouts.size})"
                    else "RECENT WORKOUTS (${workoutLogs.size})",
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                    color = AppTokens.TextSecondary
                )
                Text("View All ->", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.Primary, modifier = Modifier.clickable { onOpenRecords() })
            }
        }

        if (displayedWorkouts.isEmpty()) {
            item(key = LazyKeys.activitySection("recent_workouts_empty")) {
                WarmCard {
                    Text(
                        if (periodIdx == 0 && dayOffset < 0) "No workouts recorded on $dateText."
                        else "No workouts logged yet. Tap Start Workout above to record your session.",
                        fontSize = 13.sp,
                        color = AppTokens.TextSecondary
                    )
                }
            }
        } else {
            items(displayedWorkouts.take(5), key = { "act_w_${it.id}" }) { w ->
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
                        Text("%,d / %,d".format(stepsVal, stepGoal), fontSize = 12.sp, color = AppTokens.TextSecondary)
                    }
                    LinearGoalBar(progress = pct, fillColor = AppTokens.SemanticSuccess)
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

@Composable
private fun MiniSummaryBox(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = AppTokens.SurfaceElevated
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary, maxLines = 1)
            Text(label, fontSize = 10.sp, color = AppTokens.TextSecondary, maxLines = 1)
        }
    }
}
