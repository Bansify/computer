package com.bansify.computer.model

enum class AppKind {
    BANSIFY_STORE,
    BANSIFY_BROWSER,
    FILE_EXPLORER,
    NOTEPAD,
    CALCULATOR,
    TERMINAL,
    SETTINGS,
    TASK_MANAGER,
    ANDROID_APPS,
    RECYCLE_BIN,
    MEDIA_VIEWER,
    WEB_APP
}

enum class WindowSnapState {
    NORMAL,
    MAXIMIZED,
    SNAP_LEFT,
    SNAP_RIGHT,
    SNAP_TOP_LEFT,
    SNAP_TOP_RIGHT,
    SNAP_BOTTOM_LEFT,
    SNAP_BOTTOM_RIGHT,
    SNAP_LEFT_THIRD,
    SNAP_CENTER_THIRD,
    SNAP_RIGHT_THIRD
}

enum class WorkspacePreset(val id: String, val label: String, val subtitle: String) {
    WORK("work", "Work Mode", "Browser Left + Notepad Right"),
    CINEMA("cinema", "TV Cinema Mode", "Bansify Store Fullscreen + Auto-Hide Taskbar"),
    DEVELOPER("developer", "Power / Dev Mode", "3-Pane Explorer, Terminal & Task Manager"),
    MULTITASK("multitask", "4-Corner TV Grid", "Browser, Store, Explorer & Terminal")
}

data class DesktopWindow(
    val id: String,
    val title: String,
    val kind: AppKind,
    val desktopId: Int,
    val xDp: Float = 64f,
    val yDp: Float = 36f,
    val widthDp: Float = 820f,
    val heightDp: Float = 520f,
    val isMinimized: Boolean = false,
    val snapState: WindowSnapState = WindowSnapState.NORMAL,
    val zIndex: Int = 1,
    val webAppId: String? = null,
    val webAppUrl: String? = null,
    val webAppIconUrl: String? = null,
    val webAppAccentHex: Long = 0xFF3898FF,
    val initialPath: String? = null,
    val initialFilePath: String? = null,
    val desktopUserAgent: Boolean = true,
    val showOverExternalApps: Boolean = false
)

data class VirtualDesktop(
    val id: Int,
    val name: String
)

data class StoreCatalogApp(
    val id: String,
    val name: String,
    val url: String,
    val iconUrl: String,
    val category: String,
    val developer: String,
    val rating: Float,
    val downloadsLabel: String,
    val tagline: String,
    val description: String,
    val accentHex: Long,
    val features: List<String>,
    val isFeatured: Boolean = false,
    val desktopUserAgent: Boolean = true
)

data class InstalledAndroidApp(
    val packageName: String,
    val label: String,
    val isTvApp: Boolean
)

data class SystemNotification(
    val id: String,
    val title: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val source: String = "Bansify System"
)

data class BrowserTab(
    val id: String,
    val title: String = "New Tab",
    val url: String = "",
    val faviconUrl: String? = null,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val desktopMode: Boolean = true,
    val isIncognito: Boolean = false,
    val blockedAdsCount: Int = 0
)

enum class WallpaperOption(val id: String, val label: String) {
    BLOOM_DARK("bloom_dark", "Bansify Bloom Dark"),
    BLOOM_LIGHT("bloom_light", "Bansify Bloom Light"),
    HORIZON("horizon", "Alpine Horizon");

    companion object {
        fun fromId(id: String): WallpaperOption = entries.firstOrNull { it.id == id } ?: BLOOM_DARK
    }
}

enum class DesktopIconSize(val id: String, val label: String, val boxDp: Float, val iconDp: Float) {
    SMALL("small", "Small icons", 82f, 46f),
    MEDIUM("medium", "Medium icons", 96f, 58f),
    LARGE("large", "Large icons", 112f, 70f);

