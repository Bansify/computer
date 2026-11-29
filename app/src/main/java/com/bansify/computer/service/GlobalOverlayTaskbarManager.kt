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
import com.bansify.computer.R
import com.bansify.computer.data.repository.AndroidAppsProvider
import com.bansify.computer.model.AppKind
import com.bansify.computer.model.DesktopSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Lightweight native-View global overlay controller hosted by BansifyAccessibilityService.
 * Uses pure Android Views (zero Compose overhead, <1 MB RAM) to render:
 * 1. An auto-hide bottom edge pill inside fullscreen Android apps that expands into a
 *    floating dark Fluent taskbar on mouse hover/click and auto-hides after exactly 2 seconds.
 * 2. A flush bottom-right corner switch zone to jump cleanly between the active app and Home.
 * 3. A non-touchable system brightness dimmer scrim for HDMI Android TV boxes when brightness < 100%.
 */
class GlobalOverlayTaskbarManager(
    private val context: Context,
    private val onGoHome: () -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager

    private var handleView: View? = null
    private var expandedBarView: View? = null
    private var dimmerView: View? = null
    private var clockTextView: TextView? = null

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
            if (isExpanded && clockTextView != null) {
                clockTextView?.text = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                mainHandler.postDelayed(this, 10_000L)
            }
        }
    }

    fun updateSettings(settings: DesktopSettings) {
        mainHandler.post {
            val pinsChanged = currentSettings.pinnedTaskbarSystemKinds != settings.pinnedTaskbarSystemKinds ||
                currentSettings.pinnedTaskbarAndroidPackages != settings.pinnedTaskbarAndroidPackages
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
            if (isExternalAppActive == active && (active || (handleView == null && expandedBarView == null))) {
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

    fun destroy() {
        mainHandler.post {
            mainHandler.removeCallbacksAndMessages(null)
            removeViewSafe(handleView)
            removeViewSafe(expandedBarView)
            removeViewSafe(dimmerView)
            handleView = null
            expandedBarView = null
            dimmerView = null
            clockTextView = null
            isExpanded = false
            isExternalAppActive = false
        }
    }

    private fun syncOverlayState(rebuildExpanded: Boolean) {
        syncDimmerOverlay()
        val canDraw = SystemPermissionsHelper.canDrawOverlays(context)
        val shouldShow = isExternalAppActive && currentSettings.overlayTaskbarInAppsEnabled && canDraw

        if (!shouldShow) {
            removeViewSafe(handleView)
            removeViewSafe(expandedBarView)
            handleView = null
            expandedBarView = null
            clockTextView = null
            isExpanded = false
            mainHandler.removeCallbacks(autoHideRunnable)
            mainHandler.removeCallbacks(clockTickRunnable)
            return
        }

        if (isExpanded) {
            if (rebuildExpanded) {
                removeViewSafe(expandedBarView)
                expandedBarView = null
                clockTextView = null
            }
            showExpandedBar()
        } else {
            showHandleStrip()
        }
    }

    private fun syncDimmerOverlay() {
        val wm = windowManager ?: return
        val canDraw = SystemPermissionsHelper.canDrawOverlays(context)
        val brightness = currentSettings.brightnessPercent.coerceIn(15, 100)
        // Only draw system overlay dimmer while in external apps (DesktopScreen draws its own dimmer on desktop)
        if (!isExternalAppActive || !canDraw || brightness >= 100) {
            removeViewSafe(dimmerView)
            dimmerView = null
            return
        }
        val alpha = (((100 - brightness) / 100f) * 0.72f).coerceIn(0f, 0.72f)
        val scrimColor = Color.argb((alpha * 255).toInt(), 0, 0, 0)
        if (dimmerView == null) {
            val view = View(context).apply {
                setBackgroundColor(scrimColor)
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                overlayWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            )
            runCatching {
                wm.addView(view, params)
                dimmerView = view
            }
        } else {
            dimmerView?.setBackgroundColor(scrimColor)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showHandleStrip() {
        val wm = windowManager ?: return
        removeViewSafe(expandedBarView)
        expandedBarView = null
        clockTextView = null
        mainHandler.removeCallbacks(clockTickRunnable)

        if (handleView != null) return

        val stripHeight = dp(12)
        val container = FrameLayout(context).apply {
            setBackgroundColor(Color.TRANSPARENT)
        }

        // Exact subtle centered pill matching Desktop auto-hide handle (96dp x 3dp)
        val pill = View(context).apply {
            background = GradientDrawable().apply {
                setColor(Color.argb(128, 255, 255, 255))
                cornerRadius = dp(2).toFloat()
            }
        }
        container.addView(
            pill,
            FrameLayout.LayoutParams(dp(96), dp(3)).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                bottomMargin = dp(2)
            }
        )

        // Far bottom-right direct Home switch hotspot even while bar is collapsed
        val rightCornerHotspot = View(context).apply {
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener {
                onGoHome()
            }
        }
        container.addView(
            rightCornerHotspot,
            FrameLayout.LayoutParams(dp(26), ViewGroup.LayoutParams.MATCH_PARENT).apply {
                gravity = Gravity.END or Gravity.BOTTOM
            }
        )

        container.setOnHoverListener { _, event ->
            if (event.action == MotionEvent.ACTION_HOVER_ENTER ||
                event.action == MotionEvent.ACTION_HOVER_MOVE
            ) {
                expandTaskbar()
                true
            } else false
        }
        container.setOnClickListener { expandTaskbar() }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            stripHeight,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.START
        }

        runCatching {
            wm.addView(container, params)
            handleView = container
        }
    }

    private fun expandTaskbar() {
        if (!isExternalAppActive || !currentSettings.overlayTaskbarInAppsEnabled) return
        if (!SystemPermissionsHelper.canDrawOverlays(context)) return
        isExpanded = true
        showExpandedBar()
        scheduleAutoHide()
    }

    private fun collapseToHandle() {
        isExpanded = false
        isMouseOverBar = false
        mainHandler.removeCallbacks(autoHideRunnable)
        mainHandler.removeCallbacks(clockTickRunnable)
        if (isExternalAppActive && currentSettings.overlayTaskbarInAppsEnabled && SystemPermissionsHelper.canDrawOverlays(context)) {
            showHandleStrip()
        } else {
            removeViewSafe(expandedBarView)
            expandedBarView = null
            clockTextView = null
        }
    }

    private fun scheduleAutoHide() {
        mainHandler.removeCallbacks(autoHideRunnable)
        mainHandler.postDelayed(autoHideRunnable, AUTO_HIDE_TIMEOUT_MS)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showExpandedBar() {
        val wm = windowManager ?: return
        removeViewSafe(handleView)
        handleView = null

        if (expandedBarView != null) {
            scheduleAutoHide()
            return
        }

        val barHeight = dp(currentSettings.taskbarHeightDp.coerceIn(46, 62))
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#EC212121"))
        }

        // Top 1dp subtle Fluent hairline border
        root.addView(
            View(context).apply { setBackgroundColor(Color.parseColor("#33FFFFFF")) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1))
        )

        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), 0, 0, 0) // Zero right padding so bottom-right corner is flush!
        }

        // 1. Start / Home Button
        row.addView(createOverlayBadgeButton(
            label = "Home",
            accentColor = Color.parseColor("#3898FF"),
            symbol = "⊞",
            onClick = {
                collapseToHandle()
                launchDesktopAction(BansifyAccessibilityService.EXTRA_OPEN_START_MENU)
            }
        ))

        // 2. Search Pill
        val searchPill = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FF2E2E2E"))
                setStroke(dp(1), Color.parseColor("#3DFFFFFF"))
                cornerRadius = dp(18).toFloat()
            }
            setPadding(dp(12), dp(6), dp(14), dp(6))
            setOnClickListener {
                collapseToHandle()
                launchDesktopAction(BansifyAccessibilityService.EXTRA_OPEN_START_SEARCH)
            }
        }
        searchPill.addView(TextView(context).apply {
            text = "🔍  Search Bansify..."
            setTextColor(Color.parseColor("#D6D6D6"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            maxLines = 1
        })
        row.addView(
            searchPill,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)).apply {
                marginStart = dp(8)
                marginEnd = dp(8)
            }
        )

        // 3. Scrollable Pinned Apps Strip (System + Pinned Android Apps)
        val scroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
        }
        val appsStrip = LinearLayout(context).apply {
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
                    LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        marginEnd = dp(4)
                    }
                )
            }

        // Pinned Android apps (real app icons loaded lightly via PackageManager)
        val pm = context.packageManager
        currentSettings.pinnedTaskbarAndroidPackages.take(8).forEach { pkg ->
            val iconDrawable = runCatching { pm.getApplicationIcon(pkg) }.getOrNull()
            if (iconDrawable != null) {
                val iconBox = FrameLayout(context).apply {
                    background = createHoverBg(Color.TRANSPARENT)
                    setPadding(dp(5), dp(5), dp(5), dp(5))
                    setOnClickListener {
                        collapseToHandle()
                        AndroidAppsProvider(context).launchApp(pkg)
                    }
                }
                val iv = ImageView(context).apply {
                    setImageDrawable(iconDrawable)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }
                iconBox.addView(iv, FrameLayout.LayoutParams(dp(30), dp(30), Gravity.CENTER))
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

        // 4. Right Tray: Quick Settings pill + Clock + Flush Bottom-Right Home <-> Last App Corner
        val quickBtn = TextView(context).apply {
            text = "Wi-Fi • Vol"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            background = createHoverBg(Color.parseColor("#22FFFFFF"))
            setPadding(dp(10), dp(6), dp(10), dp(6))
            setOnClickListener {
                collapseToHandle()
                launchDesktopAction(BansifyAccessibilityService.EXTRA_OPEN_QUICK_SETTINGS)
            }
        }
        row.addView(
            quickBtn,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                marginStart = dp(6)
            }
        )

        val clockTv = TextView(context).apply {
            text = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(dp(10), 0, dp(8), 0)
        }
        clockTextView = clockTv
        row.addView(clockTv)

        // Flush Bottom-Right Corner Switch Zone (26dp wide, full height, zero right margin!)
        val cornerZone = FrameLayout(context).apply {
            setBackgroundColor(Color.parseColor("#1AFFFFFF"))
            setOnClickListener {
                collapseToHandle()
                onGoHome()
            }
        }
        val sliver = View(context).apply {
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#AAFFFFFF"))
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

        root.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // Hover tracking: keep bar open while hovering, auto-hide 2 seconds after mouse exits!
        root.setOnHoverListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_HOVER_ENTER,
                MotionEvent.ACTION_HOVER_MOVE -> {
                    isMouseOverBar = true
                    mainHandler.removeCallbacks(autoHideRunnable)
                }
                MotionEvent.ACTION_HOVER_EXIT -> {
                    isMouseOverBar = false
                    scheduleAutoHide()
                }
            }
            false
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            barHeight,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.START
        }

        runCatching {
            wm.addView(root, params)
            expandedBarView = root
            mainHandler.removeCallbacks(clockTickRunnable)
            mainHandler.postDelayed(clockTickRunnable, 10_000L)
        }
    }

    private fun createOverlayBadgeButton(
        label: String,
        accentColor: Int,
        symbol: String,
        onClick: () -> Unit
    ): View {
        val btn = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = createHoverBg(Color.parseColor("#24FFFFFF"))
            setPadding(dp(8), dp(5), dp(9), dp(5))
            setOnClickListener { onClick() }
        }
        val dot = TextView(context).apply {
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
        btn.addView(TextView(context).apply {
            text = label
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            maxLines = 1
            setPadding(dp(6), 0, 0, 0)
        })
        return btn
    }

    private fun createHoverBg(fillColor: Int): GradientDrawable = GradientDrawable().apply {
        setColor(fillColor)
        cornerRadius = dp(8).toFloat()
    }

    private fun launchDesktopAction(extraKey: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            )
            putExtra(extraKey, true)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun launchSystemApp(kind: AppKind) {
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            )
            putExtra(BansifyAccessibilityService.EXTRA_SHORTCUT_TYPE, "SYSTEM")
            putExtra(BansifyAccessibilityService.EXTRA_SHORTCUT_TARGET, kind.name)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun removeViewSafe(view: View?) {
        if (view == null) return
        runCatching { windowManager?.removeViewImmediate(view) }
    }

    private fun overlayWindowType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics
        ).toInt()

    companion object {
        const val AUTO_HIDE_TIMEOUT_MS = 2000L
    }
}
