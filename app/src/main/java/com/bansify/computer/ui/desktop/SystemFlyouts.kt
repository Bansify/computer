package com.bansify.computer.ui.desktop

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlignHorizontalCenter
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.bansify.computer.data.repository.ConnectivityController
import com.bansify.computer.model.DesktopSettings
import com.bansify.computer.model.SystemNotification
import com.bansify.computer.model.SystemTelemetry
import com.bansify.computer.service.SystemPermissionsHelper
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class QuickSettingsSubPage {
    MAIN,
    WIFI,
    BLUETOOTH
}

@Composable
fun QuickSettingsFlyout(
    settings: DesktopSettings,
    telemetry: SystemTelemetry,
    connectivityController: ConnectivityController,
    onToggleTheme: () -> Unit,
    onToggleNightLight: () -> Unit,
    onToggleCenterTaskbar: () -> Unit,
    onToggleAutoHideTaskbar: () -> Unit,
    onToggleDesktopWidgets: () -> Unit,
    onToggleAdBlocker: () -> Unit,
    onSetVolume: (Int) -> Unit,
    onSetBrightness: (Int) -> Unit,
    onCommitBrightness: (Int) -> Unit = onSetBrightness,
    brightnessPercent: Int = settings.brightnessPercent,
    onOpenWriteSettings: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAndroidSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var subPage by remember { mutableStateOf(QuickSettingsSubPage.MAIN) }
    val wifiState by connectivityController.wifiState.collectAsStateWithLifecycle()
    val btState by connectivityController.bluetoothState.collectAsStateWithLifecycle()

    DisposableEffect(connectivityController) {
        connectivityController.startObserving()
        onDispose { connectivityController.stopObserving() }
    }

    Surface(
        modifier = modifier
            .width(368.dp)
            .fluentAcrylicSurface(
                shape = RoundedCornerShape(14.dp),
                baseColor = MaterialTheme.colorScheme.surface,
                borderColor = MaterialTheme.colorScheme.outline,
                elevation = 22.dp,
                acrylicEnabled = settings.acrylicDepthEnabled
            )
            .testTag("quick_settings_flyout"),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (subPage) {
                QuickSettingsSubPage.WIFI -> {
                    WifiDetailPanel(
                        controller = connectivityController,
                        onBack = { subPage = QuickSettingsSubPage.MAIN }
                    )
                }
                QuickSettingsSubPage.BLUETOOTH -> {
                    BluetoothDetailPanel(
                        controller = connectivityController,
                        onBack = { subPage = QuickSettingsSubPage.MAIN }
                    )
                }
                QuickSettingsSubPage.MAIN -> {
                    // Row 1: Real Working Wi-Fi & Bluetooth Split Tiles (Toggle + Drill-Down Details)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SplitQuickTile(
                            icon = if (wifiState.isConnected || wifiState.isEnabled) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                            label = when {
                                wifiState.isEthernet -> "Ethernet"
                                wifiState.connectedSsid.isNotBlank() -> wifiState.connectedSsid
                                wifiState.isEnabled -> "Wi-Fi On"
                                else -> "Wi-Fi Off"
                            },
                            active = wifiState.isEnabled || wifiState.isEthernet,
                            onPrimaryClick = { connectivityController.toggleWifi(!wifiState.isEnabled) },
                            onDetailClick = { subPage = QuickSettingsSubPage.WIFI },
                            primaryTag = "quick_wifi_toggle",
                            detailTag = "quick_wifi_details",
                            modifier = Modifier.weight(1f)
                        )
                        SplitQuickTile(
                            icon = if (btState.isEnabled) Icons.Rounded.Bluetooth else Icons.Rounded.BluetoothDisabled,
                            label = when {
                                !btState.isSupported -> "No BT"
                                btState.isEnabled && btState.pairedDevices.any { it.isConnected } ->
                                    "BT (${btState.pairedDevices.count { it.isConnected }})"
                                btState.isEnabled -> "Bluetooth"
                                else -> "BT Off"
                            },
                            active = btState.isEnabled,
                            onPrimaryClick = {
                                if (SystemPermissionsHelper.hasBluetoothConnectPermission(context)) {
                                    connectivityController.toggleBluetooth(!btState.isEnabled)
                                } else {
                                    subPage = QuickSettingsSubPage.BLUETOOTH
                                }
                            },
                            onDetailClick = { subPage = QuickSettingsSubPage.BLUETOOTH },
                            primaryTag = "quick_bt_toggle",
                            detailTag = "quick_bt_details",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Row 2: Display & Desktop Quick Tiles
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickTile(
                            icon = Icons.Rounded.WbTwilight,
                            label = "Night Light",
                            active = settings.nightLight,
                            onClick = onToggleNightLight,
                            modifier = Modifier.weight(1f)
                        )
                        QuickTile(
                            icon = Icons.Rounded.AlignHorizontalCenter,
                            label = if (settings.autoHideTaskbar) "Auto-Hide" else "Dock Fixed",
                            active = settings.autoHideTaskbar,
                            onClick = onToggleAutoHideTaskbar,
                            modifier = Modifier.weight(1f)
                        )
                        QuickTile(
                            icon = Icons.Rounded.Mouse,
                            label = if (settings.showDesktopWidgets) "Widgets ON" else "Widgets OFF",
                            active = settings.showDesktopWidgets,
                            onClick = onToggleDesktopWidgets,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Real Device Volume Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.VolumeUp,
                            contentDescription = "System Volume",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Slider(
                            value = telemetry.volumePercent.toFloat(),
                            onValueChange = { onSetVolume(it.toInt()) },
                            valueRange = 0f..100f,
                            modifier = Modifier.weight(1f).testTag("quick_volume_slider")
                        )
                        Text(
                            "${telemetry.volumePercent}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.width(38.dp),
                            textAlign = TextAlign.End
                        )
                    }

                    // Real System & Launcher Brightness Slider (smooth local draft — zero blink or bounce-back)
                    val canWriteSys = SystemPermissionsHelper.canWriteSystemSettings(context)
                    var isDraggingBrightness by remember { mutableStateOf(false) }
                    var brightnessDraft by remember { mutableStateOf(brightnessPercent.coerceIn(15, 100).toFloat()) }
                    LaunchedEffect(brightnessPercent) {
                        if (!isDraggingBrightness) {
                            brightnessDraft = brightnessPercent.coerceIn(15, 100).toFloat()
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Brightness6,
                            contentDescription = "Screen Brightness",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { if (!canWriteSys) onOpenWriteSettings() }
                        )
                        Slider(
                            value = brightnessDraft,
                            onValueChange = { raw ->
                                isDraggingBrightness = true
                                brightnessDraft = raw
                                onSetBrightness(raw.toInt().coerceIn(15, 100))
                            },
                            onValueChangeFinished = {
                                val finalPct = brightnessDraft.toInt().coerceIn(15, 100)
                                isDraggingBrightness = false
                                onCommitBrightness(finalPct)
                            },
                            valueRange = 15f..100f,
                            modifier = Modifier.weight(1f).testTag("quick_brightness_slider")
                        )
                        Text(
                            "${brightnessDraft.toInt().coerceIn(15, 100)}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.width(38.dp),
                            textAlign = TextAlign.End
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("${telemetry.batteryPercent}%", style = MaterialTheme.typography.labelMedium)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Memory, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("RAM ${telemetry.ramPercent}%", style = MaterialTheme.typography.labelMedium)
                            }
                            TextButton(onClick = onOpenSettings) { Text("All Settings") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitQuickTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onPrimaryClick: () -> Unit,
    onDetailClick: () -> Unit,
    primaryTag: String,
    detailTag: String,
    modifier: Modifier = Modifier
) {
    val bgColor = if (active) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    val contentColor = if (active) Color.White else MaterialTheme.colorScheme.onSurface

    Row(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onPrimaryClick)
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .testTag(primaryTag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(26.dp)
                .background(contentColor.copy(alpha = 0.25f))
        )
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(50.dp)
                .clickable(onClick = onDetailClick)
                .testTag(detailTag),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "$label details",
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (active) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
fun NotificationCalendarFlyout(
    notifications: List<SystemNotification>,
    onDismissNotification: (String) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cal = remember { Calendar.getInstance() }
    val monthHeader = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time) }
    val fullDateHeader = remember { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(cal.time) }
    val todayDay = cal.get(Calendar.DAY_OF_MONTH)
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOffset = remember {
        val c = Calendar.getInstance()
        c.set(Calendar.DAY_OF_MONTH, 1)
        (c.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceAtLeast(0)
    }

    Column(
        modifier = modifier
            .width(340.dp)
            .verticalScroll(rememberScrollState())
            .testTag("notification_calendar_flyout"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Notifications Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(20.dp, RoundedCornerShape(14.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Notifications",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                    if (notifications.isNotEmpty()) {
                        TextButton(onClick = onClearAll) { Text("Clear all") }
                    }
                }

                if (notifications.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.NotificationsOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "No new notifications",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(notifications, key = { it.id }) { notif ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = notif.source,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = notif.title,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = notif.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onDismissNotification(notif.id) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss", modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Calendar Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(20.dp, RoundedCornerShape(14.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = fullDateHeader,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = monthHeader,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(10.dp))
                val weekdays = listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekdays.forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                val totalSlots = firstDayOffset + daysInMonth
                val rows = (totalSlots + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (r in 0 until rows) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (c in 0 until 7) {
                                val dayNum = r * 7 + c - firstDayOffset + 1
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(26.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (dayNum in 1..daysInMonth) {
                                        val isToday = dayNum == todayDay
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "$dayNum",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isToday) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WindowsLockScreen(
    wallpaperRes: Int,
    userName: String,
    computerName: String,
    networkLabel: String,
    hasPin: Boolean,
    acrylicEnabled: Boolean,
    onVerifyPin: (String) -> Boolean,
    onUnlock: () -> Unit,
    onOpenPowerModal: () -> Unit,
    modifier: Modifier = Modifier
) {
    var timeText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    var showSignInPrompt by remember { mutableStateOf(hasPin) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        val tf = SimpleDateFormat("HH:mm", Locale.getDefault())
        val df = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val now = Date()
                timeText = tf.format(now)
                dateText = df.format(now)
                delay(5000L)
            }
        }
    }

    fun attemptSignIn() {
        if (!hasPin) {
            onUnlock()
        } else if (onVerifyPin(pinInput)) {
            pinError = null
            pinInput = ""
            onUnlock()
        } else {
            pinError = "Incorrect PIN. Try again."
            pinInput = ""
        }
    }

    val wallpaperBitmap = rememberScreenWallpaperBitmap(wallpaperRes)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF171717))
            .clickable {
                if (!showSignInPrompt) showSignInPrompt = true
            }
            .testTag("windows_lock_screen")
    ) {
        if (wallpaperBitmap != null) {
            Image(
                bitmap = wallpaperBitmap,
                contentDescription = "Lock screen wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .optionalWallpaperBlur(
                        radius = if (showSignInPrompt) 22.dp else 0.dp,
                        enabled = acrylicEnabled
                    )
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (showSignInPrompt) 0.56f else 0.36f))
        )

        if (!showSignInPrompt) {
            // Stage 1: Clean Windows 11 Lock Curtain with Big Clock
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 84.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = timeText,
                    fontSize = 84.sp,
                    fontWeight = FontWeight.Light,
                    color = Color.White
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White.copy(alpha = 0.92f)
                )
                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = "Click anywhere to sign in",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.7f)
                )
            }
        } else {
            // Stage 2: Authentic Windows 11 Sign-In Screen (Avatar Ring + Optional PIN)
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(340.dp)
                    .fluentAcrylicSurface(
                        shape = RoundedCornerShape(20.dp),
                        baseColor = Color(0xFF212121),
                        borderColor = MaterialTheme.colorScheme.primary,
                        elevation = 28.dp,
                        acrylicEnabled = acrylicEnabled
                    )
                    .padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                        .border(2.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.85f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = "User avatar",
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                }
                Text(
                    text = userName,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
                Text(
                    text = "$computerName • $timeText",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.72f)
                )

                if (hasPin) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            if (it.length <= 6 && it.all { ch -> ch.isDigit() }) {
                                pinInput = it
                                pinError = null
                            }
                        },
                        placeholder = { Text("Enter 4–6 digit PIN") },
                        leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        isError = pinError != null,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { attemptSignIn() }),
                        modifier = Modifier.fillMaxWidth().testTag("lock_pin_input")
                    )
                    if (pinError != null) {
                        Text(
                            text = pinError!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                Button(
                    onClick = { attemptSignIn() },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("unlock_desktop_button")
                ) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (hasPin) "Unlock with PIN" else "Sign in to Desktop")
                }
            }
        }

        // Bottom-Right Network & Power Action Pill (just like real Windows 11 Sign-In screen)
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.Wifi, contentDescription = networkLabel, tint = Color.White, modifier = Modifier.size(18.dp))
                Text(networkLabel, style = MaterialTheme.typography.labelSmall, color = Color.White)
            }
            IconButton(
                onClick = onOpenPowerModal,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .testTag("lock_power_button")
            ) {
                Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Power Options", tint = Color.White)
            }
        }
    }
}