    companion object {
        fun fromId(id: String): DesktopIconSize = entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

enum class ShortcutTargetType {
    SYSTEM,
    WEB_APP,
    ANDROID_APP
}

data class CustomShortcutBinding(
    val keyCode: Int,
    val targetType: ShortcutTargetType,
    val targetId: String,
    val label: String
)

val ASSIGNABLE_FUNCTION_KEYS: List<Pair<Int, String>> = listOf(
    android.view.KeyEvent.KEYCODE_F2 to "F2",
    android.view.KeyEvent.KEYCODE_F3 to "F3",
    android.view.KeyEvent.KEYCODE_F4 to "F4",
    android.view.KeyEvent.KEYCODE_F5 to "F5",
    android.view.KeyEvent.KEYCODE_F6 to "F6",
    android.view.KeyEvent.KEYCODE_F7 to "F7",
    android.view.KeyEvent.KEYCODE_F8 to "F8",
    android.view.KeyEvent.KEYCODE_F9 to "F9",
    android.view.KeyEvent.KEYCODE_F10 to "F10",
    android.view.KeyEvent.KEYCODE_F11 to "F11",
    android.view.KeyEvent.KEYCODE_F12 to "F12"
)

fun shortcutKeyLabel(keyCode: Int): String =
    ASSIGNABLE_FUNCTION_KEYS.firstOrNull { it.first == keyCode }?.second ?: "Key $keyCode"

val DEFAULT_PINNED_TASKBAR_SYSTEM_KINDS: Set<String> = setOf(
    AppKind.FILE_EXPLORER.name,
    AppKind.BANSIFY_BROWSER.name,
    AppKind.BANSIFY_STORE.name,
    AppKind.TERMINAL.name,
    AppKind.SETTINGS.name
)

enum class OverlayTaskbarHideMode(
    val id: String,
    val label: String,
    val badge: String,
    val subtitle: String
) {
    INSTANT(
        id = "instant",
        label = "Instant Hide (On Mouse Leave)",
        badge = "Instant",
        subtitle = "Hides immediately as soon as the mouse leaves the taskbar area."
    ),
    DELAY_2S(
        id = "delay_2s",
        label = "2-Second Hold Auto-Hide",
        badge = "2s Hold",
        subtitle = "Stays visible for 2 seconds after the mouse leaves, then collapses to the bottom pill."
    ),
    ALWAYS_VISIBLE(
        id = "always_visible",
        label = "Always Visible (Docked)",
        badge = "Always On",
        subtitle = "Keeps the full taskbar visible at the bottom over other Android apps."
    );

    companion object {
        fun fromId(id: String?): OverlayTaskbarHideMode =
            entries.firstOrNull { it.id == id } ?: DELAY_2S
    }
}

data class DesktopSettings(
    val darkTheme: Boolean = true,
    val wallpaperId: String = WallpaperOption.BLOOM_DARK.id,
    val accentId: String = "sapphire",
    val centerTaskbar: Boolean = true,
    val autoHideTaskbar: Boolean = false,
    val singleClickDesktop: Boolean = true,
    val showDesktopIcons: Boolean = true,
    val showDesktopWidgets: Boolean = true,
    val showDesktopTable: Boolean = true,
    val showDesktopTodo: Boolean = true,
    val desktopTableTitle: String = "Exam & Study Schedule",
    val desktopTableCol1Header: String = "Date",
    val desktopTableCol2Header: String = "Exam / Subject",
    val desktopTableWidthDp: Int = 300,
    val desktopTableHeightDp: Int = 220,
    val desktopTableCol1WeightPercent: Int = 36,
    val desktopTodoHeightDp: Int = 210,
    val iconSizeId: String = DesktopIconSize.SMALL.id,
    val desktopIconSizeDp: Int = 46,
    val desktopGridSpacingDp: Int = 6,
    val taskbarHeightDp: Int = 54,
    val widgetScalePercent: Int = 100,
    val alignIconsToGrid: Boolean = true,
    val lockDesktopIcons: Boolean = false,
    val pinnedTaskbarSystemKinds: Set<String> = DEFAULT_PINNED_TASKBAR_SYSTEM_KINDS,
    val pinnedTaskbarAndroidPackages: Set<String> = emptySet(),
    val hiddenDesktopIconIds: Set<String> = emptySet(),
    val desktopAlarmTime: String = "",
    val desktopAlarmLabel: String = "Desktop Alarm",
    val desktopAlarmEnabled: Boolean = false,
    val nightLight: Boolean = false,
    val brightnessPercent: Int = 100,
    val overlayTaskbarInAppsEnabled: Boolean = true,
    val overlayAutoHideTaskbar: Boolean = true,
    val overlayTaskbarHideModeId: String = OverlayTaskbarHideMode.DELAY_2S.id,
    val overscanPaddingDp: Int = 0,
    val uiScalePercent: Int = 100,
    val screensaverMinutes: Int = 5, // 0 = Off
    val adBlockerEnabled: Boolean = true,
    val startupAppIds: Set<String> = emptySet(),
    val soundEffectsEnabled: Boolean = true,
    val acrylicDepthEnabled: Boolean = true,
    val lockPinHash: String = "",
    val userName: String = "Bansify User",
    val computerName: String = "BANSIFY-PC",
    val customShortcuts: List<CustomShortcutBinding> = emptyList()
) {
    val overlayTaskbarHideMode: OverlayTaskbarHideMode
        get() = OverlayTaskbarHideMode.fromId(overlayTaskbarHideModeId)
}

data class SystemTelemetry(
    val ramUsedMb: Long = 0,
    val ramTotalMb: Long = 4096,
    val ramPercent: Int = 0,
    val storageUsedGb: Float = 0f,
    val storageTotalGb: Float = 64f,
    val cpuCores: Int = Runtime.getRuntime().availableProcessors(),
    val batteryPercent: Int = 100,
    val isCharging: Boolean = true,
    val isWifiConnected: Boolean = true,
    val networkLabel: String = "Connected",
    val wifiSsid: String = "",
    val wifiSignalLevel: Int = 0,
    val isBluetoothEnabled: Boolean = false,
    val connectedBluetoothCount: Int = 0,
    val volumePercent: Int = 60,
    val brightnessPercent: Int = 100
)
