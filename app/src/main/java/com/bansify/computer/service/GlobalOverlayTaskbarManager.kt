package com.bansify.computer.service

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Recomposer
import androidx.compose.ui.platform.AndroidUiDispatcher
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.compositionContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.bansify.computer.BansifyApplication
import com.bansify.computer.MainActivity
import com.bansify.computer.R
import com.bansify.computer.model.DesktopSettings
import com.bansify.computer.model.DesktopWindow
import com.bansify.computer.model.OverlayTaskbarHideMode
import com.bansify.computer.model.WindowSnapState
import com.bansify.computer.ui.desktop.OverlayExactTaskbarContent
import com.bansify.computer.ui.desktop.OverlayFloatingAppWindowContent
import com.bansify.computer.ui.desktop.OverlayFlyoutContent
import com.bansify.computer.viewmodel.DesktopUiState
import com.bansify.computer.viewmodel.DesktopViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Proper Lifecycle + SavedState + ViewModelStore owner for hosting Jetpack Compose trees
 * inside Android WindowManager overlays with zero memory leaks on detach.
 */
private class OverlayComposeLifecycleOwner :
    LifecycleOwner,
    SavedStateRegistryOwner,
    ViewModelStoreOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    override val viewModelStore: ViewModelStore = ViewModelStore()

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    fun start() {
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun stopAndDestroy() {
        runCatching {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
        viewModelStore.clear()
    }
}

/**
 * Self-contained WindowManager + ComposeView host with dedicated AndroidUiDispatcher Recomposer.
 * Completely disposes its Compose tree and Recomposer when detached so idle RAM returns to ~0 MB.
 */
private class ManagedComposeOverlayWindow(
    private val themedContext: Context,
    private val windowManager: WindowManager,
    val rootContainer: FrameLayout
) {
    private val owner = OverlayComposeLifecycleOwner()
    private val coroutineContext = AndroidUiDispatcher.CurrentThread
    private val scope = CoroutineScope(coroutineContext + SupervisorJob())
    private val recomposer = Recomposer(coroutineContext)
    private val composeView = ComposeView(themedContext)
    var layoutParams: WindowManager.LayoutParams? = null
    var attached: Boolean = false
        private set

    fun attach(
        params: WindowManager.LayoutParams,
        content: @Composable () -> Unit
    ): Boolean {
        owner.start()
        rootContainer.setViewTreeLifecycleOwner(owner)
        rootContainer.setViewTreeSavedStateRegistryOwner(owner)
        rootContainer.setViewTreeViewModelStoreOwner(owner)

        composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        composeView.setViewTreeLifecycleOwner(owner)
        composeView.setViewTreeSavedStateRegistryOwner(owner)
        composeView.setViewTreeViewModelStoreOwner(owner)
        composeView.compositionContext = recomposer
        composeView.setContent(content)

        rootContainer.removeAllViews()
        rootContainer.addView(
            composeView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        scope.launch {
            runCatching { recomposer.runRecomposeAndApplyChanges() }
        }

        val ok = runCatching {
            windowManager.addView(rootContainer, params)
            true
        }.onFailure { err ->
            Log.w("BansifyComposeOverlay", "addView failed (type=${params.type}): ${err.message}")
        }.getOrDefault(false)

        if (ok) {
            layoutParams = params
            attached = true
        } else {
            detach()
        }
        return ok
    }

    fun updateLayout(mutate: (WindowManager.LayoutParams) -> Unit) {
        val lp = layoutParams ?: return
        if (!attached || !rootContainer.isAttachedToWindow) return
        mutate(lp)
        runCatching { windowManager.updateViewLayout(rootContainer, lp) }
    }

    fun bringToFront() {
        val lp = layoutParams ?: return
        if (!attached || !rootContainer.isAttachedToWindow) return
        runCatching {
            windowManager.removeViewImmediate(rootContainer)
            windowManager.addView(rootContainer, lp)
        }
    }

    fun isAlive(): Boolean = attached && rootContainer.isAttachedToWindow

    fun detach() {
        attached = false
        runCatching { composeView.disposeComposition() }
        runCatching { recomposer.cancel() }
        scope.cancel()
        runCatching {
            if (rootContainer.parent != null || rootContainer.isAttachedToWindow) {
                windowManager.removeViewImmediate(rootContainer)
            }
        }
        owner.stopAndDestroy()
        layoutParams = null
    }
}

/**
 * Intercepts hover & outside-touch at the ViewGroup root BEFORE Compose child buttons consume them.
 */
private class OverlayInteractiveContainer(
    context: Context,
    private val onHoverActive: () -> Unit,
    private val onHoverExited: () -> Unit,
    private val onOutsideTouch: () -> Unit,
    private val onInsideTouchDown: () -> Unit,
    private val onInsideTouchUp: () -> Unit
) : FrameLayout(context) {

    override fun dispatchHoverEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_HOVER_ENTER,
            MotionEvent.ACTION_HOVER_MOVE -> onHoverActive()
            MotionEvent.ACTION_HOVER_EXIT -> onHoverExited()
        }
        return super.dispatchHoverEvent(event)
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_OUTSIDE -> {
                onOutsideTouch()
                return false
            }
            MotionEvent.ACTION_DOWN -> onInsideTouchDown()
            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> onInsideTouchUp()
        }
        return super.dispatchTouchEvent(event)
    }
}

