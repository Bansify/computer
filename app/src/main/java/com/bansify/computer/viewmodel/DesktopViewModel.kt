package com.bansify.computer.viewmodel

import android.app.ActivityManager
import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bansify.computer.data.local.BansifyDatabase
import com.bansify.computer.data.local.BookmarkEntity
import com.bansify.computer.data.local.BrowserHistoryEntity
import com.bansify.computer.data.local.ClipboardEntryEntity
import com.bansify.computer.data.local.DeletedStickyNoteEntity
import com.bansify.computer.data.local.DesktopIconPositionEntity
import com.bansify.computer.data.local.DownloadRecordEntity
import com.bansify.computer.data.local.InstalledWebAppEntity
import com.bansify.computer.data.local.PinnedAndroidAppEntity
import com.bansify.computer.data.local.ScheduleTableRowEntity
import com.bansify.computer.data.local.SettingsDataStore
import com.bansify.computer.data.local.StickyNoteEntity
import com.bansify.computer.data.local.TodoItemEntity
import com.bansify.computer.data.repository.AndroidAppsProvider
import com.bansify.computer.data.repository.BansifyRepository
import com.bansify.computer.data.repository.FileSystemManager
import com.bansify.computer.data.repository.SafeDownloadEngine
import com.bansify.computer.data.repository.WebMetadataFetcher
import com.bansify.computer.model.AppKind
import com.bansify.computer.model.CustomShortcutBinding
import com.bansify.computer.model.DesktopIconSize
import com.bansify.computer.model.DesktopSettings
import com.bansify.computer.model.DesktopWindow
import com.bansify.computer.model.InstalledAndroidApp
import com.bansify.computer.model.OverlayTaskbarHideMode
import com.bansify.computer.model.ShortcutTargetType
import com.bansify.computer.model.StoreCatalogApp
import com.bansify.computer.model.SystemNotification
import com.bansify.computer.model.SystemTelemetry
import com.bansify.computer.model.VirtualDesktop
import com.bansify.computer.model.WallpaperOption
import com.bansify.computer.model.WindowSnapState
import com.bansify.computer.model.WorkspacePreset
import com.bansify.computer.model.shortcutKeyLabel
import com.bansify.computer.service.BansifyAccessibilityService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class DesktopUiState(
    val windows: List<DesktopWindow> = emptyList(),
    val activeWindowId: String? = null,
    val desktops: List<VirtualDesktop> = listOf(
        VirtualDesktop(1, "Desktop 1"),
        VirtualDesktop(2, "Work & Media")
    ),
    val currentDesktopId: Int = 1,
    val isStartMenuOpen: Boolean = false,
    val isSearchFocused: Boolean = false,
    val isTaskViewOpen: Boolean = false,
    val isQuickSettingsOpen: Boolean = false,
    val isNotificationCenterOpen: Boolean = false,
    val isClipboardOpen: Boolean = false,
    val isRunDialogOpen: Boolean = false,
    val isAltTabOpen: Boolean = false,
    val altTabSelectedWindowId: String? = null,
    val isLockScreenVisible: Boolean = false,
    val isScreensaverActive: Boolean = false,
    val isPowerModalOpen: Boolean = false,
    val draggingWindowId: String? = null,
    val aeroSnapPreview: WindowSnapState? = null,
    val volumeOsdVisible: Boolean = false,
    val notifications: List<SystemNotification> = listOf(
        SystemNotification(
            id = "welcome_notif",
            title = "Welcome to Bansify Computer",
            message = "Drag any window to a screen edge for Aero Snap, hover taskbar icons for Aero Peek, or try Win+R / Win+V / Alt+Tab.",
            source = "Bansify OS"
        )
    ),
    val toastBanner: String? = null,
    val pendingBrowserUrl: String? = null,
    val ringingAlarmTitle: String? = null,
    val ringingAlarmTime: String? = null,
    val ramHistory: List<Float> = listOf(0.32f, 0.35f, 0.34f, 0.36f, 0.35f, 0.38f)
)

class DesktopViewModel(application: Application) : AndroidViewModel(application) {

    private val database = BansifyDatabase.getInstance(application)
    val repository = BansifyRepository(database)
    val fileSystemManager = FileSystemManager(application)
    val androidAppsProvider = AndroidAppsProvider(application)
    val connectivityController = com.bansify.computer.data.repository.ConnectivityController(application)
    private val settingsStore = SettingsDataStore(application)

