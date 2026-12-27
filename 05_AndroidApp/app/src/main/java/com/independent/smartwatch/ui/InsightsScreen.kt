package com.independent.smartwatch.ui

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.independent.smartwatch.R
import com.independent.smartwatch.data.db.BloodPressureReadingEntity
import com.independent.smartwatch.data.db.HeartRateEntity
import com.independent.smartwatch.data.db.SpO2ReadingEntity
import com.independent.smartwatch.data.db.StepReadingEntity
import com.independent.smartwatch.health.HealthMetricType
import com.independent.smartwatch.health.MeasurementSessionState
import com.independent.smartwatch.health.MeasurementSessionStatus
import com.independent.smartwatch.ui.components.CircularIconButton
import com.independent.smartwatch.ui.components.MiniTrendAreaChart
import com.independent.smartwatch.ui.components.SecondaryBoneButton
import com.independent.smartwatch.ui.components.TintedIconBox
import com.independent.smartwatch.ui.components.WarmCard
import com.independent.smartwatch.ui.components.WatchIconKind
import com.independent.smartwatch.ui.theme.AppTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun InsightsScreen(
    sessionStatuses: Map<HealthMetricType, MeasurementSessionStatus>,
    heartRateHistory: List<HeartRateEntity>,
    spo2History: List<SpO2ReadingEntity>,
    bloodPressureHistory: List<BloodPressureReadingEntity>,
    stepHistory: List<StepReadingEntity>,
    actionBanner: String?,
    onStartSpO2: () -> Unit,
    onStartBp: () -> Unit,
    onOpenRecords: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.US)
    var filter by rememberSaveable { mutableIntStateOf(0) } // 0=All, 1=Heart Rate, 2=SpO2 & BP, 3=Steps
    var mascotIdx by rememberSaveable { mutableIntStateOf(0) }

    val quotes = MotivationalQuotes.all
    val mascots = listOf(
        R.drawable.anime_mascot_3,
        R.drawable.anime_mascot_1,
        R.drawable.anime_mascot_2,
        R.drawable.watchface_avatar,
        R.drawable.watchface_cyberme
    )
    val mascotRes = mascots[mascotIdx % mascots.size]

    val latestHr = heartRateHistory.firstOrNull()
    val latestSpo2 = spo2History.firstOrNull()
    val latestBp = bloodPressureHistory.firstOrNull()
    val latestSteps = stepHistory.firstOrNull()

    val hrStatus = sessionStatuses[HealthMetricType.HEART_RATE]
    val spo2Status = sessionStatuses[HealthMetricType.SPO2]
    val bpStatus = sessionStatuses[HealthMetricType.BLOOD_PRESSURE]

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AppTokens.CanvasBg)
            .padding(horizontal = AppTokens.Space16),
        verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)
    ) {
        item(key = LazyKeys.insightsSection("header")) {
            Column(modifier = Modifier.padding(top = AppTokens.Space16)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Insights", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                        Text("Health trends & daily motivation", fontSize = 12.sp, color = AppTokens.TextSecondary)
                    }
                    CircularIconButton(WatchIconKind.RECORDS, onClick = onOpenRecords, contentDesc = "Open Records")
                }
                Spacer(Modifier.height(AppTokens.Space12))
                Row(horizontalArrangement = Arrangement.spacedBy(AppTokens.Space8)) {
                    listOf("All", "Heart Rate", "SpO2 & BP", "Steps").forEachIndexed { idx, label ->
                        FilterChip(
                            selected = filter == idx,
                            onClick = { filter = idx },
                            label = { Text(label) },
                            modifier = Modifier.defaultMinSize(minHeight = AppTokens.MinTouchTarget),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AppTokens.Secondary,
                                selectedLabelColor = Color.White,
                                containerColor = AppTokens.SurfaceCard,
                                labelColor = AppTokens.TextPrimary
                            )
                        )
                    }
                }
            }
        }

        // Cute Anime Mascot with Thought Bubble (replaces Watch Battery)
        item(key = LazyKeys.insightsSection("anime_mascot")) {
            WarmCard(
                containerColor = AppTokens.TintPink.copy(alpha = 0.55f),
                onClick = { mascotIdx += 1 },
                contentDesc = "Tap mascot for another motivating quote"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppTokens.Space12),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = mascotRes),
                        contentDescription = "Fitness Mascot",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        // Thought bubble
                        Surface(
                            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 4.dp),
                            color = AppTokens.SurfaceCard,
                            shadowElevation = 1.dp
                        ) {
                            Text(
                                text = quotes[mascotIdx % quotes.size],
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = AppTokens.TextPrimary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(AppTokens.Primary))
                            Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(AppTokens.Primary.copy(alpha = 0.6f)))
                            Text("Tap for next quote", fontSize = 10.sp, color = AppTokens.TextSecondary)
                        }
                    }
                }
            }
        }

        if (actionBanner != null) {
            item(key = LazyKeys.insightsSection("action_banner")) {
                WarmCard(containerColor = AppTokens.TintGreen, contentPadding = AppTokens.Space12) {
                    Text(actionBanner, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.TextPrimary)
                }
            }
        }

        if (filter == 0 || filter == 1) {
            item(key = LazyKeys.insightsSection("hr_card")) {
                WarmCard {
                    Column(verticalArrangement = Arrangement.spacedBy(AppTokens.Space8)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TintedIconBox(WatchIconKind.HEART, AppTokens.TintPink, AppTokens.Primary, 36.dp, 18.dp)
                                Spacer(Modifier.width(10.dp))
                                Text("Heart Rate", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                            }
                            Text(
                                when (hrStatus?.state) {
                                    MeasurementSessionState.RECEIVING, MeasurementSessionState.REQUESTED -> "Measuring..."
                                    MeasurementSessionState.COMPLETED -> "Completed"
                                    MeasurementSessionState.TIMEOUT -> "Timed out"
                                    MeasurementSessionState.FAILED -> "Failed"
                                    else -> if (latestHr != null) "Available" else "Waiting for watch"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppTokens.Primary
                            )
                        }
                        Text(
                            latestHr?.let { "${it.bpm} BPM" } ?: "-- BPM",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppTokens.TextPrimary
                        )
                        MiniTrendAreaChart(
                            samples = heartRateHistory.take(20).reversed().map { it.bpm.toFloat() },
                            lineColor = AppTokens.Primary,
                            height = 56.dp
                        )
                        Text(
                            latestHr?.let { "Last recorded: ${fmt.format(Date(it.timestampMs))}" }
                                ?: "Start a heart-rate measurement on FireBoltt 039",
                            fontSize = 12.sp,
                            color = AppTokens.TextSecondary
                        )
                    }
                }
            }
        }

        if (filter == 0 || filter == 2) {
            item(key = LazyKeys.insightsSection("spo2_bp")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppTokens.Space12)
                ) {
                    WarmCard(modifier = Modifier.weight(1f), contentPadding = AppTokens.Space12) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            TintedIconBox(WatchIconKind.SPO2, AppTokens.TintPink, AppTokens.Secondary, 34.dp, 16.dp)
                            Text("Blood Oxygen", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.TextPrimary)
                            Text(latestSpo2?.let { "${it.percent}%" } ?: "-- %", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                            Text(spo2Status?.state?.name ?: "IDLE", fontSize = 10.sp, color = AppTokens.TextSecondary)
                            SecondaryBoneButton(text = "Measure", onClick = onStartSpO2, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    WarmCard(modifier = Modifier.weight(1f), contentPadding = AppTokens.Space12) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            TintedIconBox(WatchIconKind.BP, AppTokens.TintGreen, AppTokens.SemanticSuccess, 34.dp, 16.dp)
                            Text("Blood Pressure", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.TextPrimary)
                            Text(
                                latestBp?.let { "${it.systolicMmHg}/${it.diastolicMmHg}" } ?: "-- / --",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppTokens.TextPrimary
                            )
                            Text(bpStatus?.state?.name ?: "IDLE", fontSize = 10.sp, color = AppTokens.TextSecondary)
                            SecondaryBoneButton(text = "Measure", onClick = onStartBp, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }

        if (filter == 0 || filter == 3) {
            item(key = LazyKeys.insightsSection("steps_card")) {
                WarmCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TintedIconBox(WatchIconKind.STEPS, AppTokens.TintPink, AppTokens.Primary, 38.dp, 18.dp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Steps", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.TextPrimary)
                                Text(
                                    latestSteps?.let { "${it.steps} steps • ${it.caloriesKcal} kcal" } ?: "Waiting for watch step stream",
                                    fontSize = 12.sp,
                                    color = AppTokens.TextSecondary
                                )
                            }
                        }
                        Text(latestSteps?.let { "${it.steps}" } ?: "--", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                    }
                }
            }
        }

        item(key = LazyKeys.insightsSection("bottom_spacer")) {
            Spacer(Modifier.height(AppTokens.Space16))
        }
    }
}
