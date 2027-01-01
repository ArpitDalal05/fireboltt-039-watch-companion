package com.independent.smartwatch.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.independent.smartwatch.R
import com.independent.smartwatch.ble.ConnectionState
import com.independent.smartwatch.ble.DiscoveredWatch
import com.independent.smartwatch.data.StandardDeviceInfo
import com.independent.smartwatch.protocol.WatchFaceUploadStage
import com.independent.smartwatch.protocol.WatchFaceUploadState
import com.independent.smartwatch.ui.components.CircularIconButton
import com.independent.smartwatch.ui.components.FireBolttWatchGraphic
import com.independent.smartwatch.ui.components.PrimaryPinkButton
import com.independent.smartwatch.ui.components.SecondaryBoneButton
import com.independent.smartwatch.ui.components.TintedIconBox
import com.independent.smartwatch.ui.components.WarmCard
import com.independent.smartwatch.ui.components.WarmToggleSwitch
import com.independent.smartwatch.ui.components.WatchIconKind
import com.independent.smartwatch.ui.theme.AppTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DeviceModal { NONE, WATCH_FACE, ALARM, CONTACT, ABOUT }

@Composable
fun DeviceScreen(
    hasPermissions: Boolean,
    isScanning: Boolean,
    connectionState: ConnectionState,
    selectedWatch: DiscoveredWatch?,
    batteryPercent: Int?,
    batteryUpdatedAtMs: Long?,
    deviceInfo: StandardDeviceInfo,
    devices: List<DiscoveredWatch>,
    selectedWatchFace: Int,
    watchFaceUploadState: WatchFaceUploadState = WatchFaceUploadState(),
    actionBanner: String?,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onConnect: (DiscoveredWatch) -> Unit,
    onReconnect: () -> Unit,
    onDisconnect: () -> Unit,
    onFindWatch: () -> Unit,
    onSetAlarm: (id: Int, enabled: Boolean, hour: Int, minute: Int) -> Unit,
    onOpenCameraShutter: () -> Unit,
    onSyncAllContacts: (List<Pair<String, String>>) -> Unit,
    savedContactNumbers: Set<String> = emptySet(),
    onSelectWatchFace: (index: Int, label: String, timePosition: Int) -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val watchFaces = remember {
        WatchFaceCatalog.items.map { it.label to it.resId }
    }
    var modal by remember { mutableStateOf(DeviceModal.NONE) }
    var alarmHour by remember { mutableIntStateOf(7) }
    var alarmMinute by remember { mutableIntStateOf(30) }
    var alarmEnabled by remember { mutableStateOf(true) }
    var timePosition by remember { mutableIntStateOf(0) } // 0=Top, 1=Bottom
    var liveTimeNow by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            liveTimeNow = Date()
            kotlinx.coroutines.delay(1000L)
        }
    }
    val liveClockText = SimpleDateFormat("HH:mm", Locale.US).format(liveTimeNow)
    val liveDateText = SimpleDateFormat("EEE d", Locale.US).format(liveTimeNow).uppercase()
    var phoneContacts by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var hasContactsPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val contactsPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasContactsPerm = granted
    }

    LaunchedEffect(modal, hasContactsPerm) {
        if (modal == DeviceModal.CONTACT && hasContactsPerm) {
            val list = mutableListOf<Pair<String, String>>()
            val seen = mutableSetOf<String>()
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cur ->
                val nameIdx = cur.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cur.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cur.moveToNext() && list.size < 50) {
                    val name = cur.getString(nameIdx)?.trim().orEmpty()
                    val num = cur.getString(numIdx)?.replace("\\s+".toRegex(), "").orEmpty()
                    if (name.isNotEmpty() && num.isNotEmpty() && seen.add(name)) {
                        list.add(name to num)
                    }
                }
            }
            phoneContacts = list
        }
    }

    val timeFmt = SimpleDateFormat("h:mm a", Locale.US)
    val isConnected = connectionState == ConnectionState.READY
    val friendlyState = when (connectionState) {
        ConnectionState.DISCONNECTED -> "Disconnected"
        ConnectionState.SCANNING -> "Scanning..."
        ConnectionState.CONNECTING,
        ConnectionState.CONNECTED,
        ConnectionState.DISCOVERING_SERVICES,
        ConnectionState.NEGOTIATING_MTU,
        ConnectionState.CONFIGURING_NOTIFICATIONS,
        ConnectionState.READING_DEVICE_INFORMATION,
        ConnectionState.READING_BATTERY -> "Connecting..."
        ConnectionState.READY -> "Connected"
        ConnectionState.DISCONNECTING -> "Disconnecting..."
        ConnectionState.ERROR -> "Connection Error"
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(AppTokens.CanvasBg)
            .padding(horizontal = AppTokens.Space16),
        verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)
    ) {
        item(key = LazyKeys.deviceSection("header")) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = AppTokens.Space16),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Device", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                CircularIconButton(
                    icon = WatchIconKind.SYNC,
                    onClick = {
                        if (!hasPermissions) return@CircularIconButton
                        if (isScanning) onStopScan() else if (selectedWatch != null) onReconnect() else onStartScan()
                    },
                    contentDesc = "Sync or scan watch"
                )
            }
        }

        if (actionBanner != null) {
            item(key = LazyKeys.deviceSection("action_banner")) {
                WarmCard(containerColor = AppTokens.TintGreen, contentPadding = AppTokens.Space12) {
                    Text(actionBanner, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.TextPrimary)
                }
            }
        }

        // Watch Hero Card
        item(key = LazyKeys.deviceSection("hero_card")) {
            WarmCard(contentDesc = "FireBoltt 039 status") {
                Column(verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppTokens.Space16),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FireBolttWatchGraphic(isConnected = isConnected, batteryPercent = batteryPercent, size = 88.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                selectedWatch?.name ?: "FireBoltt 039",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppTokens.TextPrimary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (isConnected) AppTokens.SemanticSuccess else AppTokens.TextSecondary)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    friendlyState,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isConnected) AppTokens.SemanticSuccess else AppTokens.TextSecondary
                                )
                            }
                            Text(
                                "Battery: ${batteryPercent?.let { "$it%" } ?: "--"}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppTokens.TextPrimary
                            )
                            Text(
                                "Last Sync: ${batteryUpdatedAtMs?.let { timeFmt.format(Date(it)) } ?: "Not synced"}",
                                fontSize = 12.sp,
                                color = AppTokens.TextSecondary
                            )
                        }
                    }

                    if (hasPermissions && !isScanning) {
                        SecondaryBoneButton(
                            text = "Pair Call Audio (Bluetooth Settings)",
                            onClick = {
                                context.startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (hasPermissions) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppTokens.Space8)
                        ) {
                            PrimaryPinkButton(
                                text = when {
                                    isScanning -> "Stop Scan"
                                    selectedWatch != null -> "Reconnect"
                                    else -> "Scan Watch"
                                },
                                icon = WatchIconKind.SYNC,
                                onClick = {
                                    when {
                                        isScanning -> onStopScan()
                                        selectedWatch != null -> onReconnect()
                                        else -> onStartScan()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            SecondaryBoneButton(
                                text = if (connectionState != ConnectionState.DISCONNECTED && connectionState != ConnectionState.ERROR) {
                                    "Disconnect"
                                } else {
                                    "Scan Again"
                                },
                                icon = if (connectionState != ConnectionState.DISCONNECTED && connectionState != ConnectionState.ERROR) {
                                    WatchIconKind.TRASH
                                } else {
                                    WatchIconKind.SEARCH
                                },
                                onClick = {
                                    if (connectionState != ConnectionState.DISCONNECTED && connectionState != ConnectionState.ERROR) {
                                        onDisconnect()
                                    } else {
                                        onStartScan()
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Discovered Watch / Empty State (FireBoltt 039 only)
        if (devices.isNotEmpty()) {
            items(devices, key = { LazyKeys.scanDevice(it.address) }) { dev ->
                WarmCard(onClick = if (hasPermissions) { { onConnect(dev) } } else null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TintedIconBox(WatchIconKind.DEVICE, AppTokens.TintGreen, AppTokens.SemanticSuccess, 40.dp, 20.dp)
                            Spacer(Modifier.width(AppTokens.Space12))
                            Column {
                                Text(dev.name, fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                                Text(dev.address, fontSize = 12.sp, color = AppTokens.TextSecondary)
                            }
                        }
                        Text("${dev.rssi} dBm", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.SemanticSuccess)
                    }
                }
            }
        } else if (selectedWatch == null) {
            item(key = LazyKeys.deviceSection("scan_empty")) {
                WarmCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("No supported smartwatch found", fontWeight = FontWeight.SemiBold, color = AppTokens.TextPrimary)
                            Text(
                                if (isScanning) "Searching for FireBoltt 039..." else "Tap Scan Again to discover FireBoltt 039",
                                fontSize = 12.sp,
                                color = AppTokens.TextSecondary
                            )
                        }
                        if (hasPermissions && !isScanning) {
                            SecondaryBoneButton(text = "Scan Again", onClick = onStartScan)
                        }
                    }
                }
            }
        }

        // Watch Faces & Notifications
        item(key = LazyKeys.deviceSection("watch_faces")) {
            WarmCard(onClick = { modal = DeviceModal.WATCH_FACE }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        TintedIconBox(WatchIconKind.WATCH_FACE, AppTokens.TintPink, AppTokens.Secondary, 40.dp, 20.dp)
                        Spacer(Modifier.width(AppTokens.Space12))
                        Column {
                            Text("Watch Faces", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.TextPrimary)
                            val subText = if (watchFaceUploadState.stage != WatchFaceUploadStage.IDLE) {
                                watchFaceUploadState.message.ifBlank { watchFaces.getOrNull(selectedWatchFace)?.first ?: "Choose cute dial" }
                            } else {
                                watchFaces.getOrNull(selectedWatchFace)?.first ?: "Choose cute dial"
                            }
                            Text(subText, fontSize = 12.sp, color = AppTokens.TextSecondary, maxLines = 1)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        watchFaces.take(3).forEachIndexed { idx, (label, resId) ->
                            Box(
                                modifier = Modifier
                                    .size(if (idx == selectedWatchFace) 38.dp else 30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .then(
                                        if (idx == selectedWatchFace) Modifier.border(2.dp, AppTokens.Primary, RoundedCornerShape(8.dp))
                                        else Modifier
                                    )
                            ) {
                                Image(
                                    painter = painterResource(id = resId),
                                    contentDescription = label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Text(
                                    liveClockText,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = androidx.compose.ui.graphics.Color.White,
                                    modifier = Modifier
                                        .align(if (timePosition == 0) Alignment.TopCenter else Alignment.BottomCenter)
                                        .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f))
                                        .padding(horizontal = 3.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(">", fontSize = 18.sp, color = AppTokens.TextSecondary)
                    }
                }
            }
        }

        item(key = LazyKeys.deviceSection("notifications")) {
            WarmCard(onClick = onOpenNotifications) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TintedIconBox(WatchIconKind.BELL, AppTokens.TintPink, AppTokens.Secondary, 40.dp, 20.dp)
                        Spacer(Modifier.width(AppTokens.Space12))
                        Column {
                            Text("Notifications", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.TextPrimary)
                            Text("Manage & test watch alerts", fontSize = 12.sp, color = AppTokens.TextSecondary)
                        }
                    }
                    Text(">", fontSize = 18.sp, color = AppTokens.TextSecondary)
                }
            }
        }

        // 2x2 Action Grid: Find Device | Alarms | Shutter | Contacts
        item(key = LazyKeys.deviceSection("quick_grid")) {
            Column(verticalArrangement = Arrangement.spacedBy(AppTokens.Space8)) {
                Row(horizontalArrangement = Arrangement.spacedBy(AppTokens.Space8)) {
                    DeviceActionTile(
                        title = "Find Device",
                        subtitle = "Ring your watch",
                        icon = WatchIconKind.SEARCH,
                        onClick = onFindWatch,
                        modifier = Modifier.weight(1f)
                    )
                    DeviceActionTile(
                        title = "Alarms",
                        subtitle = "Set alarms",
                        icon = WatchIconKind.ALARM,
                        onClick = { modal = DeviceModal.ALARM },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(AppTokens.Space8)) {
                    DeviceActionTile(
                        title = "Shutter",
                        subtitle = "Control camera",
                        icon = WatchIconKind.CAMERA,
                        onClick = onOpenCameraShutter,
                        modifier = Modifier.weight(1f)
                    )
                    DeviceActionTile(
                        title = "Contacts",
                        subtitle = "Sync contacts",
                        icon = WatchIconKind.CONTACTS,
                        onClick = { modal = DeviceModal.CONTACT },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Device Settings & About Device
        item(key = LazyKeys.deviceSection("device_settings")) {
            WarmCard(onClick = { modal = DeviceModal.ABOUT }) {
                Column(verticalArrangement = Arrangement.spacedBy(AppTokens.Space12)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TintedIconBox(WatchIconKind.SETTINGS, AppTokens.TintPink, AppTokens.Secondary, 40.dp, 20.dp)
                            Spacer(Modifier.width(AppTokens.Space12))
                            Column {
                                Text("Device Settings", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.TextPrimary)
                                Text("Tap to view watch info", fontSize = 12.sp, color = AppTokens.TextSecondary)
                            }
                        }
                        Text(">", fontSize = 18.sp, color = AppTokens.TextSecondary)
                    }
                    HorizontalDivider(color = AppTokens.BorderHairline)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        MiniSettingItem("Manufacturer", deviceInfo.manufacturer ?: "--")
                        MiniSettingItem("Firmware", deviceInfo.firmwareRevision ?: "--")
                        MiniSettingItem("Hardware", deviceInfo.hardwareRevision ?: "--")
                    }
                }
            }
        }

        item(key = LazyKeys.deviceSection("bottom_spacer")) {
            Spacer(Modifier.height(AppTokens.Space16))
        }
    }

    when (modal) {
        DeviceModal.WATCH_FACE -> {
            AlertDialog(
                onDismissRequest = { modal = DeviceModal.NONE },
                containerColor = AppTokens.SurfaceCard,
                title = { Text("Cute Watch Faces (${watchFaces.size})", fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Clock:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.TextSecondary)
                            SecondaryBoneButton(
                                text = "Top",
                                containerColor = if (timePosition == 0) AppTokens.Primary else AppTokens.TintPink,
                                textColor = if (timePosition == 0) androidx.compose.ui.graphics.Color.White else AppTokens.Secondary,
                                onClick = { timePosition = 0 },
                                modifier = Modifier.weight(1f)
                            )
                            SecondaryBoneButton(
                                text = "Bottom",
                                containerColor = if (timePosition == 1) AppTokens.Primary else AppTokens.TintPink,
                                textColor = if (timePosition == 1) androidx.compose.ui.graphics.Color.White else AppTokens.Secondary,
                                onClick = { timePosition = 1 },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            watchFaces.chunked(3).forEachIndexed { rowIdx, rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEachIndexed { colIdx, (label, resId) ->
                                        val idx = rowIdx * 3 + colIdx
                                        val isSelected = idx == selectedWatchFace
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    onSelectWatchFace(idx, label, timePosition)
                                                    modal = DeviceModal.NONE
                                                }
                                                .padding(2.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(72.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .then(
                                                        if (isSelected) Modifier.border(2.5.dp, AppTokens.Primary, RoundedCornerShape(14.dp))
                                                        else Modifier.border(1.dp, AppTokens.BorderHairline, RoundedCornerShape(14.dp))
                                                    )
                                            ) {
                                                Image(
                                                    painter = painterResource(id = resId),
                                                    contentDescription = label,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .align(if (timePosition == 0) Alignment.TopCenter else Alignment.BottomCenter)
                                                        .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.6f))
                                                        .padding(vertical = 2.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(liveClockText, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = androidx.compose.ui.graphics.Color.White)
                                                    Text(liveDateText, fontSize = 7.sp, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f))
                                                }
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                label,
                                                fontSize = 10.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) AppTokens.Primary else AppTokens.TextPrimary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    repeat(3 - rowItems.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { modal = DeviceModal.NONE }) {
                        Text("Close", color = AppTokens.Primary)
                    }
                }
            )
        }
        DeviceModal.ALARM -> {
            AlertDialog(
                onDismissRequest = { modal = DeviceModal.NONE },
                containerColor = AppTokens.SurfaceCard,
                title = { Text("Set Watch Alarm", fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Enable Alarm", color = AppTokens.TextPrimary)
                            WarmToggleSwitch(checked = alarmEnabled, onCheckedChange = { alarmEnabled = it })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecondaryBoneButton(text = "Hour: %02d".format(alarmHour), onClick = { alarmHour = (alarmHour + 1) % 24 }, modifier = Modifier.weight(1f))
                            SecondaryBoneButton(text = "Min: %02d".format(alarmMinute), onClick = { alarmMinute = (alarmMinute + 5) % 60 }, modifier = Modifier.weight(1f))
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        onSetAlarm(0, alarmEnabled, alarmHour, alarmMinute)
                        modal = DeviceModal.NONE
                    }) { Text("Save Alarm", color = AppTokens.Primary, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { modal = DeviceModal.NONE }) { Text("Cancel", color = AppTokens.TextSecondary) }
                }
            )
        }
        DeviceModal.CONTACT -> {
            var contactQuery by remember { mutableStateOf("") }
            var selectedNums by remember(phoneContacts, savedContactNumbers) {
                mutableStateOf(
                    if (savedContactNumbers.isNotEmpty()) {
                        savedContactNumbers.filter { num -> phoneContacts.any { it.second == num } }.take(10).toSet()
                    } else {
                        phoneContacts.take(10).map { it.second }.toSet()
                    }
                )
            }
            val filtered = remember(phoneContacts, contactQuery) {
                val q = contactQuery.trim().lowercase(Locale.US)
                if (q.isEmpty()) phoneContacts
                else phoneContacts.filter { (n, num) -> n.lowercase(Locale.US).contains(q) || num.contains(q) }
            }
            AlertDialog(
                onDismissRequest = { modal = DeviceModal.NONE },
                containerColor = AppTokens.SurfaceCard,
                title = {
                    Column {
                        Text("Watch Contacts (${selectedNums.size}/10)", fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary)
                        Text("FireBoltt 039 stores up to 10 contacts", fontSize = 11.sp, color = AppTokens.TextSecondary)
                    }
                },
                text = {
                    if (!hasContactsPerm) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Allow Contacts permission to pick up to 10 contacts for your watch.", color = AppTokens.TextSecondary)
                            PrimaryPinkButton(
                                text = "Grant Contacts Permission",
                                onClick = { contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS) }
                            )
                        }
                    } else if (phoneContacts.isEmpty()) {
                        Text("No contacts found on phone.", color = AppTokens.TextSecondary)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = contactQuery,
                                onValueChange = { contactQuery = it },
                                label = { Text("Search contacts") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 260.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(filtered) { (name, num) ->
                                    val checked = selectedNums.contains(num)
                                    val canCheck = checked || selectedNums.size < 10
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = canCheck) {
                                                selectedNums = if (checked) selectedNums - num else selectedNums + num
                                            }
                                            .padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            enabled = canCheck,
                                            onCheckedChange = { isChecked ->
                                                selectedNums = if (isChecked && selectedNums.size < 10) selectedNums + num
                                                else selectedNums - num
                                            },
                                            colors = CheckboxDefaults.colors(checkedColor = AppTokens.Primary)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = if (canCheck) AppTokens.TextPrimary else AppTokens.TextSecondary, maxLines = 1)
                                            Text(num, fontSize = 11.sp, color = AppTokens.TextSecondary, maxLines = 1)
                                        }
                                        TextButton(onClick = {
                                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$num")))
                                        }) {
                                            Text("Call", color = AppTokens.SemanticSuccess, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    if (hasContactsPerm && phoneContacts.isNotEmpty()) {
                        TextButton(
                            enabled = selectedNums.isNotEmpty(),
                            onClick = {
                                val chosen = phoneContacts.filter { selectedNums.contains(it.second) }.take(10)
                                onSyncAllContacts(chosen)
                                modal = DeviceModal.NONE
                            }
                        ) {
                            Text("Sync ${selectedNums.size}/10 to Watch", color = AppTokens.Primary, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { modal = DeviceModal.NONE }) { Text("Close", color = AppTokens.TextSecondary) }
                }
            )
        }
        DeviceModal.ABOUT -> {
            AlertDialog(
                onDismissRequest = { modal = DeviceModal.NONE },
                containerColor = AppTokens.SurfaceCard,
                title = { Text("About FireBoltt 039", fontWeight = FontWeight.Bold, color = AppTokens.TextPrimary) },
                text = {
                    Text(
                        buildString {
                            appendLine("Manufacturer: ${deviceInfo.manufacturer ?: "Unavailable"}")
                            appendLine("Model: ${deviceInfo.model ?: "Unavailable"}")
                            appendLine("Firmware: ${deviceInfo.firmwareRevision ?: "Unavailable"}")
                            appendLine("Hardware: ${deviceInfo.hardwareRevision ?: "Unavailable"}")
                            append("Serial: ${deviceInfo.serialNumber ?: "Unavailable"}")
                        },
                        color = AppTokens.TextSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = { modal = DeviceModal.NONE }) { Text("OK", color = AppTokens.Primary) }
                }
            )
        }
        DeviceModal.NONE -> Unit
    }
}

@Composable
private fun DeviceActionTile(
    title: String,
    subtitle: String,
    icon: WatchIconKind,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    WarmCard(modifier = modifier, contentPadding = AppTokens.Space12, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TintedIconBox(icon, AppTokens.TintPink, AppTokens.Secondary, 36.dp, 18.dp)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.TextPrimary, maxLines = 1)
                Text(subtitle, fontSize = 11.sp, color = AppTokens.TextSecondary, maxLines = 1)
            }
        }
    }
}

@Composable
private fun MiniSettingItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 11.sp, color = AppTokens.TextSecondary)
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AppTokens.TextPrimary)
    }
}