    private val clipboardManager =
        application.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager

    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        runCatching {
            val clip = clipboardManager?.primaryClip
            if (clip != null && clip.itemCount > 0) {
                val text = clip.getItemAt(0)?.coerceToText(application)?.toString()
                if (!text.isNullOrBlank()) {
                    viewModelScope.launch { runCatching { repository.addClipboardEntry(text) } }
                }
            }
        }
    }

    private val _uiState = MutableStateFlow(DesktopUiState())
    val uiState: StateFlow<DesktopUiState> = _uiState.asStateFlow()

    val settings: StateFlow<DesktopSettings> = settingsStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DesktopSettings()
    )

    val installedWebApps: StateFlow<List<InstalledWebAppEntity>> = repository.installedWebApps.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val browserHistory: StateFlow<List<BrowserHistoryEntity>> = repository.history.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val downloads: StateFlow<List<DownloadRecordEntity>> = repository.downloads.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val iconPositions: StateFlow<List<DesktopIconPositionEntity>> = repository.iconPositions.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val pinnedAndroidApps: StateFlow<List<PinnedAndroidAppEntity>> = repository.pinnedAndroidApps.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val clipboardHistory: StateFlow<List<ClipboardEntryEntity>> = repository.clipboardHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val stickyNotes: StateFlow<List<StickyNoteEntity>> = repository.stickyNotes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val deletedStickyNotes: StateFlow<List<DeletedStickyNoteEntity>> = repository.deletedStickyNotes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val scheduleRows: StateFlow<List<ScheduleTableRowEntity>> = repository.scheduleRows.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val todoItems: StateFlow<List<TodoItemEntity>> = repository.todoItems.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _androidApps = MutableStateFlow<List<InstalledAndroidApp>>(emptyList())
    val androidApps: StateFlow<List<InstalledAndroidApp>> = _androidApps.asStateFlow()

    private val _telemetry = MutableStateFlow(SystemTelemetry())
    val telemetry: StateFlow<SystemTelemetry> = _telemetry.asStateFlow()

    private val _liveBrightnessPercent = MutableStateFlow(100)
    val liveBrightnessPercent: StateFlow<Int> = _liveBrightnessPercent.asStateFlow()

    private var nextZIndex = 10
    private var nextDesktopId = 3
    private var lastActivityTimestamp = System.currentTimeMillis()
    @Volatile
    private var screensaverActivatedAtMs: Long = 0L
    private var lastAlarmFiredKey: String = ""
    private var hasLaunchedStartup = false
    private var volumeOsdJob: kotlinx.coroutines.Job? = null
    private var brightnessSaveJob: kotlinx.coroutines.Job? = null
    private val isForegroundFlow = MutableStateFlow(true)
    private val isOverlayUiActiveFlow = MutableStateFlow(false)
    @Volatile
    var isExternalOverlayMode: Boolean = false
        private set

    init {
        viewModelScope.launch { fileSystemManager.ensureDefaultFilesAsync() }
        refreshAndroidApps()
        startTelemetryPolling()
        startScreensaverWatcher()
        startAlarmWatcher()
        launchStartupAppsOnce()
        runCatching { clipboardManager?.addPrimaryClipChangedListener(clipboardListener) }
        viewModelScope.launch {
            runCatching {
                val s = settingsStore.settingsFlow.first()
                _liveBrightnessPercent.value = s.brightnessPercent.coerceIn(15, 100)
                _telemetry.update { it.copy(brightnessPercent = s.brightnessPercent.coerceIn(15, 100)) }
                if (s.soundEffectsEnabled) {
                    com.bansify.computer.ui.desktop.WindowsSoundEngine.play(com.bansify.computer.ui.desktop.UiSoundKind.STARTUP)
                }
            }
        }
        viewModelScope.launch {
            BansifyAccessibilityService.volumeKeyEvents.collect {
                syncVolumeAndShowOsd()
            }
        }
    }

    override fun onCleared() {
        runCatching { clipboardManager?.removePrimaryClipChangedListener(clipboardListener) }
        com.bansify.computer.ui.desktop.WindowsSoundEngine.stopAlarmRing()
        super.onCleared()
    }

    fun setForegroundActive(active: Boolean) {
        isForegroundFlow.value = active
        if (active) {
            isExternalOverlayMode = false
            lastActivityTimestamp = System.currentTimeMillis()
        }
    }

    fun setOverlayUiActive(externalMode: Boolean, overlayExpandedOrWindowsVisible: Boolean) {
        isExternalOverlayMode = externalMode
        isOverlayUiActiveFlow.value = externalMode && overlayExpandedOrWindowsVisible
    }

    fun canWakeScreensaverNow(): Boolean =
        (android.os.SystemClock.elapsedRealtime() - screensaverActivatedAtMs) >= 800L

    fun onHomeButtonPressed() {
        registerUserActivity()
        closeAllFlyouts()
    }

    /**
     * Fixed F1 Home action: always lands cleanly on Bansify Home Desktop
     * (minimizing open floating windows & dismissing flyouts) and never bounces back to the last app.
     */
    fun goToCleanHomeDesktop() {
        registerUserActivity()
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map { w ->
                    if (w.desktopId == state.currentDesktopId) w.copy(isMinimized = true) else w
                },
                activeWindowId = null,
                isStartMenuOpen = false,
                isSearchFocused = false,
                isTaskViewOpen = false,
                isQuickSettingsOpen = false,
                isNotificationCenterOpen = false,
                isClipboardOpen = false,
                isRunDialogOpen = false,
                isAltTabOpen = false,
                isPowerModalOpen = false
            )
        }
    }

    fun openStartMenuDirect(focusSearch: Boolean) {
        registerUserActivity()
        _uiState.update {
            it.copy(
                isStartMenuOpen = true,
                isSearchFocused = focusSearch,
                isTaskViewOpen = false,
                isQuickSettingsOpen = false,
                isNotificationCenterOpen = false,
                isClipboardOpen = false,
                isRunDialogOpen = false,
                isAltTabOpen = false,
                isPowerModalOpen = false
            )
        }
    }

    fun openQuickSettingsDirect() {
        registerUserActivity()
        _uiState.update {
            it.copy(
                isQuickSettingsOpen = true,
                isStartMenuOpen = false,
                isTaskViewOpen = false,
                isNotificationCenterOpen = false,
                isClipboardOpen = false,
                isRunDialogOpen = false,
                isAltTabOpen = false,
                isPowerModalOpen = false
            )
        }
    }

    /**
     * Bottom-right corner Home <-> Last App cycle:
     * - If any internal floating window is visible, minimize all to show Home Desktop.
     * - If already on clean Home Desktop and an external Android app was previously active,
     *   switch straight back into that app (so clicking the corner again inside the app cycles back to Home!).
     * - Otherwise restore minimized internal floating windows if any exist.
     */
    fun toggleShowDesktopOrLastApp() {
        registerUserActivity()
        val state = _uiState.value
        val currentWins = state.windows.filter { it.desktopId == state.currentDesktopId }
        val hasVisibleInternal = currentWins.any { !it.isMinimized }
        if (hasVisibleInternal) {
            goToCleanHomeDesktop()
            return
        }

        val lastExternalPkg = com.bansify.computer.service.LastAppTracker.lastExternalPackage.value
        if (!lastExternalPkg.isNullOrBlank()) {
            closeAllFlyouts()
            val launched = androidAppsProvider.launchApp(lastExternalPkg)
            if (launched) return
        }

        if (currentWins.isNotEmpty()) {
            _uiState.update { s ->
                s.copy(
                    windows = s.windows.map { w ->
                        if (w.desktopId == s.currentDesktopId) w.copy(isMinimized = false) else w
                    },
                    activeWindowId = currentWins.maxByOrNull { it.zIndex }?.id,
                    isStartMenuOpen = false,
                    isQuickSettingsOpen = false,
                    isNotificationCenterOpen = false,
                    isTaskViewOpen = false,
                    isClipboardOpen = false
                )
            }
        }
    }

    fun registerUserActivity(forceWake: Boolean = false) {
        lastActivityTimestamp = System.currentTimeMillis()
        if (_uiState.value.isScreensaverActive) {
            if (forceWake || canWakeScreensaverNow()) {
                _uiState.update { it.copy(isScreensaverActive = false) }
            }
        }
    }

    private fun startScreensaverWatcher() {
        viewModelScope.launch {
            while (isActive) {
                if (!isForegroundFlow.value) {
                    isForegroundFlow.first { it }
                    continue
                }
                delay(10_000L)
                if (!isForegroundFlow.value) continue
                val minutes = settings.value.screensaverMinutes
                if (minutes > 0 && !_uiState.value.isScreensaverActive && !_uiState.value.isLockScreenVisible) {
                    val idleMs = System.currentTimeMillis() - lastActivityTimestamp
                    if (idleMs >= minutes * 60_000L) {
                        screensaverActivatedAtMs = android.os.SystemClock.elapsedRealtime()
                        _uiState.update { it.copy(isScreensaverActive = true) }
                    }
                }
            }
        }
    }

    /**
     * Reliable ViewModel-scoped alarm watcher that checks every second regardless of whether
     * desktop widgets are visible, and triggers a real audible looping alarm + ringing modal.
     */
    private fun startAlarmWatcher() {
        viewModelScope.launch {
            val fmt24 = java.text.SimpleDateFormat("HH:mm", java.util.Locale.US)
            val fmtDateKey = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
            val fmt12 = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault())
            while (isActive) {
                val cur = settings.value
                if (cur.desktopAlarmEnabled && cur.desktopAlarmTime.isNotBlank()) {
                    val now = java.util.Date()
                    val now24 = fmt24.format(now)
                    val minuteKey = fmtDateKey.format(now)
                    if (now24 == cur.desktopAlarmTime.trim() && lastAlarmFiredKey != minuteKey) {
                        lastAlarmFiredKey = minuteKey
                        triggerDesktopAlarmAlert(
                            label = cur.desktopAlarmLabel,
                            timeText = fmt12.format(now)
                        )
                    }
                }
                delay(1000L)
            }
        }
    }

    private fun launchStartupAppsOnce() {
        if (hasLaunchedStartup) return
        hasLaunchedStartup = true
        viewModelScope.launch {
            val currentSettings = settingsStore.settingsFlow.first()
            if (currentSettings.startupAppIds.isEmpty()) return@launch
            val webApps = repository.installedWebApps.first()
            currentSettings.startupAppIds.forEach { token ->
                val sysKind = AppKind.entries.firstOrNull { it.name == token }
                if (sysKind != null && sysKind != AppKind.WEB_APP) {
                    openApp(sysKind)
                } else {
                    webApps.firstOrNull { it.id == token }?.let { openWebApp(it) }
                }
            }
        }
    }

    fun refreshAndroidApps() {
        viewModelScope.launch {
            _androidApps.value = androidAppsProvider.loadInstalledApps()
        }
    }

    private fun startTelemetryPolling() {
        viewModelScope.launch {
            while (isActive) {
                if (!isForegroundFlow.value && !isOverlayUiActiveFlow.value) {
                    kotlinx.coroutines.flow.combine(isForegroundFlow, isOverlayUiActiveFlow) { fg, ov -> fg || ov }
                        .first { it }
                    continue
                }
                val snap = withContext(Dispatchers.IO) {
                    runCatching { collectTelemetry() }.getOrDefault(_telemetry.value)
                }
                _telemetry.value = snap
                _uiState.update { state ->
                    val updatedHist = (state.ramHistory + (snap.ramPercent / 100f)).takeLast(24)
                    state.copy(ramHistory = updatedHist)
                }
                delay(4000L)
            }
        }
    }

    private fun collectTelemetry(): SystemTelemetry {
        val ctx = getApplication<Application>()

        var totalMb = 2048L
        var usedMb = 640L
        var ramPct = 31
        runCatching {
            val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)
            totalMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(1L)
            val availMb = memInfo.availMem / (1024L * 1024L)
            usedMb = (totalMb - availMb).coerceAtLeast(0L)
            ramPct = ((usedMb * 100) / totalMb).toInt().coerceIn(0, 100)
        }

        val storage = runCatching { fileSystemManager.getDeviceStorageStats() }
            .getOrDefault(com.bansify.computer.data.repository.StorageStats(64f, 18f, 46f, 0.28f))

        var batteryPct = 100
        var charging = true
        runCatching {
            val batteryIntent = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 100) ?: 100
            val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_CHARGING)
                ?: BatteryManager.BATTERY_STATUS_CHARGING
            batteryPct = if (scale > 0) ((level * 100) / scale).coerceIn(0, 100) else 100
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        }

        var netConnected = false
        var netLabel = "Offline"
        runCatching {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val activeNet = cm?.activeNetwork
            val caps = cm?.getNetworkCapabilities(activeNet)
            val hasWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
            val hasEth = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
            val hasCell = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
            netConnected = hasWifi || hasEth || hasCell
            netLabel = when {
                hasEth -> "Ethernet"
                hasWifi -> "Wi-Fi"
                hasCell -> "Mobile Data"
                else -> "Offline"
            }
        }

        var volPct = _telemetry.value.volumePercent
        runCatching {
            val audio = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val maxVol = audio?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
            val curVol = audio?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 8
            volPct = ((curVol * 100) / maxVol).coerceIn(0, 100)
        }

        connectivityController.refreshWifiStatus()
        connectivityController.refreshBluetoothStatus()
        val wifiInfo = connectivityController.wifiState.value
        val btInfo = connectivityController.bluetoothState.value

        val effectiveNetLabel = when {
            wifiInfo.isEthernet -> "Ethernet"
            wifiInfo.isConnected && wifiInfo.connectedSsid.isNotBlank() -> wifiInfo.connectedSsid
            else -> netLabel
        }

        return SystemTelemetry(
            ramUsedMb = usedMb,
            ramTotalMb = totalMb,
            ramPercent = ramPct,
            storageUsedGb = storage.usedGb,
            storageTotalGb = storage.totalGb,
            cpuCores = Runtime.getRuntime().availableProcessors(),
            batteryPercent = batteryPct,
            isCharging = charging,
            isWifiConnected = netConnected,
            networkLabel = effectiveNetLabel,
            wifiSsid = wifiInfo.connectedSsid,
            wifiSignalLevel = wifiInfo.signalLevel,
            isBluetoothEnabled = btInfo.isEnabled,
            connectedBluetoothCount = btInfo.pairedDevices.count { it.isConnected },
            volumePercent = volPct,
            brightnessPercent = _liveBrightnessPercent.value
        )
    }

    fun setVolumePercent(percent: Int) {
        val ctx = getApplication<Application>()
        val audio = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val clamped = percent.coerceIn(0, 100)
        val target = ((clamped * maxVol) / 100).coerceIn(0, maxVol)
        runCatching {
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
            _telemetry.update { it.copy(volumePercent = clamped) }
            showVolumeOsd()
        }
    }

    fun adjustHardwareVolume(keyCode: Int) {
        val ctx = getApplication<Application>()
        val updated = BansifyAccessibilityService.adjustTvVolume(ctx, keyCode)
        if (updated != null) {
            _telemetry.update { it.copy(volumePercent = updated) }
            showVolumeOsd()
        } else {
            syncVolumeAndShowOsd()
        }
    }

    fun syncVolumeAndShowOsd() {
        viewModelScope.launch {
            delay(40L)
            runCatching {
                val ctx = getApplication<Application>()
                val audio = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return@runCatching
                val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                val curVol = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                val muted = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M &&
                    audio.isStreamMute(AudioManager.STREAM_MUSIC)
                val volPct = if (muted) 0 else ((curVol * 100) / maxVol).coerceIn(0, 100)
                _telemetry.update { it.copy(volumePercent = volPct) }
                showVolumeOsd()
            }
        }
    }

    fun adjustVolumeStep(deltaPercent: Int) {
        setVolumePercent(_telemetry.value.volumePercent + deltaPercent)
    }

    fun toggleMuteVolume() {
        adjustHardwareVolume(android.view.KeyEvent.KEYCODE_VOLUME_MUTE)
    }

    private fun showVolumeOsd() {
        _uiState.update { it.copy(volumeOsdVisible = true) }
        volumeOsdJob?.cancel()
        volumeOsdJob = viewModelScope.launch {
            delay(2200L)
            _uiState.update { it.copy(volumeOsdVisible = false) }
        }
    }

    fun playUiSound(kind: com.bansify.computer.ui.desktop.UiSoundKind) {
        if (settings.value.soundEffectsEnabled) {
            com.bansify.computer.ui.desktop.WindowsSoundEngine.play(kind)
        }
    }

    // --- Window Management ---

    fun openApp(
        kind: AppKind,
        initialPath: String? = null,
        initialFilePath: String? = null,
        forceNew: Boolean = false,
        snapState: WindowSnapState = WindowSnapState.NORMAL
    ): String {
        registerUserActivity()
        closeAllFlyouts()
        val state = _uiState.value

        if (!forceNew && kind != AppKind.NOTEPAD && kind != AppKind.FILE_EXPLORER && kind != AppKind.MEDIA_VIEWER) {
            val existing = state.windows.firstOrNull {
                it.kind == kind && it.desktopId == state.currentDesktopId
            }
            if (existing != null) {
                if (snapState != WindowSnapState.NORMAL) {
                    snapWindow(existing.id, snapState)
                } else {
                    focusWindow(existing.id)
                }
                return existing.id
            }
        }

        val countOnDesktop = state.windows.count { it.desktopId == state.currentDesktopId }
        val offset = (countOnDesktop % 6) * 28f
        val (defaultW, defaultH, defaultTitle) = when (kind) {
            AppKind.BANSIFY_STORE -> Triple(920f, 580f, "Bansify Store")
            AppKind.BANSIFY_BROWSER -> Triple(960f, 600f, "Bansify Browser")
            AppKind.FILE_EXPLORER -> Triple(860f, 540f, "File Explorer")
            AppKind.RECYCLE_BIN -> Triple(820f, 500f, "Recycle Bin")
            AppKind.NOTEPAD -> Triple(680f, 480f, initialFilePath?.substringAfterLast("/") ?: "Untitled - Notepad")
            AppKind.CALCULATOR -> Triple(370f, 520f, "Calculator")
            AppKind.TERMINAL -> Triple(760f, 470f, "Bansify PowerShell")
            AppKind.SETTINGS -> Triple(900f, 580f, "Settings")
            AppKind.TASK_MANAGER -> Triple(760f, 520f, "Task Manager")
            AppKind.ANDROID_APPS -> Triple(820f, 540f, "Android & TV Apps")
            AppKind.MEDIA_VIEWER -> Triple(840f, 560f, initialFilePath?.substringAfterLast("/") ?: "Media & Document Viewer")
            AppKind.WEB_APP -> Triple(940f, 580f, "Web App")
        }

        val win = DesktopWindow(
            id = "win_${UUID.randomUUID().toString().take(8)}",
            title = defaultTitle,
            kind = kind,
            desktopId = state.currentDesktopId,
            xDp = 56f + offset,
            yDp = 24f + offset,
            widthDp = defaultW,
            heightDp = defaultH,
            isMinimized = false,
            snapState = snapState,
            zIndex = ++nextZIndex,
            initialPath = if (kind == AppKind.RECYCLE_BIN) "Recycle Bin" else initialPath,
            initialFilePath = initialFilePath,
            showOverExternalApps = isExternalOverlayMode
        )

        _uiState.update {
            it.copy(
                windows = it.windows + win,
                activeWindowId = win.id
            )
        }
        return win.id
    }

    fun openFileSmartly(relativePath: String) {
        val ext = relativePath.substringAfterLast(".", "").lowercase()
        val mediaExts = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "mp4", "mkv", "webm", "3gp", "mp3", "wav", "ogg", "m4a", "md", "html", "htm")
        if (ext in mediaExts) {
            openApp(AppKind.MEDIA_VIEWER, initialFilePath = relativePath, forceNew = true)
        } else {
            openApp(AppKind.NOTEPAD, initialFilePath = relativePath, forceNew = true)
        }
    }

    fun openWebApp(app: InstalledWebAppEntity, snapState: WindowSnapState = WindowSnapState.NORMAL) {
        registerUserActivity()
        closeAllFlyouts()
        val state = _uiState.value
        val existing = state.windows.firstOrNull {
            it.kind == AppKind.WEB_APP && it.webAppId == app.id && it.desktopId == state.currentDesktopId
        }
        if (existing != null) {
            focusWindow(existing.id)
            return
        }

        val countOnDesktop = state.windows.count { it.desktopId == state.currentDesktopId }
        val offset = (countOnDesktop % 6) * 26f
        val win = DesktopWindow(
            id = "webapp_${UUID.randomUUID().toString().take(8)}",
            title = app.name,
            kind = AppKind.WEB_APP,
            desktopId = state.currentDesktopId,
            xDp = 48f + offset,
            yDp = 20f + offset,
            widthDp = 960f,
            heightDp = 600f,
            isMinimized = false,
            snapState = snapState,
            zIndex = ++nextZIndex,
            webAppId = app.id,
            webAppUrl = app.url,
            webAppIconUrl = app.iconUrl,
            webAppAccentHex = app.accentHex,
            desktopUserAgent = app.desktopUserAgent,
            showOverExternalApps = isExternalOverlayMode
        )

        _uiState.update {
            it.copy(
                windows = it.windows + win,
                activeWindowId = win.id
            )
        }
    }

    fun openUrlInBrowser(url: String) {
        val normalized = WebMetadataFetcher.normalizeBrowserInput(url)
        _uiState.update { it.copy(pendingBrowserUrl = normalized) }
        openApp(AppKind.BANSIFY_BROWSER)
    }

    fun consumePendingBrowserUrl(): String? {
        val url = _uiState.value.pendingBrowserUrl
        if (url != null) _uiState.update { it.copy(pendingBrowserUrl = null) }
        return url
    }

    fun updateWindowTitle(windowId: String, newTitle: String) {
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map { w ->
                    if (w.id == windowId) w.copy(title = newTitle) else w
                }
            )
        }
    }

    fun focusWindow(windowId: String) {
        registerUserActivity()
        val z = ++nextZIndex
        _uiState.update { state ->
            val target = state.windows.firstOrNull { it.id == windowId }
            state.copy(
                currentDesktopId = target?.desktopId ?: state.currentDesktopId,
                activeWindowId = windowId,
                isStartMenuOpen = false,
                isQuickSettingsOpen = false,
                isNotificationCenterOpen = false,
                isTaskViewOpen = false,
                isClipboardOpen = false,
                isAltTabOpen = false,
                windows = state.windows.map { w ->
                    if (w.id == windowId) {
                        w.copy(
                            isMinimized = false,
                            zIndex = z,
                            showOverExternalApps = w.showOverExternalApps || isExternalOverlayMode
                        )
                    } else w
                }
            )
        }
    }

    fun toggleTaskbarWindow(windowId: String) {
        val state = _uiState.value
        val win = state.windows.firstOrNull { it.id == windowId } ?: return
        if (!win.isMinimized && state.activeWindowId == windowId && win.desktopId == state.currentDesktopId) {
            minimizeWindow(windowId)
        } else {
            focusWindow(windowId)
        }
    }

    fun minimizeWindow(windowId: String) {
        _uiState.update { state ->
            val updated = state.windows.map { w ->
                if (w.id == windowId) w.copy(isMinimized = true) else w
            }
            val nextActive = updated
                .filter { it.desktopId == state.currentDesktopId && !it.isMinimized }
                .maxByOrNull { it.zIndex }?.id
            state.copy(windows = updated, activeWindowId = nextActive)
        }
    }

    fun closeWindow(windowId: String) {
        _uiState.update { state ->
            val remaining = state.windows.filterNot { it.id == windowId }
            val nextActive = remaining
                .filter { it.desktopId == state.currentDesktopId && !it.isMinimized }
                .maxByOrNull { it.zIndex }?.id
            state.copy(windows = remaining, activeWindowId = nextActive)
        }
    }

    fun closeFocusedWindow() {
        val active = _uiState.value.activeWindowId ?: return
        closeWindow(active)
    }

    fun toggleMaximizeWindow(windowId: String) {
        val z = ++nextZIndex
        _uiState.update { state ->
            state.copy(
                activeWindowId = windowId,
                windows = state.windows.map { w ->
                    if (w.id == windowId) {
                        val nextSnap = if (w.snapState == WindowSnapState.MAXIMIZED) {
                            WindowSnapState.NORMAL
                        } else {
                            WindowSnapState.MAXIMIZED
                        }
                        w.copy(snapState = nextSnap, zIndex = z)
                    } else w
                }
            )
        }
    }

    fun snapWindow(windowId: String, snapState: WindowSnapState) {
        val z = ++nextZIndex
        _uiState.update { state ->
            state.copy(
                activeWindowId = windowId,
                draggingWindowId = null,
                aeroSnapPreview = null,
                windows = state.windows.map { w ->
                    if (w.id == windowId) w.copy(snapState = snapState, zIndex = z, isMinimized = false) else w
                }
            )
        }
        playUiSound(com.bansify.computer.ui.desktop.UiSoundKind.SNAP)
    }

    fun updateWindowDragPreview(windowId: String?, snapPreview: WindowSnapState?) {
        _uiState.update {
            if (it.draggingWindowId == windowId && it.aeroSnapPreview == snapPreview) it
            else it.copy(draggingWindowId = windowId, aeroSnapPreview = snapPreview)
        }
    }

    fun commitWindowDragSnap(windowId: String) {
        val preview = _uiState.value.aeroSnapPreview
        _uiState.update { it.copy(draggingWindowId = null, aeroSnapPreview = null) }
        if (preview != null && preview != WindowSnapState.NORMAL) {
            snapWindow(windowId, preview)
        }
    }

    fun snapFocusedWindow(snapState: WindowSnapState) {
        val active = _uiState.value.activeWindowId ?: return
        snapWindow(active, snapState)
    }

    fun minimizeFocusedWindow() {
        val active = _uiState.value.activeWindowId ?: return
        minimizeWindow(active)
    }

    fun moveWindow(windowId: String, deltaXDp: Float, deltaYDp: Float, maxW: Float, maxH: Float) {
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map { w ->
                    if (w.id == windowId) {
                        val base = if (w.snapState != WindowSnapState.NORMAL) {
                            w.copy(snapState = WindowSnapState.NORMAL)
                        } else w
                        val newX = (base.xDp + deltaXDp).coerceIn(-base.widthDp * 0.5f, (maxW - 120f).coerceAtLeast(0f))
                        val newY = (base.yDp + deltaYDp).coerceIn(0f, (maxH - 64f).coerceAtLeast(0f))
                        base.copy(xDp = newX, yDp = newY)
                    } else w
                }
            )
        }
    }

    fun resizeWindow(windowId: String, deltaWDp: Float, deltaHDp: Float, maxW: Float, maxH: Float) {
        resizeWindowEdges(windowId, 0f, 0f, deltaWDp, deltaHDp, maxW, maxH)
    }

    /**
     * Full 8-direction window resizing supporting all 4 edges and 4 corners cleanly.
     */
    fun resizeWindowEdges(
        windowId: String,
        dLeftDp: Float,
        dTopDp: Float,
        dRightDp: Float,
        dBottomDp: Float,
        maxW: Float,
        maxH: Float
    ) {
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map { w ->
                    if (w.id == windowId) {
                        val minW = 320f
                        val minH = 240f
                        val capW = maxW.coerceAtLeast(360f)
                        val capH = maxH.coerceAtLeast(280f)

                        var newX = w.xDp
                        var newY = w.yDp
                        var newW = w.widthDp
                        var newH = w.heightDp

                        if (dLeftDp != 0f) {
                            val proposedW = (newW - dLeftDp).coerceIn(minW, capW)
                            val appliedDelta = newW - proposedW
                            newX = (newX + appliedDelta).coerceIn(-proposedW * 0.4f, (maxW - 120f).coerceAtLeast(0f))
                            newW = proposedW
                        }
                        if (dRightDp != 0f) {
                            newW = (newW + dRightDp).coerceIn(minW, capW)
                        }
                        if (dTopDp != 0f) {
                            val proposedH = (newH - dTopDp).coerceIn(minH, capH)
                            val appliedDelta = newH - proposedH
                            newY = (newY + appliedDelta).coerceIn(0f, (maxH - 72f).coerceAtLeast(0f))
                            newH = proposedH
                        }
                        if (dBottomDp != 0f) {
                            newH = (newH + dBottomDp).coerceIn(minH, capH)
                        }

                        w.copy(
                            xDp = newX,
                            yDp = newY,
                            widthDp = newW,
                            heightDp = newH,
                            snapState = WindowSnapState.NORMAL
                        )
                    } else w
                }
            )
        }
    }

    fun minimizeAllOnCurrentDesktop() {
        _uiState.update { state ->
            val currentWins = state.windows.filter { it.desktopId == state.currentDesktopId }
            val allMinimized = currentWins.isNotEmpty() && currentWins.all { it.isMinimized }
            state.copy(
                windows = state.windows.map { w ->
                    if (w.desktopId == state.currentDesktopId) w.copy(isMinimized = !allMinimized) else w
                },
                activeWindowId = if (!allMinimized) null else currentWins.maxByOrNull { it.zIndex }?.id,
                isStartMenuOpen = false,
                isQuickSettingsOpen = false,
                isNotificationCenterOpen = false,
                isTaskViewOpen = false,
                isClipboardOpen = false
            )
        }
    }

    // Visual Alt+Tab Switcher
    fun cycleAltTabSwitcher() {
        registerUserActivity()
        val state = _uiState.value
        val currentWins = state.windows
            .filter { it.desktopId == state.currentDesktopId }
            .sortedByDescending { it.zIndex }
        if (currentWins.isEmpty()) return

        if (!state.isAltTabOpen) {
            val nextIdx = if (currentWins.size > 1) 1 else 0
            _uiState.update {
                it.copy(
                    isAltTabOpen = true,
                    altTabSelectedWindowId = currentWins[nextIdx].id,
                    isStartMenuOpen = false,
                    isTaskViewOpen = false,
                    isQuickSettingsOpen = false,
                    isNotificationCenterOpen = false,
                    isClipboardOpen = false
                )
            }
        } else {
            val idx = currentWins.indexOfFirst { it.id == state.altTabSelectedWindowId }
            val next = currentWins[(idx + 1) % currentWins.size]
            _uiState.update { it.copy(altTabSelectedWindowId = next.id) }
        }
    }

    fun confirmAltTabSelection() {
        val target = _uiState.value.altTabSelectedWindowId
        if (target != null) {
            focusWindow(target)
        } else {
            _uiState.update { it.copy(isAltTabOpen = false) }
        }
    }

    // --- 1-Click Workspace Presets ---

    fun applyWorkspacePreset(preset: WorkspacePreset) {
        registerUserActivity()
        closeAllFlyouts()
        when (preset) {
            WorkspacePreset.WORK -> {
                openApp(AppKind.BANSIFY_BROWSER, snapState = WindowSnapState.SNAP_LEFT)
                openApp(AppKind.NOTEPAD, forceNew = false, snapState = WindowSnapState.SNAP_RIGHT)
                showToast("Work Mode applied (Browser + Notepad)")
            }
            WorkspacePreset.CINEMA -> {
                updateSettings { it.copy(autoHideTaskbar = true) }
                openApp(AppKind.BANSIFY_STORE, snapState = WindowSnapState.MAXIMIZED)
                showToast("TV Cinema Mode active (Auto-Hide Taskbar enabled)")
            }
            WorkspacePreset.DEVELOPER -> {
                openApp(AppKind.FILE_EXPLORER, snapState = WindowSnapState.SNAP_TOP_LEFT)
                openApp(AppKind.TERMINAL, snapState = WindowSnapState.SNAP_BOTTOM_LEFT)
                openApp(AppKind.TASK_MANAGER, snapState = WindowSnapState.SNAP_RIGHT)
                showToast("Power / Dev 3-Pane Workspace applied")
            }
            WorkspacePreset.MULTITASK -> {
                openApp(AppKind.BANSIFY_BROWSER, snapState = WindowSnapState.SNAP_TOP_LEFT)
                openApp(AppKind.BANSIFY_STORE, snapState = WindowSnapState.SNAP_TOP_RIGHT)
                openApp(AppKind.FILE_EXPLORER, snapState = WindowSnapState.SNAP_BOTTOM_LEFT)
                openApp(AppKind.TERMINAL, snapState = WindowSnapState.SNAP_BOTTOM_RIGHT)
                showToast("4-Corner TV Grid Workspace applied")
            }
        }
    }

    // --- Classic Windows Run Dialog (Win+R) ---

    fun toggleRunDialog() {
        registerUserActivity()
        _uiState.update {
            val open = !it.isRunDialogOpen
            it.copy(
                isRunDialogOpen = open,
                isStartMenuOpen = false,
                isTaskViewOpen = false,
                isQuickSettingsOpen = false,
                isNotificationCenterOpen = false,
                isClipboardOpen = false
            )
        }
    }

    fun executeRunCommand(rawCommand: String) {
        val cmd = rawCommand.trim()
        _uiState.update { it.copy(isRunDialogOpen = false) }
        if (cmd.isBlank()) return
        val lower = cmd.lowercase()
        when {
            lower in setOf("cmd", "powershell", "wt", "terminal") -> openApp(AppKind.TERMINAL)
            lower in setOf("explorer", "files", "thispc", "c:\\") -> openApp(AppKind.FILE_EXPLORER)
            lower in setOf("notepad", "notes") -> openApp(AppKind.NOTEPAD, forceNew = true)
            lower in setOf("calc", "calculator") -> openApp(AppKind.CALCULATOR)
            lower in setOf("taskmgr", "taskmanager") -> openApp(AppKind.TASK_MANAGER)
            lower in setOf("settings", "control", "ms-settings:") -> openApp(AppKind.SETTINGS)
            lower in setOf("store", "ms-windows-store:") -> openApp(AppKind.BANSIFY_STORE)
            lower in setOf("chrome", "browser", "edge") -> openApp(AppKind.BANSIFY_BROWSER)
            lower in setOf("apps", "android") -> openApp(AppKind.ANDROID_APPS)
            lower in setOf("media", "photos", "viewer") -> openApp(AppKind.MEDIA_VIEWER)
            lower == "lock" -> lockDesktop()
            lower == "screensaver" -> startScreensaverNow()
            lower.startsWith("http://") || lower.startsWith("https://") || lower.contains(".") -> {
                openUrlInBrowser(cmd)
            }
            else -> {
                val matchedWeb = installedWebApps.value.firstOrNull {
                    it.name.equals(cmd, ignoreCase = true) || it.name.contains(cmd, ignoreCase = true)
                }
                if (matchedWeb != null) {
                    openWebApp(matchedWeb)
                } else {
                    openUrlInBrowser(cmd)
                }
            }
        }
    }

    // --- Virtual Desktops ---

    fun switchDesktop(desktopId: Int) {
        registerUserActivity()
        _uiState.update { state ->
            val nextActive = state.windows
                .filter { it.desktopId == desktopId && !it.isMinimized }
                .maxByOrNull { it.zIndex }?.id
            state.copy(
                currentDesktopId = desktopId,
                activeWindowId = nextActive,
                isTaskViewOpen = false
            )
        }
    }

    fun addVirtualDesktop() {
        val state = _uiState.value
        if (state.desktops.size >= 6) {
            showToast("Maximum 6 Virtual Desktops reached")
            return
        }
        val newId = nextDesktopId++
        val newDesktop = VirtualDesktop(newId, "Desktop ${state.desktops.size + 1}")
        _uiState.update {
            it.copy(desktops = it.desktops + newDesktop, currentDesktopId = newId)
        }
    }

    fun removeVirtualDesktop(desktopId: Int) {
        _uiState.update { state ->
            if (state.desktops.size <= 1) return@update state
            val remainingDesktops = state.desktops.filterNot { it.id == desktopId }
            val fallbackId = remainingDesktops.first().id
            val migratedWindows = state.windows.map { w ->
                if (w.desktopId == desktopId) w.copy(desktopId = fallbackId) else w
            }
            val newCurrent = if (state.currentDesktopId == desktopId) fallbackId else state.currentDesktopId
            state.copy(
                desktops = remainingDesktops,
                windows = migratedWindows,
                currentDesktopId = newCurrent
            )
        }
    }

    fun moveWindowToDesktop(windowId: String, targetDesktopId: Int) {
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map { w ->
                    if (w.id == windowId) w.copy(desktopId = targetDesktopId) else w
                }
            )
        }
    }

    // --- Flyouts, Lock Screen & OLED Screensaver ---

    fun toggleStartMenu(focusSearch: Boolean = false) {
        registerUserActivity()
        _uiState.update {
            val open = !it.isStartMenuOpen || (focusSearch && !it.isSearchFocused)
            it.copy(
                isStartMenuOpen = open,
                isSearchFocused = open && focusSearch,
                isTaskViewOpen = false,
                isQuickSettingsOpen = false,
                isNotificationCenterOpen = false,
                isClipboardOpen = false,
                isRunDialogOpen = false,
                isAltTabOpen = false
            )
        }
    }

    fun toggleTaskView() {
        registerUserActivity()
        _uiState.update {
            val open = !it.isTaskViewOpen
            it.copy(
                isTaskViewOpen = open,
                isStartMenuOpen = false,
                isQuickSettingsOpen = false,
                isNotificationCenterOpen = false,
                isClipboardOpen = false,
                isRunDialogOpen = false,
                isAltTabOpen = false
            )
        }
    }

    fun toggleQuickSettings() {
        registerUserActivity()
        _uiState.update {
            val open = !it.isQuickSettingsOpen
            it.copy(
                isQuickSettingsOpen = open,
                isStartMenuOpen = false,
                isTaskViewOpen = false,
                isNotificationCenterOpen = false,
                isClipboardOpen = false,
                isRunDialogOpen = false,
                isAltTabOpen = false
            )
        }
    }

    fun toggleNotificationCenter() {
        registerUserActivity()
        _uiState.update {
            val open = !it.isNotificationCenterOpen
            it.copy(
                isNotificationCenterOpen = open,
                isStartMenuOpen = false,
                isTaskViewOpen = false,
                isQuickSettingsOpen = false,
                isClipboardOpen = false,
                isRunDialogOpen = false,
                isAltTabOpen = false
            )
        }
    }

    fun toggleClipboardHistory() {
        registerUserActivity()
        _uiState.update {
            val open = !it.isClipboardOpen
            it.copy(
                isClipboardOpen = open,
                isStartMenuOpen = false,
                isTaskViewOpen = false,
                isQuickSettingsOpen = false,
                isNotificationCenterOpen = false,
                isRunDialogOpen = false,
                isAltTabOpen = false
            )
        }
    }

    fun closeAllFlyouts() {
        _uiState.update {
            it.copy(
                isStartMenuOpen = false,
                isSearchFocused = false,
                isTaskViewOpen = false,
                isQuickSettingsOpen = false,
                isNotificationCenterOpen = false,
                isClipboardOpen = false,
                isRunDialogOpen = false,
                isAltTabOpen = false,
                isPowerModalOpen = false
            )
        }
    }

    fun togglePowerModal() {
        registerUserActivity()
        _uiState.update {
            val open = !it.isPowerModalOpen
            it.copy(
                isPowerModalOpen = open,
                isStartMenuOpen = false,
                isQuickSettingsOpen = false,
                isNotificationCenterOpen = false,
                isTaskViewOpen = false,
                isClipboardOpen = false
            )
        }
    }

    fun lockDesktop() {
        closeAllFlyouts()
        _uiState.update { it.copy(isLockScreenVisible = true, isScreensaverActive = false) }
    }

    fun unlockDesktop() {
        registerUserActivity()
        _uiState.update { it.copy(isLockScreenVisible = false) }
        playUiSound(com.bansify.computer.ui.desktop.UiSoundKind.STARTUP)
    }

    fun startScreensaverNow() {
        closeAllFlyouts()
        screensaverActivatedAtMs = android.os.SystemClock.elapsedRealtime()
        _uiState.update { it.copy(isScreensaverActive = true) }
    }

    fun restartDesktopSession() {
        _uiState.update {
            it.copy(
                windows = emptyList(),
                activeWindowId = null,
                currentDesktopId = it.desktops.first().id,
                isStartMenuOpen = false,
                isTaskViewOpen = false,
                isQuickSettingsOpen = false,
                isNotificationCenterOpen = false,
                isClipboardOpen = false,
                isRunDialogOpen = false
            )
        }
        showToast("Bansify Desktop refreshed")
    }

    // --- Clipboard Actions ---

    fun copyToClipboard(text: String) {
        runCatching {
            clipboardManager?.setPrimaryClip(ClipData.newPlainText("Bansify Clipboard", text))
        }
        viewModelScope.launch { repository.addClipboardEntry(text) }
        showToast("Copied to clipboard")
    }

    fun togglePinClipboard(entry: ClipboardEntryEntity) {
        viewModelScope.launch { repository.setClipboardPinned(entry.id, !entry.isPinned) }
    }

    fun deleteClipboardEntry(id: Long) {
        viewModelScope.launch { repository.deleteClipboardEntry(id) }
    }

    fun clearClipboardHistory() {
        viewModelScope.launch {
            repository.clearUnpinnedClipboard()
            showToast("Cleared unpinned clipboard items")
        }
    }

    // --- Desktop Drag & Drop Icons + Pinned Android Apps ---

    fun saveDesktopIconPosition(iconId: String, xDp: Float, yDp: Float) {
        // Snap subtly to 8dp grid for neat PC alignment
        val snappedX = (kotlin.math.round(xDp / 8f) * 8f).coerceAtLeast(8f)
        val snappedY = (kotlin.math.round(yDp / 8f) * 8f).coerceAtLeast(8f)
        viewModelScope.launch {
            repository.saveIconPosition(iconId, snappedX, snappedY)
        }
    }

    fun autoArrangeDesktopIcons() {
        viewModelScope.launch {
            repository.resetIconPositions()
            showToast("Desktop icons auto-arranged")
        }
    }

    fun togglePinAndroidAppToDesktop(app: InstalledAndroidApp) {
        viewModelScope.launch {
            val isPinned = pinnedAndroidApps.value.any { it.packageName == app.packageName }
            if (isPinned) {
                repository.unpinAndroidApp(app.packageName)
                showToast("Unpinned ${app.label} from Desktop")
            } else {
                repository.pinAndroidApp(app.packageName, app.label, pinDesktop = true)
                showToast("Pinned ${app.label} to Desktop")
            }
        }
    }

    // --- Floating Sticky Notes (Max 10 Active + Max 10 Deleted Restore History) ---

    fun addStickyNote() {
        viewModelScope.launch {
            val count = stickyNotes.value.size
            if (count >= MAX_STICKY_NOTES) {
                showToast("Maximum $MAX_STICKY_NOTES sticky notes reached")
                return@launch
            }
            val note = StickyNoteEntity(
                id = "note_${UUID.randomUUID().toString().take(8)}",
                title = "Sticky Note ${count + 1}",
                content = "",
                colorHex = STICKY_NOTE_DEFAULT_PALETTE[count % STICKY_NOTE_DEFAULT_PALETTE.size],
                xDp = 340f + (count % 4) * 32f,
                yDp = 96f + (count % 4) * 28f
            )
            repository.upsertStickyNote(note)
            if (!settings.value.showDesktopWidgets) {
                updateSettings { it.copy(showDesktopWidgets = true) }
            }
            showToast("Sticky Note added (${count + 1}/$MAX_STICKY_NOTES)")
        }
    }

    fun updateStickyNote(note: StickyNoteEntity) {
        viewModelScope.launch {
            repository.upsertStickyNote(note.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteStickyNote(id: String) {
        viewModelScope.launch {
            val moved = repository.moveStickyNoteToTrash(id, maxHistory = MAX_DELETED_STICKY_NOTES)
            if (moved) {
                showToast("Note moved to Trash (restore anytime)")
            }
        }
    }

    fun restoreDeletedStickyNote(deleted: DeletedStickyNoteEntity) {
        viewModelScope.launch {
            if (stickyNotes.value.size >= MAX_STICKY_NOTES) {
                showToast("Maximum $MAX_STICKY_NOTES active notes reached — delete one first")
                return@launch
            }
            repository.restoreDeletedStickyNote(deleted)
            showToast("Sticky note restored")
        }
    }

    fun permanentlyDeleteTrashedNote(id: String) {
        viewModelScope.launch {
            repository.permanentlyDeleteTrashedNote(id)
        }
    }

    fun clearDeletedStickyNotes() {
        viewModelScope.launch {
            repository.clearDeletedStickyNotes()
            showToast("Deleted notes history cleared")
        }
    }

    // --- Student Schedule / Exam Table CRUD ---

    fun addScheduleRow(col1Text: String, col2Text: String, tagColorHex: Long = 0xFF3898FF) {
        val c1 = col1Text.trim()
        val c2 = col2Text.trim()
        if (c1.isBlank() && c2.isBlank()) return
        viewModelScope.launch {
            val nextOrder = (scheduleRows.value.maxOfOrNull { it.sortOrder } ?: -1) + 1
            repository.upsertScheduleRow(
                ScheduleTableRowEntity(
                    id = "sched_${UUID.randomUUID().toString().take(8)}",
                    col1Text = c1.ifBlank { "—" },
                    col2Text = c2.ifBlank { "—" },
                    tagColorHex = tagColorHex,
                    sortOrder = nextOrder
                )
            )
            if (!settings.value.showDesktopTable) {
                updateSettings { it.copy(showDesktopTable = true, showDesktopWidgets = true) }
            }
        }
    }

    fun updateScheduleRow(row: ScheduleTableRowEntity) {
        viewModelScope.launch { repository.upsertScheduleRow(row) }
    }

    fun deleteScheduleRow(id: String) {
        viewModelScope.launch { repository.deleteScheduleRow(id) }
    }

    fun clearScheduleRows() {
        viewModelScope.launch {
            repository.clearScheduleRows()
            showToast("Schedule table cleared")
        }
    }

    // --- Desktop To-Do List CRUD ---

    fun addTodoItem(text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            repository.upsertTodoItem(
                TodoItemEntity(
                    id = "todo_${UUID.randomUUID().toString().take(8)}",
                    text = trimmed.take(240),
                    isDone = false
                )
            )
            if (!settings.value.showDesktopTodo) {
                updateSettings { it.copy(showDesktopTodo = true, showDesktopWidgets = true) }
            }
        }
    }

    fun toggleTodoItem(id: String, isDone: Boolean) {
        viewModelScope.launch { repository.setTodoItemDone(id, isDone) }
    }

    fun deleteTodoItem(id: String) {
        viewModelScope.launch { repository.deleteTodoItem(id) }
    }

    fun clearCompletedTodos() {
        viewModelScope.launch {
            repository.clearCompletedTodos()
            showToast("Completed tasks cleared")
        }
    }

    // --- Browser Downloads Manager (Real Download -> C:\Downloads) ---

    fun startBrowserDownload(url: String, contentDisposition: String?, mimeType: String?) {
        if (!WebMetadataFetcher.isSafeWebUrl(url)) {
            showToast("Blocked unsafe download URL")
            return
        }
        val fileName = SafeDownloadEngine.guessFileName(url, contentDisposition, mimeType)
        val (targetFile, relPath) = fileSystemManager.prepareDownloadTarget(fileName)

        viewModelScope.launch {
            val recordId = repository.insertDownload(
                DownloadRecordEntity(
                    fileName = targetFile.name,
                    url = url,
                    relativePath = relPath,
                    sizeBytes = 0L,
                    status = "Downloading"
                )
            )
            showToast("Downloading ${targetFile.name} to C:\\Downloads...")
            runCatching {
                val bytes = SafeDownloadEngine.downloadToFile(url, targetFile)
                repository.updateDownloadStatus(recordId, "Completed", bytes, relPath)
                pushNotification(
                    title = "Download Complete",
                    message = "${targetFile.name} saved to C:\\Downloads",
                    source = "Bansify Browser"
                )
                showToast("Downloaded ${targetFile.name}")
            }.onFailure { err ->
                repository.updateDownloadStatus(recordId, "Failed", 0L, relPath)
                showToast("Download failed: ${err.message ?: "Network error"}")
            }
        }
    }

    fun clearDownloadsHistory() {
        viewModelScope.launch { repository.clearDownloads() }
    }

    // --- Bansify Store & Browser Web App Actions ---

    fun installStoreApp(app: StoreCatalogApp, pinTaskbar: Boolean = false) {
        viewModelScope.launch {
            val entity = InstalledWebAppEntity(
                id = app.id,
                name = app.name,
                url = app.url,
                iconUrl = app.iconUrl,
                category = app.category,
                accentHex = app.accentHex,
                pinnedToDesktop = true,
                pinnedToTaskbar = pinTaskbar,
                desktopUserAgent = app.desktopUserAgent,
                source = "store"
            )
            repository.installWebApp(entity)
            pushNotification(
                title = "${app.name} installed",
                message = "Shortcut added to your Desktop & Start Menu. Runs in a Windows app window.",
                source = "Bansify Store"
            )
            showToast("${app.name} installed to Desktop")
        }
    }

    fun installCustomWebApp(
        name: String,
        url: String,
        iconUrl: String,
        pinDesktop: Boolean,
        pinTaskbar: Boolean,
        desktopUa: Boolean,
        openImmediately: Boolean = true
    ) {
        val cleanName = name.trim().ifBlank { "Web App" }
        val normalizedUrl = WebMetadataFetcher.normalizeBrowserInput(url)
        if (!WebMetadataFetcher.isSafeWebUrl(normalizedUrl)) {
            showToast("Please enter a valid http:// or https:// website URL")
            return
        }
        val host = WebMetadataFetcher.extractHost(normalizedUrl)
        val safeIcon = iconUrl.trim().takeIf { WebMetadataFetcher.isSafeWebUrl(it) }
            ?: WebMetadataFetcher.buildGoogleFaviconUrl(host)

        viewModelScope.launch {
            val id = "custom_${host.replace(Regex("[^a-zA-Z0-9]"), "_")}_${System.currentTimeMillis() % 10000}"
            val entity = InstalledWebAppEntity(
                id = id,
                name = cleanName,
                url = normalizedUrl,
                iconUrl = safeIcon,
                category = "Web App",
                accentHex = 0xFF3898FF,
                pinnedToDesktop = pinDesktop,
                pinnedToTaskbar = pinTaskbar,
                desktopUserAgent = desktopUa,
                source = "browser"
            )
            repository.installWebApp(entity)
            pushNotification(
                title = "$cleanName installed",
                message = "Web app created from Bansify Browser and ready on your Desktop.",
                source = "Bansify Browser"
            )
            showToast("$cleanName installed as Desktop App")
            if (openImmediately) openWebApp(entity)
        }
    }

    fun uninstallWebApp(id: String, name: String) {
        viewModelScope.launch {
            repository.uninstallWebApp(id)
            _uiState.update { state ->
                state.copy(windows = state.windows.filterNot { it.webAppId == id })
            }
            showToast("$name uninstalled")
        }
    }

    fun toggleWebAppTaskbarPin(app: InstalledWebAppEntity) {
        viewModelScope.launch {
            repository.setWebAppPinnedToTaskbar(app.id, !app.pinnedToTaskbar)
            showToast(if (!app.pinnedToTaskbar) "Pinned ${app.name} to Taskbar" else "Unpinned ${app.name} from Taskbar")
        }
    }

    fun toggleBookmark(title: String, url: String, faviconUrl: String) {
        viewModelScope.launch {
            val added = repository.toggleBookmark(title.ifBlank { url }, url, faviconUrl)
            showToast(if (added) "Bookmark saved" else "Bookmark removed")
        }
    }

    fun recordBrowserHistory(title: String, url: String, faviconUrl: String) {
        viewModelScope.launch { repository.recordHistory(title, url, faviconUrl) }
    }

    fun clearBrowserHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            showToast("Browsing history cleared")
        }
    }

    // --- Settings Updates ---

    fun toggleDarkTheme() = updateSettings { it.copy(darkTheme = !it.darkTheme) }
    fun setWallpaper(option: WallpaperOption) = updateSettings { it.copy(wallpaperId = option.id) }
    fun setAccent(accentId: String) = updateSettings { it.copy(accentId = accentId) }
    fun toggleCenterTaskbar() = updateSettings { it.copy(centerTaskbar = !it.centerTaskbar) }
    fun toggleAutoHideTaskbar() = updateSettings { it.copy(autoHideTaskbar = !it.autoHideTaskbar) }
    fun toggleSingleClickDesktop() = updateSettings { it.copy(singleClickDesktop = !it.singleClickDesktop) }
    fun toggleShowDesktopIcons() = updateSettings { it.copy(showDesktopIcons = !it.showDesktopIcons) }
    fun toggleShowDesktopWidgets() = updateSettings { it.copy(showDesktopWidgets = !it.showDesktopWidgets) }
    fun setDesktopIconSize(size: DesktopIconSize) = updateSettings {
        it.copy(iconSizeId = size.id, desktopIconSizeDp = size.iconDp.toInt())
    }
    fun setDesktopIconSizeDp(dp: Int) = updateSettings {
        val clamped = dp.coerceIn(34, 84)
        val matchedId = when {
            clamped <= 50 -> DesktopIconSize.SMALL.id
            clamped <= 64 -> DesktopIconSize.MEDIUM.id
            else -> DesktopIconSize.LARGE.id
        }
        it.copy(desktopIconSizeDp = clamped, iconSizeId = matchedId)
    }
    fun setDesktopGridSpacingDp(dp: Int) = updateSettings {
        it.copy(desktopGridSpacingDp = dp.coerceIn(2, 24))
    }
    fun setTaskbarHeightDp(dp: Int) = updateSettings {
        it.copy(taskbarHeightDp = dp.coerceIn(44, 68))
    }
    fun setWidgetScalePercent(percent: Int) = updateSettings {
        it.copy(widgetScalePercent = percent.coerceIn(80, 130))
    }
    fun toggleAlignIconsToGrid() = updateSettings {
        it.copy(alignIconsToGrid = !it.alignIconsToGrid)
    }
    fun toggleLockDesktopIcons() {
        val willLock = !settings.value.lockDesktopIcons
        updateSettings { it.copy(lockDesktopIcons = willLock) }
        showToast(if (willLock) "Desktop icons locked in place" else "Desktop icons unlocked")
    }
    fun toggleSystemAppTaskbarPin(kind: AppKind, label: String) {
        val key = kind.name
        val wasPinned = key in settings.value.pinnedTaskbarSystemKinds
        updateSettings { cur ->
            val next = if (key in cur.pinnedTaskbarSystemKinds) cur.pinnedTaskbarSystemKinds - key
            else cur.pinnedTaskbarSystemKinds + key
            cur.copy(pinnedTaskbarSystemKinds = next)
        }
        showToast(if (wasPinned) "Unpinned $label from taskbar" else "Pinned $label to taskbar")
    }
    fun toggleAndroidAppTaskbarPin(packageName: String, label: String) {
        val wasPinned = packageName in settings.value.pinnedTaskbarAndroidPackages
        updateSettings { cur ->
            val next = if (packageName in cur.pinnedTaskbarAndroidPackages) {
                cur.pinnedTaskbarAndroidPackages - packageName
            } else {
                cur.pinnedTaskbarAndroidPackages + packageName
            }
            cur.copy(pinnedTaskbarAndroidPackages = next)
        }
        showToast(if (wasPinned) "Unpinned $label from taskbar" else "Pinned $label to taskbar")
    }
    fun hideDesktopIcon(iconId: String, label: String) {
        updateSettings { cur -> cur.copy(hiddenDesktopIconIds = cur.hiddenDesktopIconIds + iconId) }
        showToast("Hidden $label (right-click desktop to restore)")
    }
    fun restoreHiddenDesktopIcons() {
        updateSettings { cur -> cur.copy(hiddenDesktopIconIds = emptySet()) }
        showToast("Restored all hidden desktop icons")
    }
    fun toggleShowDesktopTable() = updateSettings { it.copy(showDesktopTable = !it.showDesktopTable) }
    fun toggleShowDesktopTodo() = updateSettings { it.copy(showDesktopTodo = !it.showDesktopTodo) }
    fun updateDesktopTableMeta(title: String, col1Header: String, col2Header: String) = updateSettings {
        it.copy(
            desktopTableTitle = title.trim().ifBlank { "Exam & Study Schedule" },
            desktopTableCol1Header = col1Header.trim().ifBlank { "Date" },
            desktopTableCol2Header = col2Header.trim().ifBlank { "Exam / Subject" }
        )
    }
    fun setDesktopTableWidthDp(dp: Int) = updateSettings {
        it.copy(desktopTableWidthDp = dp.coerceIn(220, 520))
    }
    fun setDesktopTableHeightDp(dp: Int) = updateSettings {
        it.copy(desktopTableHeightDp = dp.coerceIn(140, 460))
    }
    fun setDesktopTableCol1WeightPercent(percent: Int) = updateSettings {
        it.copy(desktopTableCol1WeightPercent = percent.coerceIn(25, 55))
    }
    fun setDesktopTodoHeightDp(dp: Int) = updateSettings {
        it.copy(desktopTodoHeightDp = dp.coerceIn(140, 420))
    }

    fun setDesktopAlarm(time24h: String, label: String, enabled: Boolean = true) {
        lastAlarmFiredKey = ""
        updateSettings {
            it.copy(
                desktopAlarmTime = time24h.trim(),
                desktopAlarmLabel = label.trim().ifBlank { "Desktop Alarm" },
                desktopAlarmEnabled = enabled && time24h.isNotBlank()
            )
        }
        if (enabled && time24h.isNotBlank()) {
            showToast("Alarm set for $time24h")
        }
    }
    fun toggleDesktopAlarm() {
        val cur = settings.value
        if (cur.desktopAlarmTime.isBlank()) return
        val next = !cur.desktopAlarmEnabled
        if (next) lastAlarmFiredKey = ""
        updateSettings { it.copy(desktopAlarmEnabled = next) }
        showToast(if (next) "Alarm ON (${cur.desktopAlarmTime})" else "Alarm paused")
    }
    fun clearDesktopAlarm() {
        dismissRingingAlarm()
        lastAlarmFiredKey = ""
        updateSettings { it.copy(desktopAlarmTime = "", desktopAlarmEnabled = false) }
        showToast("Desktop alarm cleared")
    }
    fun triggerDesktopAlarmAlert(label: String, timeText: String) {
        com.bansify.computer.ui.desktop.WindowsSoundEngine.startAlarmRing(getApplication())
        _uiState.update {
            it.copy(
                isScreensaverActive = false,
                ringingAlarmTitle = label.ifBlank { "Desktop Alarm" },
                ringingAlarmTime = timeText
            )
        }
        pushNotification(
            title = "Alarm • $timeText",
            message = label.ifBlank { "Desktop Alarm" },
            source = "Bansify Clock"
        )
        showToast("Alarm: ${label.ifBlank { timeText }}")
    }
    fun dismissRingingAlarm() {
        com.bansify.computer.ui.desktop.WindowsSoundEngine.stopAlarmRing()
        _uiState.update { it.copy(ringingAlarmTitle = null, ringingAlarmTime = null) }
    }
    fun snoozeRingingAlarm(minutes: Int = 5) {
        com.bansify.computer.ui.desktop.WindowsSoundEngine.stopAlarmRing()
        val label = _uiState.value.ringingAlarmTitle ?: settings.value.desktopAlarmLabel
        val cal = java.util.Calendar.getInstance().apply { add(java.util.Calendar.MINUTE, minutes) }
        val snoozed24 = java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(cal.time)
        lastAlarmFiredKey = ""
        _uiState.update { it.copy(ringingAlarmTitle = null, ringingAlarmTime = null) }
        updateSettings {
            it.copy(
                desktopAlarmTime = snoozed24,
                desktopAlarmLabel = label.ifBlank { "Desktop Alarm" },
                desktopAlarmEnabled = true
            )
        }
        showToast("Alarm snoozed to $snoozed24 (+${minutes}m)")
    }
    fun testDesktopAlarm(label: String = settings.value.desktopAlarmLabel) {
        val now12 = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault()).format(java.util.Date())
        triggerDesktopAlarmAlert(label.ifBlank { "Test Alarm" }, now12)
    }
    fun toggleNightLight() = updateSettings { it.copy(nightLight = !it.nightLight) }
    fun setOverscanPadding(dp: Int) = updateSettings { it.copy(overscanPaddingDp = dp.coerceIn(0, 48)) }
    fun setUiScalePercent(percent: Int) = updateSettings { it.copy(uiScalePercent = percent.coerceIn(80, 150)) }
    fun setScreensaverMinutes(minutes: Int) = updateSettings { it.copy(screensaverMinutes = minutes) }
    fun toggleAdBlocker() = updateSettings { it.copy(adBlockerEnabled = !it.adBlockerEnabled) }
    fun toggleSoundEffects() = updateSettings { it.copy(soundEffectsEnabled = !it.soundEffectsEnabled) }
    fun toggleAcrylicDepth() = updateSettings { it.copy(acrylicDepthEnabled = !it.acrylicDepthEnabled) }

    fun setLockPin(rawPin: String) {
        val cleaned = rawPin.filter { it.isDigit() }
        if (cleaned.length !in 4..6) {
            showToast("PIN must be 4 to 6 digits")
            return
        }
        val hash = hashPin(cleaned)
        updateSettings { it.copy(lockPinHash = hash) }
        showToast("Windows Sign-In PIN saved")
    }

    fun clearLockPin() {
        updateSettings { it.copy(lockPinHash = "") }
        showToast("Sign-In PIN removed")
    }

    fun verifyLockPin(candidate: String): Boolean {
        val stored = settings.value.lockPinHash
        if (stored.isBlank()) return true
        val ok = hashPin(candidate.filter { it.isDigit() }) == stored
        if (!ok) playUiSound(com.bansify.computer.ui.desktop.UiSoundKind.ERROR)
        return ok
    }

    private fun hashPin(pin: String): String {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        val bytes = md.digest("bansify_pin_salt_v1:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun toggleStartupApp(appToken: String) = updateSettings { cur ->
        val next = if (appToken in cur.startupAppIds) cur.startupAppIds - appToken else cur.startupAppIds + appToken
        cur.copy(startupAppIds = next)
    }

    fun updateProfileNames(userName: String, computerName: String) = updateSettings {
        it.copy(
            userName = userName.trim().ifBlank { it.userName },
            computerName = computerName.trim().ifBlank { it.computerName }
        )
    }

    // --- Custom App Shortcuts (F2–F12) & Accessibility ---

    fun setCustomShortcut(binding: CustomShortcutBinding) {
        updateSettings { cur ->
            val filtered = cur.customShortcuts.filterNot { it.keyCode == binding.keyCode }
            cur.copy(customShortcuts = (filtered + binding).sortedBy { it.keyCode })
        }
        showToast("${shortcutKeyLabel(binding.keyCode)} mapped to ${binding.label}")
    }

    fun clearCustomShortcut(keyCode: Int) {
        updateSettings { cur ->
            cur.copy(customShortcuts = cur.customShortcuts.filterNot { it.keyCode == keyCode })
        }
        showToast("Cleared ${shortcutKeyLabel(keyCode)} shortcut")
    }

    fun handleCustomShortcutKey(keyCode: Int): Boolean {
        val binding = settings.value.customShortcuts.firstOrNull { it.keyCode == keyCode } ?: return false
        launchShortcutBinding(binding.targetType, binding.targetId)
        return true
    }

    fun handleShortcutLaunchExtras(typeName: String, targetId: String) {
        val type = runCatching { ShortcutTargetType.valueOf(typeName) }.getOrNull() ?: return
        launchShortcutBinding(type, targetId)
    }

    private fun launchShortcutBinding(type: ShortcutTargetType, targetId: String) {
        when (type) {
            ShortcutTargetType.SYSTEM -> {
                val kind = AppKind.entries.firstOrNull { it.name == targetId }
                if (kind != null && kind != AppKind.WEB_APP) {
                    openApp(kind)
                }
            }
            ShortcutTargetType.WEB_APP -> {
                viewModelScope.launch {
                    val app = installedWebApps.value.firstOrNull { it.id == targetId }
                        ?: repository.installedWebApps.first().firstOrNull { it.id == targetId }
                    if (app != null) {
                        openWebApp(app)
                    } else {
                        showToast("Mapped Web App is no longer installed")
                    }
                }
            }
            ShortcutTargetType.ANDROID_APP -> {
                androidAppsProvider.launchApp(targetId)
            }
        }
    }

    fun setBrightnessPercent(percent: Int, commitNow: Boolean = false) {
        val clamped = percent.coerceIn(15, 100)
        _liveBrightnessPercent.value = clamped
        _telemetry.update { it.copy(brightnessPercent = clamped) }
        BansifyAccessibilityService.updateOverlayBrightness(clamped)

        brightnessSaveJob?.cancel()
        brightnessSaveJob = viewModelScope.launch {
            if (!commitNow) {
                delay(180L)
            }
            val ctx = getApplication<Application>()
            com.bansify.computer.service.SystemPermissionsHelper.writeSystemBrightnessPercent(ctx, clamped)
            settingsStore.updateSettings { it.copy(brightnessPercent = clamped) }
        }
    }

    fun toggleOverlayTaskbarInApps() {
        val next = !settings.value.overlayTaskbarInAppsEnabled
        updateSettings { it.copy(overlayTaskbarInAppsEnabled = next) }
        showToast(if (next) "Taskbar & floating apps over other apps enabled" else "Overlay taskbar in other apps disabled")
    }

    fun setOverlayTaskbarHideMode(mode: OverlayTaskbarHideMode) {
        updateSettings {
            it.copy(
                overlayTaskbarHideModeId = mode.id,
                overlayAutoHideTaskbar = mode != OverlayTaskbarHideMode.ALWAYS_VISIBLE
            )
        }
        val msg = when (mode) {
            OverlayTaskbarHideMode.INSTANT -> "Overlay taskbar: Instant hide when mouse leaves"
            OverlayTaskbarHideMode.DELAY_2S -> "Overlay taskbar: 2-second hold auto-hide"
            OverlayTaskbarHideMode.ALWAYS_VISIBLE -> "Overlay taskbar: Always visible over apps"
        }
        showToast(msg)
    }

    fun toggleOverlayAutoHideTaskbar() {
        val currentMode = settings.value.overlayTaskbarHideMode
        val nextMode = if (currentMode == OverlayTaskbarHideMode.ALWAYS_VISIBLE) {
            OverlayTaskbarHideMode.DELAY_2S
        } else {
            OverlayTaskbarHideMode.ALWAYS_VISIBLE
        }
        setOverlayTaskbarHideMode(nextMode)
    }

    fun openAccessibilitySettings() {
        val opened = BansifyAccessibilityService.openAccessibilitySettings(getApplication())
        if (!opened) {
            showToast("Open Android Settings → Accessibility to enable Bansify Service")
        }
    }

    fun openOverlayPermissionSettings() {
        val opened = com.bansify.computer.service.SystemPermissionsHelper.openOverlayPermissionSettings(getApplication())
        if (!opened) {
            showToast("Open Android Settings → Display over other apps → Bansify Computer")
        }
    }

    fun openAllFilesAccessSettings() {
        val opened = com.bansify.computer.service.SystemPermissionsHelper.openAllFilesAccessSettings(getApplication())
        if (!opened) {
            showToast("Open Android Settings → Apps → Special Access → All files access")
        }
    }

    fun openWriteSettingsPermission() {
        val opened = com.bansify.computer.service.SystemPermissionsHelper.openWriteSettingsPermission(getApplication())
        if (!opened) {
            showToast("Open Android Settings → Modify system settings → Bansify Computer")
        }
    }

    private fun updateSettings(transform: (DesktopSettings) -> DesktopSettings) {
        viewModelScope.launch { settingsStore.updateSettings(transform) }
    }

    // --- Notifications & Toasts ---

    fun pushNotification(title: String, message: String, source: String = "Bansify OS") {
        val notif = SystemNotification(
            id = "n_${System.currentTimeMillis()}",
            title = title,
            message = message,
            source = source
        )
        _uiState.update { state ->
            state.copy(notifications = (listOf(notif) + state.notifications).take(20))
        }
        playUiSound(com.bansify.computer.ui.desktop.UiSoundKind.NOTIFY)
    }

    fun dismissNotification(id: String) {
        _uiState.update { state ->
            state.copy(notifications = state.notifications.filterNot { n -> n.id == id })
        }
    }

    fun clearNotifications() {
        _uiState.update { it.copy(notifications = emptyList()) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastBanner = message) }
        viewModelScope.launch {
            delay(2600L)
            _uiState.update { state ->
                if (state.toastBanner == message) state.copy(toastBanner = null) else state
            }
        }
    }

    companion object {
        const val MAX_STICKY_NOTES = 10
        const val MAX_DELETED_STICKY_NOTES = 10
        val STICKY_NOTE_DEFAULT_PALETTE = listOf(
            0xFFFDE68AL, // Warm Butter Yellow
            0xFF86EFACL, // Mint Leaf
            0xFF7DD3FCL, // Sky Cyan
            0xFFFDA4AFL, // Soft Rose
            0xFFD8B4FEL, // Lavender Mist
            0xFFFDBA74L, // Peach Coral
            0xFFF5F5F4L, // Cream Ivory
            0xFF1E3A5FL, // Deep Ocean
            0xFF14532DL, // Forest Pine
            0xFF27272AL  // Charcoal Slate
        )
    }
}
