package com.bansify.computer.ui.desktop

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bansify.computer.model.AppKind
import com.bansify.computer.service.LastAppTracker
import com.bansify.computer.ui.apps.WebAppTitleBarActions
import com.bansify.computer.ui.apps.WebAppTitleBarController
import com.bansify.computer.ui.theme.AccentPreset
import com.bansify.computer.ui.theme.BansifyComputerTheme
import com.bansify.computer.viewmodel.DesktopViewModel

/**
 * Shared themed host wrapper used by Global System Overlay Compose windows so the overlay
 * taskbar, flyouts, and floating built-in apps match Bansify Desktop's exact dark #212121
 * theme, accent color, and UI scale percentage pixel-for-pixel.
 */
@Composable
fun OverlayThemedHost(
    viewModel: DesktopViewModel,
    content: @Composable () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val accentPreset = remember(settings.accentId) { AccentPreset.fromId(settings.accentId) }
    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, settings.uiScalePercent) {
        val factor = settings.uiScalePercent.coerceIn(80, 150) / 100f
        Density(density = baseDensity.density * factor, fontScale = baseDensity.fontScale)
    }

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        BansifyComputerTheme(
            darkTheme = settings.darkTheme,
            accentPreset = accentPreset
        ) {
            content()
        }
    }
}

/**
 * Renders the EXACT same WindowsTaskbar composable inside the Global Overlay over other apps.
 * Opening any built-in app or Web App here launches it directly as a floating overlay window
 * on top of the active Android app (without leaving that app).
 */
@Composable
fun OverlayExactTaskbarContent(
    viewModel: DesktopViewModel,
    onGoHome: () -> Unit,
    onCollapseOverlayTaskbar: () -> Unit,
    onPopupInteractionChanged: (Boolean) -> Unit = {}
) {
    OverlayThemedHost(viewModel = viewModel) {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        val installedWebApps by viewModel.installedWebApps.collectAsStateWithLifecycle()
        val androidApps by viewModel.androidApps.collectAsStateWithLifecycle()
        val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
        val lastExternalAppLabel by LastAppTracker.lastExternalLabel.collectAsStateWithLifecycle()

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

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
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
                onTaskViewClick = {
                    onCollapseOverlayTaskbar()
                    onGoHome()
                    viewModel.toggleTaskView()
                },
                onWidgetsPillClick = { viewModel.toggleShowDesktopWidgets() },
                onOpenSystemApp = { kind -> viewModel.openApp(kind) },
                onOpenWebApp = { app -> viewModel.openWebApp(app) },
                onLaunchAndroidApp = { pkg ->
                    onCollapseOverlayTaskbar()
                    viewModel.androidAppsProvider.launchApp(pkg)
                },
                onUnpinSystemApp = { kind, label -> viewModel.toggleSystemAppTaskbarPin(kind, label) },
                onUnpinWebApp = { app -> viewModel.toggleWebAppTaskbarPin(app) },
                onUnpinAndroidApp = { pkg, label -> viewModel.toggleAndroidAppTaskbarPin(pkg, label) },
                onWindowClick = { winId -> viewModel.toggleTaskbarWindow(winId) },
                onSnapWindow = { id, snap -> viewModel.snapWindow(id, snap) },
                onCloseWindow = { id -> viewModel.closeWindow(id) },
                onClipboardClick = { viewModel.toggleClipboardHistory() },
                onQuickSettingsClick = { viewModel.toggleQuickSettings() },
                onNotificationClick = { viewModel.toggleNotificationCenter() },
                onShowDesktopClick = {
                    onCollapseOverlayTaskbar()
                    onGoHome()
                },
                lastExternalAppLabel = lastExternalAppLabel,
                onPopupInteractionChanged = onPopupInteractionChanged
            )
        }
    }
}

/**
 * Renders the exact Start Menu, Quick Settings, Notification Center, Clipboard History,
 * or Run Dialog directly above the overlay taskbar on top of any Android app.
 */
