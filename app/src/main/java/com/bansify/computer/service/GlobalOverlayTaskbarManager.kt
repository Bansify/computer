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
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.bansify.computer.MainActivity
import com.bansify.computer.data.local.SettingsDataStore
import com.bansify.computer.data.repository.AndroidAppsProvider
import com.bansify.computer.model.AppKind
import com.bansify.computer.model.DesktopSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Custom root FrameLayout that intercepts hover and touch events at the ViewGroup root BEFORE
 * child buttons/icons can consume them. This prevents false HOVER_EXIT events when moving the
 * mouse across taskbar buttons and enables crisp outside-click collapse.
 */
private class OverlayInteractiveContainer(
    context: Context,
    private val onHoverActive: () -> Unit,
    private val onHoverExited: () -> Unit,
    private val onOutsideTouch: () -> Unit,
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
            MotionEvent.ACTION_DOWN,
            MotionEvent.ACTION_MOVE -> onHoverActive()
            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> onInsideTouchUp()
        }
        return super.dispatchTouchEvent(event)
    }
}

/**
 * Custom collapsed edge trigger strip that expands on any mouse hover along the bottom edge
 * (except clicks on the far bottom-right Home switch zone).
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
 * Lightweight native-View global overlay controller (<1 MB RAM, zero Compose overhead).
 * Works reliably across Android TV & Set-Top Boxes (including AOSP Android 11):
 * - Prefers TYPE_ACCESSIBILITY_OVERLAY when hosted by BansifyAccessibilityService (renders above
 *   fullscreen/immersive TV apps reliably), with automatic fallback to TYPE_APPLICATION_OVERLAY.
 * - Collapsed state: only a subtle centered bottom line pill (matching Desktop Auto-Hide), plus
 *   a flush bottom-right corner hotspot to jump straight to Home.
 * - Hovering or clicking the bottom edge expands the dark #212121 Fluent floating taskbar;
 *   moving the mouse away auto-hides it back to the pill in exactly 2 seconds (2000ms),
 *   and clicking outside into the app hides it cleanly.
 */
