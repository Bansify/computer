package com.bansify.computer.ui.desktop

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bansify.computer.model.AppKind
import com.bansify.computer.model.DesktopIconSize
import com.bansify.computer.model.DesktopWindow
import com.bansify.computer.model.WallpaperOption
import com.bansify.computer.ui.apps.AndroidAppsWindow
import com.bansify.computer.ui.apps.BansifyBrowserApp
import com.bansify.computer.ui.apps.BansifyStoreApp
import com.bansify.computer.ui.apps.CalculatorApp
import com.bansify.computer.ui.apps.FileExplorerApp
import com.bansify.computer.ui.apps.MediaViewerApp
import com.bansify.computer.ui.apps.NotepadApp
import com.bansify.computer.ui.apps.SettingsApp
import com.bansify.computer.ui.apps.TaskManagerApp
import com.bansify.computer.ui.apps.TerminalApp
import com.bansify.computer.ui.apps.WebAppTitleBarActions
import com.bansify.computer.ui.apps.WebAppTitleBarController
import com.bansify.computer.ui.apps.WebAppWindowContent
import com.bansify.computer.ui.apps.wallpaperDrawableFor
import com.bansify.computer.ui.theme.AccentPreset
import com.bansify.computer.ui.theme.BansifyComputerTheme
import com.bansify.computer.viewmodel.DesktopViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun BansifyDesktopScreen(viewModel: DesktopViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val installedWebApps by viewModel.installedWebApps.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val browserHistory by viewModel.browserHistory.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val iconPositions by viewModel.iconPositions.collectAsStateWithLifecycle()
    val pinnedAndroidApps by viewModel.pinnedAndroidApps.collectAsStateWithLifecycle()
    val clipboardHistory by viewModel.clipboardHistory.collectAsStateWithLifecycle()
    val stickyNotes by viewModel.stickyNotes.collectAsStateWithLifecycle()
    val deletedStickyNotes by viewModel.deletedStickyNotes.collectAsStateWithLifecycle()
    val scheduleRows by viewModel.scheduleRows.collectAsStateWithLifecycle()
    val todoItems by viewModel.todoItems.collectAsStateWithLifecycle()
    val liveBrightnessPercent by viewModel.liveBrightnessPercent.collectAsStateWithLifecycle()
    val androidApps by viewModel.androidApps.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val lastExternalAppLabel by com.bansify.computer.service.LastAppTracker.lastExternalLabel.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    val activityContext = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        val act = activityContext as? android.app.Activity ?: return@LaunchedEffect
        runCatching {
            val lp = act.window.attributes
            if (lp.screenBrightness != android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE) {
                lp.screenBrightness = android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                act.window.attributes = lp
            }
        }
    }

    val wallpaperOption = remember(settings.wallpaperId) { WallpaperOption.fromId(settings.wallpaperId) }
    val wallpaperRes = remember(wallpaperOption) { wallpaperDrawableFor(wallpaperOption) }
    val accentPreset = remember(settings.accentId) { AccentPreset.fromId(settings.accentId) }
    val iconSize = remember(settings.iconSizeId) { DesktopIconSize.fromId(settings.iconSizeId) }

    val windowsOnDesktop = remember(uiState.windows, uiState.currentDesktopId) {
        uiState.windows
            .filter { it.desktopId == uiState.currentDesktopId }
            .sortedBy { it.zIndex }
    }

    val pinnedTaskbarWebApps = remember(installedWebApps) {
        installedWebApps.filter { it.pinnedToTaskbar }
    }

    val pinnedTaskbarAndroidApps = remember(androidApps, settings.pinnedTaskbarAndroidPackages) {
        val byPkg = androidApps.associateBy { it.packageName }
        settings.pinnedTaskbarAndroidPackages.mapNotNull { byPkg[it] }
    }

    val currentDesktopNumber = remember(uiState.desktops, uiState.currentDesktopId) {
        (uiState.desktops.indexOfFirst { it.id == uiState.currentDesktopId } + 1).coerceAtLeast(1)
    }

    val anyFlyoutOpen = uiState.isStartMenuOpen || uiState.isTaskViewOpen ||
        uiState.isQuickSettingsOpen || uiState.isNotificationCenterOpen ||
        uiState.isClipboardOpen || uiState.isPowerModalOpen

    var taskbarRevealed by remember { mutableStateOf(false) }
    LaunchedEffect(taskbarRevealed, settings.autoHideTaskbar, anyFlyoutOpen) {
        if (settings.autoHideTaskbar && taskbarRevealed && !anyFlyoutOpen) {
            delay(4500L)
            taskbarRevealed = false
        }
    }
    val showTaskbar = !settings.autoHideTaskbar || taskbarRevealed || anyFlyoutOpen

    // Always intercept Back on a HOME launcher so pressing Back on an empty desktop
    // never finishes the Activity and causes a system blackout.
    BackHandler(enabled = true) {
        when {
            uiState.isLockScreenVisible -> Unit
            uiState.isScreensaverActive -> viewModel.registerUserActivity()
            anyFlyoutOpen || uiState.isRunDialogOpen || uiState.isAltTabOpen -> viewModel.closeAllFlyouts()
            else -> uiState.activeWindowId?.let { activeId ->
                if (windowsOnDesktop.any { it.id == activeId && !it.isMinimized }) {
                    viewModel.minimizeWindow(activeId)
                }
            }
        }
    }

    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, settings.uiScalePercent) {
        val factor = (settings.uiScalePercent.coerceIn(80, 150)) / 100f
        Density(density = baseDensity.density * factor, fontScale = baseDensity.fontScale)
    }

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        BansifyComputerTheme(
            darkTheme = settings.darkTheme,
            accentPreset = accentPreset
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .padding(settings.overscanPaddingDp.dp)
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val ev = awaitPointerEvent(PointerEventPass.Initial)
                                // Only reset idle timer on deliberate press/move/scroll and NEVER steal wake
                                // handling from OledAmbientScreensaver (prevents instant wake on Sleep click).
                                if (!viewModel.uiState.value.isScreensaverActive &&
                                    (ev.type == androidx.compose.ui.input.pointer.PointerEventType.Press ||
                                        ev.type == androidx.compose.ui.input.pointer.PointerEventType.Move ||
                                        ev.type == androidx.compose.ui.input.pointer.PointerEventType.Scroll)
                                ) {
                                    viewModel.registerUserActivity()
                                }
                            }
                        }
                    }
                    .testTag("bansify_desktop_root")
            ) {
                // 1. Wallpaper Background (single RGB_565 screen-sized decoded bitmap)
                val wallpaperBitmap = rememberScreenWallpaperBitmap(wallpaperRes)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF171717))
                ) {
                    if (wallpaperBitmap != null) {
                        Image(
                            bitmap = wallpaperBitmap,
                            contentDescription = "Desktop Wallpaper",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // 2. Main Desktop Workspace + Auto-Hideable Bottom Taskbar
                Column(modifier = Modifier.fillMaxSize()) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .statusBarsPadding()
                    ) {
                        val workspaceW = maxWidth
                        val workspaceH = maxHeight
                        val maxFlyoutH = (workspaceH - 24.dp).coerceAtLeast(240.dp)

                        // Draggable Desktop Icons + Marquee Blue Selection Box
                        DesktopIconsLayer(
                            installedWebApps = installedWebApps,
                            pinnedAndroidApps = pinnedAndroidApps,
                            allAndroidApps = androidApps,
                            savedPositions = iconPositions,
                            showIcons = settings.showDesktopIcons,
                            showWidgets = settings.showDesktopWidgets,
                            iconSize = iconSize,
                            iconSizeDp = settings.desktopIconSizeDp,
                            gridSpacingDp = settings.desktopGridSpacingDp,
                            alignIconsToGrid = settings.alignIconsToGrid,
                            lockDesktopIcons = settings.lockDesktopIcons,
                            singleClickToOpen = settings.singleClickDesktop,
                            pinnedTaskbarSystemKinds = settings.pinnedTaskbarSystemKinds,
                            pinnedTaskbarAndroidPackages = settings.pinnedTaskbarAndroidPackages,
                            hiddenDesktopIconIds = settings.hiddenDesktopIconIds,
                            customShortcuts = settings.customShortcuts,
                            onOpenSystemApp = { viewModel.openApp(it) },
                            onOpenWebApp = { viewModel.openWebApp(it) },
                            onLaunchAndroidApp = { pkg -> viewModel.androidAppsProvider.launchApp(pkg) },
                            onOpenAndroidAppInfo = { pkg -> viewModel.androidAppsProvider.openAppInfo(pkg) },
                            onTogglePinSystemToTaskbar = { kind, label -> viewModel.toggleSystemAppTaskbarPin(kind, label) },
                            onTogglePinWebApp = { viewModel.toggleWebAppTaskbarPin(it) },
                            onTogglePinAndroidToTaskbar = { pkg, label -> viewModel.toggleAndroidAppTaskbarPin(pkg, label) },
                            onAssignShortcut = { binding -> viewModel.setCustomShortcut(binding) },
                            onHideDesktopIcon = { id, label -> viewModel.hideDesktopIcon(id, label) },
                            onRestoreHiddenIcons = { viewModel.restoreHiddenDesktopIcons() },
                            onUninstallWebApp = { viewModel.uninstallWebApp(it.id, it.name) },
                            onSaveIconPosition = { id, x, y -> viewModel.saveDesktopIconPosition(id, x, y) },
                            onAutoArrangeIcons = { viewModel.autoArrangeDesktopIcons() },
                            onToggleAlignToGrid = { viewModel.toggleAlignIconsToGrid() },
                            onToggleLockIcons = { viewModel.toggleLockDesktopIcons() },
                            onToggleShowIcons = { viewModel.toggleShowDesktopIcons() },
                            onToggleShowWidgets = { viewModel.toggleShowDesktopWidgets() },
                            onAddStickyNote = { viewModel.addStickyNote() },
                            onOpenRunDialog = { viewModel.toggleRunDialog() },
                            onOpenClipboard = { viewModel.toggleClipboardHistory() },
                            onSetIconSize = { viewModel.setDesktopIconSize(it) },
                            onCreateNewFolder = {
                                scope.launch {
                                    val name = "Folder_${System.currentTimeMillis() % 1000}"
                                    viewModel.fileSystemManager.createFolder("Desktop", name)
                                    viewModel.showToast("Created C:\\Desktop\\$name")
                                    viewModel.openApp(AppKind.FILE_EXPLORER, initialPath = "Desktop")
                                }
                            },
                            onCreateNewNote = {
                                viewModel.openApp(AppKind.NOTEPAD, forceNew = true)
                            },
                            onRefreshDesktop = {
                                viewModel.refreshAndroidApps()
                                viewModel.showToast("Desktop refreshed")
                            },
                            onDesktopBlankTap = { viewModel.closeAllFlyouts() }
                        )

                        // Floating Desktop Widgets (Left Study Table + To-Do Column & Right Clock/Alarm/System/Sticky Notes)
                        if (settings.showDesktopWidgets) {
                            DesktopWidgetsLayer(
                                telemetry = telemetry,
                                stickyNotes = stickyNotes,
                                deletedStickyNotes = deletedStickyNotes,
                                scheduleRows = scheduleRows,
                                todoItems = todoItems,
                                settings = settings,
                                workspaceWidthDp = workspaceW,
                                workspaceHeightDp = workspaceH,
                                onSetAlarm = { t, l, e -> viewModel.setDesktopAlarm(t, l, e) },
                                onToggleAlarm = { viewModel.toggleDesktopAlarm() },
                                onClearAlarm = { viewModel.clearDesktopAlarm() },
                                onTestAlarm = { lbl -> viewModel.testDesktopAlarm(lbl) },
                                onAddStickyNote = { viewModel.addStickyNote() },
                                onUpdateStickyNote = { viewModel.updateStickyNote(it) },
                                onDeleteStickyNote = { viewModel.deleteStickyNote(it) },
                                onRestoreDeletedStickyNote = { viewModel.restoreDeletedStickyNote(it) },
                                onPermanentlyDeleteTrashedNote = { viewModel.permanentlyDeleteTrashedNote(it) },
                                onClearDeletedStickyNotes = { viewModel.clearDeletedStickyNotes() },
                                onAddScheduleRow = { c1, c2, colorHex -> viewModel.addScheduleRow(c1, c2, colorHex) },
                                onUpdateScheduleRow = { viewModel.updateScheduleRow(it) },
                                onDeleteScheduleRow = { viewModel.deleteScheduleRow(it) },
                                onClearScheduleRows = { viewModel.clearScheduleRows() },
                                onUpdateTableMeta = { t, c1, c2 -> viewModel.updateDesktopTableMeta(t, c1, c2) },
                                onSetTableWidthDp = { viewModel.setDesktopTableWidthDp(it) },
                                onSetTableHeightDp = { viewModel.setDesktopTableHeightDp(it) },
                                onSetTableCol1WeightPercent = { viewModel.setDesktopTableCol1WeightPercent(it) },
                                onToggleShowTable = { viewModel.toggleShowDesktopTable() },
                                onAddTodoItem = { viewModel.addTodoItem(it) },
                                onToggleTodoItem = { id, done -> viewModel.toggleTodoItem(id, done) },
                                onDeleteTodoItem = { viewModel.deleteTodoItem(it) },
                                onClearCompletedTodos = { viewModel.clearCompletedTodos() },
                                onToggleShowTodo = { viewModel.toggleShowDesktopTodo() }
                            )
                        }

                        // Aero Snap Translucent Frosted Ghost Preview Overlay (behind dragged window)
                        AeroSnapGhostOverlay(
                            snapPreview = uiState.aeroSnapPreview,
                            desktopWidthDp = workspaceW,
                            desktopHeightDp = workspaceH
                        )

                        // Floating Multi-Window Layer (8-Direction Resize + Aero Snap + Focus Hierarchy)
                        windowsOnDesktop
                            .filterNot { it.isMinimized }
                            .forEach { win ->
                                key(win.id) {
                                    val webAppController = if (win.kind == AppKind.WEB_APP) {
                                        remember(win.id) {
                                            WebAppTitleBarController(
                                                initialUrl = win.webAppUrl ?: "https://www.google.com",
                                                initialDesktopMode = win.desktopUserAgent,
                                                onOpenInBrowser = { url -> viewModel.openUrlInBrowser(url) }
                                            )
                                        }
                                    } else {
                                        null
                                    }

                                    DesktopWindowFrame(
                                        window = win,
                                        isActive = uiState.activeWindowId == win.id,
                                        acrylicEnabled = settings.acrylicDepthEnabled,
                                        desktopWidthDp = workspaceW,
                                        desktopHeightDp = workspaceH,
                                        onFocus = { viewModel.focusWindow(win.id) },
                                        onMinimize = { viewModel.minimizeWindow(win.id) },
                                        onToggleMaximize = { viewModel.toggleMaximizeWindow(win.id) },
                                        onSnap = { viewModel.snapWindow(win.id, it) },
                                        onClose = { viewModel.closeWindow(win.id) },
                                        onDrag = { dx, dy ->
                                            viewModel.moveWindow(win.id, dx, dy, workspaceW.value, workspaceH.value)
                                        },
                                        onDragSnapPreview = { candidate ->
                                            viewModel.updateWindowDragPreview(win.id, candidate)
                                        },
                                        onDragSnapCommit = {
                                            viewModel.commitWindowDragSnap(win.id)
                                        },
                                        onResizeEdges = { dL, dT, dR, dB ->
                                            viewModel.resizeWindowEdges(
                                                win.id, dL, dT, dR, dB, workspaceW.value, workspaceH.value
                                            )
                                        },
                                        titleBarActions = webAppController?.let { ctrl ->
                                            {
                                                WebAppTitleBarActions(
                                                    controller = ctrl,
                                                    accentColor = Color(win.webAppAccentHex)
                                                )
                                            }
                                        }
                                    ) {
                                        WindowAppRouter(
                                            window = win,
                                            webAppController = webAppController,
                                            viewModel = viewModel,
                                            installedWebApps = installedWebApps,
                                            bookmarks = bookmarks,
                                            browserHistory = browserHistory,
                                            downloads = downloads,
                                            androidApps = androidApps,
                                            pinnedAndroidApps = pinnedAndroidApps,
                                            settings = settings,
                                            telemetry = telemetry,
                                            ramHistory = uiState.ramHistory,
                                            allWindows = uiState.windows,
                                            pendingBrowserUrl = uiState.pendingBrowserUrl
                                        )
                                    }
                                }
                            }

                        // Windows 11 Top-Center Snap Drop Bar (slides down while dragging a window)
                        TopSnapDropBar(
                            visible = uiState.draggingWindowId != null && workspaceW >= 600.dp,
                            activeSnap = uiState.aeroSnapPreview,
                            modifier = Modifier.align(Alignment.TopCenter)
                        )

                        // Start Menu Flyout
                        androidx.compose.animation.AnimatedVisibility(
                            visible = uiState.isStartMenuOpen,
                            enter = fadeIn() + slideInVertically { it / 6 },
                            exit = fadeOut() + slideOutVertically { it / 6 },
                            modifier = Modifier
                                .align(if (settings.centerTaskbar && workspaceW >= 640.dp) Alignment.BottomCenter else Alignment.BottomStart)
                                .padding(12.dp)
                        ) {
                            StartMenuOverlay(
                                userName = settings.userName,
                                computerName = settings.computerName,
                                installedWebApps = installedWebApps,
                                androidApps = androidApps,
                                pinnedAndroidApps = pinnedAndroidApps,
                                onOpenSystemApp = { viewModel.openApp(it) },
                                onOpenWebApp = { viewModel.openWebApp(it) },
                                onLaunchAndroidApp = { pkg ->
                                    viewModel.closeAllFlyouts()
                                    viewModel.androidAppsProvider.launchApp(pkg)
                                },
                                onTogglePinAndroidApp = { viewModel.togglePinAndroidAppToDesktop(it) },
                                onApplyPreset = { viewModel.applyWorkspacePreset(it) },
                                onOpenRunDialog = { viewModel.toggleRunDialog() },
                                onSearchWeb = { query -> viewModel.openUrlInBrowser(query) },
                                onLock = { viewModel.lockDesktop() },
                                onStartScreensaver = { viewModel.startScreensaverNow() },
                                onRestartDesktop = { viewModel.restartDesktopSession() },
                                onOpenPowerModal = { viewModel.togglePowerModal() },
                                onOpenAndroidSettings = { viewModel.androidAppsProvider.openAndroidSystemSettings() },
                                modifier = Modifier.heightIn(max = maxFlyoutH)
                            )
                        }

                        // Quick Settings Flyout
                        androidx.compose.animation.AnimatedVisibility(
                            visible = uiState.isQuickSettingsOpen,
                            enter = fadeIn() + slideInVertically { it / 6 },
                            exit = fadeOut() + slideOutVertically { it / 6 },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                        ) {
                            QuickSettingsFlyout(
                                settings = settings,
                                telemetry = telemetry,
                                connectivityController = viewModel.connectivityController,
                                onToggleTheme = { viewModel.toggleDarkTheme() },
                                onToggleNightLight = { viewModel.toggleNightLight() },
                                onToggleCenterTaskbar = { viewModel.toggleCenterTaskbar() },
                                onToggleAutoHideTaskbar = { viewModel.toggleAutoHideTaskbar() },
                                onToggleDesktopWidgets = { viewModel.toggleShowDesktopWidgets() },
                                onToggleAdBlocker = { viewModel.toggleAdBlocker() },
                                onSetVolume = { viewModel.setVolumePercent(it) },
                                onSetBrightness = { viewModel.setBrightnessPercent(it, commitNow = false) },
                                onCommitBrightness = { viewModel.setBrightnessPercent(it, commitNow = true) },
                                brightnessPercent = liveBrightnessPercent,
                                onOpenWriteSettings = { viewModel.openWriteSettingsPermission() },
                                onOpenSettings = { viewModel.openApp(AppKind.SETTINGS) },
                                onOpenAndroidSettings = { viewModel.androidAppsProvider.openAndroidSystemSettings() },
                                modifier = Modifier.heightIn(max = maxFlyoutH)
                            )
                        }

                        // Calendar & Notifications Flyout
                        androidx.compose.animation.AnimatedVisibility(
                            visible = uiState.isNotificationCenterOpen,
                            enter = fadeIn() + slideInVertically { it / 6 },
                            exit = fadeOut() + slideOutVertically { it / 6 },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                        ) {
                            NotificationCalendarFlyout(
                                notifications = uiState.notifications,
                                onDismissNotification = { viewModel.dismissNotification(it) },
                                onClearAll = { viewModel.clearNotifications() },
                                modifier = Modifier.heightIn(max = maxFlyoutH)
                            )
                        }

                        // Clipboard History Flyout (Win + V)
                        androidx.compose.animation.AnimatedVisibility(
                            visible = uiState.isClipboardOpen,
                            enter = fadeIn() + slideInVertically { it / 6 },
                            exit = fadeOut() + slideOutVertically { it / 6 },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                        ) {
                            ClipboardHistoryFlyout(
                                entries = clipboardHistory,
                                onCopyBack = { viewModel.copyToClipboard(it) },
                                onTogglePin = { viewModel.togglePinClipboard(it) },
                                onDelete = { viewModel.deleteClipboardEntry(it) },
                                onClearUnpinned = { viewModel.clearClipboardHistory() },
                                onDismiss = { viewModel.closeAllFlyouts() },
                                modifier = Modifier.heightIn(max = maxFlyoutH)
                            )
                        }

                        // Classic Windows Run Dialog (Win + R)
                        androidx.compose.animation.AnimatedVisibility(
                            visible = uiState.isRunDialogOpen,
                            enter = fadeIn() + slideInVertically { it / 8 },
                            exit = fadeOut() + slideOutVertically { it / 8 },
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(18.dp)
                        ) {
                            WindowsRunDialog(
                                onRun = { viewModel.executeRunCommand(it) },
                                onDismiss = { viewModel.closeAllFlyouts() }
                            )
                        }

                        // Visual Alt+Tab Switcher Overlay
                        androidx.compose.animation.AnimatedVisibility(
                            visible = uiState.isAltTabOpen && windowsOnDesktop.isNotEmpty(),
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            AltTabSwitcherOverlay(
                                windows = windowsOnDesktop.sortedByDescending { it.zIndex },
                                selectedWindowId = uiState.altTabSelectedWindowId,
                                onSelectWindow = { viewModel.focusWindow(it) },
                                onDismiss = { viewModel.closeAllFlyouts() }
                            )
                        }

                        // Task View & Virtual Desktops Overlay
                        androidx.compose.animation.AnimatedVisibility(
                            visible = uiState.isTaskViewOpen,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            TaskViewOverlay(
                                desktops = uiState.desktops,
                                currentDesktopId = uiState.currentDesktopId,
                                allWindows = uiState.windows,
                                onSelectWindow = { viewModel.focusWindow(it) },
                                onCloseWindow = { viewModel.closeWindow(it) },
                                onMoveWindowToDesktop = { wId, dId -> viewModel.moveWindowToDesktop(wId, dId) },
                                onSwitchDesktop = { viewModel.switchDesktop(it) },
                                onAddDesktop = { viewModel.addVirtualDesktop() },
                                onRemoveDesktop = { viewModel.removeVirtualDesktop(it) },
                                onDismiss = { viewModel.closeAllFlyouts() }
                            )
                        }

                        // Windows 11 Floating Bottom-Center Volume OSD Pill
                        androidx.compose.animation.AnimatedVisibility(
                            visible = uiState.volumeOsdVisible,
                            enter = fadeIn() + slideInVertically { it / 3 },
                            exit = fadeOut() + slideOutVertically { it / 3 },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 18.dp)
                        ) {
                            WindowsVolumeOsd(
                                volumePercent = telemetry.volumePercent,
                                acrylicEnabled = settings.acrylicDepthEnabled
                            )
                        }

                        // Windows Toast Notification Pill
                        androidx.compose.animation.AnimatedVisibility(
                            visible = uiState.toastBanner != null,
                            enter = fadeIn() + slideInVertically { -it },
                            exit = fadeOut() + slideOutVertically { -it },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(14.dp)
                        ) {
                            uiState.toastBanner?.let { msg ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                                    modifier = Modifier
                                        .shadow(14.dp, RoundedCornerShape(12.dp))
                                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = msg,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        // Auto-Hide Taskbar Edge Hover Trigger Strip
                        if (settings.autoHideTaskbar && !showTaskbar) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .then(rememberHoverTrigger { taskbarRevealed = true })
                                    .clickable { taskbarRevealed = true }
                                    .testTag("taskbar_autohide_trigger"),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(bottom = 2.dp)
                                        .width(96.dp)
                                        .height(3.dp)
                                        .background(Color.White.copy(alpha = 0.45f), RoundedCornerShape(2.dp))
                                )
                            }
                        }
                    }

                    // Bottom Windows 11 Taskbar (Aero Peek, Widgets Pill, Tray Chevron, Tooltips, Auto-Hide)
                    AnimatedVisibility(
                        visible = showTaskbar,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut()
                    ) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (settings.autoHideTaskbar) rememberHoverTrigger { taskbarRevealed = true }
                                    else Modifier
                                )
                        ) {
                            WindowsTaskbar(
                                windowsOnDesktop = windowsOnDesktop,
                                activeWindowId = uiState.activeWindowId,
                                pinnedWebApps = pinnedTaskbarWebApps,
                                pinnedAndroidApps = pinnedTaskbarAndroidApps,
                                currentDesktopNumber = currentDesktopNumber,
                                totalDesktops = uiState.desktops.size,
                                settings = settings,
                                isStartOpen = uiState.isStartMenuOpen,
                                isTaskViewOpen = uiState.isTaskViewOpen,
                                isQuickSettingsOpen = uiState.isQuickSettingsOpen,
                                isNotificationOpen = uiState.isNotificationCenterOpen,
                                isClipboardOpen = uiState.isClipboardOpen,
                                unreadNotifications = uiState.notifications.size,
                                telemetry = telemetry,
                                compactWidth = maxWidth < 600.dp,
                                onStartClick = { viewModel.toggleStartMenu(focusSearch = false) },
                                onSearchClick = { viewModel.toggleStartMenu(focusSearch = true) },
                                onTaskViewClick = { viewModel.toggleTaskView() },
                                onWidgetsPillClick = { viewModel.toggleShowDesktopWidgets() },
                                onOpenSystemApp = { viewModel.openApp(it) },
                                onOpenWebApp = { viewModel.openWebApp(it) },
                                onLaunchAndroidApp = { pkg -> viewModel.androidAppsProvider.launchApp(pkg) },
                                onUnpinSystemApp = { kind, label -> viewModel.toggleSystemAppTaskbarPin(kind, label) },
                                onUnpinWebApp = { viewModel.toggleWebAppTaskbarPin(it) },
                                onUnpinAndroidApp = { pkg, label -> viewModel.toggleAndroidAppTaskbarPin(pkg, label) },
                                onWindowClick = { viewModel.toggleTaskbarWindow(it) },
                                onSnapWindow = { id, snap -> viewModel.snapWindow(id, snap) },
                                onCloseWindow = { viewModel.closeWindow(it) },
                                onClipboardClick = { viewModel.toggleClipboardHistory() },
                                onQuickSettingsClick = { viewModel.toggleQuickSettings() },
                                onNotificationClick = { viewModel.toggleNotificationCenter() },
                                onShowDesktopClick = { viewModel.toggleShowDesktopOrLastApp() },
                                lastExternalAppLabel = lastExternalAppLabel
                            )
                        }
                    }
                }

                // 3. Night Light Warm Screen Tint Filter (non-blocking)
                if (settings.nightLight) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x28FF9800))
                    )
                }

                // 3b. Single Smooth HDMI TV-Safe Launcher Brightness Dimmer (100% = zero dimming, full native brightness)
                if (liveBrightnessPercent < 100) {
                    val dimAlpha = (((100 - liveBrightnessPercent) / 85f) * 0.76f).coerceIn(0f, 0.76f)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = dimAlpha))
                    )
                }

                // 3c. Working Desktop Alarm Ringing Modal Overlay
                val ringingTitle = uiState.ringingAlarmTitle
                if (ringingTitle != null) {
                    RingingAlarmOverlay(
                        alarmTitle = ringingTitle,
                        alarmTime = uiState.ringingAlarmTime ?: settings.desktopAlarmTime,
                        onSnooze = { viewModel.snoozeRingingAlarm(5) },
                        onDismiss = { viewModel.dismissRingingAlarm() }
                    )
                }

                // 4. OLED-Safe Ambient TV Screensaver
                AnimatedVisibility(
                    visible = uiState.isScreensaverActive,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    OledAmbientScreensaver(
                        computerName = settings.computerName,
                        onWake = { viewModel.registerUserActivity(forceWake = true) }
                    )
                }

                // 5. Windows 11 Sign-In & Lock Screen Overlay
                AnimatedVisibility(
                    visible = uiState.isLockScreenVisible,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    WindowsLockScreen(
                        wallpaperRes = wallpaperRes,
                        userName = settings.userName,
                        computerName = settings.computerName,
                        networkLabel = telemetry.networkLabel,
                        hasPin = settings.lockPinHash.isNotBlank(),
                        acrylicEnabled = settings.acrylicDepthEnabled,
                        onVerifyPin = { viewModel.verifyLockPin(it) },
                        onUnlock = { viewModel.unlockDesktop() },
                        onOpenPowerModal = { viewModel.togglePowerModal() }
                    )
                }

                // 6. Translucent Windows 11 Power / Sleep / Lock / Restart Overlay
                AnimatedVisibility(
                    visible = uiState.isPowerModalOpen,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    WindowsPowerModal(
                        computerName = settings.computerName,
                        acrylicEnabled = settings.acrylicDepthEnabled,
                        onSleepScreensaver = { viewModel.startScreensaverNow() },
                        onLock = { viewModel.lockDesktop() },
                        onRestartDesktop = { viewModel.restartDesktopSession() },
                        onDismiss = { viewModel.closeAllFlyouts() }
                    )
                }
            }
        }
    }
}

