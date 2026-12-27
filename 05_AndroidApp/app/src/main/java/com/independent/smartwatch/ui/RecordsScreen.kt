package com.independent.smartwatch.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.independent.smartwatch.data.db.HeartRateEntity
import com.independent.smartwatch.data.db.StepReadingEntity
import com.independent.smartwatch.data.db.WorkoutLogEntity
import com.independent.smartwatch.ui.components.SecondaryBoneButton
import com.independent.smartwatch.ui.components.TintedIconBox
import com.independent.smartwatch.ui.components.WarmCard
import com.independent.smartwatch.ui.components.WatchIconKind
import com.independent.smartwatch.ui.theme.AppTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RecordsScreen(
    workoutLogs: List<WorkoutLogEntity>,
    stepHistory: List<StepReadingEntity>,
    heartRateHistory: List<HeartRateEntity>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.US)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AppTokens.CanvasBg)
            .padding(horizontal = AppTokens.Space16),
        verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)
    ) {
        item(key = LazyKeys.recordsSection("header")) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = AppTokens.Space16),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Achievements & Records", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                    Text("Workouts, badges & activity milestones", fontSize = 12.sp, color = AppTokens.TextSecondary)
                }
                SecondaryBoneButton(text = "Back", onClick = onBack)
            }
        }

        // Achievements Summary
        item(key = LazyKeys.recordsSection("achievements")) {
            WarmCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        TintedIconBox(WatchIconKind.TROPHY, AppTokens.TintPink, AppTokens.Primary, 44.dp, 22.dp)
                        Spacer(Modifier.height(4.dp))
                        Text("${workoutLogs.size}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = AppTokens.TextPrimary)
                        Text("Workouts", fontSize = 11.sp, color = AppTokens.TextSecondary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        TintedIconBox(WatchIconKind.STEPS, AppTokens.TintGreen, AppTokens.SemanticSuccess, 44.dp, 22.dp)
                        Spacer(Modifier.height(4.dp))
                        Text("${stepHistory.firstOrNull()?.steps ?: 0}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = AppTokens.TextPrimary)
                        Text("Best Steps", fontSize = 11.sp, color = AppTokens.TextSecondary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        TintedIconBox(WatchIconKind.HEART, AppTokens.TintBone, AppTokens.Secondary, 44.dp, 22.dp)
                        Spacer(Modifier.height(4.dp))
                        Text("${heartRateHistory.size}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = AppTokens.TextPrimary)
                        Text("HR Checks", fontSize = 11.sp, color = AppTokens.TextSecondary)
                    }
                }
            }
        }

        item(key = LazyKeys.recordsSection("workout_title")) {
            Text("WORKOUT LOGS (${workoutLogs.size})", fontSize = 11.sp, letterSpacing = 0.8.sp, color = AppTokens.TextSecondary)
        }
        if (workoutLogs.isEmpty()) {
            item(key = LazyKeys.recordsSection("workout_empty")) {
                WarmCard { Text("Start a workout in the Activity tab to record logs.", fontSize = 13.sp, color = AppTokens.TextSecondary) }
            }
        } else {
            items(workoutLogs, key = { "workout_${it.id}" }) { w ->
                val mins = (w.durationSeconds / 60).coerceAtLeast(1)
                WarmCard(contentPadding = AppTokens.Space12) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TintedIconBox(WatchIconKind.DUMBBELL, AppTokens.TintPink, AppTokens.Secondary, 34.dp, 16.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("${w.mode} • $mins min", fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                                Text("${w.caloriesKcal} kcal", fontSize = 11.sp, color = AppTokens.TextSecondary)
                            }
                        }
                        Text(fmt.format(Date(w.timestampMs)), fontSize = 11.sp, color = AppTokens.TextSecondary)
                    }
                }
            }
        }

        item(key = LazyKeys.recordsSection("hr_title")) {
            Text("HEART RATE SESSIONS (${heartRateHistory.size})", fontSize = 11.sp, letterSpacing = 0.8.sp, color = AppTokens.TextSecondary)
        }
        if (heartRateHistory.isEmpty()) {
            item(key = LazyKeys.recordsSection("hr_empty")) {
                WarmCard { Text("No heart-rate records persisted yet.", fontSize = 13.sp, color = AppTokens.TextSecondary) }
            }
        } else {
            items(heartRateHistory.take(10), key = { LazyKeys.heartRate(it.id) }) { hr ->
                WarmCard(contentPadding = AppTokens.Space12) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${hr.bpm} BPM", fontWeight = FontWeight.Bold, color = AppTokens.Primary)
                        Text(fmt.format(Date(hr.timestampMs)), fontSize = 12.sp, color = AppTokens.TextSecondary)
                    }
                }
            }
        }

        item(key = LazyKeys.recordsSection("bottom_spacer")) {
            Spacer(Modifier.height(AppTokens.Space16))
        }
    }
}