class GlobalOverlayTaskbarManager(
    private val windowContext: Context,
    private val useAccessibilityWindowType: Boolean,
    private val onGoHome: () -> Unit
) {
    private val appContext: Context = windowContext.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val windowManager = windowContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager

    private var handleView: View? = null
    private var expandedBarView: View? = null
    private var dimmerView: View? = null
    private var clockTimeView: TextView? = null
    private var clockDateView: TextView? = null

    private var isExternalAppActive = false
    private var isExpanded = false
    private var isMouseOverBar = false
    private var currentSettings = DesktopSettings()

    private val autoHideRunnable = Runnable {
        if (!isMouseOverBar) {
            collapseToHandle()
        }
    }

    private val clockTickRunnable = object : Runnable {
        override fun run() {
            if (isExpanded && clockTimeView != null) {
                val now = Date()
                clockTimeView?.text = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(now)
                clockDateView?.text = SimpleDateFormat("dd/MM/yy", Locale.getDefault()).format(now)
                mainHandler.postDelayed(this, 10_000L)
            }
        }
    }

    fun updateSettings(settings: DesktopSettings) {
        mainHandler.post {
            val pinsChanged = currentSettings.pinnedTaskbarSystemKinds != settings.pinnedTaskbarSystemKinds ||
                currentSettings.pinnedTaskbarAndroidPackages != settings.pinnedTaskbarAndroidPackages ||
                currentSettings.taskbarHeightDp != settings.taskbarHeightDp
            currentSettings = settings
            syncOverlayState(rebuildExpanded = pinsChanged)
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
                if (active) {
                    ensureAttachedLocked()
                }
                syncDimmerOverlay()
                return@post
            }
            isExternalAppActive = active
            if (!active) {
                isExpanded = false
                isMouseOverBar = false
                mainHandler.removeCallbacks(autoHideRunnable)
                mainHandler.removeCallbacks(clockTickRunnable)
            }
            syncOverlayState(rebuildExpanded = false)
        }
    }

    /**
     * Self-healing check invoked when Android switches between external apps or permissions change.
     * Re-attaches the bottom pill if the OS detached it or if overlay permission was just granted.
     */
    fun ensureAttachedIfExternal() {
        mainHandler.post {
            if (isExternalAppActive) {
                ensureAttachedLocked()
            }
        }
    }

    fun destroy() {
        mainHandler.post {
            mainHandler.removeCallbacksAndMessages(null)
            removeViewSafe(handleView)
            removeViewSafe(expandedBarView)
            removeViewSafe(dimmerView)
            handleView = null
            expandedBarView = null
            dimmerView = null
            clockTimeView = null
            clockDateView = null
            isExpanded = false
            isMouseOverBar = false
            isExternalAppActive = false
        }
    }

    private fun canRenderOverlay(): Boolean {
        if (useAccessibilityWindowType && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
            return true
        }
        return SystemPermissionsHelper.canDrawOverlays(appContext)
    }

    private fun ensureAttachedLocked() {
        syncDimmerOverlay()
        val shouldShow = isExternalAppActive && currentSettings.overlayTaskbarInAppsEnabled && canRenderOverlay()
        if (!shouldShow) {
            clearTaskbarViewsLocked()
            return
        }
        if (isExpanded) {
            val bar = expandedBarView
            if (bar == null || !bar.isAttachedToWindow) {
                expandedBarView = null
                showExpandedBar()
            }
        } else {
            val handle = handleView
            if (handle == null || !handle.isAttachedToWindow) {
                handleView = null
                showHandleStrip()
            }
        }
    }

    private fun syncOverlayState(rebuildExpanded: Boolean) {
        syncDimmerOverlay()
        val shouldShow = isExternalAppActive && currentSettings.overlayTaskbarInAppsEnabled && canRenderOverlay()

        if (!shouldShow) {
            clearTaskbarViewsLocked()
            return
        }

        if (isExpanded) {
            if (rebuildExpanded || expandedBarView?.isAttachedToWindow == false) {
                removeViewSafe(expandedBarView)
                expandedBarView = null
                clockTimeView = null
                clockDateView = null
            }
            showExpandedBar()
        } else {
            if (handleView?.isAttachedToWindow == false) {
                handleView = null
            }
            showHandleStrip()
        }
    }

    private fun clearTaskbarViewsLocked() {
        removeViewSafe(handleView)
        removeViewSafe(expandedBarView)
        handleView = null
        expandedBarView = null
        clockTimeView = null
        clockDateView = null
        isExpanded = false
        isMouseOverBar = false
        mainHandler.removeCallbacks(autoHideRunnable)
        mainHandler.removeCallbacks(clockTickRunnable)
    }

    private fun syncDimmerOverlay() {
        val brightness = currentSettings.brightnessPercent.coerceIn(15, 100)
        if (!isExternalAppActive || !canRenderOverlay() || brightness >= 100) {
            removeViewSafe(dimmerView)
            dimmerView = null
            return
        }
        val alpha = (((100 - brightness) / 100f) * 0.72f).coerceIn(0f, 0.72f)
        val scrimColor = Color.argb((alpha * 255).toInt(), 0, 0, 0)
        val existing = dimmerView
        if (existing == null || !existing.isAttachedToWindow) {
            dimmerView = null
            val view = View(windowContext).apply {
                setBackgroundColor(scrimColor)
            }
            val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            if (addOverlayViewWithFallback(
                    view = view,
                    width = WindowManager.LayoutParams.MATCH_PARENT,
                    height = WindowManager.LayoutParams.MATCH_PARENT,
                    flags = flags,
                    gravity = Gravity.TOP or Gravity.START
                )
            ) {
                dimmerView = view
            }
        } else {
            existing.setBackgroundColor(scrimColor)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showHandleStrip() {
        removeViewSafe(expandedBarView)
        expandedBarView = null
        clockTimeView = null
        clockDateView = null
        mainHandler.removeCallbacks(clockTickRunnable)

        if (handleView != null && handleView?.isAttachedToWindow == true) return
        handleView = null

        val stripHeight = dp(14)
        val container = OverlayHandleContainer(
            context = windowContext,
            onExpandTriggered = { expandTaskbar() }
        ).apply {
            setBackgroundColor(Color.TRANSPARENT)
            isClickable = true
            setOnClickListener { expandTaskbar() }
        }

        // Subtle centered bottom indicator line matching Desktop Auto-Hide pill,
        // with a delicate dark hairline stroke so it stays crisp over both light & dark apps.
        val pill = View(windowContext).apply {
            background = GradientDrawable().apply {
                setColor(Color.argb(210, 255, 255, 255))
                setStroke(dp(1), Color.argb(120, 0, 0, 0))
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

        // Flush bottom-right corner Home switch hotspot even while taskbar is collapsed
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

        if (addOverlayViewWithFallback(
                view = container,
                width = WindowManager.LayoutParams.MATCH_PARENT,
                height = stripHeight,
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
        isExpanded = true
        isMouseOverBar = false
        showExpandedBar()
        scheduleAutoHide()
    }

    private fun collapseToHandle() {
        isExpanded = false
        isMouseOverBar = false
        mainHandler.removeCallbacks(autoHideRunnable)
        mainHandler.removeCallbacks(clockTickRunnable)
        if (isExternalAppActive && currentSettings.overlayTaskbarInAppsEnabled && canRenderOverlay()) {
            showHandleStrip()
        } else {
            clearTaskbarViewsLocked()
        }
    }

    private fun scheduleAutoHide() {
        mainHandler.removeCallbacks(autoHideRunnable)
        mainHandler.postDelayed(autoHideRunnable, AUTO_HIDE_TIMEOUT_MS)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showExpandedBar() {
        removeViewSafe(handleView)
        handleView = null

        if (expandedBarView != null && expandedBarView?.isAttachedToWindow == true) {
            scheduleAutoHide()
            return
        }
        expandedBarView = null

        val barHeight = dp(currentSettings.taskbarHeightDp.coerceIn(48, 62))
        val outerRoot = OverlayInteractiveContainer(
            context = windowContext,
            onHoverActive = {
                isMouseOverBar = true
                mainHandler.removeCallbacks(autoHideRunnable)
            },
            onHoverExited = {
                isMouseOverBar = false
                scheduleAutoHide()
            },
            onOutsideTouch = {
                // Clicking anywhere inside the underlying app immediately collapses the overlay taskbar
                collapseToHandle()
            },
            onInsideTouchUp = {
                isMouseOverBar = false
                scheduleAutoHide()
            }
        )

        val barBody = LinearLayout(windowContext).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F0212121"))
        }

        // Top 1dp subtle Fluent hairline border
        barBody.addView(
            View(windowContext).apply { setBackgroundColor(Color.parseColor("#3DFFFFFF")) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1))
        )

        val row = LinearLayout(windowContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), 0, 0, 0) // Zero right padding so bottom-right corner is completely flush
        }

        // 1. Start / Home Button
        row.addView(
            createOverlayBadgeButton(
                label = "Start",
                accentColor = Color.parseColor("#3898FF"),
                symbol = "⊞",
                onClick = {
                    collapseToHandle()
                    launchDesktopAction(BansifyAccessibilityService.EXTRA_OPEN_START_MENU)
                }
            )
        )

        // 2. Wide Fluent Search Pill
        val searchPill = LinearLayout(windowContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FF2E2E2E"))
                setStroke(dp(1), Color.parseColor("#3DFFFFFF"))
                cornerRadius = dp(18).toFloat()
            }
            setPadding(dp(14), dp(6), dp(18), dp(6))
            setOnClickListener {
                collapseToHandle()
                launchDesktopAction(BansifyAccessibilityService.EXTRA_OPEN_START_SEARCH)
            }
        }
        searchPill.addView(
            TextView(windowContext).apply {
                text = "🔍   Search apps, files & web..."
                setTextColor(Color.parseColor("#E0E0E0"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                maxLines = 1
            }
        )
        row.addView(
            searchPill,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)).apply {
                marginStart = dp(8)
                marginEnd = dp(8)
            }
        )

        // 3. Scrollable Pinned Apps Strip (System + Pinned Android Apps)
        val scroll = HorizontalScrollView(windowContext).apply {
            isHorizontalScrollBarEnabled = false
        }
        val appsStrip = LinearLayout(windowContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val systemOrder = listOf(
            AppKind.FILE_EXPLORER to ("Files" to Color.parseColor("#F59E0B")),
            AppKind.BANSIFY_BROWSER to ("Browser" to Color.parseColor("#3B82F6")),
            AppKind.BANSIFY_STORE to ("Store" to Color.parseColor("#10B981")),
            AppKind.TERMINAL to ("Terminal" to Color.parseColor("#6366F1")),
            AppKind.SETTINGS to ("Settings" to Color.parseColor("#64748B"))
        )
        systemOrder.filter { it.first.name in currentSettings.pinnedTaskbarSystemKinds }
            .forEach { (kind, meta) ->
                appsStrip.addView(
                    createOverlayBadgeButton(
                        label = meta.first,
                        accentColor = meta.second,
                        symbol = meta.first.take(1),
                        onClick = {
                            collapseToHandle()
                            launchSystemApp(kind)
                        }
                    ),
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        marginEnd = dp(5)
                    }
                )
            }

        // Pinned Android apps (real crisp app icons loaded lightly via PackageManager)
        val pm = appContext.packageManager
        currentSettings.pinnedTaskbarAndroidPackages.take(10).forEach { pkg ->
            val iconDrawable = runCatching { pm.getApplicationIcon(pkg) }.getOrNull()
            if (iconDrawable != null) {
                val iconBox = FrameLayout(windowContext).apply {
                    background = createRoundedBg(Color.TRANSPARENT)
                    setPadding(dp(4), dp(4), dp(4), dp(4))
                    setOnClickListener {
                        collapseToHandle()
                        AndroidAppsProvider(appContext).launchApp(pkg)
                    }
                }
                val iv = ImageView(windowContext).apply {
                    setImageDrawable(iconDrawable)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }
                iconBox.addView(iv, FrameLayout.LayoutParams(dp(32), dp(32), Gravity.CENTER))
                appsStrip.addView(
                    iconBox,
                    LinearLayout.LayoutParams(dp(40), dp(40)).apply {
                        marginEnd = dp(4)
                    }
                )
            }
        }

        scroll.addView(appsStrip)
        row.addView(scroll, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))

        // 4. Right Tray: Quick Settings pill + Two-line Clock/Date + Flush Bottom-Right Home Switch Corner
        val quickBtn = TextView(windowContext).apply {
            text = "Wi-Fi • Vol • Bright"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            background = createRoundedBg(Color.parseColor("#24FFFFFF"))
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setOnClickListener {
                collapseToHandle()
                launchDesktopAction(BansifyAccessibilityService.EXTRA_OPEN_QUICK_SETTINGS)
            }
        }
        row.addView(
            quickBtn,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = dp(6)
            }
        )

        val now = Date()
        val clockBox = LinearLayout(windowContext).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            setPadding(dp(10), 0, dp(8), 0)
        }
        val timeTv = TextView(windowContext).apply {
            text = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(now)
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            gravity = Gravity.END
        }
        val dateTv = TextView(windowContext).apply {
            text = SimpleDateFormat("dd/MM/yy", Locale.getDefault()).format(now)
            setTextColor(Color.parseColor("#B8B8B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            gravity = Gravity.END
        }
        clockBox.addView(timeTv)
        clockBox.addView(dateTv)
        clockTimeView = timeTv
        clockDateView = dateTv
        row.addView(clockBox)

        // Flush Bottom-Right Corner Switch Zone (26dp wide, full height, zero right margin!)
        val cornerZone = FrameLayout(windowContext).apply {
            setBackgroundColor(Color.parseColor("#1AFFFFFF"))
            setOnClickListener {
                collapseToHandle()
                onGoHome()
            }
        }
        val sliver = View(windowContext).apply {
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#B8FFFFFF"))
                cornerRadius = dp(2).toFloat()
            }
        }
        cornerZone.addView(
            sliver,
            FrameLayout.LayoutParams(dp(4), dp(28)).apply {
                gravity = Gravity.CENTER
            }
        )
        row.addView(cornerZone, LinearLayout.LayoutParams(dp(26), ViewGroup.LayoutParams.MATCH_PARENT))

        barBody.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        outerRoot.addView(
            barBody,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )

        // Smooth subtle slide-up reveal
        barBody.alpha = 0f
        barBody.translationY = dp(18).toFloat()

        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN

        if (addOverlayViewWithFallback(
                view = outerRoot,
                width = WindowManager.LayoutParams.MATCH_PARENT,
                height = barHeight,
                flags = flags,
                gravity = Gravity.BOTTOM or Gravity.FILL_HORIZONTAL
            )
        ) {
            expandedBarView = outerRoot
            barBody.animate().alpha(1f).translationY(0f).setDuration(140L).start()
            mainHandler.removeCallbacks(clockTickRunnable)
            mainHandler.postDelayed(clockTickRunnable, 10_000L)
        }
    }

    private fun addOverlayViewWithFallback(
        view: View,
        width: Int,
        height: Int,
        flags: Int,
        gravity: Int
    ): Boolean {
        val wm = windowManager ?: return false
        val types = buildList {
            if (useAccessibilityWindowType && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                add(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY)
            }
            if (SystemPermissionsHelper.canDrawOverlays(appContext)) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    add(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)
                } else {
                    @Suppress("DEPRECATION")
                    add(WindowManager.LayoutParams.TYPE_PHONE)
                }
            }
        }

        for (winType in types) {
            val params = WindowManager.LayoutParams(
                width,
                height,
                winType,
                flags,
                PixelFormat.TRANSLUCENT
            ).apply {
                this.gravity = gravity
                x = 0
                y = 0
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            val added = runCatching {
                wm.addView(view, params)
                true
            }.onFailure { err ->
                Log.w(TAG, "addView failed for type=$winType: ${err.message}")
            }.getOrDefault(false)
            if (added) return true
        }
        return false
    }

    private fun createOverlayBadgeButton(
        label: String,
        accentColor: Int,
        symbol: String,
        onClick: () -> Unit
    ): View {
        val btn = LinearLayout(windowContext).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = createRoundedBg(Color.parseColor("#24FFFFFF"))
            setPadding(dp(8), dp(5), dp(9), dp(5))
            setOnClickListener { onClick() }
        }
        val dot = TextView(windowContext).apply {
            text = symbol
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(accentColor)
                cornerRadius = dp(6).toFloat()
            }
        }
        btn.addView(dot, LinearLayout.LayoutParams(dp(22), dp(22)))
        btn.addView(
            TextView(windowContext).apply {
                text = label
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                maxLines = 1
                setPadding(dp(6), 0, 0, 0)
            }
        )
        return btn
    }

    private fun createRoundedBg(fillColor: Int): GradientDrawable = GradientDrawable().apply {
        setColor(fillColor)
        cornerRadius = dp(8).toFloat()
    }

    private fun launchDesktopAction(extraKey: String) {
        val intent = Intent(appContext, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            )
            putExtra(extraKey, true)
        }
        runCatching { appContext.startActivity(intent) }
    }

    private fun launchSystemApp(kind: AppKind) {
        val intent = Intent(appContext, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            )
            putExtra(BansifyAccessibilityService.EXTRA_SHORTCUT_TYPE, "SYSTEM")
            putExtra(BansifyAccessibilityService.EXTRA_SHORTCUT_TARGET, kind.name)
        }
        runCatching { appContext.startActivity(intent) }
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
    }
}

/**
 * Fallback overlay host used when the user granted "Display Over Other Apps" permission
 * even if BansifyAccessibilityService is temporarily disabled or not yet connected.
 * Automatically yields to BansifyAccessibilityService the moment it connects so there are
 * never duplicate overlay windows.
 */
object FallbackOverlayHost {
    private var manager: GlobalOverlayTaskbarManager? = null
    private var scope: CoroutineScope? = null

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
        scope?.cancel()
        scope = null
    }

    private fun ensureStarted(appCtx: Context) {
        if (manager != null) return
        val mgr = GlobalOverlayTaskbarManager(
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
        manager = mgr
        val jobScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = jobScope
        val store = SettingsDataStore(appCtx)
        jobScope.launch {
            store.settingsFlow.collect { settings ->
                mgr.updateSettings(settings)
            }
        }
    }
}