@Composable
fun OverlayFlyoutContent(
    viewModel: DesktopViewModel,
    onGoHome: () -> Unit,
    onDismiss: () -> Unit
) {
    OverlayThemedHost(viewModel = viewModel) {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        val installedWebApps by viewModel.installedWebApps.collectAsStateWithLifecycle()
        val androidApps by viewModel.androidApps.collectAsStateWithLifecycle()
        val pinnedAndroidApps by viewModel.pinnedAndroidApps.collectAsStateWithLifecycle()
        val clipboardHistory by viewModel.clipboardHistory.collectAsStateWithLifecycle()
        val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
        val liveBrightnessPercent by viewModel.liveBrightnessPercent.collectAsStateWithLifecycle()

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            val maxFlyoutH = (maxHeight - 24.dp).coerceAtLeast(240.dp)

            if (uiState.isStartMenuOpen) {
                Box(
                    modifier = Modifier
                        .align(if (settings.centerTaskbar && maxWidth >= 640.dp) Alignment.BottomCenter else Alignment.BottomStart)
                        .padding(12.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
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
                        onLock = {
                            onDismiss()
                            onGoHome()
                            viewModel.lockDesktop()
                        },
                        onStartScreensaver = {
                            onDismiss()
                            onGoHome()
                            viewModel.startScreensaverNow()
                        },
                        onRestartDesktop = { viewModel.restartDesktopSession() },
                        onOpenPowerModal = {
                            onDismiss()
                            onGoHome()
                            viewModel.togglePowerModal()
                        },
                        onOpenAndroidSettings = {
                            onDismiss()
                            viewModel.androidAppsProvider.openAndroidSystemSettings()
                        },
                        modifier = Modifier.heightIn(max = maxFlyoutH)
                    )
                }
            } else if (uiState.isQuickSettingsOpen) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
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
                        onOpenWriteSettings = {
                            onDismiss()
                            viewModel.openWriteSettingsPermission()
                        },
                        onOpenSettings = { viewModel.openApp(AppKind.SETTINGS) },
                        onOpenAndroidSettings = {
                            onDismiss()
                            viewModel.androidAppsProvider.openAndroidSystemSettings()
                        },
                        modifier = Modifier.heightIn(max = maxFlyoutH)
                    )
                }
            } else if (uiState.isNotificationCenterOpen) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    NotificationCalendarFlyout(
                        notifications = uiState.notifications,
                        onDismissNotification = { viewModel.dismissNotification(it) },
                        onClearAll = { viewModel.clearNotifications() },
                        modifier = Modifier.heightIn(max = maxFlyoutH)
                    )
                }
            } else if (uiState.isClipboardOpen) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    ClipboardHistoryFlyout(
                        entries = clipboardHistory,
                        onCopyBack = { viewModel.copyToClipboard(it) },
                        onTogglePin = { viewModel.togglePinClipboard(it) },
                        onDelete = { viewModel.deleteClipboardEntry(it) },
                        onClearUnpinned = { viewModel.clearClipboardHistory() },
                        onDismiss = onDismiss,
                        modifier = Modifier.heightIn(max = maxFlyoutH)
                    )
                }
            } else if (uiState.isRunDialogOpen) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    WindowsRunDialog(
                        onRun = { viewModel.executeRunCommand(it) },
                        onDismiss = onDismiss
                    )
                }
            }
        }
    }
}

/**
 * Renders an individual floating Bansify built-in app or Web App window directly over any
 * running Android app using the EXACT same DesktopWindowFrame and WindowAppRouter.
 */
@Composable
fun OverlayFloatingAppWindowContent(
    viewModel: DesktopViewModel,
    windowId: String,
    workspaceWidthDp: Dp,
    workspaceHeightDp: Dp,
    onRequestWindowFocus: () -> Unit
) {
    OverlayThemedHost(viewModel = viewModel) {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val settings by viewModel.settings.collectAsStateWithLifecycle()
        val installedWebApps by viewModel.installedWebApps.collectAsStateWithLifecycle()
        val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
        val browserHistory by viewModel.browserHistory.collectAsStateWithLifecycle()
        val downloads by viewModel.downloads.collectAsStateWithLifecycle()
        val androidApps by viewModel.androidApps.collectAsStateWithLifecycle()
        val pinnedAndroidApps by viewModel.pinnedAndroidApps.collectAsStateWithLifecycle()
        val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()

        val win = uiState.windows.firstOrNull { it.id == windowId } ?: return@OverlayThemedHost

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
            desktopWidthDp = workspaceWidthDp,
            desktopHeightDp = workspaceHeightDp,
            onFocus = {
                onRequestWindowFocus()
                viewModel.focusWindow(win.id)
            },
            onMinimize = { viewModel.minimizeWindow(win.id) },
            onToggleMaximize = { viewModel.toggleMaximizeWindow(win.id) },
            onSnap = { viewModel.snapWindow(win.id, it) },
            onClose = { viewModel.closeWindow(win.id) },
            onDrag = { dx, dy ->
                viewModel.moveWindow(win.id, dx, dy, workspaceWidthDp.value, workspaceHeightDp.value)
            },
            onDragSnapPreview = { /* Snap via titlebar button or double-click in overlay mode */ },
            onDragSnapCommit = {},
            onResizeEdges = { dL, dT, dR, dB ->
                viewModel.resizeWindowEdges(
                    win.id, dL, dT, dR, dB, workspaceWidthDp.value, workspaceHeightDp.value
                )
            },
            titleBarActions = webAppController?.let { ctrl ->
                {
                    WebAppTitleBarActions(
                        controller = ctrl,
                        accentColor = Color(win.webAppAccentHex)
                    )
                }
            },
            fillHostContainer = true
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