/**
 * Ultra-light native collapsed edge trigger strip (ZERO Compose when taskbar is hidden!).
 */
private class OverlayHandleContainer(
    context: Context,
    private val onExpandTriggered: () -> Unit
) : FrameLayout(context) {

    override fun dispatchHoverEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_HOVER_ENTER ||
            event.actionMasked == MotionEvent.ACTION_HOVER_MOVE
        ) {
            onExpandTriggered()
            return true
        }
        return super.dispatchHoverEvent(event)
    }
}

/**
 * Unified Global Compose Overlay Controller for Bansify Computer.
 * Renders the EXACT same Desktop WindowsTaskbar, Start Menu, Quick Settings, Notifications,
 * Clipboard, Run Dialog, AND ALL built-in floating apps (Browser, Files, Store, Notepad,
 * Calculator, Terminal, Settings, Task Manager, Media Viewer, Web Apps) right on top of
 * any running Android app — with zero duplicate UI code and zero Compose RAM when collapsed.
 */
class GlobalOverlayTaskbarManager(
    private val windowContext: Context,
    private val useAccessibilityWindowType: Boolean,
    private val onGoHome: () -> Unit
) {
    private val appContext: Context = windowContext.applicationContext
    private val themedContext: Context = ContextThemeWrapper(windowContext, R.style.Theme_MyApplication)
    private val viewModel: DesktopViewModel = (appContext as BansifyApplication).sharedDesktopViewModel
    private val windowManager = windowContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val observerScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var handleView: View? = null
    private var taskbarHost: ManagedComposeOverlayWindow? = null
    private var flyoutHost: ManagedComposeOverlayWindow? = null
    private val floatingHosts = LinkedHashMap<String, ManagedComposeOverlayWindow>()
    private var dimmerView: View? = null
    private var dimmerAttached = false

    private var isExternalAppActive = false
    private var isTaskbarExpanded = false
    private var isMouseOverTaskbar = false
    private var isPointerPressedOnTaskbar = false
    private var isTaskbarPopupActive = false
    private var lastRaisedWindowId: String? = null
    private var currentSettings = DesktopSettings()
    private var currentUiState = DesktopUiState()

    private fun hideMode(): OverlayTaskbarHideMode = currentSettings.overlayTaskbarHideMode
    private fun isAutoHideEnabled(): Boolean = hideMode() != OverlayTaskbarHideMode.ALWAYS_VISIBLE
    private fun mouseLeaveHideDelayMs(): Long = when (hideMode()) {
        OverlayTaskbarHideMode.INSTANT -> INSTANT_HIDE_DEBOUNCE_MS
        OverlayTaskbarHideMode.DELAY_2S -> AUTO_HIDE_TIMEOUT_MS
        OverlayTaskbarHideMode.ALWAYS_VISIBLE -> AUTO_HIDE_TIMEOUT_MS
    }
    private fun postClickHideDelayMs(): Long = when (hideMode()) {
        OverlayTaskbarHideMode.INSTANT -> POST_CLICK_GRACE_MS
        OverlayTaskbarHideMode.DELAY_2S -> AUTO_HIDE_TIMEOUT_MS
        OverlayTaskbarHideMode.ALWAYS_VISIBLE -> AUTO_HIDE_TIMEOUT_MS
    }

    private val autoHideRunnable = Runnable {
        if (isAutoHideEnabled() &&
            !isMouseOverTaskbar &&
            !isPointerPressedOnTaskbar &&
            !isTaskbarPopupActive &&
            !hasOpenOverlayFlyout()
        ) {
            collapseTaskbarToHandle()
        }
    }

    init {
        observerScope.launch {
            viewModel.uiState.collect { state ->
                currentUiState = state
                if (isExternalAppActive) {
                    syncFlyoutOverlay()
                    syncFloatingAppWindows()
                    updateViewModelOverlayFlag()
                }
            }
        }
        observerScope.launch {
            viewModel.settings.collect { settings ->
                val heightOrScaleChanged =
                    currentSettings.taskbarHeightDp != settings.taskbarHeightDp ||
                        currentSettings.uiScalePercent != settings.uiScalePercent
                val hideModeChanged = currentSettings.overlayTaskbarHideMode != settings.overlayTaskbarHideMode
                currentSettings = settings
                if (isExternalAppActive) {
                    syncAllOverlayLayers(
                        recreateTaskbar = heightOrScaleChanged,
                        hideModeChanged = hideModeChanged
                    )
                } else {
                    syncDimmerOverlay()
                }
            }
        }
    }

    fun updateSettings(settings: DesktopSettings) {
        mainHandler.post {
            val heightOrScaleChanged =
                currentSettings.taskbarHeightDp != settings.taskbarHeightDp ||
                    currentSettings.uiScalePercent != settings.uiScalePercent
            val hideModeChanged = currentSettings.overlayTaskbarHideMode != settings.overlayTaskbarHideMode
            currentSettings = settings
            syncAllOverlayLayers(
                recreateTaskbar = heightOrScaleChanged,
                hideModeChanged = hideModeChanged
            )
        }
    }

    fun updateBrightness(percent: Int) {
        mainHandler.post {
            currentSettings = currentSettings.copy(brightnessPercent = percent.coerceIn(15, 100))
            syncDimmerOverlay()
        }
    }

    fun setExternalAppActive(active: Boolean) {
        mainHandler.post {
            if (isExternalAppActive == active) {
                if (active) ensureAttachedLocked()
                syncDimmerOverlay()
                updateViewModelOverlayFlag()
                return@post
            }
            isExternalAppActive = active
            if (!active) {
                isTaskbarExpanded = false
                isMouseOverTaskbar = false
                isPointerPressedOnTaskbar = false
                isTaskbarPopupActive = false
                mainHandler.removeCallbacks(autoHideRunnable)
                tearDownAllInteractiveOverlaysLocked()
            } else {
                isTaskbarExpanded = !isAutoHideEnabled()
                syncAllOverlayLayers(recreateTaskbar = false, hideModeChanged = false)
            }
            syncDimmerOverlay()
            updateViewModelOverlayFlag()
        }
    }

    fun ensureAttachedIfExternal() {
        mainHandler.post {
            if (isExternalAppActive) {
                ensureAttachedLocked()
            }
        }
    }

    fun destroy() {
        observerScope.cancel()
        mainHandler.post {
            mainHandler.removeCallbacksAndMessages(null)
            tearDownAllInteractiveOverlaysLocked()
            removeViewSafe(dimmerView)
            dimmerView = null
            dimmerAttached = false
            isExternalAppActive = false
            isTaskbarExpanded = false
            isMouseOverTaskbar = false
            viewModel.setOverlayUiActive(externalMode = false, overlayExpandedOrWindowsVisible = false)
        }
    }

    private fun canRenderOverlay(): Boolean {
        if (SystemPermissionsHelper.canDrawOverlays(appContext)) return true
        return useAccessibilityWindowType && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1
    }

    private fun hasOpenOverlayFlyout(): Boolean =
        currentUiState.isStartMenuOpen ||
            currentUiState.isQuickSettingsOpen ||
            currentUiState.isNotificationCenterOpen ||
            currentUiState.isClipboardOpen ||
            currentUiState.isRunDialogOpen

    private fun updateViewModelOverlayFlag() {
        val visible = isExternalAppActive && currentSettings.overlayTaskbarInAppsEnabled &&
            (isTaskbarExpanded || hasOpenOverlayFlyout() || floatingHosts.isNotEmpty())
        viewModel.setOverlayUiActive(
            externalMode = isExternalAppActive && currentSettings.overlayTaskbarInAppsEnabled,
            overlayExpandedOrWindowsVisible = visible
        )
    }

    private fun ensureAttachedLocked() {
        syncDimmerOverlay()
        val enabled = isExternalAppActive && currentSettings.overlayTaskbarInAppsEnabled && canRenderOverlay()
        if (!enabled) {
            tearDownAllInteractiveOverlaysLocked()
            updateViewModelOverlayFlag()
            return
        }
        if (isTaskbarExpanded || !isAutoHideEnabled() || hasOpenOverlayFlyout()) {
            if (taskbarHost?.isAlive() != true) {
                showExactComposeTaskbar()
            }
        } else {
            if (handleView?.isAttachedToWindow != true) {
                handleView = null
                showCollapsedHandlePill()
            }
        }
        syncFlyoutOverlay()
        syncFloatingAppWindows()
        updateViewModelOverlayFlag()
    }

    private fun syncAllOverlayLayers(recreateTaskbar: Boolean, hideModeChanged: Boolean) {
        syncDimmerOverlay()
        val enabled = isExternalAppActive && currentSettings.overlayTaskbarInAppsEnabled && canRenderOverlay()
        if (!enabled) {
            tearDownAllInteractiveOverlaysLocked()
            updateViewModelOverlayFlag()
            return
        }

        if (!isAutoHideEnabled()) {
            isTaskbarExpanded = true
            mainHandler.removeCallbacks(autoHideRunnable)
        }

        if (isTaskbarExpanded || hasOpenOverlayFlyout()) {
            if (recreateTaskbar) {
                taskbarHost?.detach()
                taskbarHost = null
            }
            showExactComposeTaskbar()
            if (hideModeChanged &&
                isAutoHideEnabled() &&
                !isMouseOverTaskbar &&
                !isPointerPressedOnTaskbar &&
                !isTaskbarPopupActive &&
                !hasOpenOverlayFlyout()
            ) {
                scheduleAutoHide(mouseLeaveHideDelayMs())
            }
        } else {
            showCollapsedHandlePill()
        }
        syncFlyoutOverlay()
        syncFloatingAppWindows()
        updateViewModelOverlayFlag()
    }

    private fun tearDownAllInteractiveOverlaysLocked() {
        removeViewSafe(handleView)
        handleView = null
        taskbarHost?.detach()
        taskbarHost = null
        flyoutHost?.detach()
        flyoutHost = null
        floatingHosts.values.forEach { it.detach() }
        floatingHosts.clear()
        isPointerPressedOnTaskbar = false
        isTaskbarPopupActive = false
        mainHandler.removeCallbacks(autoHideRunnable)
    }

    // --- Layer 1: Ultra-Light Native Bottom Handle Pill (0 MB Compose RAM while hidden) ---

    @SuppressLint("ClickableViewAccessibility")
    private fun showCollapsedHandlePill() {
        taskbarHost?.detach()
        taskbarHost = null

        if (handleView != null && handleView?.isAttachedToWindow == true) return
        handleView = null

        val container = OverlayHandleContainer(
            context = windowContext,
            onExpandTriggered = { expandTaskbar() }
        ).apply {
            setBackgroundColor(Color.TRANSPARENT)
            isClickable = true
            setOnClickListener { expandTaskbar() }
        }

        // Exact subtle centered pill matching Desktop Auto-Hide, crisp on light & dark apps
        val pill = View(windowContext).apply {
            background = GradientDrawable().apply {
                setColor(Color.argb(215, 255, 255, 255))
                setStroke(dp(1), Color.argb(128, 0, 0, 0))
                cornerRadius = dp(3).toFloat()
            }
        }
        container.addView(
            pill,
            FrameLayout.LayoutParams(dp(96), dp(4)).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                bottomMargin = dp(2)
            }
        )

        // Flush bottom-right corner direct Home switch zone
        val rightCornerHotspot = View(windowContext).apply {
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener { onGoHome() }
        }
        container.addView(
            rightCornerHotspot,
            FrameLayout.LayoutParams(dp(28), ViewGroup.LayoutParams.MATCH_PARENT).apply {
                gravity = Gravity.END or Gravity.BOTTOM
            }
        )

        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN

        if (addNativeViewWithFallback(
                view = container,
                width = WindowManager.LayoutParams.MATCH_PARENT,
                height = dp(14),
                flags = flags,
                gravity = Gravity.BOTTOM or Gravity.FILL_HORIZONTAL
            )
        ) {
            handleView = container
        }
    }

    private fun expandTaskbar() {
        if (!isExternalAppActive || !currentSettings.overlayTaskbarInAppsEnabled) return
        if (!canRenderOverlay()) return
        isTaskbarExpanded = true
        isMouseOverTaskbar = false
        isPointerPressedOnTaskbar = false
        showExactComposeTaskbar()
        if (isAutoHideEnabled()) {
            // Give the freshly attached taskbar a brief safety window to receive its first
            // ACTION_HOVER_ENTER; once hovered, moving the mouse away uses Instant (140ms) or 2s.
            val initialDelay = if (hideMode() == OverlayTaskbarHideMode.INSTANT) {
                INITIAL_EXPAND_FALLBACK_MS
            } else {
                AUTO_HIDE_TIMEOUT_MS
            }
            scheduleAutoHide(initialDelay)
        }
        updateViewModelOverlayFlag()
    }

    private fun collapseTaskbarToHandle() {
        if (!isAutoHideEnabled()) return
        isTaskbarExpanded = false
        isMouseOverTaskbar = false
        isPointerPressedOnTaskbar = false
        isTaskbarPopupActive = false
        mainHandler.removeCallbacks(autoHideRunnable)
        if (hasOpenOverlayFlyout()) {
            viewModel.closeAllFlyouts()
        }
        if (isExternalAppActive && currentSettings.overlayTaskbarInAppsEnabled && canRenderOverlay()) {
            showCollapsedHandlePill()
        } else {
            taskbarHost?.detach()
            taskbarHost = null
        }
        updateViewModelOverlayFlag()
    }

    private fun scheduleAutoHide(delayMs: Long = mouseLeaveHideDelayMs()) {
        mainHandler.removeCallbacks(autoHideRunnable)
        if (isAutoHideEnabled()) {
            mainHandler.postDelayed(autoHideRunnable, delayMs)
        }
    }

    // --- Layer 2: EXACT SAME Desktop WindowsTaskbar Composable ---

    private fun showExactComposeTaskbar() {
        val wm = windowManager ?: return
        removeViewSafe(handleView)
        handleView = null

        if (taskbarHost?.isAlive() == true) {
            if (isAutoHideEnabled() &&
                !isMouseOverTaskbar &&
                !isPointerPressedOnTaskbar &&
                !isTaskbarPopupActive &&
                !hasOpenOverlayFlyout()
            ) {
                scheduleAutoHide(mouseLeaveHideDelayMs())
            }
            return
        }
        taskbarHost?.detach()
        taskbarHost = null

        val container = OverlayInteractiveContainer(
            context = themedContext,
            onHoverActive = {
                isMouseOverTaskbar = true
                mainHandler.removeCallbacks(autoHideRunnable)
            },
            onHoverExited = {
                isMouseOverTaskbar = false
                if (!isPointerPressedOnTaskbar && !isTaskbarPopupActive && !hasOpenOverlayFlyout()) {
                    scheduleAutoHide(mouseLeaveHideDelayMs())
                }
            },
            onOutsideTouch = {
                if (isAutoHideEnabled() && !isTaskbarPopupActive && !hasOpenOverlayFlyout()) {
                    collapseTaskbarToHandle()
                }
            },
            onInsideTouchDown = {
                isPointerPressedOnTaskbar = true
                isMouseOverTaskbar = true
                mainHandler.removeCallbacks(autoHideRunnable)
            },
            onInsideTouchUp = {
                isPointerPressedOnTaskbar = false
                isMouseOverTaskbar = false
                if (!isTaskbarPopupActive && !hasOpenOverlayFlyout()) {
                    scheduleAutoHide(postClickHideDelayMs())
                }
            }
        )

        val scaleFactor = currentSettings.uiScalePercent.coerceIn(80, 150) / 100f
        val barHeightPx = (dp(currentSettings.taskbarHeightDp.coerceIn(44, 68)) * scaleFactor)
            .roundToInt()
            .coerceAtLeast(dp(46))

        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN

        val host = attachComposeWithFallback(
            wm = wm,
            rootContainer = container,
            width = WindowManager.LayoutParams.MATCH_PARENT,
            height = barHeightPx,
            x = 0,
            y = 0,
            flags = flags,
            gravity = Gravity.BOTTOM or Gravity.FILL_HORIZONTAL
        ) {
            OverlayExactTaskbarContent(
                viewModel = viewModel,
                onGoHome = {
                    viewModel.closeAllFlyouts()
                    onGoHome()
                },
                onCollapseOverlayTaskbar = {
                    if (isAutoHideEnabled()) {
                        collapseTaskbarToHandle()
                    }
                },
                onPopupInteractionChanged = { active ->
                    mainHandler.post {
                        isTaskbarPopupActive = active
                        if (active) {
                            mainHandler.removeCallbacks(autoHideRunnable)
                        } else if (isTaskbarExpanded &&
                            !isMouseOverTaskbar &&
                            !isPointerPressedOnTaskbar &&
                            !hasOpenOverlayFlyout()
                        ) {
                            scheduleAutoHide(mouseLeaveHideDelayMs())
                        }
                    }
                }
            )
        }
        taskbarHost = host
    }

    // --- Layer 3: Exact Start Menu / Quick Settings / Notifications / Clipboard / Run Flyout ---

    private fun syncFlyoutOverlay() {
        val wm = windowManager ?: return
        val shouldShow = isExternalAppActive &&
            currentSettings.overlayTaskbarInAppsEnabled &&
            canRenderOverlay() &&
            hasOpenOverlayFlyout()

        if (!shouldShow) {
            flyoutHost?.detach()
            flyoutHost = null
            if (isTaskbarExpanded &&
                isAutoHideEnabled() &&
                !isMouseOverTaskbar &&
                !isPointerPressedOnTaskbar &&
                !isTaskbarPopupActive
            ) {
                scheduleAutoHide(mouseLeaveHideDelayMs())
            }
            return
        }

        mainHandler.removeCallbacks(autoHideRunnable)
        if (!isTaskbarExpanded) {
            isTaskbarExpanded = true
            showExactComposeTaskbar()
        }

        if (flyoutHost?.isAlive() == true) return
        flyoutHost?.detach()
        flyoutHost = null

        val (_, screenH) = screenDimensionsPx()
        val scaleFactor = currentSettings.uiScalePercent.coerceIn(80, 150) / 100f
        val barHeightPx = (dp(currentSettings.taskbarHeightDp.coerceIn(44, 68)) * scaleFactor).roundToInt()
        val flyoutAreaH = (screenH - barHeightPx).coerceAtLeast(dp(260))

        val container = OverlayInteractiveContainer(
            context = themedContext,
            onHoverActive = { mainHandler.removeCallbacks(autoHideRunnable) },
            onHoverExited = {},
            onOutsideTouch = { viewModel.closeAllFlyouts() },
            onInsideTouchDown = {},
            onInsideTouchUp = {}
        )

        // Focusable (NO FLAG_NOT_FOCUSABLE) so user can type directly in Start Search & Run Dialog!
        val flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN

        flyoutHost = attachComposeWithFallback(
            wm = wm,
            rootContainer = container,
            width = WindowManager.LayoutParams.MATCH_PARENT,
            height = flyoutAreaH,
            x = 0,
            y = barHeightPx,
            flags = flags,
            gravity = Gravity.BOTTOM or Gravity.FILL_HORIZONTAL
        ) {
            OverlayFlyoutContent(
                viewModel = viewModel,
                onGoHome = {
                    viewModel.closeAllFlyouts()
                    onGoHome()
                },
                onDismiss = { viewModel.closeAllFlyouts() }
            )
        }
    }

    // --- Layer 4: Individual Tight-Sized Floating Built-In & Web App Windows Over Any Android App ---

    private fun syncFloatingAppWindows() {
        val wm = windowManager ?: return
        val enabled = isExternalAppActive && currentSettings.overlayTaskbarInAppsEnabled && canRenderOverlay()
        if (!enabled) {
            floatingHosts.values.forEach { it.detach() }
            floatingHosts.clear()
            return
        }

        val desiredWindows = currentUiState.windows
            .filter {
                it.desktopId == currentUiState.currentDesktopId &&
                    it.showOverExternalApps &&
                    !it.isMinimized
            }
            .sortedBy { it.zIndex }

        val desiredIds = desiredWindows.map { it.id }.toSet()

        // 1. Detach & dispose any minimized or closed floating windows immediately (frees RAM & WebViews)
        val toRemove = floatingHosts.keys.filterNot { it in desiredIds }
        toRemove.forEach { id ->
            floatingHosts.remove(id)?.detach()
        }

        val (screenW, screenH) = screenDimensionsPx()
        val scaleFactor = currentSettings.uiScalePercent.coerceIn(80, 150) / 100f
        val barReservePx = if (!isAutoHideEnabled()) {
            (dp(currentSettings.taskbarHeightDp.coerceIn(44, 68)) * scaleFactor).roundToInt()
        } else {
            dp(16)
        }
        val workspaceWpx = screenW.coerceAtLeast(dp(360))
        val workspaceHpx = (screenH - barReservePx).coerceAtLeast(dp(260))
        val scaledDensity = appContext.resources.displayMetrics.density * scaleFactor
        val workspaceWDp = (workspaceWpx / scaledDensity).dp
        val workspaceHDp = (workspaceHpx / scaledDensity).dp

        // 2. Attach new floating windows or smoothly update bounds of existing ones
        desiredWindows.forEach { win ->
            val bounds = computeFloatingWindowBoundsPx(
                win = win,
                workspaceWpx = workspaceWpx,
                workspaceHpx = workspaceHpx,
                scaledDensity = scaledDensity
            )
            val existing = floatingHosts[win.id]
            if (existing != null && existing.isAlive()) {
                existing.updateLayout { lp ->
                    lp.x = bounds.x
                    lp.y = bounds.y
                    lp.width = bounds.w
                    lp.height = bounds.h
                }
            } else {
                existing?.detach()
                val winId = win.id
                var hostRef: ManagedComposeOverlayWindow? = null

                val container = OverlayInteractiveContainer(
                    context = themedContext,
                    onHoverActive = {},
                    onHoverExited = {},
                    onOutsideTouch = {
                        // Clicking outside into the underlying Android app yields keyboard focus
                        // immediately while keeping our floating window visible right beside it!
                        hostRef?.updateLayout { lp ->
                            lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        }
                    },
                    onInsideTouchDown = {
                        // Clicking inside restores keyboard typing focus to this floating window
                        hostRef?.updateLayout { lp ->
                            lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
                        }
                    },
                    onInsideTouchUp = {}
                )

                val isFocused = currentUiState.activeWindowId == winId
                val baseFlags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                val initialFlags = if (isFocused) {
                    baseFlags
                } else {
                    baseFlags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                }

                val attachedHost = attachComposeWithFallback(
                    wm = wm,
                    rootContainer = container,
                    width = bounds.w,
                    height = bounds.h,
                    x = bounds.x,
                    y = bounds.y,
                    flags = initialFlags,
                    gravity = Gravity.TOP or Gravity.START
                ) {
                    OverlayFloatingAppWindowContent(
                        viewModel = viewModel,
                        windowId = winId,
                        workspaceWidthDp = workspaceWDp,
                        workspaceHeightDp = workspaceHDp,
                        onRequestWindowFocus = {
                            hostRef?.updateLayout { lp ->
                                lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
                            }
                            if (floatingHosts.size > 1 && lastRaisedWindowId != winId) {
                                lastRaisedWindowId = winId
                                hostRef?.bringToFront()
                                // Keep taskbar/flyouts stacked above the raised floating window
                                taskbarHost?.bringToFront()
                                flyoutHost?.bringToFront()
                            }
                        }
                    )
                }
                if (attachedHost != null) {
                    hostRef = attachedHost
                    floatingHosts[winId] = attachedHost
                    lastRaisedWindowId = winId
                    // Keep active taskbar & flyouts stacked above newly opened floating windows
                    taskbarHost?.bringToFront()
                    flyoutHost?.bringToFront()
                }
            }
        }

        // If activeWindowId changed (e.g. via taskbar click) while multiple floating windows are open, raise it
        val activeId = currentUiState.activeWindowId
        if (activeId != null && activeId != lastRaisedWindowId && floatingHosts.size > 1) {
            floatingHosts[activeId]?.let { activeHost ->
                lastRaisedWindowId = activeId
                activeHost.bringToFront()
                taskbarHost?.bringToFront()
                flyoutHost?.bringToFront()
            }
        }
    }

    private data class RectPx(val x: Int, val y: Int, val w: Int, val h: Int)

    private fun computeFloatingWindowBoundsPx(
        win: DesktopWindow,
        workspaceWpx: Int,
        workspaceHpx: Int,
        scaledDensity: Float
    ): RectPx {
        fun d2p(dpVal: Float): Int = (dpVal * scaledDensity).roundToInt()
        val compact = (workspaceWpx / scaledDensity) < 600f
        val snap = if (compact) WindowSnapState.MAXIMIZED else win.snapState
        return when (snap) {
            WindowSnapState.MAXIMIZED -> RectPx(0, 0, workspaceWpx, workspaceHpx)
            WindowSnapState.SNAP_LEFT -> RectPx(0, 0, workspaceWpx / 2, workspaceHpx)
            WindowSnapState.SNAP_RIGHT -> RectPx(workspaceWpx / 2, 0, workspaceWpx / 2, workspaceHpx)
            WindowSnapState.SNAP_TOP_LEFT -> RectPx(0, 0, workspaceWpx / 2, workspaceHpx / 2)
            WindowSnapState.SNAP_TOP_RIGHT -> RectPx(workspaceWpx / 2, 0, workspaceWpx / 2, workspaceHpx / 2)
            WindowSnapState.SNAP_BOTTOM_LEFT -> RectPx(0, workspaceHpx / 2, workspaceWpx / 2, workspaceHpx / 2)
            WindowSnapState.SNAP_BOTTOM_RIGHT -> RectPx(workspaceWpx / 2, workspaceHpx / 2, workspaceWpx / 2, workspaceHpx / 2)
            WindowSnapState.SNAP_LEFT_THIRD -> RectPx(0, 0, workspaceWpx / 3, workspaceHpx)
            WindowSnapState.SNAP_CENTER_THIRD -> RectPx(workspaceWpx / 3, 0, workspaceWpx / 3, workspaceHpx)
            WindowSnapState.SNAP_RIGHT_THIRD -> RectPx((workspaceWpx * 2) / 3, 0, workspaceWpx / 3, workspaceHpx)
            WindowSnapState.NORMAL -> {
                val minW = d2p(320f).coerceAtMost(workspaceWpx)
                val minH = d2p(240f).coerceAtMost(workspaceHpx)
                val w = d2p(win.widthDp).coerceIn(minW, workspaceWpx)
                val h = d2p(win.heightDp).coerceIn(minH, workspaceHpx)
                val maxX = (workspaceWpx - d2p(120f)).coerceAtLeast(0)
                val maxY = (workspaceHpx - d2p(72f)).coerceAtLeast(0)
                val x = d2p(win.xDp).coerceIn(-(w / 2), maxX)
                val y = d2p(win.yDp).coerceIn(0, maxY)
                RectPx(x, y, w, h)
            }
        }
    }

    // --- Layer 5: HDMI TV-Safe Brightness Dimmer Over External Apps ---

    private fun syncDimmerOverlay() {
        val brightness = currentSettings.brightnessPercent.coerceIn(15, 100)
        if (!isExternalAppActive || !canRenderOverlay() || brightness >= 100) {
            if (dimmerView != null) {
                removeViewSafe(dimmerView)
                dimmerView = null
            }
            dimmerAttached = false
            return
        }
        val alpha = (((100 - brightness) / 85f) * 0.76f).coerceIn(0f, 0.76f)
        val scrimColor = Color.argb((alpha * 255).toInt(), 0, 0, 0)
        val existing = dimmerView
        if (existing != null && dimmerAttached) {
            // Update scrim color in-place with zero WindowManager add/remove churn or orphan stacking
            existing.setBackgroundColor(scrimColor)
            return
        }
        if (existing != null) {
            removeViewSafe(existing)
            dimmerView = null
            dimmerAttached = false
        }
        val view = View(windowContext).apply { setBackgroundColor(scrimColor) }
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        if (addNativeViewWithFallback(
                view = view,
                width = WindowManager.LayoutParams.MATCH_PARENT,
                height = WindowManager.LayoutParams.MATCH_PARENT,
                flags = flags,
                gravity = Gravity.TOP or Gravity.START
            )
        ) {
            dimmerView = view
            dimmerAttached = true
        }
    }

    // --- Window Type Priority & Attachment Helpers ---

    private fun candidateOverlayTypes(): List<Int> = buildList {
        // Prefer TYPE_APPLICATION_OVERLAY when Display Over Other Apps is granted because it
        // supports IME keyboard input, WebViews, DropdownMenus, and AlertDialogs cleanly on Android 11+.
        if (SystemPermissionsHelper.canDrawOverlays(appContext)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                add(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
            } else {
                @Suppress("DEPRECATION")
                add(WindowManager.LayoutParams.TYPE_PHONE)
            }
        }
        // Fallback to TYPE_ACCESSIBILITY_OVERLAY when hosted inside BansifyAccessibilityService
        if (useAccessibilityWindowType && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
            add(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY)
        }
    }

    private fun buildLayoutParams(
        width: Int,
        height: Int,
        x: Int,
        y: Int,
        winType: Int,
        flags: Int,
        gravity: Int
    ): WindowManager.LayoutParams = WindowManager.LayoutParams(
        width,
        height,
        winType,
        flags,
        PixelFormat.TRANSLUCENT
    ).apply {
        this.gravity = gravity
        this.x = x
        this.y = y
        softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    private fun attachComposeWithFallback(
        wm: WindowManager,
        rootContainer: FrameLayout,
        width: Int,
        height: Int,
        x: Int,
        y: Int,
        flags: Int,
        gravity: Int,
        content: @Composable () -> Unit
    ): ManagedComposeOverlayWindow? {
        for (winType in candidateOverlayTypes()) {
            val host = ManagedComposeOverlayWindow(themedContext, wm, rootContainer)
            val lp = buildLayoutParams(width, height, x, y, winType, flags, gravity)
            if (host.attach(lp, content)) {
                return host
            }
        }
        return null
    }

    private fun addNativeViewWithFallback(
        view: View,
        width: Int,
        height: Int,
        flags: Int,
        gravity: Int
    ): Boolean {
        val wm = windowManager ?: return false
        for (winType in candidateOverlayTypes()) {
            val lp = buildLayoutParams(width, height, 0, 0, winType, flags, gravity)
            val ok = runCatching {
                wm.addView(view, lp)
                true
            }.onFailure { err ->
                Log.w(TAG, "Native addView failed (type=$winType): ${err.message}")
            }.getOrDefault(false)
            if (ok) return true
        }
        return false
    }

    private fun screenDimensionsPx(): Pair<Int, Int> {
        val wm = windowManager
        if (wm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = runCatching { wm.currentWindowMetrics.bounds }.getOrNull()
            if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
                return bounds.width() to bounds.height()
            }
        }
        val dm = appContext.resources.displayMetrics
        return dm.widthPixels.coerceAtLeast(800) to dm.heightPixels.coerceAtLeast(480)
    }

    private fun removeViewSafe(view: View?) {
        if (view == null) return
        runCatching { windowManager?.removeViewImmediate(view) }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            appContext.resources.displayMetrics
        ).toInt()

    companion object {
        private const val TAG = "BansifyOverlayTaskbar"
        const val AUTO_HIDE_TIMEOUT_MS = 2000L
        private const val INSTANT_HIDE_DEBOUNCE_MS = 140L
        private const val POST_CLICK_GRACE_MS = 420L
        private const val INITIAL_EXPAND_FALLBACK_MS = 1800L
    }
}