@Composable
internal fun WindowAppRouter(
    window: DesktopWindow,
    webAppController: WebAppTitleBarController?,
    viewModel: DesktopViewModel,
    installedWebApps: List<com.bansify.computer.data.local.InstalledWebAppEntity>,
    bookmarks: List<com.bansify.computer.data.local.BookmarkEntity>,
    browserHistory: List<com.bansify.computer.data.local.BrowserHistoryEntity>,
    downloads: List<com.bansify.computer.data.local.DownloadRecordEntity>,
    androidApps: List<com.bansify.computer.model.InstalledAndroidApp>,
    pinnedAndroidApps: List<com.bansify.computer.data.local.PinnedAndroidAppEntity>,
    settings: com.bansify.computer.model.DesktopSettings,
    telemetry: com.bansify.computer.model.SystemTelemetry,
    ramHistory: List<Float>,
    allWindows: List<DesktopWindow>,
    pendingBrowserUrl: String?
) {
    when (window.kind) {
        AppKind.BANSIFY_STORE -> BansifyStoreApp(
            installedWebApps = installedWebApps,
            onInstallStoreApp = { app, pin -> viewModel.installStoreApp(app, pin) },
            onOpenWebApp = { viewModel.openWebApp(it) },
            onUninstallWebApp = { id, name -> viewModel.uninstallWebApp(id, name) },
            onTogglePinTaskbar = { viewModel.toggleWebAppTaskbarPin(it) }
        )

        AppKind.BANSIFY_BROWSER -> BansifyBrowserApp(
            pendingUrl = pendingBrowserUrl,
            onConsumePendingUrl = { viewModel.consumePendingBrowserUrl() },
            adBlockerEnabled = settings.adBlockerEnabled,
            onToggleAdBlocker = { viewModel.toggleAdBlocker() },
            bookmarks = bookmarks,
            history = browserHistory,
            downloads = downloads,
            installedWebApps = installedWebApps,
            onToggleBookmark = { t, u, f -> viewModel.toggleBookmark(t, u, f) },
            onRecordHistory = { t, u, f -> viewModel.recordBrowserHistory(t, u, f) },
            onClearHistory = { viewModel.clearBrowserHistory() },
            onStartDownload = { url, disp, mime -> viewModel.startBrowserDownload(url, disp, mime) },
            onClearDownloads = { viewModel.clearDownloadsHistory() },
            onOpenDownloadsFolder = { viewModel.openApp(AppKind.FILE_EXPLORER, initialPath = "Downloads") },
            onOpenDownloadedFile = { relPath -> viewModel.openFileSmartly(relPath) },
            onInstallWebApp = { name, url, icon, pinD, pinT, desktopUa ->
                viewModel.installCustomWebApp(name, url, icon, pinD, pinT, desktopUa)
            },
            onOpenWebApp = { viewModel.openWebApp(it) },
            onWindowFocusRequest = { viewModel.focusWindow(window.id) }
        )

        AppKind.WEB_APP -> {
            val ctrl = webAppController ?: remember(window.id) {
                WebAppTitleBarController(
                    initialUrl = window.webAppUrl ?: "https://www.google.com",
                    initialDesktopMode = window.desktopUserAgent,
                    onOpenInBrowser = { url -> viewModel.openUrlInBrowser(url) }
                )
            }
            WebAppWindowContent(
                appName = window.title.substringBefore(" — "),
                controller = ctrl,
                accentHex = window.webAppAccentHex,
                onTitleChanged = { newTitle -> viewModel.updateWindowTitle(window.id, newTitle) },
                onWindowFocusRequest = { viewModel.focusWindow(window.id) }
            )
        }

        AppKind.FILE_EXPLORER, AppKind.RECYCLE_BIN -> FileExplorerApp(
            fileSystemManager = viewModel.fileSystemManager,
            initialPath = window.initialPath,
            onOpenTextFile = { relPath -> viewModel.openFileSmartly(relPath) },
            onToast = { viewModel.showToast(it) }
        )

        AppKind.MEDIA_VIEWER -> MediaViewerApp(
            fileSystemManager = viewModel.fileSystemManager,
            initialFilePath = window.initialFilePath,
            onEditInNotepad = { relPath ->
                viewModel.openApp(AppKind.NOTEPAD, initialFilePath = relPath, forceNew = true)
            },
            onTitleChanged = { viewModel.updateWindowTitle(window.id, it) }
        )

        AppKind.NOTEPAD -> NotepadApp(
            fileSystemManager = viewModel.fileSystemManager,
            initialFilePath = window.initialFilePath,
            onTitleChanged = { viewModel.updateWindowTitle(window.id, it) },
            onToast = { viewModel.showToast(it) }
        )

        AppKind.CALCULATOR -> CalculatorApp()

        AppKind.TERMINAL -> TerminalApp(
            fileSystemManager = viewModel.fileSystemManager,
            userName = settings.userName,
            computerName = settings.computerName,
            telemetry = telemetry,
            onOpenApp = { viewModel.openApp(it) },
            onCloseSelf = { viewModel.closeWindow(window.id) }
        )

        AppKind.TASK_MANAGER -> TaskManagerApp(
            windows = allWindows,
            telemetry = telemetry,
            ramHistory = ramHistory,
            onFocusWindow = { viewModel.focusWindow(it) },
            onEndTask = { viewModel.closeWindow(it) }
        )

        AppKind.SETTINGS -> SettingsApp(
            settings = settings,
            telemetry = telemetry,
            installedWebApps = installedWebApps,
            androidApps = androidApps,
            onToggleTheme = { viewModel.toggleDarkTheme() },
            onSelectWallpaper = { viewModel.setWallpaper(it) },
            onSelectAccent = { viewModel.setAccent(it) },
            onToggleCenterTaskbar = { viewModel.toggleCenterTaskbar() },
            onToggleAutoHideTaskbar = { viewModel.toggleAutoHideTaskbar() },
            onToggleSingleClick = { viewModel.toggleSingleClickDesktop() },
            onToggleShowDesktopIcons = { viewModel.toggleShowDesktopIcons() },
            onToggleShowDesktopWidgets = { viewModel.toggleShowDesktopWidgets() },
            onSelectIconSize = { viewModel.setDesktopIconSize(it) },
            onSetDesktopIconSizeDp = { viewModel.setDesktopIconSizeDp(it) },
            onSetDesktopGridSpacingDp = { viewModel.setDesktopGridSpacingDp(it) },
            onSetTaskbarHeightDp = { viewModel.setTaskbarHeightDp(it) },
            onSetWidgetScalePercent = { viewModel.setWidgetScalePercent(it) },
            onToggleShowDesktopTable = { viewModel.toggleShowDesktopTable() },
            onToggleShowDesktopTodo = { viewModel.toggleShowDesktopTodo() },
            onUpdateDesktopTableMeta = { t, c1, c2 -> viewModel.updateDesktopTableMeta(t, c1, c2) },
            onSetDesktopTableWidthDp = { viewModel.setDesktopTableWidthDp(it) },
            onSetDesktopTableHeightDp = { viewModel.setDesktopTableHeightDp(it) },
            onSetDesktopTableCol1WeightPercent = { viewModel.setDesktopTableCol1WeightPercent(it) },
            onSetDesktopTodoHeightDp = { viewModel.setDesktopTodoHeightDp(it) },
            onToggleAlignIconsToGrid = { viewModel.toggleAlignIconsToGrid() },
            onToggleLockDesktopIcons = { viewModel.toggleLockDesktopIcons() },
            onRestoreHiddenIcons = { viewModel.restoreHiddenDesktopIcons() },
            onToggleNightLight = { viewModel.toggleNightLight() },
            onSetOverscanPadding = { viewModel.setOverscanPadding(it) },
            onSetUiScalePercent = { viewModel.setUiScalePercent(it) },
            onSetScreensaverMinutes = { viewModel.setScreensaverMinutes(it) },
            onPreviewScreensaver = { viewModel.startScreensaverNow() },
            onToggleAdBlocker = { viewModel.toggleAdBlocker() },
            onToggleSoundEffects = { viewModel.toggleSoundEffects() },
            onToggleAcrylicDepth = { viewModel.toggleAcrylicDepth() },
            onSetLockPin = { viewModel.setLockPin(it) },
            onClearLockPin = { viewModel.clearLockPin() },
            onToggleStartupApp = { viewModel.toggleStartupApp(it) },
            onApplyPreset = { viewModel.applyWorkspacePreset(it) },
            onSaveProfile = { u, c ->
                viewModel.updateProfileNames(u, c)
                viewModel.showToast("Profile updated")
            },
            onUninstallWebApp = { id, name -> viewModel.uninstallWebApp(id, name) },
            onSetCustomShortcut = { viewModel.setCustomShortcut(it) },
            onClearCustomShortcut = { viewModel.clearCustomShortcut(it) },
            onToggleOverlayTaskbarInApps = { viewModel.toggleOverlayTaskbarInApps() },
            onSelectOverlayTaskbarHideMode = { viewModel.setOverlayTaskbarHideMode(it) },
            onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings() },
            onOpenOverlaySettings = { viewModel.openOverlayPermissionSettings() },
            onOpenAllFilesSettings = { viewModel.openAllFilesAccessSettings() },
            onOpenWriteSettings = { viewModel.openWriteSettingsPermission() },
            onOpenHomeLauncherSettings = { viewModel.androidAppsProvider.openAndroidHomeSettings() },
            onOpenAndroidSettings = { viewModel.androidAppsProvider.openAndroidSystemSettings() }
        )

        AppKind.ANDROID_APPS -> AndroidAppsWindow(
            androidApps = androidApps,
            pinnedAndroidApps = pinnedAndroidApps,
            onLaunchApp = { pkg -> viewModel.androidAppsProvider.launchApp(pkg) },
            onTogglePinToDesktop = { viewModel.togglePinAndroidAppToDesktop(it) },
            onRefresh = {
                viewModel.refreshAndroidApps()
                viewModel.showToast("Refreshed installed apps")
            }
        )
    }
}
