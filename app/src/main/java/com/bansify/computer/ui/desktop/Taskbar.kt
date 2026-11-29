package com.bansify.computer.ui.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.bansify.computer.data.local.InstalledWebAppEntity
import com.bansify.computer.model.AppKind
import com.bansify.computer.model.DesktopSettings
import com.bansify.computer.model.DesktopWindow
import com.bansify.computer.model.InstalledAndroidApp
import com.bansify.computer.model.SystemTelemetry
import com.bansify.computer.model.WindowSnapState
import com.bansify.computer.ui.theme.WinCloseRed
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun WindowsTaskbar(
    windowsOnDesktop: List<DesktopWindow>,
    activeWindowId: String?,
    pinnedWebApps: List<InstalledWebAppEntity>,
    pinnedAndroidApps: List<InstalledAndroidApp>,
    currentDesktopNumber: Int,
    totalDesktops: Int,
    settings: DesktopSettings,
    isStartOpen: Boolean,
    isTaskViewOpen: Boolean,
    isQuickSettingsOpen: Boolean,
    isNotificationOpen: Boolean,
    isClipboardOpen: Boolean,
    unreadNotifications: Int,
    telemetry: SystemTelemetry,
    compactWidth: Boolean,
    onStartClick: () -> Unit,
    onSearchClick: () -> Unit,
    onTaskViewClick: () -> Unit,
    onWidgetsPillClick: () -> Unit,
    onOpenSystemApp: (AppKind) -> Unit,
    onOpenWebApp: (InstalledWebAppEntity) -> Unit,
    onLaunchAndroidApp: (String) -> Unit,
    onUnpinSystemApp: (AppKind, String) -> Unit,
    onUnpinWebApp: (InstalledWebAppEntity) -> Unit,
    onUnpinAndroidApp: (String, String) -> Unit,
    onWindowClick: (String) -> Unit,
    onSnapWindow: (String, WindowSnapState) -> Unit,
    onCloseWindow: (String) -> Unit,
    onClipboardClick: () -> Unit,
    onQuickSettingsClick: () -> Unit,
    onNotificationClick: () -> Unit,
    onShowDesktopClick: () -> Unit,
    lastExternalAppLabel: String? = null,
    onPopupInteractionChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var timeText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    var isEvening by remember { mutableStateOf(false) }
    var showTrayOverflow by remember { mutableStateOf(false) }
    var activeSlotPopups by remember { mutableIntStateOf(0) }

    val anyTaskbarPopupActive = showTrayOverflow || activeSlotPopups > 0
    LaunchedEffect(anyTaskbarPopupActive) {
        onPopupInteractionChanged(anyTaskbarPopupActive)
    }
    DisposableEffect(Unit) {
        onDispose { onPopupInteractionChanged(false) }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        val timeFmt = SimpleDateFormat("hh:mm a", Locale.getDefault())
        val dateFmt = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val now = Date()
                timeText = timeFmt.format(now)
                dateText = dateFmt.format(now)
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                isEvening = hour < 6 || hour >= 18
                delay(5000L)
            }
        }
    }

    val barHeightDp = settings.taskbarHeightDp.coerceIn(44, 68)
    val slotSize = (barHeightDp - 8).coerceIn(36, 56).dp
    val appIconSize = (barHeightDp - 16).coerceIn(28, 48).dp

    val pinnedSystemApps = remember(settings.pinnedTaskbarSystemKinds) {
        val order = listOf(
            AppKind.FILE_EXPLORER,
            AppKind.BANSIFY_BROWSER,
            AppKind.BANSIFY_STORE,
            AppKind.MEDIA_VIEWER,
            AppKind.ANDROID_APPS,
            AppKind.NOTEPAD,
            AppKind.CALCULATOR,
            AppKind.TERMINAL,
            AppKind.TASK_MANAGER,
            AppKind.SETTINGS,
            AppKind.RECYCLE_BIN
        )
        order.filter { it.name in settings.pinnedTaskbarSystemKinds }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = if (settings.acrylicDepthEnabled) 0.90f else 0.98f),
                        MaterialTheme.colorScheme.surface.copy(alpha = if (settings.acrylicDepthEnabled) 0.96f else 1f)
                    )
                )
            )
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
            .navigationBarsPadding()
            .height(barHeightDp.dp)
            .padding(start = 10.dp, end = 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Zone 1: Left-Corner Windows 11 Widgets & Live PC Status Pill (shown when centered on wide TV/desktop)
        if (settings.centerTaskbar && !compactWidth) {
            WindowsTooltipAnchor(
                tooltip = if (settings.showDesktopWidgets) "Hide Desktop Widgets" else "Show Desktop Widgets"
            ) {
                Row(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (settings.showDesktopWidgets) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                            else Color.Transparent
                        )
                        .desktopHover(RoundedCornerShape(8.dp), Color.White.copy(alpha = 0.12f))
                        .clickable(onClick = onWidgetsPillClick)
                        .padding(horizontal = 10.dp)
                        .testTag("taskbar_widgets_pill"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isEvening) Icons.Rounded.NightsStay else Icons.Rounded.WbSunny,
                        contentDescription = "Widgets",
                        tint = if (isEvening) Color(0xFF93C5FD) else Color(0xFFFACC15),
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "RAM ${telemetry.ramPercent}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (settings.showDesktopWidgets) "Widgets On" else "Widgets Off",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Zone 2: Flex Center (or Left) Pinned & Running Apps Strip — guaranteed zero overlap at any scale!
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentAlignment = if (settings.centerTaskbar && !compactWidth) Alignment.Center else Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
            // Start Button
            WindowsTooltipAnchor(tooltip = "Start (Win / F1)") {
                TaskbarIconSlot(
                    isSelected = isStartOpen,
                    hasIndicator = false,
                    isActiveWindow = false,
                    onClick = onStartClick,
                    testTag = "taskbar_start_button"
                ) {
                    BansifyLogoIcon(size = 28.dp)
                }
            }

            // Wide Windows 11 Search Bar Pill (opens Start Search overlay)
            if (!compactWidth) {
                WindowsTooltipAnchor(tooltip = "Search Apps, Android Apps & Web (Win / F1)") {
                    Row(
                        modifier = Modifier
                            .width(256.dp)
                            .height(38.dp)
                            .clip(RoundedCornerShape(19.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f))
                            .desktopHover(RoundedCornerShape(19.dp), Color.White.copy(alpha = 0.10f))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.85f), RoundedCornerShape(19.dp))
                            .clickable(onClick = onSearchClick)
                            .padding(horizontal = 14.dp)
                            .testTag("taskbar_search_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Search apps & web...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = "F1",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            } else {
                TaskbarIconSlot(false, false, false, onSearchClick, "taskbar_search_button") {
                    Icon(Icons.Rounded.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
                }
            }

            // Task View (Virtual Desktops)
            WindowsTooltipAnchor(tooltip = "Task View (Ctrl+Shift+D)") {
                TaskbarIconSlot(
                    isSelected = isTaskViewOpen,
                    hasIndicator = totalDesktops > 1,
                    isActiveWindow = isTaskViewOpen,
                    onClick = onTaskViewClick,
                    testTag = "taskbar_task_view_button"
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Layers, contentDescription = "Virtual Desktops", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(13.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("$currentDesktopNumber", color = MaterialTheme.colorScheme.onPrimary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .width(1.dp)
                    .height(22.dp)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            )

            // Pinned System Apps with Aero Peek Hover Previews & Right-Click Menu
            pinnedSystemApps.forEach { kind ->
                val matchingWin = windowsOnDesktop.firstOrNull { it.kind == kind }
                val isFocused = matchingWin != null && matchingWin.id == activeWindowId && !matchingWin.isMinimized
                val appLabel = when (kind) {
                    AppKind.FILE_EXPLORER -> "File Explorer"
                    AppKind.BANSIFY_BROWSER -> "Bansify Browser"
                    AppKind.BANSIFY_STORE -> "Bansify Store"
                    AppKind.MEDIA_VIEWER -> "Media Viewer"
                    AppKind.ANDROID_APPS -> "Android Apps"
                    AppKind.NOTEPAD -> "Notepad"
                    AppKind.CALCULATOR -> "Calculator"
                    AppKind.TERMINAL -> "Bansify PowerShell"
                    AppKind.TASK_MANAGER -> "Task Manager"
                    AppKind.SETTINGS -> "Settings"
                    AppKind.RECYCLE_BIN -> "Recycle Bin"
                    else -> kind.name
                }
                TaskbarWindowSlot(
                    window = matchingWin,
                    fallbackLabel = appLabel,
                    slotSize = slotSize,
                    isSelected = isFocused,
                    hasIndicator = matchingWin != null,
                    isActiveWindow = isFocused,
                    onClick = {
                        if (matchingWin != null) onWindowClick(matchingWin.id)
                        else onOpenSystemApp(kind)
                    },
                    onSnapWindow = onSnapWindow,
                    onCloseWindow = onCloseWindow,
                    onUnpinFromTaskbar = { onUnpinSystemApp(kind, appLabel) },
                    onPopupActiveDelta = { delta -> activeSlotPopups = (activeSlotPopups + delta).coerceAtLeast(0) },
                    testTag = "taskbar_app_${kind.name.lowercase()}"
                ) {
                    SystemAppIconBadge(kind = kind, size = appIconSize)
                }
            }

            // Pinned Installed Web Apps
            pinnedWebApps.forEach { webApp ->
                val matchingWin = windowsOnDesktop.firstOrNull { it.kind == AppKind.WEB_APP && it.webAppId == webApp.id }
                val isFocused = matchingWin != null && matchingWin.id == activeWindowId && !matchingWin.isMinimized
                TaskbarWindowSlot(
                    window = matchingWin,
                    fallbackLabel = webApp.name,
                    slotSize = slotSize,
                    isSelected = isFocused,
                    hasIndicator = matchingWin != null,
                    isActiveWindow = isFocused,
                    onClick = {
                        if (matchingWin != null) onWindowClick(matchingWin.id)
                        else onOpenWebApp(webApp)
                    },
                    onSnapWindow = onSnapWindow,
                    onCloseWindow = onCloseWindow,
                    onUnpinFromTaskbar = { onUnpinWebApp(webApp) },
                    onPopupActiveDelta = { delta -> activeSlotPopups = (activeSlotPopups + delta).coerceAtLeast(0) },
                    testTag = "taskbar_webapp_${webApp.id}"
                ) {
                    WebAppIconBadge(iconUrl = webApp.iconUrl, accentColor = Color(webApp.accentHex), size = appIconSize)
                }
            }

            // Pinned Installed Android & TV Apps
            pinnedAndroidApps.forEach { androidApp ->
                TaskbarWindowSlot(
                    window = null,
                    fallbackLabel = androidApp.label,
                    slotSize = slotSize,
                    isSelected = false,
                    hasIndicator = false,
                    isActiveWindow = false,
                    onClick = { onLaunchAndroidApp(androidApp.packageName) },
                    onSnapWindow = onSnapWindow,
                    onCloseWindow = onCloseWindow,
                    onUnpinFromTaskbar = { onUnpinAndroidApp(androidApp.packageName, androidApp.label) },
                    onPopupActiveDelta = { delta -> activeSlotPopups = (activeSlotPopups + delta).coerceAtLeast(0) },
                    testTag = "taskbar_android_${androidApp.packageName}"
                ) {
                    AndroidDrawableIcon(packageName = androidApp.packageName, contentDescription = androidApp.label, size = appIconSize)
                }
            }

            // Unpinned Running Windows
            val pinnedWebIds = pinnedWebApps.map { it.id }.toSet()
            windowsOnDesktop
                .filter { win ->
                    val isPinnedSystem = win.kind in pinnedSystemApps
                    val isPinnedWeb = win.kind == AppKind.WEB_APP && win.webAppId in pinnedWebIds
                    !isPinnedSystem && !isPinnedWeb
                }
                .forEach { win ->
                    val isFocused = win.id == activeWindowId && !win.isMinimized
                    TaskbarWindowSlot(
                        window = win,
                        fallbackLabel = win.title,
                        slotSize = slotSize,
                        isSelected = isFocused,
                        hasIndicator = true,
                        isActiveWindow = isFocused,
                        onClick = { onWindowClick(win.id) },
                        onSnapWindow = onSnapWindow,
                        onCloseWindow = onCloseWindow,
                        onUnpinFromTaskbar = null,
                        onPopupActiveDelta = { delta -> activeSlotPopups = (activeSlotPopups + delta).coerceAtLeast(0) },
                        testTag = "taskbar_running_${win.id}"
                    ) {
                        SystemAppIconBadge(
                            kind = win.kind,
                            size = appIconSize,
                            webAppIconUrl = win.webAppIconUrl,
                            webAppAccentHex = win.webAppAccentHex
                        )
                    }
                }
            }
        }

        // Zone 3: Right System Tray with Hidden Icons Chevron (^), Clipboard, Quick Settings, Clock & Show Desktop
        Row(
            modifier = Modifier.fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Hidden System Tray Overflow Chevron (^)
            Box {
                WindowsTooltipAnchor(tooltip = "Show hidden icons") {
                    Box(
                        modifier = Modifier
                            .size(width = 26.dp, height = 34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (showTrayOverflow) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .desktopHover(RoundedCornerShape(8.dp))
                            .clickable { showTrayOverflow = !showTrayOverflow }
                            .testTag("taskbar_tray_chevron"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Hidden tray icons",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                DropdownMenu(
                    expanded = showTrayOverflow,
                    onDismissRequest = { showTrayOverflow = false }
                ) {
                    Column(
                        modifier = Modifier.width(220.dp).padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Background Services",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        TrayStatusRow(Icons.Rounded.Security, "Ad Blocker", if (settings.adBlockerEnabled) "Protected" else "Off")
                        TrayStatusRow(Icons.Rounded.Storage, "Local Disk (C:)", "${telemetry.storageUsedGb.toInt()}/${telemetry.storageTotalGb.toInt()} GB")
                        TrayStatusRow(Icons.Rounded.Memory, "System Memory", "${telemetry.ramPercent}% (${telemetry.cpuCores} cores)")
                        TrayStatusRow(Icons.Rounded.VolumeUp, "UI Sounds", if (settings.soundEffectsEnabled) "Active" else "Muted")
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Open Task Manager") },
                            onClick = { showTrayOverflow = false; onOpenSystemApp(AppKind.TASK_MANAGER) }
                        )
                        DropdownMenuItem(
                            text = { Text("Display & TV Settings") },
                            onClick = { showTrayOverflow = false; onOpenSystemApp(AppKind.SETTINGS) }
                        )
                    }
                }
            }

            // Clipboard History (Win+V) Tray Icon
            WindowsTooltipAnchor(tooltip = "Clipboard History (Win+V)") {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isClipboardOpen) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .desktopHover(RoundedCornerShape(8.dp))
                        .clickable(onClick = onClipboardClick)
                        .testTag("taskbar_clipboard_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = "Clipboard History (Win+V)",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Quick Settings Pill
            WindowsTooltipAnchor(tooltip = "${telemetry.networkLabel} • Vol ${telemetry.volumePercent}%") {
                Row(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isQuickSettingsOpen) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .desktopHover(RoundedCornerShape(8.dp))
                        .clickable(onClick = onQuickSettingsClick)
                        .padding(horizontal = 8.dp)
                        .testTag("taskbar_quick_settings"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = if (telemetry.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        contentDescription = telemetry.networkLabel,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    Icon(
                        imageVector = if (telemetry.volumePercent == 0) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        contentDescription = "Volume ${telemetry.volumePercent}%",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    if (!compactWidth) {
                        Icon(
                            imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                            contentDescription = "Battery ${telemetry.batteryPercent}%",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Clock + Date + Notification Center
            WindowsTooltipAnchor(tooltip = "Calendar & Notifications") {
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isNotificationOpen) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .desktopHover(RoundedCornerShape(8.dp))
                        .clickable(onClick = onNotificationClick)
                        .padding(horizontal = 8.dp)
                        .testTag("taskbar_clock_notifications"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(timeText, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
                        Text(dateText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (unreadNotifications > 0) {
                        Box(
                            modifier = Modifier.size(18.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(unreadNotifications.coerceAtMost(9).toString(), color = MaterialTheme.colorScheme.onPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Flush Bottom-Right Corner Switch Zone (slam mouse to bottom-right corner to toggle Home <-> Last App)
            val cornerTooltip = if (!lastExternalAppLabel.isNullOrBlank()) {
                "Switch Home ↔ $lastExternalAppLabel"
            } else {
                "Switch Home ↔ Last App"
            }
            WindowsTooltipAnchor(tooltip = cornerTooltip) {
                Box(
                    modifier = Modifier
                        .width(26.dp)
                        .fillMaxHeight()
                        .desktopHover(RoundedCornerShape(0.dp), MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                        .clickable(onClick = onShowDesktopClick)
                        .testTag("taskbar_show_desktop"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight(0.62f)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                    )
                }
            }
        }
    }
}

@Composable
private fun TrayStatusRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
        Text(value, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Taskbar slot with Aero Peek Live Hover Window Preview Card & Right-Click Context Menu.
 */
@Composable
private fun TaskbarWindowSlot(
    window: DesktopWindow?,
    fallbackLabel: String,
    slotSize: androidx.compose.ui.unit.Dp = 46.dp,
    isSelected: Boolean,
    hasIndicator: Boolean,
    isActiveWindow: Boolean,
    onClick: () -> Unit,
    onSnapWindow: (String, WindowSnapState) -> Unit,
    onCloseWindow: (String) -> Unit,
    onUnpinFromTaskbar: (() -> Unit)? = null,
    onPopupActiveDelta: (Int) -> Unit = {},
    testTag: String,
    content: @Composable () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val slotInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }
    val slotHovered by slotInteraction.collectIsHoveredAsState()
    val cardHovered by cardInteraction.collectIsHoveredAsState()
    var showPeek by remember { mutableStateOf(false) }

    val holdingPopup = showMenu || cardHovered
    DisposableEffect(holdingPopup) {
        if (holdingPopup) {
            onPopupActiveDelta(1)
        }
        onDispose {
            if (holdingPopup) {
                onPopupActiveDelta(-1)
            }
        }
    }

    LaunchedEffect(slotHovered, cardHovered, showMenu) {
        if ((slotHovered || cardHovered) && !showMenu) {
            delay(180L)
            showPeek = true
        } else {
            delay(160L)
            showPeek = false
        }
    }

    Box(modifier = Modifier.hoverable(slotInteraction)) {
        TaskbarIconSlot(
            isSelected = isSelected,
            hasIndicator = hasIndicator,
            isActiveWindow = isActiveWindow,
            onClick = onClick,
            onRightClick = if (window != null || onUnpinFromTaskbar != null) ({ showMenu = true }) else null,
            slotSize = slotSize,
            testTag = testTag,
            content = content
        )

        // Aero Peek Floating Window Preview Card on Mouse Hover (density-scaled dp offset!)
        if (showPeek && !showMenu) {
            val density = LocalDensity.current
            val peekOffsetPx = with(density) { (if (window != null) (-122).dp else (-44).dp).roundToPx() }
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, peekOffsetPx),
                properties = PopupProperties(focusable = false)
            ) {
                if (window != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                        modifier = Modifier
                            .width(214.dp)
                            .shadow(18.dp, RoundedCornerShape(12.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                            .hoverable(cardInteraction)
                            .clickable {
                                showPeek = false
                                onClick()
                            }
                            .testTag("aero_peek_${window.id}")
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SystemAppIconBadge(
                                    kind = window.kind,
                                    size = 18.dp,
                                    webAppIconUrl = window.webAppIconUrl,
                                    webAppAccentHex = window.webAppAccentHex
                                )
                                Text(
                                    text = window.title,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { showPeek = false; onCloseWindow(window.id) },
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = WinCloseRed, modifier = Modifier.size(14.dp))
                                }
                            }
                            // Mini Window Visual Thumbnail Preview
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(
                                        1.dp,
                                        if (isActiveWindow) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(8.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxHeight()) {
                                    Text(
                                        text = when {
                                            window.isMinimized -> "Minimized"
                                            window.snapState == WindowSnapState.MAXIMIZED -> "Maximized"
                                            window.snapState != WindowSnapState.NORMAL -> window.snapState.name.replace("SNAP_", "").replace("_", " ")
                                            else -> "Floating Window"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Click to focus",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { showPeek = false; onSnapWindow(window.id, WindowSnapState.MAXIMIZED) },
                                            modifier = Modifier.size(20.dp)
                                        ) {
                                            Icon(Icons.Rounded.CropSquare, contentDescription = "Maximize", modifier = Modifier.size(13.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.96f),
                        modifier = Modifier
                            .shadow(10.dp, RoundedCornerShape(7.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                    ) {
                        Text(
                            text = fallbackLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        if (window != null || onUnpinFromTaskbar != null) {
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                DropdownMenuItem(
                    text = { Text("Open $fallbackLabel", color = Color.White, fontWeight = FontWeight.Medium) },
                    onClick = { showMenu = false; onClick() }
                )
                if (onUnpinFromTaskbar != null) {
                    DropdownMenuItem(
                        text = { Text("Unpin from Taskbar", color = Color.White) },
                        onClick = { showMenu = false; onUnpinFromTaskbar() }
                    )
                }
                if (window != null) {
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Maximize", color = Color.White) },
                        trailingIcon = { Win11ShortcutHint("Win+Up") },
                        onClick = { showMenu = false; onSnapWindow(window.id, WindowSnapState.MAXIMIZED) }
                    )
                    DropdownMenuItem(
                        text = { Text("Snap Left", color = Color.White) },
                        trailingIcon = { Win11ShortcutHint("Win+Left") },
                        onClick = { showMenu = false; onSnapWindow(window.id, WindowSnapState.SNAP_LEFT) }
                    )
                    DropdownMenuItem(
                        text = { Text("Snap Right", color = Color.White) },
                        trailingIcon = { Win11ShortcutHint("Win+Right") },
                        onClick = { showMenu = false; onSnapWindow(window.id, WindowSnapState.SNAP_RIGHT) }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Close Window", color = MaterialTheme.colorScheme.error) },
                        trailingIcon = { Win11ShortcutHint("Alt+F4") },
                        onClick = { showMenu = false; onCloseWindow(window.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskbarIconSlot(
    isSelected: Boolean,
    hasIndicator: Boolean,
    isActiveWindow: Boolean,
    onClick: () -> Unit,
    testTag: String,
    onRightClick: (() -> Unit)? = null,
    slotSize: androidx.compose.ui.unit.Dp = 46.dp,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .size(width = slotSize, height = slotSize)
            .clip(shape)
            .background(
                when {
                    isSelected -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f)
                    hasIndicator -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    else -> Color.Transparent
                }
            )
            .desktopHover(shape, Color.White.copy(alpha = 0.14f))
            .then(if (onRightClick != null) Modifier.onMouseRightClick(onRightClick) else Modifier)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content()
        if (hasIndicator) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 1.dp)
                    .width(if (isActiveWindow) 20.dp else 7.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (isActiveWindow) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
            )
        }
    }
}
