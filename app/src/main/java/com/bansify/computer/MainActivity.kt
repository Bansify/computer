package com.bansify.computer

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.bansify.computer.model.WindowSnapState
import com.bansify.computer.service.BansifyAccessibilityService
import com.bansify.computer.ui.desktop.BansifyDesktopScreen
import com.bansify.computer.viewmodel.DesktopViewModel

class MainActivity : ComponentActivity() {

    private val desktopViewModel: DesktopViewModel
        get() = (application as BansifyApplication).sharedDesktopViewModel
    private var metaKeyPressed = false
    private var metaChordUsed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingShortcutIntent(intent)
        setContent {
            BansifyDesktopScreen(viewModel = desktopViewModel)
        }
    }

    override fun onStart() {
        super.onStart()
        desktopViewModel.setForegroundActive(true)
        BansifyAccessibilityService.setLauncherInForeground(true)
        com.bansify.computer.service.FallbackOverlayHost.onLauncherForegroundChanged(applicationContext, inForeground = true)
    }

    override fun onStop() {
        desktopViewModel.setForegroundActive(false)
        BansifyAccessibilityService.setLauncherInForeground(false)
        com.bansify.computer.service.FallbackOverlayHost.onLauncherForegroundChanged(applicationContext, inForeground = false)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (!handleIncomingShortcutIntent(intent)) {
            desktopViewModel.onHomeButtonPressed()
        }
    }

    private fun handleIncomingShortcutIntent(intent: Intent?): Boolean {
        if (intent == null) return false
        if (intent.getBooleanExtra(BansifyAccessibilityService.EXTRA_GO_HOME, false)) {
            intent.removeExtra(BansifyAccessibilityService.EXTRA_GO_HOME)
            desktopViewModel.goToCleanHomeDesktop()
            return true
        }
        if (intent.getBooleanExtra(BansifyAccessibilityService.EXTRA_OPEN_START_SEARCH, false)) {
            intent.removeExtra(BansifyAccessibilityService.EXTRA_OPEN_START_SEARCH)
            desktopViewModel.openStartMenuDirect(focusSearch = true)
            return true
        }
        if (intent.getBooleanExtra(BansifyAccessibilityService.EXTRA_OPEN_START_MENU, false)) {
            intent.removeExtra(BansifyAccessibilityService.EXTRA_OPEN_START_MENU)
            desktopViewModel.openStartMenuDirect(focusSearch = false)
            return true
        }
        if (intent.getBooleanExtra(BansifyAccessibilityService.EXTRA_OPEN_QUICK_SETTINGS, false)) {
            intent.removeExtra(BansifyAccessibilityService.EXTRA_OPEN_QUICK_SETTINGS)
            desktopViewModel.openQuickSettingsDirect()
            return true
        }
        val type = intent.getStringExtra(BansifyAccessibilityService.EXTRA_SHORTCUT_TYPE)
        val target = intent.getStringExtra(BansifyAccessibilityService.EXTRA_SHORTCUT_TARGET)
        if (!type.isNullOrBlank() && !target.isNullOrBlank()) {
            intent.removeExtra(BansifyAccessibilityService.EXTRA_SHORTCUT_TYPE)
            intent.removeExtra(BansifyAccessibilityService.EXTRA_SHORTCUT_TARGET)
            desktopViewModel.handleShortcutLaunchExtras(type, target)
            return true
        }
        return false
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val handled = runCatching { handleDesktopKeyEvent(event) }.getOrDefault(false)
        return if (handled) true else super.dispatchKeyEvent(event)
    }

    private fun handleDesktopKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        val isMetaKey = code == KeyEvent.KEYCODE_META_LEFT || code == KeyEvent.KEYCODE_META_RIGHT

        if (event.action == KeyEvent.ACTION_DOWN) {
            val wasScreensaver = desktopViewModel.uiState.value.isScreensaverActive
            if (wasScreensaver) {
                if (desktopViewModel.canWakeScreensaverNow()) {
                    desktopViewModel.registerUserActivity(forceWake = true)
                }
                return true
            }
            desktopViewModel.registerUserActivity()

            if (isMetaKey) {
                metaKeyPressed = true
                metaChordUsed = false
                return true
            }

            val metaHeld = event.isMetaPressed || metaKeyPressed
            if (metaHeld) {
                metaChordUsed = true
            }

            val state = desktopViewModel.uiState.value
            val noModifiers = !metaHeld && !event.isCtrlPressed && !event.isAltPressed && !event.isShiftPressed

            when {
                // Confirm Alt+Tab selection with Enter
                state.isAltTabOpen && (code == KeyEvent.KEYCODE_ENTER || code == KeyEvent.KEYCODE_NUMPAD_ENTER) -> {
                    desktopViewModel.confirmAltTabSelection()
                    return true
                }

                // F1 (Fixed System Key): Always returns cleanly to Bansify Home Desktop
                noModifiers && code == KeyEvent.KEYCODE_F1 -> {
                    if (event.repeatCount == 0) {
                        desktopViewModel.goToCleanHomeDesktop()
                    }
                    return true
                }

                // User-assigned F2–F12 custom app shortcuts (desktop fallback when Accessibility is off)
                noModifiers && code in KeyEvent.KEYCODE_F2..KeyEvent.KEYCODE_F12 -> {
                    if (event.repeatCount == 0 && desktopViewModel.handleCustomShortcutKey(code)) {
                        return true
                    }
                }

                // Win + R or Ctrl + R opens Classic Windows Run Dialog
                code == KeyEvent.KEYCODE_R && (metaHeld || event.isCtrlPressed) -> {
                    desktopViewModel.toggleRunDialog()
                    return true
                }

                // Win + V or Ctrl + Shift + V opens Clipboard History
                code == KeyEvent.KEYCODE_V && (metaHeld || (event.isCtrlPressed && event.isShiftPressed)) -> {
                    desktopViewModel.toggleClipboardHistory()
                    return true
                }

                // Win + D or Ctrl + Alt + D shows desktop (minimize/restore all)
                code == KeyEvent.KEYCODE_D && (metaHeld || (event.isCtrlPressed && event.isAltPressed)) -> {
                    desktopViewModel.minimizeAllOnCurrentDesktop()
                    return true
                }

                // Ctrl + Shift + D toggles Virtual Desktops (Task View)
                code == KeyEvent.KEYCODE_D && event.isCtrlPressed && event.isShiftPressed -> {
                    desktopViewModel.toggleTaskView()
                    return true
                }

                // Win + L or Ctrl + Alt + L locks computer
                code == KeyEvent.KEYCODE_L && (metaHeld || (event.isCtrlPressed && event.isAltPressed)) -> {
                    desktopViewModel.lockDesktop()
                    return true
                }

                // Win + Arrow or Ctrl + Alt + Arrow window snapping
                code == KeyEvent.KEYCODE_DPAD_LEFT && (metaHeld || (event.isCtrlPressed && event.isAltPressed)) -> {
                    desktopViewModel.snapFocusedWindow(WindowSnapState.SNAP_LEFT)
                    return true
                }
                code == KeyEvent.KEYCODE_DPAD_RIGHT && (metaHeld || (event.isCtrlPressed && event.isAltPressed)) -> {
                    desktopViewModel.snapFocusedWindow(WindowSnapState.SNAP_RIGHT)
                    return true
                }
                code == KeyEvent.KEYCODE_DPAD_UP && (metaHeld || (event.isCtrlPressed && event.isAltPressed)) -> {
                    desktopViewModel.snapFocusedWindow(WindowSnapState.MAXIMIZED)
                    return true
                }
                code == KeyEvent.KEYCODE_DPAD_DOWN && (metaHeld || (event.isCtrlPressed && event.isAltPressed)) -> {
                    desktopViewModel.minimizeFocusedWindow()
                    return true
                }

                // Alt + Tab opens/cycles visual window switcher
                code == KeyEvent.KEYCODE_TAB && event.isAltPressed -> {
                    desktopViewModel.cycleAltTabSwitcher()
                    return true
                }

                // Alt + F4 or Ctrl + W closes active window
                (code == KeyEvent.KEYCODE_F4 && event.isAltPressed) ||
                    (code == KeyEvent.KEYCODE_W && event.isCtrlPressed) -> {
                    desktopViewModel.closeFocusedWindow()
                    return true
                }

                // Hardware Volume Keys: explicitly adjust TV/Set-Top Box media volume and show OSD
                code == KeyEvent.KEYCODE_VOLUME_UP ||
                    code == KeyEvent.KEYCODE_VOLUME_DOWN ||
                    code == KeyEvent.KEYCODE_VOLUME_MUTE -> {
                    desktopViewModel.adjustHardwareVolume(code)
                    return true
                }

                // Escape closes any open Start/QuickSettings/TaskView/Run/Clipboard/AltTab/Power overlay
                code == KeyEvent.KEYCODE_ESCAPE -> {
                    if (state.isStartMenuOpen || state.isTaskViewOpen ||
                        state.isQuickSettingsOpen || state.isNotificationCenterOpen ||
                        state.isClipboardOpen || state.isRunDialogOpen ||
                        state.isAltTabOpen || state.isPowerModalOpen
                    ) {
                        desktopViewModel.closeAllFlyouts()
                        return true
                    }
                }
            }
        } else if (event.action == KeyEvent.ACTION_UP) {
            if (isMetaKey) {
                val shouldToggleStart = metaKeyPressed && !metaChordUsed
                metaKeyPressed = false
                metaChordUsed = false
                if (shouldToggleStart) {
                    desktopViewModel.toggleStartMenu()
                }
                return true
            }
            if (code == KeyEvent.KEYCODE_VOLUME_UP ||
                code == KeyEvent.KEYCODE_VOLUME_DOWN ||
                code == KeyEvent.KEYCODE_VOLUME_MUTE
            ) {
                return true
            }
        }

        return false
    }
}