/**
 * Fallback overlay host used when the user granted "Display Over Other Apps" permission
 * even if BansifyAccessibilityService is disabled or not yet connected.
 * Automatically yields to BansifyAccessibilityService the moment it connects so there are
 * never duplicate overlays.
 */
object FallbackOverlayHost {
    private var manager: GlobalOverlayTaskbarManager? = null

    @Synchronized
    fun onLauncherForegroundChanged(context: Context, inForeground: Boolean) {
        if (BansifyAccessibilityService.isServiceRunning) {
            release()
            return
        }
        val appCtx = context.applicationContext
        if (inForeground) {
            manager?.setExternalAppActive(false)
            return
        }
        if (!SystemPermissionsHelper.canDrawOverlays(appCtx)) {
            release()
            return
        }
        ensureStarted(appCtx)
        manager?.setExternalAppActive(true)
    }

    @Synchronized
    fun updateBrightness(percent: Int) {
        manager?.updateBrightness(percent)
    }

    @Synchronized
    fun release() {
        manager?.destroy()
        manager = null
    }

    private fun ensureStarted(appCtx: Context) {
        if (manager != null) return
        manager = GlobalOverlayTaskbarManager(
            windowContext = appCtx,
            useAccessibilityWindowType = false,
            onGoHome = {
                val intent = Intent(appCtx, MainActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                    )
                    putExtra(BansifyAccessibilityService.EXTRA_GO_HOME, true)
                }
                runCatching { appCtx.startActivity(intent) }
            }
        )
    }
}
