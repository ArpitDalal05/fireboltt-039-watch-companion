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
import com.independent.smartwatch.data.db.SyncRecordEntity
import com.independent.smartwatch.ui.components.PrimaryPinkButton
import com.independent.smartwatch.ui.components.SecondaryBoneButton
import com.independent.smartwatch.ui.components.TintedIconBox
import com.independent.smartwatch.ui.components.WarmCard
import com.independent.smartwatch.ui.components.WatchIconKind
import com.independent.smartwatch.ui.theme.AppTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationsScreen(
    notificationsEnabled: Boolean,
    syncRecords: List<SyncRecordEntity>,
    onSendTestAlert: () -> Unit,
    onOpenSettings: () -> Unit,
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
        item(key = "notif_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = AppTokens.Space16),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Notifications", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                    Text("Watch alerts & reminders", fontSize = 12.sp, color = AppTokens.TextSecondary)
                }
                SecondaryBoneButton(text = "Back", onClick = onBack)
            }
        }

        item(key = "notif_status") {
            WarmCard {
                Column(verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TintedIconBox(WatchIconKind.BELL, AppTokens.TintPink, AppTokens.Primary, 40.dp, 20.dp)
                        Spacer(Modifier.width(AppTokens.Space12))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (notificationsEnabled) "Watch Alerts Active" else "Watch Alerts Paused",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppTokens.TextPrimary
                            )
                            Text("Send a test alert or configure notification preferences", fontSize = 12.sp, color = AppTokens.TextSecondary)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(AppTokens.Space8)) {
                        PrimaryPinkButton(text = "Send Test Alert", onClick = onSendTestAlert, modifier = Modifier.weight(1f))
                        SecondaryBoneButton(text = "Settings", onClick = onOpenSettings, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        item(key = "notif_feed_title") {
            Text("RECENT WATCH ALERTS (${syncRecords.size})", fontSize = 11.sp, letterSpacing = 0.8.sp, color = AppTokens.TextSecondary)
        }

        if (syncRecords.isEmpty()) {
            item(key = "notif_empty") {
                WarmCard {
                    Text("No recent watch notifications yet.", fontSize = 13.sp, color = AppTokens.TextSecondary)
                }
            }
        } else {
            items(syncRecords.take(15), key = { LazyKeys.syncRecord(it.id) }) { rec ->
                WarmCard(contentPadding = AppTokens.Space12) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(rec.status, fontWeight = FontWeight.Medium, fontSize = 13.sp, color = AppTokens.TextPrimary)
                        Text(fmt.format(Date(rec.timestampMs)), fontSize = 12.sp, color = AppTokens.TextSecondary)
                    }
                }
            }
        }

        item(key = "notif_bottom") {
            Spacer(Modifier.height(AppTokens.Space16))
        }
    }
}
