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
import com.bansify.computer.model.DesktopIconSize
import com.bansify.computer.model.DesktopSettings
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
        val ICON_SIZE_ID = stringPreferencesKey("icon_size_id")
        val NIGHT_LIGHT = booleanPreferencesKey("night_light")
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

    private fun readSettings(prefs: Preferences): DesktopSettings = DesktopSettings(
        darkTheme = prefs[Keys.DARK_THEME] ?: true,
        wallpaperId = prefs[Keys.WALLPAPER_ID] ?: WallpaperOption.BLOOM_DARK.id,
        accentId = prefs[Keys.ACCENT_ID] ?: "sapphire",
        centerTaskbar = prefs[Keys.CENTER_TASKBAR] ?: true,
        autoHideTaskbar = prefs[Keys.AUTO_HIDE_TASKBAR] ?: false,
        singleClickDesktop = prefs[Keys.SINGLE_CLICK_DESKTOP] ?: true,
        showDesktopIcons = prefs[Keys.SHOW_DESKTOP_ICONS] ?: true,
        showDesktopWidgets = prefs[Keys.SHOW_DESKTOP_WIDGETS] ?: true,
        iconSizeId = prefs[Keys.ICON_SIZE_ID] ?: DesktopIconSize.MEDIUM.id,
        nightLight = prefs[Keys.NIGHT_LIGHT] ?: false,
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
            prefs[Keys.ICON_SIZE_ID] = updated.iconSizeId
            prefs[Keys.NIGHT_LIGHT] = updated.nightLight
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
