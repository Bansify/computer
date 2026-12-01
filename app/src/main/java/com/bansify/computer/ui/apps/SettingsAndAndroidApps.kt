package com.bansify.computer.ui.apps

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.bansify.computer.R
import com.bansify.computer.data.local.InstalledWebAppEntity
import com.bansify.computer.data.local.PinnedAndroidAppEntity
import com.bansify.computer.model.ASSIGNABLE_FUNCTION_KEYS
import com.bansify.computer.model.AppKind
import com.bansify.computer.model.CustomShortcutBinding
import com.bansify.computer.model.DesktopIconSize
import com.bansify.computer.model.DesktopSettings
import com.bansify.computer.model.InstalledAndroidApp
import com.bansify.computer.model.OverlayTaskbarHideMode
import com.bansify.computer.model.ShortcutTargetType
import com.bansify.computer.model.SystemTelemetry
import com.bansify.computer.model.WallpaperOption
import com.bansify.computer.model.WorkspacePreset
import com.bansify.computer.model.shortcutKeyLabel
import com.bansify.computer.service.BansifyAccessibilityService
import com.bansify.computer.service.SystemPermissionsHelper
import com.bansify.computer.ui.desktop.AndroidDrawableIcon
import com.bansify.computer.ui.desktop.BansifyLogoIcon
import com.bansify.computer.ui.desktop.SystemAppIconBadge
import com.bansify.computer.ui.desktop.WallpaperBitmapCache
import com.bansify.computer.ui.desktop.WebAppIconBadge
import com.bansify.computer.ui.desktop.desktopHover
import com.bansify.computer.ui.desktop.rememberWallpaperPreviewBitmap
import com.bansify.computer.ui.theme.AccentPreset
import com.bansify.computer.ui.theme.WinSuccessGreen
import com.bansify.computer.ui.theme.WinWarningAmber
import kotlin.math.roundToInt

private enum class SettingsSection(val label: String, val icon: ImageVector) {
    PERSONALIZATION("Personalization", Icons.Rounded.Palette),
    TV_DISPLAY("Display & TV", Icons.Rounded.Tv),
    STARTUP("Startup & Modes", Icons.Rounded.RocketLaunch),
    SYSTEM("System & Launcher", Icons.Rounded.Computer),
    APPS("Installed Web Apps", Icons.Rounded.Apps),
    SHORTCUTS("TV & Keyboard", Icons.Rounded.Keyboard),
    ABOUT("About Bansify", Icons.Rounded.Info)
}

