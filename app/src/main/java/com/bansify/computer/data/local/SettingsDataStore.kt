package com.bansify.computer.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bansify.computer.model.CustomShortcutBinding
import com.bansify.computer.model.DEFAULT_PINNED_TASKBAR_SYSTEM_KINDS
import com.bansify.computer.model.DesktopIconSize
import com.bansify.computer.model.DesktopSettings
import com.bansify.computer.model.OverlayTaskbarHideMode
import com.bansify.computer.model.ShortcutTargetType
import com.bansify.computer.model.WallpaperOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bansifySettingsStore: DataStore<Preferences> by preferencesDataStore(
    name = "bansify_desktop_settings"
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val WALLPAPER_ID = stringPreferencesKey("wallpaper_id")
        val ACCENT_ID = stringPreferencesKey("accent_id")
        val CENTER_TASKBAR = booleanPreferencesKey("center_taskbar")
        val AUTO_HIDE_TASKBAR = booleanPreferencesKey("auto_hide_taskbar")
        val SINGLE_CLICK_DESKTOP = booleanPreferencesKey("single_click_desktop")
        val SHOW_DESKTOP_ICONS = booleanPreferencesKey("show_desktop_icons")
        val SHOW_DESKTOP_WIDGETS = booleanPreferencesKey("show_desktop_widgets")
        val SHOW_DESKTOP_TABLE = booleanPreferencesKey("show_desktop_table")
        val SHOW_DESKTOP_TODO = booleanPreferencesKey("show_desktop_todo")
        val DESKTOP_TABLE_TITLE = stringPreferencesKey("desktop_table_title")
        val DESKTOP_TABLE_COL1_HEADER = stringPreferencesKey("desktop_table_col1_header")
        val DESKTOP_TABLE_COL2_HEADER = stringPreferencesKey("desktop_table_col2_header")
        val DESKTOP_TABLE_WIDTH_DP = intPreferencesKey("desktop_table_width_dp")
        val DESKTOP_TABLE_HEIGHT_DP = intPreferencesKey("desktop_table_height_dp")
        val DESKTOP_TABLE_COL1_WEIGHT = intPreferencesKey("desktop_table_col1_weight")
        val DESKTOP_TODO_HEIGHT_DP = intPreferencesKey("desktop_todo_height_dp")
        val ICON_SIZE_ID = stringPreferencesKey("icon_size_id")
        val DESKTOP_ICON_SIZE_DP = intPreferencesKey("desktop_icon_size_dp")
        val DESKTOP_GRID_SPACING_DP = intPreferencesKey("desktop_grid_spacing_dp")
        val TASKBAR_HEIGHT_DP = intPreferencesKey("taskbar_height_dp")
        val WIDGET_SCALE_PERCENT = intPreferencesKey("widget_scale_percent")
        val ALIGN_ICONS_TO_GRID = booleanPreferencesKey("align_icons_to_grid")
        val LOCK_DESKTOP_ICONS = booleanPreferencesKey("lock_desktop_icons")
        val PINNED_TASKBAR_SYSTEM_KINDS = stringSetPreferencesKey("pinned_taskbar_system_kinds")
        val PINNED_TASKBAR_ANDROID_PACKAGES = stringSetPreferencesKey("pinned_taskbar_android_packages")
        val HIDDEN_DESKTOP_ICON_IDS = stringSetPreferencesKey("hidden_desktop_icon_ids")
        val DESKTOP_ALARM_TIME = stringPreferencesKey("desktop_alarm_time")
        val DESKTOP_ALARM_LABEL = stringPreferencesKey("desktop_alarm_label")
        val DESKTOP_ALARM_ENABLED = booleanPreferencesKey("desktop_alarm_enabled")
        val NIGHT_LIGHT = booleanPreferencesKey("night_light")
        val BRIGHTNESS_PERCENT = intPreferencesKey("brightness_percent")
        val OVERLAY_TASKBAR_IN_APPS = booleanPreferencesKey("overlay_taskbar_in_apps")
        val OVERLAY_AUTO_HIDE_TASKBAR = booleanPreferencesKey("overlay_auto_hide_taskbar")
        val OVERLAY_TASKBAR_HIDE_MODE = stringPreferencesKey("overlay_taskbar_hide_mode")
        val OVERSCAN_DP = intPreferencesKey("overscan_dp")
        val UI_SCALE_PERCENT = intPreferencesKey("ui_scale_percent")
        val SCREENSAVER_MINUTES = intPreferencesKey("screensaver_minutes")
        val AD_BLOCKER_ENABLED = booleanPreferencesKey("ad_blocker_enabled")
        val STARTUP_APP_IDS = stringSetPreferencesKey("startup_app_ids")
        val SOUND_EFFECTS = booleanPreferencesKey("sound_effects")
        val ACRYLIC_DEPTH = booleanPreferencesKey("acrylic_depth")
        val LOCK_PIN_HASH = stringPreferencesKey("lock_pin_hash")
        val USER_NAME = stringPreferencesKey("user_name")
        val COMPUTER_NAME = stringPreferencesKey("computer_name")
        val CUSTOM_SHORTCUTS = stringSetPreferencesKey("custom_shortcuts_v1")
    }

    private fun decodeShortcuts(rawSet: Set<String>?): List<CustomShortcutBinding> {
        if (rawSet.isNullOrEmpty()) return emptyList()
        return rawSet.mapNotNull { entry ->
            val parts = entry.split("|", limit = 4)
            if (parts.size < 4) return@mapNotNull null
            val keyCode = parts[0].toIntOrNull() ?: return@mapNotNull null
            val type = runCatching { ShortcutTargetType.valueOf(parts[1]) }.getOrNull() ?: return@mapNotNull null
            val targetId = parts[2]
            val label = parts[3]
            if (targetId.isBlank()) return@mapNotNull null
            CustomShortcutBinding(keyCode, type, targetId, label)
        }.sortedBy { it.keyCode }
    }

    private fun encodeShortcuts(bindings: List<CustomShortcutBinding>): Set<String> =
        bindings.associateBy { it.keyCode }.values.map { b ->
            val safeLabel = b.label.replace("|", " ").replace("\n", " ").trim()
            "${b.keyCode}|${b.targetType.name}|${b.targetId}|$safeLabel"
        }.toSet()

    private fun readSettings(prefs: Preferences): DesktopSettings {
        val iconSizeId = prefs[Keys.ICON_SIZE_ID] ?: DesktopIconSize.SMALL.id
        val fallbackIconDp = DesktopIconSize.fromId(iconSizeId).iconDp.toInt()
        val legacyOverlayAutoHide = prefs[Keys.OVERLAY_AUTO_HIDE_TASKBAR] ?: true
        val resolvedOverlayHideMode = OverlayTaskbarHideMode.fromId(
            prefs[Keys.OVERLAY_TASKBAR_HIDE_MODE]
                ?: if (legacyOverlayAutoHide) OverlayTaskbarHideMode.DELAY_2S.id else OverlayTaskbarHideMode.ALWAYS_VISIBLE.id
        )
        return DesktopSettings(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            wallpaperId = prefs[Keys.WALLPAPER_ID] ?: WallpaperOption.BLOOM_DARK.id,
            accentId = prefs[Keys.ACCENT_ID] ?: "sapphire",
            centerTaskbar = prefs[Keys.CENTER_TASKBAR] ?: true,
            autoHideTaskbar = prefs[Keys.AUTO_HIDE_TASKBAR] ?: false,
            singleClickDesktop = prefs[Keys.SINGLE_CLICK_DESKTOP] ?: true,
            showDesktopIcons = prefs[Keys.SHOW_DESKTOP_ICONS] ?: true,
            showDesktopWidgets = prefs[Keys.SHOW_DESKTOP_WIDGETS] ?: true,
            showDesktopTable = prefs[Keys.SHOW_DESKTOP_TABLE] ?: true,
            showDesktopTodo = prefs[Keys.SHOW_DESKTOP_TODO] ?: true,
            desktopTableTitle = prefs[Keys.DESKTOP_TABLE_TITLE]?.takeIf { it.isNotBlank() } ?: "Exam & Study Schedule",
            desktopTableCol1Header = prefs[Keys.DESKTOP_TABLE_COL1_HEADER]?.takeIf { it.isNotBlank() } ?: "Date",
            desktopTableCol2Header = prefs[Keys.DESKTOP_TABLE_COL2_HEADER]?.takeIf { it.isNotBlank() } ?: "Exam / Subject",
            desktopTableWidthDp = (prefs[Keys.DESKTOP_TABLE_WIDTH_DP] ?: 300).coerceIn(220, 520),
            desktopTableHeightDp = (prefs[Keys.DESKTOP_TABLE_HEIGHT_DP] ?: 220).coerceIn(140, 460),
            desktopTableCol1WeightPercent = (prefs[Keys.DESKTOP_TABLE_COL1_WEIGHT] ?: 36).coerceIn(25, 55),
            desktopTodoHeightDp = (prefs[Keys.DESKTOP_TODO_HEIGHT_DP] ?: 210).coerceIn(140, 420),
            iconSizeId = iconSizeId,
            desktopIconSizeDp = (prefs[Keys.DESKTOP_ICON_SIZE_DP] ?: fallbackIconDp).coerceIn(34, 84),
            desktopGridSpacingDp = (prefs[Keys.DESKTOP_GRID_SPACING_DP] ?: 6).coerceIn(2, 24),
            taskbarHeightDp = (prefs[Keys.TASKBAR_HEIGHT_DP] ?: 54).coerceIn(44, 68),
            widgetScalePercent = (prefs[Keys.WIDGET_SCALE_PERCENT] ?: 100).coerceIn(80, 130),
            alignIconsToGrid = prefs[Keys.ALIGN_ICONS_TO_GRID] ?: true,
            lockDesktopIcons = prefs[Keys.LOCK_DESKTOP_ICONS] ?: false,
            pinnedTaskbarSystemKinds = prefs[Keys.PINNED_TASKBAR_SYSTEM_KINDS] ?: DEFAULT_PINNED_TASKBAR_SYSTEM_KINDS,
            pinnedTaskbarAndroidPackages = prefs[Keys.PINNED_TASKBAR_ANDROID_PACKAGES] ?: emptySet(),
            hiddenDesktopIconIds = prefs[Keys.HIDDEN_DESKTOP_ICON_IDS] ?: emptySet(),
            desktopAlarmTime = prefs[Keys.DESKTOP_ALARM_TIME] ?: "",
            desktopAlarmLabel = prefs[Keys.DESKTOP_ALARM_LABEL] ?: "Desktop Alarm",
            desktopAlarmEnabled = prefs[Keys.DESKTOP_ALARM_ENABLED] ?: false,
            nightLight = prefs[Keys.NIGHT_LIGHT] ?: false,
            brightnessPercent = (prefs[Keys.BRIGHTNESS_PERCENT] ?: 100).coerceIn(15, 100),
            overlayTaskbarInAppsEnabled = prefs[Keys.OVERLAY_TASKBAR_IN_APPS] ?: true,
            overlayAutoHideTaskbar = resolvedOverlayHideMode != OverlayTaskbarHideMode.ALWAYS_VISIBLE,
            overlayTaskbarHideModeId = resolvedOverlayHideMode.id,
            overscanPaddingDp = prefs[Keys.OVERSCAN_DP] ?: 0,
            uiScalePercent = prefs[Keys.UI_SCALE_PERCENT] ?: 100,
            screensaverMinutes = prefs[Keys.SCREENSAVER_MINUTES] ?: 5,
            adBlockerEnabled = prefs[Keys.AD_BLOCKER_ENABLED] ?: true,
            startupAppIds = prefs[Keys.STARTUP_APP_IDS] ?: emptySet(),
            soundEffectsEnabled = prefs[Keys.SOUND_EFFECTS] ?: true,
            acrylicDepthEnabled = prefs[Keys.ACRYLIC_DEPTH] ?: true,
            lockPinHash = prefs[Keys.LOCK_PIN_HASH] ?: "",
            userName = prefs[Keys.USER_NAME] ?: "Bansify User",
            computerName = prefs[Keys.COMPUTER_NAME] ?: "BANSIFY-PC",
            customShortcuts = decodeShortcuts(prefs[Keys.CUSTOM_SHORTCUTS])
        )
    }

    val settingsFlow: Flow<DesktopSettings> = context.bansifySettingsStore.data.map(::readSettings)

    suspend fun updateSettings(transform: (DesktopSettings) -> DesktopSettings) {
        context.bansifySettingsStore.edit { prefs ->
            val updated = transform(readSettings(prefs))
            prefs[Keys.DARK_THEME] = updated.darkTheme
            prefs[Keys.WALLPAPER_ID] = updated.wallpaperId
            prefs[Keys.ACCENT_ID] = updated.accentId
            prefs[Keys.CENTER_TASKBAR] = updated.centerTaskbar
            prefs[Keys.AUTO_HIDE_TASKBAR] = updated.autoHideTaskbar
            prefs[Keys.SINGLE_CLICK_DESKTOP] = updated.singleClickDesktop
            prefs[Keys.SHOW_DESKTOP_ICONS] = updated.showDesktopIcons
            prefs[Keys.SHOW_DESKTOP_WIDGETS] = updated.showDesktopWidgets
            prefs[Keys.SHOW_DESKTOP_TABLE] = updated.showDesktopTable
            prefs[Keys.SHOW_DESKTOP_TODO] = updated.showDesktopTodo
            prefs[Keys.DESKTOP_TABLE_TITLE] = updated.desktopTableTitle.trim().ifBlank { "Exam & Study Schedule" }
            prefs[Keys.DESKTOP_TABLE_COL1_HEADER] = updated.desktopTableCol1Header.trim().ifBlank { "Date" }
            prefs[Keys.DESKTOP_TABLE_COL2_HEADER] = updated.desktopTableCol2Header.trim().ifBlank { "Exam / Subject" }
            prefs[Keys.DESKTOP_TABLE_WIDTH_DP] = updated.desktopTableWidthDp.coerceIn(220, 520)
            prefs[Keys.DESKTOP_TABLE_HEIGHT_DP] = updated.desktopTableHeightDp.coerceIn(140, 460)
            prefs[Keys.DESKTOP_TABLE_COL1_WEIGHT] = updated.desktopTableCol1WeightPercent.coerceIn(25, 55)
            prefs[Keys.DESKTOP_TODO_HEIGHT_DP] = updated.desktopTodoHeightDp.coerceIn(140, 420)
            prefs[Keys.ICON_SIZE_ID] = updated.iconSizeId
            prefs[Keys.DESKTOP_ICON_SIZE_DP] = updated.desktopIconSizeDp.coerceIn(34, 84)
            prefs[Keys.DESKTOP_GRID_SPACING_DP] = updated.desktopGridSpacingDp.coerceIn(2, 24)
            prefs[Keys.TASKBAR_HEIGHT_DP] = updated.taskbarHeightDp.coerceIn(44, 68)
            prefs[Keys.WIDGET_SCALE_PERCENT] = updated.widgetScalePercent.coerceIn(80, 130)
            prefs[Keys.ALIGN_ICONS_TO_GRID] = updated.alignIconsToGrid
            prefs[Keys.LOCK_DESKTOP_ICONS] = updated.lockDesktopIcons
            prefs[Keys.PINNED_TASKBAR_SYSTEM_KINDS] = updated.pinnedTaskbarSystemKinds
            prefs[Keys.PINNED_TASKBAR_ANDROID_PACKAGES] = updated.pinnedTaskbarAndroidPackages
            prefs[Keys.HIDDEN_DESKTOP_ICON_IDS] = updated.hiddenDesktopIconIds
            prefs[Keys.DESKTOP_ALARM_TIME] = updated.desktopAlarmTime
            prefs[Keys.DESKTOP_ALARM_LABEL] = updated.desktopAlarmLabel
            prefs[Keys.DESKTOP_ALARM_ENABLED] = updated.desktopAlarmEnabled
            prefs[Keys.NIGHT_LIGHT] = updated.nightLight
            prefs[Keys.BRIGHTNESS_PERCENT] = updated.brightnessPercent.coerceIn(15, 100)
            val resolvedHideMode = updated.overlayTaskbarHideMode
            prefs[Keys.OVERLAY_TASKBAR_IN_APPS] = updated.overlayTaskbarInAppsEnabled
            prefs[Keys.OVERLAY_AUTO_HIDE_TASKBAR] = resolvedHideMode != OverlayTaskbarHideMode.ALWAYS_VISIBLE
            prefs[Keys.OVERLAY_TASKBAR_HIDE_MODE] = resolvedHideMode.id
            prefs[Keys.OVERSCAN_DP] = updated.overscanPaddingDp.coerceIn(0, 48)
            prefs[Keys.UI_SCALE_PERCENT] = updated.uiScalePercent.coerceIn(80, 150)
            prefs[Keys.SCREENSAVER_MINUTES] = updated.screensaverMinutes.coerceIn(0, 30)
            prefs[Keys.AD_BLOCKER_ENABLED] = updated.adBlockerEnabled
            prefs[Keys.STARTUP_APP_IDS] = updated.startupAppIds
            prefs[Keys.SOUND_EFFECTS] = updated.soundEffectsEnabled
            prefs[Keys.ACRYLIC_DEPTH] = updated.acrylicDepthEnabled
            prefs[Keys.LOCK_PIN_HASH] = updated.lockPinHash
            prefs[Keys.USER_NAME] = updated.userName
            prefs[Keys.COMPUTER_NAME] = updated.computerName
            prefs[Keys.CUSTOM_SHORTCUTS] = encodeShortcuts(updated.customShortcuts)
        }
    }
}
