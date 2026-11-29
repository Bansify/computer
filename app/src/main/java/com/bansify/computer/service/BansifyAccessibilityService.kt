package com.bansify.computer.service

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.text.TextUtils
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.bansify.computer.MainActivity
import com.bansify.computer.data.local.SettingsDataStore
import com.bansify.computer.data.repository.AndroidAppsProvider
import com.bansify.computer.model.CustomShortcutBinding
import com.bansify.computer.model.ShortcutTargetType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

/**
 * Global AccessibilityService for Android TV & Set-Top Boxes:
 * 1. Global F1 (Fixed): instantly returns to Bansify Home Desktop from inside any app.
 * 2. Reliable hardware keyboard Volume Up/Down/Mute adjustment.
 * 3. Launches user-assigned custom F2–F12 app shortcuts globally from inside any app.
 * 4. Tracks foreground external apps for the bottom-right Home <-> Last App switcher and
 *    manages the lightweight 2-second auto-hide global overlay taskbar inside other apps.
 */
class BansifyAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var shortcutMap: Map<Int, CustomShortcutBinding> = emptyMap()

    private var overlayManager: GlobalOverlayTaskbarManager? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        isServiceRunning = true
        activeInstance = this

        val mgr = GlobalOverlayTaskbarManager(
            context = applicationContext,
            onGoHome = { goHomeImmediately() }
        )
        overlayManager = mgr
        mgr.setExternalAppActive(!launcherInForeground)

        val store = SettingsDataStore(applicationContext)
        serviceScope.launch {
            store.settingsFlow.collect { settings ->
                shortcutMap = settings.customShortcuts.associateBy { it.keyCode }
                mgr.updateSettings(settings)
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg.isBlank()) return

        // Ignore SystemUI panels, transient dialogs, and on-screen keyboards
        if (pkg == "com.android.systemui" ||
            pkg == "android" ||
            pkg.contains("inputmethod", ignoreCase = true) ||
            pkg.contains("keyboard", ignoreCase = true)
        ) {
            return
        }

        if (pkg == applicationContext.packageName) {
            launcherInForeground = true
            overlayManager?.setExternalAppActive(false)
        } else {
            launcherInForeground = false
            LastAppTracker.recordForegroundPackage(applicationContext, pkg)
            overlayManager?.setExternalAppActive(true)
        }
    }

    override fun onInterrupt() {
        // Nothing to interrupt.
    }

    override fun onDestroy() {
        isServiceRunning = false
        if (activeInstance === this) activeInstance = null
        overlayManager?.destroy()
        overlayManager = null
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode

        // 1. Hardware Keyboard Volume Keys (TV / Set-Top Box reliable adjustment)
        if (code == KeyEvent.KEYCODE_VOLUME_UP ||
            code == KeyEvent.KEYCODE_VOLUME_DOWN ||
            code == KeyEvent.KEYCODE_VOLUME_MUTE
        ) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                adjustTvVolume(applicationContext, code)
                _volumeKeyEvents.tryEmit(System.currentTimeMillis())
            }
            return true
        }

        val hasModifiers = event.isAltPressed || event.isCtrlPressed || event.isMetaPressed || event.isShiftPressed

        // 2. Global F1 (Fixed System Key): Instantly return to Bansify Home Desktop from any app
        if (!hasModifiers && code == KeyEvent.KEYCODE_F1) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                goHomeImmediately()
            }
            return true
        }

        // 3. Global Custom Function-Key Shortcuts (F2–F12, unmodified so Alt+F4 still closes windows)
        if (!hasModifiers && code in KeyEvent.KEYCODE_F2..KeyEvent.KEYCODE_F12) {
            val binding = shortcutMap[code]
            if (binding != null) {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    launchShortcutGlobally(binding)
                }
                return true
            }
        }

        return super.onKeyEvent(event)
    }

    private fun goHomeImmediately() {
        runCatching { performGlobalAction(GLOBAL_ACTION_HOME) }
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            )
            putExtra(EXTRA_GO_HOME, true)
        }
        runCatching { startActivity(intent) }
    }

    private fun launchShortcutGlobally(binding: CustomShortcutBinding) {
        when (binding.targetType) {
            ShortcutTargetType.ANDROID_APP -> {
                AndroidAppsProvider(applicationContext).launchApp(binding.targetId)
            }
            ShortcutTargetType.SYSTEM,
            ShortcutTargetType.WEB_APP -> {
                val intent = Intent(applicationContext, MainActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                    )
                    putExtra(EXTRA_SHORTCUT_TYPE, binding.targetType.name)
                    putExtra(EXTRA_SHORTCUT_TARGET, binding.targetId)
                }
                runCatching { startActivity(intent) }
            }
        }
    }

    companion object {
        const val EXTRA_SHORTCUT_TYPE = "com.bansify.computer.EXTRA_SHORTCUT_TYPE"
        const val EXTRA_SHORTCUT_TARGET = "com.bansify.computer.EXTRA_SHORTCUT_TARGET"
        const val EXTRA_GO_HOME = "com.bansify.computer.EXTRA_GO_HOME"
        const val EXTRA_OPEN_START_MENU = "com.bansify.computer.EXTRA_OPEN_START_MENU"
        const val EXTRA_OPEN_START_SEARCH = "com.bansify.computer.EXTRA_OPEN_START_SEARCH"
        const val EXTRA_OPEN_QUICK_SETTINGS = "com.bansify.computer.EXTRA_OPEN_QUICK_SETTINGS"

        @Volatile
        var isServiceRunning: Boolean = false
            private set

        @Volatile
        private var launcherInForeground: Boolean = true

        @Volatile
        private var activeInstance: BansifyAccessibilityService? = null

        private val _volumeKeyEvents = MutableSharedFlow<Long>(extraBufferCapacity = 8)
        val volumeKeyEvents: SharedFlow<Long> = _volumeKeyEvents.asSharedFlow()

        fun setLauncherInForeground(inForeground: Boolean) {
            launcherInForeground = inForeground
            activeInstance?.overlayManager?.setExternalAppActive(!inForeground)
        }

        fun updateOverlayBrightness(percent: Int) {
            activeInstance?.overlayManager?.updateBrightness(percent)
        }

        /**
         * Adjusts TV / Set-Top Box media volume reliably using AudioManager.
         * Returns the new volume percentage (0..100), or null if audio service unavailable.
         */
        fun adjustTvVolume(context: Context, keyCode: Int): Int? {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return null
            val direction = when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> AudioManager.ADJUST_RAISE
                KeyEvent.KEYCODE_VOLUME_DOWN -> AudioManager.ADJUST_LOWER
                KeyEvent.KEYCODE_VOLUME_MUTE -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        AudioManager.ADJUST_TOGGLE_MUTE
                    } else {
                        AudioManager.ADJUST_LOWER
                    }
                }
                else -> return null
            }

            runCatching {
                audio.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    direction,
                    AudioManager.FLAG_SHOW_UI or AudioManager.FLAG_PLAY_SOUND
                )
            }.onFailure {
                runCatching {
                    audio.adjustSuggestedStreamVolume(
                        direction,
                        AudioManager.STREAM_MUSIC,
                        AudioManager.FLAG_SHOW_UI
                    )
                }
            }

            if (audio.isVolumeFixed) {
                runCatching {
                    audio.adjustSuggestedStreamVolume(
                        direction,
                        AudioManager.USE_DEFAULT_STREAM_TYPE,
                        AudioManager.FLAG_SHOW_UI
                    )
                }
            }

            return runCatching {
                val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                val curVol = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                val muted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                    audio.isStreamMute(AudioManager.STREAM_MUSIC)
                if (muted) 0 else ((curVol * 100) / maxVol).coerceIn(0, 100)
            }.getOrNull()
        }

        fun isAccessibilityServiceEnabled(context: Context): Boolean {
            if (isServiceRunning) return true
            return runCatching {
                val expected = ComponentName(context, BansifyAccessibilityService::class.java)
                val enabledServices = Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                ) ?: return false
                val splitter = TextUtils.SimpleStringSplitter(':')
                splitter.setString(enabledServices)
                while (splitter.hasNext()) {
                    val component = ComponentName.unflattenFromString(splitter.next())
                    if (component == expected) return true
                }
                false
            }.getOrDefault(false)
        }

        fun openAccessibilitySettings(context: Context): Boolean {
            val intents = listOf(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
                Intent(Settings.ACTION_SETTINGS)
            )
            for (intent in intents) {
                val ok = runCatching {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    true
                }.getOrDefault(false)
                if (ok) return true
            }
            return false
        }
    }
}