@Composable
fun SettingsApp(
    settings: DesktopSettings,
    telemetry: SystemTelemetry,
    installedWebApps: List<InstalledWebAppEntity>,
    androidApps: List<InstalledAndroidApp>,
    onToggleTheme: () -> Unit,
    onSelectWallpaper: (WallpaperOption) -> Unit,
    onSelectAccent: (String) -> Unit,
    onToggleCenterTaskbar: () -> Unit,
    onToggleAutoHideTaskbar: () -> Unit,
    onToggleSingleClick: () -> Unit,
    onToggleShowDesktopIcons: () -> Unit,
    onToggleShowDesktopWidgets: () -> Unit,
    onSelectIconSize: (DesktopIconSize) -> Unit,
    onSetDesktopIconSizeDp: (Int) -> Unit,
    onSetDesktopGridSpacingDp: (Int) -> Unit,
    onSetTaskbarHeightDp: (Int) -> Unit,
    onSetWidgetScalePercent: (Int) -> Unit,
    onToggleShowDesktopTable: () -> Unit,
    onToggleShowDesktopTodo: () -> Unit,
    onUpdateDesktopTableMeta: (String, String, String) -> Unit,
    onSetDesktopTableWidthDp: (Int) -> Unit,
    onSetDesktopTableHeightDp: (Int) -> Unit,
    onSetDesktopTableCol1WeightPercent: (Int) -> Unit,
    onSetDesktopTodoHeightDp: (Int) -> Unit,
    onToggleAlignIconsToGrid: () -> Unit,
    onToggleLockDesktopIcons: () -> Unit,
    onRestoreHiddenIcons: () -> Unit,
    onToggleNightLight: () -> Unit,
    onSetOverscanPadding: (Int) -> Unit,
    onSetUiScalePercent: (Int) -> Unit,
    onSetScreensaverMinutes: (Int) -> Unit,
    onPreviewScreensaver: () -> Unit,
    onToggleAdBlocker: () -> Unit,
    onToggleSoundEffects: () -> Unit,
    onToggleAcrylicDepth: () -> Unit,
    onSetLockPin: (String) -> Unit,
    onClearLockPin: () -> Unit,
    onToggleStartupApp: (String) -> Unit,
    onApplyPreset: (WorkspacePreset) -> Unit,
    onSaveProfile: (String, String) -> Unit,
    onUninstallWebApp: (String, String) -> Unit,
    onSetCustomShortcut: (CustomShortcutBinding) -> Unit,
    onClearCustomShortcut: (Int) -> Unit,
    onToggleOverlayTaskbarInApps: () -> Unit,
    onSelectOverlayTaskbarHideMode: (OverlayTaskbarHideMode) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenAllFilesSettings: () -> Unit,
    onOpenWriteSettings: () -> Unit,
    onOpenHomeLauncherSettings: () -> Unit,
    onOpenAndroidSettings: () -> Unit
) {
    var section by remember { mutableStateOf(SettingsSection.PERSONALIZATION) }

    DisposableEffect(Unit) {
        onDispose { WallpaperBitmapCache.clearPreviews() }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        val compactSidebar = maxWidth < 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // Settings Sidebar (collapses to compact 56.dp icon rail in narrow/snapped panes)
            Column(
                modifier = Modifier
                    .width(if (compactSidebar) 56.dp else 208.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f))
                    .verticalScroll(rememberScrollState())
                    .padding(if (compactSidebar) 6.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = if (compactSidebar) Alignment.CenterHorizontally else Alignment.Start
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (compactSidebar) Arrangement.Center else Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (compactSidebar) 0.dp else 8.dp, vertical = 8.dp)
                ) {
                    BansifyLogoIcon(size = 22.dp)
                    if (!compactSidebar) {
                        Column {
                            Text(settings.userName, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(settings.computerName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                SettingsSection.entries.forEach { item ->
                    val active = section == item
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .desktopHover(RoundedCornerShape(8.dp))
                            .clickable { section = item }
                            .padding(horizontal = if (compactSidebar) 0.dp else 10.dp, vertical = 9.dp)
                            .testTag("settings_nav_${item.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (compactSidebar) Arrangement.Center else Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        if (!compactSidebar) {
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Settings Detail Pane
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = section.label,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )

            when (section) {
                SettingsSection.PERSONALIZATION -> {
                    Text(
                        "Desktop Wallpaper",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        WallpaperOption.entries.forEach { wp ->
                            val selected = settings.wallpaperId == wp.id
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onSelectWallpaper(wp) }
                                    .testTag("settings_wallpaper_${wp.id}")
                            ) {
                                val previewBitmap = rememberWallpaperPreviewBitmap(wallpaperDrawableFor(wp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(84.dp)
                                        .background(Color(0xFF1A1A1A))
                                ) {
                                    if (previewBitmap != null) {
                                        Image(
                                            bitmap = previewBitmap,
                                            contentDescription = wp.label,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                Text(
                                    text = wp.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(8.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Text(
                        "Windows Accent Color",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AccentPreset.entries.forEach { preset ->
                            val selected = settings.accentId == preset.id
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(preset.color)
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) Color.White else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { onSelectAccent(preset.id) }
                                    .testTag("settings_accent_${preset.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = preset.label, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    SettingsToggleRow("Dark Mode (Fluent Mica)", "Use deep translucent Windows 11 dark theme", settings.darkTheme, onToggleTheme)
                    SettingsToggleRow("Frosted Acrylic Glass Depth", "Layered translucent glass tint, specular rims & blurred sign-in screen", settings.acrylicDepthEnabled, onToggleAcrylicDepth)
                    SettingsToggleRow("Windows System Sound Effects", "Play subtle chimes on startup, window snap, notifications & errors", settings.soundEffectsEnabled, onToggleSoundEffects)
                    SettingsToggleRow("Center Taskbar Icons", "Align Start & pinned apps to center (like Windows 11)", settings.centerTaskbar, onToggleCenterTaskbar)
                    SettingsToggleRow("Single-Click Desktop Open", "Open desktop shortcuts with one click (ideal for Smart TV mouse)", settings.singleClickDesktop, onToggleSingleClick)
                    SettingsToggleRow("Night Light Filter", "Warm screen tint for evening Smart TV viewing", settings.nightLight, onToggleNightLight)

                    SettingsToggleRow("Align Desktop Icons to Grid", "Snap dragged icons cleanly into rows and columns", settings.alignIconsToGrid, onToggleAlignIconsToGrid)
                    SettingsToggleRow("Lock Desktop Icons", "Prevent accidental mouse movement from shifting icons", settings.lockDesktopIcons, onToggleLockDesktopIcons)

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Desktop Icon Size",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "${settings.desktopIconSizeDp} dp",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = settings.desktopIconSizeDp.toFloat(),
                                onValueChange = { onSetDesktopIconSizeDp((it / 2f).roundToInt() * 2) },
                                valueRange = 34f..84f,
                                steps = 24,
                                modifier = Modifier.fillMaxWidth().testTag("settings_icon_size_slider")
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DesktopIconSize.entries.forEach { sizeOpt ->
                                    val active = settings.desktopIconSizeDp == sizeOpt.iconDp.toInt()
                                    if (active) {
                                        Button(onClick = { onSelectIconSize(sizeOpt) }) { Text(sizeOpt.label, color = Color.White) }
                                    } else {
                                        OutlinedButton(onClick = { onSelectIconSize(sizeOpt) }) { Text(sizeOpt.label, color = MaterialTheme.colorScheme.onSurface) }
                                    }
                                }
                            }
                        }
                    }

                    if (settings.hiddenDesktopIconIds.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onRestoreHiddenIcons,
                            modifier = Modifier.testTag("settings_restore_hidden_icons")
                        ) {
                            Text("Restore ${settings.hiddenDesktopIconIds.size} Hidden Desktop Icons", color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }

                SettingsSection.TV_DISPLAY -> {
                    // TV Overscan Calibration Card
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Smart TV Overscan Safe-Area", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                    Text(
                                        "Shrink edges if your TV crops the taskbar or window corners",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${settings.overscanPaddingDp} dp",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = settings.overscanPaddingDp.toFloat(),
                                onValueChange = { onSetOverscanPadding(it.roundToInt()) },
                                valueRange = 0f..48f,
                                steps = 23,
                                modifier = Modifier.fillMaxWidth().testTag("settings_overscan_slider")
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(0, 8, 16, 24, 36).forEach { presetDp ->
                                    OutlinedButton(onClick = { onSetOverscanPadding(presetDp) }) {
                                        Text("${presetDp}dp")
                                    }
                                }
                            }
                        }
                    }

                    // Global UI Scaling Card
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Global Display Scaling (Couch Readability)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                    Text(
                                        "Scale text, windows & taskbar from 80% (4K dense) to 150% (living room TV)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${settings.uiScalePercent}%",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = settings.uiScalePercent.toFloat(),
                                onValueChange = { onSetUiScalePercent((it / 5f).roundToInt() * 5) },
                                valueRange = 80f..150f,
                                steps = 13,
                                modifier = Modifier.fillMaxWidth().testTag("settings_scale_slider")
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(85, 100, 115, 125, 140).forEach { pct ->
                                    if (settings.uiScalePercent == pct) {
                                        Button(onClick = { onSetUiScalePercent(pct) }) { Text("$pct%") }
                                    } else {
                                        OutlinedButton(onClick = { onSetUiScalePercent(pct) }) { Text("$pct%") }
                                    }
                                }
                            }
                        }
                    }

                    // Granular Desktop, Taskbar & Widgets Layout Sliders
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                "Fine-Tune Layout & Component Sizes",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            // 1. Desktop Icon Size Slider
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Desktop Icon Size", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${settings.desktopIconSizeDp} dp", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = settings.desktopIconSizeDp.toFloat(),
                                    onValueChange = { onSetDesktopIconSizeDp((it / 2f).roundToInt() * 2) },
                                    valueRange = 34f..84f,
                                    steps = 24,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // 2. Desktop Grid Spacing Slider
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Desktop Icon Spacing", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${settings.desktopGridSpacingDp} dp", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = settings.desktopGridSpacingDp.toFloat(),
                                    onValueChange = { onSetDesktopGridSpacingDp((it / 2f).roundToInt() * 2) },
                                    valueRange = 2f..24f,
                                    steps = 10,
                                    modifier = Modifier.fillMaxWidth().testTag("settings_grid_spacing_slider")
                                )
                            }

                            // 3. Taskbar Height & Icon Scale Slider
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Taskbar Height & Icon Size", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${settings.taskbarHeightDp} dp", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = settings.taskbarHeightDp.toFloat(),
                                    onValueChange = { onSetTaskbarHeightDp((it / 2f).roundToInt() * 2) },
                                    valueRange = 44f..68f,
                                    steps = 11,
                                    modifier = Modifier.fillMaxWidth().testTag("settings_taskbar_height_slider")
                                )
                            }

                            // 4. Right-Side Widgets Scale Slider
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Clock, System & Notes Panel Scale", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${settings.widgetScalePercent}%", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = settings.widgetScalePercent.toFloat(),
                                    onValueChange = { onSetWidgetScalePercent((it / 5f).roundToInt() * 5) },
                                    valueRange = 80f..130f,
                                    steps = 9,
                                    modifier = Modifier.fillMaxWidth().testTag("settings_widget_scale_slider")
                                )
                            }
                        }
                    }

                    // Schedule / Exam Table & To-Do Widget Customization Card (Left-of-Clock Column)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        var titleDraft by remember(settings.desktopTableTitle) { mutableStateOf(settings.desktopTableTitle) }
                        var col1Draft by remember(settings.desktopTableCol1Header) { mutableStateOf(settings.desktopTableCol1Header) }
                        var col2Draft by remember(settings.desktopTableCol2Header) { mutableStateOf(settings.desktopTableCol2Header) }

                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                "Study Schedule Table & To-Do Column (Left of Clock)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Customize column width, table length, headers & visibility for your exam/date table and daily To-Do list.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            SettingsToggleRow(
                                "Show Exam / Schedule Table",
                                "2-column date & exam/task table in the column left of the clock",
                                settings.showDesktopTable,
                                onToggleShowDesktopTable
                            )
                            SettingsToggleRow(
                                "Show Interactive To-Do List",
                                "Quick add & check-off tasks directly below the Schedule Table",
                                settings.showDesktopTodo,
                                onToggleShowDesktopTodo
                            )

                            // Editable Title & Column Headers
                            OutlinedTextField(
                                value = titleDraft,
                                onValueChange = { titleDraft = it },
                                label = { Text("Table Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("settings_table_title_input")
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = col1Draft,
                                    onValueChange = { col1Draft = it },
                                    label = { Text("Left Column Header") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("settings_table_col1_input")
                                )
                                OutlinedTextField(
                                    value = col2Draft,
                                    onValueChange = { col2Draft = it },
                                    label = { Text("Right Column Header") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("settings_table_col2_input")
                                )
                            }
                            Button(
                                onClick = { onUpdateDesktopTableMeta(titleDraft, col1Draft, col2Draft) },
                                modifier = Modifier.testTag("settings_save_table_headers_btn")
                            ) {
                                Text("Save Table Headers", color = Color.White)
                            }

                            // Table & To-Do Column Width Slider
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Table & To-Do Column Width", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${settings.desktopTableWidthDp} dp", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = settings.desktopTableWidthDp.toFloat(),
                                    onValueChange = { onSetDesktopTableWidthDp((it / 10f).roundToInt() * 10) },
                                    valueRange = 220f..520f,
                                    steps = 29,
                                    modifier = Modifier.fillMaxWidth().testTag("settings_table_width_slider")
                                )
                            }

                            // Table Height (Length) Slider
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Schedule Table Max Height (Length)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${settings.desktopTableHeightDp} dp", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = settings.desktopTableHeightDp.toFloat(),
                                    onValueChange = { onSetDesktopTableHeightDp((it / 10f).roundToInt() * 10) },
                                    valueRange = 140f..460f,
                                    steps = 31,
                                    modifier = Modifier.fillMaxWidth().testTag("settings_table_height_slider")
                                )
                            }

                            // Left Column Split Ratio Slider
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Left / Right Column Split", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        "${settings.desktopTableCol1WeightPercent}% / ${100 - settings.desktopTableCol1WeightPercent}%",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = settings.desktopTableCol1WeightPercent.toFloat(),
                                    onValueChange = { onSetDesktopTableCol1WeightPercent((it / 5f).roundToInt() * 5) },
                                    valueRange = 25f..55f,
                                    steps = 5,
                                    modifier = Modifier.fillMaxWidth().testTag("settings_table_split_slider")
                                )
                            }

                            // To-Do List Max Height Slider
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("To-Do List Max Height", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${settings.desktopTodoHeightDp} dp", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = settings.desktopTodoHeightDp.toFloat(),
                                    onValueChange = { onSetDesktopTodoHeightDp((it / 10f).roundToInt() * 10) },
                                    valueRange = 140f..420f,
                                    steps = 27,
                                    modifier = Modifier.fillMaxWidth().testTag("settings_todo_height_slider")
                                )
                            }
                        }
                    }

                    SettingsToggleRow(
                        "Auto-Hide Taskbar (Cinema Edge Reveal)",
                        "Hide bottom taskbar automatically; move mouse to bottom edge to reveal",
                        settings.autoHideTaskbar,
                        onToggleAutoHideTaskbar
                    )
                    SettingsToggleRow(
                        "Show Desktop Icons",
                        "Display draggable shortcuts on the desktop wallpaper",
                        settings.showDesktopIcons,
                        onToggleShowDesktopIcons
                    )
                    SettingsToggleRow(
                        "Show Floating Desktop Widgets",
                        "Display Couch TV Clock, Telemetry panel & Sticky Notes on wallpaper",
                        settings.showDesktopWidgets,
                        onToggleShowDesktopWidgets
                    )
                    SettingsToggleRow(
                        "Bansify Browser Ad & Popup Blocker",
                        "Block known ad/tracker domains and popups inside Bansify Browser",
                        settings.adBlockerEnabled,
                        onToggleAdBlocker
                    )

                    // OLED Screensaver Card
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("OLED-Safe Ambient TV Screensaver", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                    Text(
                                        "Drifting pure-black clock prevents Smart TV burn-in when idle",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = onPreviewScreensaver) {
                                    Icon(Icons.Rounded.NightlightRound, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Preview Now")
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(0 to "Off", 2 to "2 min", 5 to "5 min", 10 to "10 min").forEach { (mins, label) ->
                                    if (settings.screensaverMinutes == mins) {
                                        Button(onClick = { onSetScreensaverMinutes(mins) }) { Text(label) }
                                    } else {
                                        OutlinedButton(onClick = { onSetScreensaverMinutes(mins) }) { Text(label) }
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsSection.STARTUP -> {
                    Text("1-Click Workspace Presets", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    Text(
                        "Instantly arrange multiple windows into ready-made TV layouts with one click.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WorkspacePreset.entries.forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(preset.label, style = MaterialTheme.typography.titleSmall)
                                        Text(preset.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Button(
                                        onClick = { onApplyPreset(preset) },
                                        modifier = Modifier.testTag("settings_preset_${preset.name.lowercase()}")
                                    ) {
                                        Text("Launch")
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Text("Startup Apps (Auto-Launch on Boot)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    Text(
                        "Choose which apps open automatically whenever Bansify Computer starts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val systemStartupCandidates = listOf(
                        AppKind.BANSIFY_BROWSER to "Bansify Browser",
                        AppKind.BANSIFY_STORE to "Bansify Store",
                        AppKind.FILE_EXPLORER to "File Explorer",
                        AppKind.MEDIA_VIEWER to "Media Viewer",
                        AppKind.NOTEPAD to "Notepad",
                        AppKind.TERMINAL to "Bansify PowerShell",
                        AppKind.TASK_MANAGER to "Task Manager"
                    )
                    systemStartupCandidates.forEach { (kind, label) ->
                        val enabled = kind.name in settings.startupAppIds
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleStartupApp(kind.name) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SystemAppIconBadge(kind = kind, size = 30.dp)
                                Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Switch(checked = enabled, onCheckedChange = { onToggleStartupApp(kind.name) })
                            }
                        }
                    }

                    if (installedWebApps.isNotEmpty()) {
                        Text("Installed Web Apps", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        installedWebApps.forEach { webApp ->
                            val enabled = webApp.id in settings.startupAppIds
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onToggleStartupApp(webApp.id) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    WebAppIconBadge(webApp.iconUrl, Color(webApp.accentHex), size = 30.dp)
                                    Text(webApp.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    Switch(checked = enabled, onCheckedChange = { onToggleStartupApp(webApp.id) })
                                }
                            }
                        }
                    }
                }

                SettingsSection.SYSTEM -> {
                    val context = LocalContext.current
                    val lifecycleOwner = LocalLifecycleOwner.current
                    var accessibilityGranted by remember {
                        mutableStateOf(BansifyAccessibilityService.isAccessibilityServiceEnabled(context))
                    }
                    var overlayGranted by remember {
                        mutableStateOf(SystemPermissionsHelper.canDrawOverlays(context))
                    }
                    var allFilesGranted by remember {
                        mutableStateOf(SystemPermissionsHelper.hasAllFilesAccess(context))
                    }
                    var writeSettingsGranted by remember {
                        mutableStateOf(SystemPermissionsHelper.canWriteSystemSettings(context))
                    }

                    fun refreshPermissions() {
                        accessibilityGranted = BansifyAccessibilityService.isAccessibilityServiceEnabled(context)
                        overlayGranted = SystemPermissionsHelper.canDrawOverlays(context)
                        allFilesGranted = SystemPermissionsHelper.hasAllFilesAccess(context)
                        writeSettingsGranted = SystemPermissionsHelper.canWriteSystemSettings(context)
                    }

                    DisposableEffect(lifecycleOwner, context) {
                        val observer = LifecycleEventObserver { _, event ->
                            if (event == Lifecycle.Event.ON_RESUME) {
                                refreshPermissions()
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                    }

                    var userDraft by remember(settings.userName) { mutableStateOf(settings.userName) }
                    var pcDraft by remember(settings.computerName) { mutableStateOf(settings.computerName) }

                    // 1. Launcher Special Permissions & Overlay Taskbar Hub
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Launcher Permissions & Floating Taskbar",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        "Grant Android special permissions to enable the floating taskbar & apps inside other apps, full Device Storage access, global F1–F12 keys, and hardware brightness.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(onClick = { refreshPermissions() }) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Recheck")
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            PermissionControlRow(
                                icon = Icons.Rounded.Layers,
                                title = "Display Over Other Apps",
                                subtitle = "Required to display your exact Bansify taskbar & floating built-in apps on top of fullscreen Android apps.",
                                granted = overlayGranted,
                                buttonTag = "settings_permission_overlay",
                                onManageClick = onOpenOverlaySettings
                            )

                            SettingsToggleRow(
                                title = "Show Taskbar & Floating Apps Over Other Apps",
                                subtitle = "Master switch: enables your Bansify taskbar and lets you open any built-in app floating directly on top of YouTube, Brave, or any Android app.",
                                checked = settings.overlayTaskbarInAppsEnabled,
                                onToggle = onToggleOverlayTaskbarInApps
                            )

                            if (settings.overlayTaskbarInAppsEnabled) {
                                val selectedHideMode = settings.overlayTaskbarHideMode
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                            RoundedCornerShape(10.dp)
                                        )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Overlay Taskbar Hide Behavior",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "Select one active behavior when using other Android apps",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = selectedHideMode.badge,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }

                                        OverlayTaskbarHideMode.entries.forEach { mode ->
                                            val isSelected = selectedHideMode == mode
                                            val modeIcon = when (mode) {
                                                OverlayTaskbarHideMode.INSTANT -> Icons.Rounded.Bolt
                                                OverlayTaskbarHideMode.DELAY_2S -> Icons.Rounded.Timer
                                                OverlayTaskbarHideMode.ALWAYS_VISIBLE -> Icons.Rounded.Visibility
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 52.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
                                                        else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
                                                    )
                                                    .border(
                                                        width = if (isSelected) 1.5.dp else 1.dp,
                                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                                        shape = RoundedCornerShape(10.dp)
                                                    )
                                                    .desktopHover(RoundedCornerShape(10.dp))
                                                    .clickable { onSelectOverlayTaskbarHideMode(mode) }
                                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                                    .testTag("settings_overlay_hide_mode_${mode.id}"),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = modeIcon,
                                                    contentDescription = mode.label,
                                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = mode.label,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = mode.subtitle,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                RadioButton(
                                                    selected = isSelected,
                                                    onClick = { onSelectOverlayTaskbarHideMode(mode) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            PermissionControlRow(
                                icon = Icons.Rounded.FolderOpen,
                                title = "All Files Device Storage Access",
                                subtitle = "Lets File Explorer browse, read, and manage all folders on internal Android storage (/storage/emulated/0).",
                                granted = allFilesGranted,
                                buttonTag = "settings_permission_all_files",
                                onManageClick = onOpenAllFilesSettings
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            PermissionControlRow(
                                icon = Icons.Rounded.AccessibilityNew,
                                title = "Bansify Accessibility Service",
                                subtitle = "Enables global F1 (Home), F2–F12 app shortcuts, Android TV keyboard volume, and Home ↔ Last App tracking.",
                                granted = accessibilityGranted,
                                buttonTag = "settings_permission_accessibility",
                                onManageClick = onOpenAccessibilitySettings
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            PermissionControlRow(
                                icon = Icons.Rounded.Brightness6,
                                title = "Modify System Settings (Brightness)",
                                subtitle = "Allows Quick Settings brightness slider to adjust real Android hardware brightness (with TV dimmer fallback).",
                                granted = writeSettingsGranted,
                                buttonTag = "settings_permission_write_settings",
                                onManageClick = onOpenWriteSettings
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Default Android / Smart TV Launcher", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(
                                "Set Bansify Computer as your default Home Launcher so pressing the Home key or F1 always returns to your desktop.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(onClick = onOpenHomeLauncherSettings) {
                                    Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Set as Default Launcher")
                                }
                                OutlinedButton(onClick = onOpenAndroidSettings) {
                                    Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Android System Settings")
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Computer Identity", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            OutlinedTextField(
                                value = userDraft,
                                onValueChange = { userDraft = it },
                                label = { Text("User Account Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = pcDraft,
                                onValueChange = { pcDraft = it },
                                label = { Text("Computer Hostname") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(onClick = { onSaveProfile(userDraft, pcDraft) }) { Text("Save Profile") }
                        }
                    }

                    // Windows 11 Sign-In PIN Card
                    var pinDraft by remember { mutableStateOf("") }
                    val hasPin = settings.lockPinHash.isNotBlank()
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = if (hasPin) "Windows Hello PIN (Active)" else "Windows Hello PIN (Optional)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = "Protect your Lock & Sign-In screen with a 4 to 6 digit numeric PIN (stored as a secure one-way hash).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = pinDraft,
                                onValueChange = { if (it.length <= 6 && it.all { ch -> ch.isDigit() }) pinDraft = it },
                                label = { Text(if (hasPin) "New 4–6 digit PIN" else "Set 4–6 digit PIN") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("settings_pin_input")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        onSetLockPin(pinDraft)
                                        pinDraft = ""
                                    },
                                    enabled = pinDraft.length in 4..6
                                ) { Text(if (hasPin) "Update PIN" else "Enable PIN") }
                                if (hasPin) {
                                    OutlinedButton(onClick = onClearLockPin) { Text("Remove PIN") }
                                }
                            }
                        }
                    }
                }

                SettingsSection.APPS -> {
                    if (installedWebApps.isEmpty()) {
                        Text(
                            "No Web Apps installed yet. Open Bansify Store or Bansify Browser to install apps.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        installedWebApps.forEach { app ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    WebAppIconBadge(app.iconUrl, Color(app.accentHex), size = 36.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.name, style = MaterialTheme.typography.titleSmall)
                                        Text(app.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = { onUninstallWebApp(app.id, app.name) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Uninstall", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsSection.SHORTCUTS -> {
                    val context = LocalContext.current
                    val lifecycleOwner = LocalLifecycleOwner.current
                    var accessibilityActive by remember {
                        mutableStateOf(BansifyAccessibilityService.isAccessibilityServiceEnabled(context))
                    }
                    var pickingKeyCode by remember { mutableStateOf<Int?>(null) }

                    DisposableEffect(lifecycleOwner, context) {
                        val observer = LifecycleEventObserver { _, event ->
                            if (event == Lifecycle.Event.ON_RESUME) {
                                accessibilityActive = BansifyAccessibilityService.isAccessibilityServiceEnabled(context)
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                    }

                    // 1. Accessibility Service Status Card (TV Volume Keys & Global F2–F12 Shortcuts)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (accessibilityActive) WinSuccessGreen.copy(alpha = 0.5f) else WinWarningAmber.copy(alpha = 0.55f),
                                RoundedCornerShape(12.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccessibilityNew,
                                        contentDescription = null,
                                        tint = if (accessibilityActive) WinSuccessGreen else WinWarningAmber,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Bansify Accessibility Service",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        Text(
                                            text = "Required for global F1 (Instant Home), keyboard Volume Up/Down/Mute on Android TV, global F2–F12 shortcuts, and the 2s auto-hide overlay taskbar.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (accessibilityActive) WinSuccessGreen.copy(alpha = 0.22f)
                                    else WinWarningAmber.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        text = if (accessibilityActive) "Active" else "Not Enabled",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (accessibilityActive) WinSuccessGreen else WinWarningAmber,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = onOpenAccessibilitySettings,
                                    modifier = Modifier.testTag("settings_enable_accessibility_button")
                                ) {
                                    Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (accessibilityActive) "Manage Accessibility Settings" else "Enable Accessibility Service")
                                }
                                OutlinedButton(onClick = {
                                    accessibilityActive = BansifyAccessibilityService.isAccessibilityServiceEnabled(context)
                                }) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Recheck")
                                }
                            }
                        }
                    }

                    // 2. Function Key Shortcuts (F1 System Fixed + F2–F12 Custom Mapper)
                    Text(
                        text = "Function Key Shortcuts (F1 Fixed • F2–F12 Custom)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "F1 is permanently fixed to instantly return to Bansify Home Desktop from inside any app. Assign F2–F12 to launch any Bansify app, Web App, or Android app globally. Alt+F4 stays reserved to close windows.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val bindingsByKey = remember(settings.customShortcuts) {
                        settings.customShortcuts.associateBy { it.keyCode }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Permanently locked F1 -> Home Desktop row (non-editable)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                    RoundedCornerShape(10.dp)
                                )
                                .testTag("shortcut_fixed_f1")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.width(52.dp)
                                ) {
                                    Text(
                                        text = "F1",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Bansify Home Desktop",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Instantly returns to Home from any app (cannot be changed)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "System Fixed",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Fixed",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        ASSIGNABLE_FUNCTION_KEYS.forEach { (keyCode, keyLabel) ->
                            val binding = bindingsByKey[keyCode]
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (binding != null) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.width(52.dp)
                                    ) {
                                        Text(
                                            text = keyLabel,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 6.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = binding?.label ?: "Not assigned",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (binding != null) MaterialTheme.colorScheme.onSurface
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (binding != null) {
                                            val typeLabel = when (binding.targetType) {
                                                ShortcutTargetType.SYSTEM -> "Bansify Built-in App"
                                                ShortcutTargetType.WEB_APP -> "Installed Web App"
                                                ShortcutTargetType.ANDROID_APP -> "Android / TV App"
                                            }
                                            Text(
                                                text = typeLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (binding != null) {
                                        IconButton(
                                            onClick = { onClearCustomShortcut(keyCode) },
                                            modifier = Modifier.testTag("shortcut_clear_${keyLabel.lowercase()}")
                                        ) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "Clear $keyLabel",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { pickingKeyCode = keyCode },
                                        modifier = Modifier.testTag("shortcut_assign_${keyLabel.lowercase()}")
                                    ) {
                                        Text(if (binding != null) "Change" else "Assign App")
                                    }
                                }
                            }
                        }
                    }

                    // 3. Built-in Keyboard & Mouse Shortcuts Reference
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "Built-in Desktop Shortcuts (Keyboard & Mouse Required)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                    val shortcuts = listOf(
                        "F1 (Global • Fixed)" to "Instantly return to Bansify Home Desktop from any app",
                        "Meta / Windows Key" to "Toggle Start Menu & Search",
                        "Bottom-Right Corner Strip" to "Cycle smoothly between Home Desktop ↔ Last Open App",
                        "Volume Up / Down / Mute" to "Adjust Android TV Volume & Show OSD",
                        "F2 – F12" to "Launch Custom Assigned Apps Globally",
                        "Win + R  or  Ctrl + R" to "Open Classic Windows Run Command Dialog",
                        "Win + V  or  Ctrl + Shift + V" to "Open Clipboard History Panel",
                        "Alt + Tab (then Enter)" to "Visual Window Switcher Overlay",
                        "Win + Left / Right Arrow" to "Snap Active Window Left or Right Half",
                        "Win + Up / Down Arrow" to "Maximize or Minimize Active Window",
                        "Win + D  or  Ctrl + Alt + D" to "Show Desktop (Minimize / Restore All)",
                        "Win + L  or  Ctrl + Alt + L" to "Lock Computer Screen",
                        "Ctrl + Shift + D" to "Open Virtual Desktops (Task View)",
                        "Alt + F4  or  Ctrl + W" to "Close Focused Window",
                        "Right-Click (Mouse)" to "Context Menus on Desktop, Icons, Titlebars & Taskbar",
                        "Drag Desktop Icons" to "Freely place shortcuts anywhere (saved automatically)",
                        "Escape" to "Dismiss open menus, Run dialog, Alt+Tab, or Screensaver"
                    )
                    shortcuts.forEach { (keys, desc) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(keys, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End)
                            }
                        }
                    }

                    pickingKeyCode?.let { targetKey ->
                        ShortcutAppPickerDialog(
                            keyCode = targetKey,
                            installedWebApps = installedWebApps,
                            androidApps = androidApps,
                            onSelectBinding = { binding ->
                                onSetCustomShortcut(binding)
                                pickingKeyCode = null
                            },
                            onDismiss = { pickingKeyCode = null }
                        )
                    }
                }

                SettingsSection.ABOUT -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                BansifyLogoIcon(size = 42.dp)
                                Column {
                                    Text("Bansify Computer", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                                    Text("Windows-Style Desktop Launcher for Android & Smart TV", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                            AboutLine("Package Name", "com.bansify.computer")
                            AboutLine("Device Model", "${Build.MANUFACTURER} ${Build.MODEL}")
                            AboutLine("Android Kernel", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                            AboutLine("Installed RAM", "${telemetry.ramTotalMb} MB (${telemetry.cpuCores} CPU Cores)")
                            AboutLine("Display Calibration", "Scale ${settings.uiScalePercent}% • Overscan ${settings.overscanPaddingDp}dp")
                            AboutLine("Storage Drive", "Local Disk (C:) • BansifyDrive Sandbox")
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
fun AndroidAppsWindow(
    androidApps: List<InstalledAndroidApp>,
    pinnedAndroidApps: List<PinnedAndroidAppEntity>,
    onLaunchApp: (String) -> Unit,
    onTogglePinToDesktop: (InstalledAndroidApp) -> Unit,
    onRefresh: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val pinnedSet = remember(pinnedAndroidApps) { pinnedAndroidApps.map { it.packageName }.toSet() }
    val filtered = remember(query, androidApps) {
        if (query.isBlank()) androidApps
        else androidApps.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Filter installed Android & Smart TV apps...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onRefresh) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Installed Apps")
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No matching installed Android apps found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 124.dp),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    val isPinned = app.packageName in pinnedSet
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .desktopHover(RoundedCornerShape(12.dp))
                            .clickable { onLaunchApp(app.packageName) }
                            .padding(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box {
                                AndroidDrawableIcon(app.packageName, app.label, size = 46.dp)
                                if (app.isTvApp) {
                                    Icon(
                                        Icons.Rounded.Tv,
                                        contentDescription = "Smart TV App",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surface)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                        IconButton(
                            onClick = { onTogglePinToDesktop(app) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(26.dp)
                                .testTag("pin_android_${app.packageName}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = if (isPinned) "Unpin from Desktop" else "Pin to Desktop",
                                tint = if (isPinned) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(title: String, subtitle: String, checked: Boolean, onToggle: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = { onToggle() })
        }
    }
}

@Composable
private fun AboutLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
    }
}

@Composable
private fun ShortcutAppPickerDialog(
    keyCode: Int,
    installedWebApps: List<InstalledWebAppEntity>,
    androidApps: List<InstalledAndroidApp>,
    onSelectBinding: (CustomShortcutBinding) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val keyLabel = remember(keyCode) { shortcutKeyLabel(keyCode) }

    val builtInApps = remember {
        listOf(
            AppKind.BANSIFY_BROWSER to "Bansify Browser",
            AppKind.BANSIFY_STORE to "Bansify Store",
            AppKind.FILE_EXPLORER to "File Explorer",
            AppKind.MEDIA_VIEWER to "Media Viewer",
            AppKind.ANDROID_APPS to "Android Apps",
            AppKind.NOTEPAD to "Notepad",
            AppKind.CALCULATOR to "Calculator",
            AppKind.TERMINAL to "Bansify PowerShell",
            AppKind.TASK_MANAGER to "Task Manager",
            AppKind.SETTINGS to "Settings",
            AppKind.RECYCLE_BIN to "Recycle Bin"
        )
    }

    val filteredBuiltIns = remember(query, builtInApps) {
        if (query.isBlank()) builtInApps
        else builtInApps.filter { (_, label) -> label.contains(query, ignoreCase = true) }
    }
    val filteredWebApps = remember(query, installedWebApps) {
        if (query.isBlank()) installedWebApps
        else installedWebApps.filter {
            it.name.contains(query, ignoreCase = true) || it.url.contains(query, ignoreCase = true)
        }
    }
    val filteredAndroidApps = remember(query, androidApps) {
        if (query.isBlank()) androidApps
        else androidApps.filter {
            it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Assign App to $keyLabel",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search Bansify, Web, or Android apps...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shortcut_picker_search")
                )

                if (filteredBuiltIns.isEmpty() && filteredWebApps.isEmpty() && filteredAndroidApps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No matching apps found.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (filteredBuiltIns.isNotEmpty()) {
                            item(key = "hdr_builtin") {
                                Text(
                                    text = "Bansify Built-in Apps",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                                )
                            }
                            items(filteredBuiltIns, key = { "builtin_${it.first.name}" }) { (kind, label) ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .desktopHover(RoundedCornerShape(10.dp))
                                        .clickable {
                                            onSelectBinding(
                                                CustomShortcutBinding(
                                                    keyCode = keyCode,
                                                    targetType = ShortcutTargetType.SYSTEM,
                                                    targetId = kind.name,
                                                    label = label
                                                )
                                            )
                                        }
                                        .testTag("shortcut_pick_builtin_${kind.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        SystemAppIconBadge(kind = kind, size = 30.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Bansify System App",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (filteredWebApps.isNotEmpty()) {
                            item(key = "hdr_webapp") {
                                Text(
                                    text = "Installed Web Apps",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                                )
                            }
                            items(filteredWebApps, key = { "web_${it.id}" }) { webApp ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .desktopHover(RoundedCornerShape(10.dp))
                                        .clickable {
                                            onSelectBinding(
                                                CustomShortcutBinding(
                                                    keyCode = keyCode,
                                                    targetType = ShortcutTargetType.WEB_APP,
                                                    targetId = webApp.id,
                                                    label = webApp.name
                                                )
                                            )
                                        }
                                        .testTag("shortcut_pick_web_${webApp.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        WebAppIconBadge(
                                            iconUrl = webApp.iconUrl,
                                            accentColor = Color(webApp.accentHex),
                                            size = 30.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = webApp.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = webApp.url,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (filteredAndroidApps.isNotEmpty()) {
                            item(key = "hdr_android") {
                                Text(
                                    text = "Installed Android & TV Apps",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                                )
                            }
                            items(filteredAndroidApps, key = { "android_${it.packageName}" }) { app ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .desktopHover(RoundedCornerShape(10.dp))
                                        .clickable {
                                            onSelectBinding(
                                                CustomShortcutBinding(
                                                    keyCode = keyCode,
                                                    targetType = ShortcutTargetType.ANDROID_APP,
                                                    targetId = app.packageName,
                                                    label = app.label
                                                )
                                            )
                                        }
                                        .testTag("shortcut_pick_android_${app.packageName}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AndroidDrawableIcon(app.packageName, app.label, size = 30.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = app.label,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = app.packageName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun PermissionControlRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    buttonTag: String,
    onManageClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (granted) WinSuccessGreen else WinWarningAmber,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (granted) WinSuccessGreen.copy(alpha = 0.2f) else WinWarningAmber.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = if (granted) "Granted" else "Not Granted",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (granted) WinSuccessGreen else WinWarningAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (granted) {
            OutlinedButton(
                onClick = onManageClick,
                modifier = Modifier.testTag(buttonTag)
            ) {
                Text("Manage")
            }
        } else {
            Button(
                onClick = onManageClick,
                modifier = Modifier.testTag(buttonTag)
            ) {
                Text("Grant")
            }
        }
    }
}

fun wallpaperDrawableFor(option: WallpaperOption): Int = when (option) {
    WallpaperOption.BLOOM_DARK -> R.drawable.img_wallpaper_bloom_dark_1795783491618
    WallpaperOption.BLOOM_LIGHT -> R.drawable.img_wallpaper_bloom_light_1795783490809
    WallpaperOption.HORIZON -> R.drawable.img_wallpaper_horizon_1795783493992
}
