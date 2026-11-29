package com.bansify.computer.model

import android.graphics.drawable.Drawable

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
    val desktopUserAgent: Boolean = true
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
    val icon: Drawable?,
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
    SMALL("small", "Small icons", 76f, 34f),
    MEDIUM("medium", "Medium icons", 90f, 42f),
    LARGE("large", "Large icons", 106f, 52f);

    companion object {
        fun fromId(id: String): DesktopIconSize = entries.firstOrNull { it.id == id } ?: MEDIUM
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
    val iconSizeId: String = DesktopIconSize.MEDIUM.id,
    val nightLight: Boolean = false,
    val overscanPaddingDp: Int = 0,
    val uiScalePercent: Int = 100,
    val screensaverMinutes: Int = 5, // 0 = Off
    val adBlockerEnabled: Boolean = true,
    val startupAppIds: Set<String> = emptySet(),
    val soundEffectsEnabled: Boolean = true,
    val acrylicDepthEnabled: Boolean = true,
    val lockPinHash: String = "",
    val userName: String = "Bansify User",
    val computerName: String = "BANSIFY-PC"
)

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
    val volumePercent: Int = 60
)
