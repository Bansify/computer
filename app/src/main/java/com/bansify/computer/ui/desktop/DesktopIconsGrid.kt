package com.bansify.computer.ui.desktop

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.bansify.computer.data.local.DesktopIconPositionEntity
import com.bansify.computer.data.local.InstalledWebAppEntity
import com.bansify.computer.data.local.PinnedAndroidAppEntity
import com.bansify.computer.model.ASSIGNABLE_FUNCTION_KEYS
import com.bansify.computer.model.AppKind
import com.bansify.computer.model.CustomShortcutBinding
import com.bansify.computer.model.DesktopIconSize
import com.bansify.computer.model.InstalledAndroidApp
import com.bansify.computer.model.ShortcutTargetType
import com.bansify.computer.model.shortcutKeyLabel
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private data class DesktopShortcutItem(
    val id: String,
    val label: String,
    val kind: AppKind?,
    val webApp: InstalledWebAppEntity? = null,
    val androidPackage: String? = null,
    val androidIcon: Drawable? = null
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DesktopIconsLayer(
    installedWebApps: List<InstalledWebAppEntity>,
    pinnedAndroidApps: List<PinnedAndroidAppEntity>,
    allAndroidApps: List<InstalledAndroidApp>,
    savedPositions: List<DesktopIconPositionEntity>,
    showIcons: Boolean,
    showWidgets: Boolean,
    iconSize: DesktopIconSize,
    iconSizeDp: Int,
    gridSpacingDp: Int,
    alignIconsToGrid: Boolean,
    lockDesktopIcons: Boolean,
    singleClickToOpen: Boolean,
    pinnedTaskbarSystemKinds: Set<String>,
    pinnedTaskbarAndroidPackages: Set<String>,
    hiddenDesktopIconIds: Set<String>,
    customShortcuts: List<CustomShortcutBinding>,
    onOpenSystemApp: (AppKind) -> Unit,
    onOpenWebApp: (InstalledWebAppEntity) -> Unit,
    onLaunchAndroidApp: (String) -> Unit,
    onOpenAndroidAppInfo: (String) -> Unit,
    onTogglePinSystemToTaskbar: (AppKind, String) -> Unit,
    onTogglePinWebApp: (InstalledWebAppEntity) -> Unit,
    onTogglePinAndroidToTaskbar: (String, String) -> Unit,
    onAssignShortcut: (CustomShortcutBinding) -> Unit,
    onHideDesktopIcon: (String, String) -> Unit,
    onRestoreHiddenIcons: () -> Unit,
    onUninstallWebApp: (InstalledWebAppEntity) -> Unit,
    onSaveIconPosition: (String, Float, Float) -> Unit,
    onAutoArrangeIcons: () -> Unit,
    onToggleAlignToGrid: () -> Unit,
    onToggleLockIcons: () -> Unit,
    onToggleShowIcons: () -> Unit,
    onToggleShowWidgets: () -> Unit,
    onAddStickyNote: () -> Unit,
    onOpenRunDialog: () -> Unit,
    onOpenClipboard: () -> Unit,
    onSetIconSize: (DesktopIconSize) -> Unit,
    onCreateNewFolder: () -> Unit,
    onCreateNewNote: () -> Unit,
    onRefreshDesktop: () -> Unit,
    onDesktopBlankTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showDesktopMenu by remember { mutableStateOf(false) }
    var menuAnchorPx by remember { mutableStateOf<Offset?>(null) }
    var propertiesItem by remember { mutableStateOf<DesktopShortcutItem?>(null) }
    var shortcutAssignItem by remember { mutableStateOf<DesktopShortcutItem?>(null) }

    // Rubber-band / Marquee Selection Box state (in px)
    var marqueeStart by remember { mutableStateOf<Offset?>(null) }
    var marqueeEnd by remember { mutableStateOf<Offset?>(null) }

    val androidByPkg = remember(allAndroidApps) { allAndroidApps.associateBy { it.packageName } }
    val posMap = remember(savedPositions) { savedPositions.associateBy { it.iconId } }

    val resolvedIconDp = iconSizeDp.coerceIn(34, 84).toFloat()
    val resolvedBoxW = (resolvedIconDp + 36f).coerceIn(72f, 126f)
    val resolvedBoxH = (resolvedIconDp + 38f).coerceIn(74f, 128f)
    val spacing = gridSpacingDp.coerceIn(2, 24).toFloat()

    val shortcuts = remember(installedWebApps, allAndroidApps, pinnedAndroidApps, androidByPkg, hiddenDesktopIconIds) {
        val builtIn = listOf(
            DesktopShortcutItem("sys_pc", "This PC", AppKind.FILE_EXPLORER),
            DesktopShortcutItem("sys_store", "Bansify Store", AppKind.BANSIFY_STORE),
            DesktopShortcutItem("sys_browser", "Bansify Browser", AppKind.BANSIFY_BROWSER),
            DesktopShortcutItem("sys_media", "Media Viewer", AppKind.MEDIA_VIEWER),
            DesktopShortcutItem("sys_android", "Android Apps", AppKind.ANDROID_APPS),
            DesktopShortcutItem("sys_notepad", "Notepad", AppKind.NOTEPAD),
            DesktopShortcutItem("sys_calc", "Calculator", AppKind.CALCULATOR),
            DesktopShortcutItem("sys_term", "Terminal", AppKind.TERMINAL),
            DesktopShortcutItem("sys_taskmgr", "Task Manager", AppKind.TASK_MANAGER),
            DesktopShortcutItem("sys_settings", "Settings", AppKind.SETTINGS),
            DesktopShortcutItem("sys_bin", "Recycle Bin", AppKind.RECYCLE_BIN)
        )
        val webShortcuts = installedWebApps
            .filter { it.pinnedToDesktop }
            .map { app ->
                DesktopShortcutItem(
                    id = app.id,
                    label = app.name,
                    kind = AppKind.WEB_APP,
                    webApp = app
                )
            }
        val seenPackages = mutableSetOf<String>()
        val androidShortcuts = buildList {
            pinnedAndroidApps
                .filter { it.pinnedToDesktop }
                .forEach { pinned ->
                    if (seenPackages.add(pinned.packageName)) {
                        val live = androidByPkg[pinned.packageName]
                        add(
                            DesktopShortcutItem(
                                id = "and_${pinned.packageName}",
                                label = live?.label ?: pinned.label,
                                kind = null,
                                androidPackage = pinned.packageName,
                                androidIcon = live?.icon
                            )
                        )
                    }
                }
            allAndroidApps.forEach { app ->
                if (seenPackages.add(app.packageName)) {
                    add(
                        DesktopShortcutItem(
                            id = "and_${app.packageName}",
                            label = app.label,
                            kind = null,
                            androidPackage = app.packageName,
                            androidIcon = app.icon
                        )
                    )
                }
            }
        }
        (builtIn + webShortcuts + androidShortcuts).filterNot { it.id in hiddenDesktopIconIds }
    }

    fun openItem(item: DesktopShortcutItem) {
        when {
            item.webApp != null -> onOpenWebApp(item.webApp)
            item.androidPackage != null -> onLaunchAndroidApp(item.androidPackage)
            item.kind != null -> onOpenSystemApp(item.kind)
        }
    }

    fun isItemPinnedToTaskbar(item: DesktopShortcutItem): Boolean = when {
        item.webApp != null -> item.webApp.pinnedToTaskbar
        item.androidPackage != null -> item.androidPackage in pinnedTaskbarAndroidPackages
        item.kind != null -> item.kind.name in pinnedTaskbarSystemKinds
        else -> false
    }

    fun toggleItemTaskbarPin(item: DesktopShortcutItem) {
        when {
            item.webApp != null -> onTogglePinWebApp(item.webApp)
            item.androidPackage != null -> onTogglePinAndroidToTaskbar(item.androidPackage, item.label)
            item.kind != null -> onTogglePinSystemToTaskbar(item.kind, item.label)
        }
    }

    fun currentShortcutFor(item: DesktopShortcutItem): CustomShortcutBinding? {
        val (type, targetId) = when {
            item.webApp != null -> ShortcutTargetType.WEB_APP to item.webApp.id
            item.androidPackage != null -> ShortcutTargetType.ANDROID_APP to item.androidPackage
            item.kind != null -> ShortcutTargetType.SYSTEM to item.kind.name
            else -> return null
        }
        return customShortcuts.firstOrNull { it.targetType == type && it.targetId == targetId }
    }

    val rootInteractionSource = remember { MutableInteractionSource() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onMouseRightClickAt { pos ->
                menuAnchorPx = pos
                showDesktopMenu = true
            }
            .combinedClickable(
                interactionSource = rootInteractionSource,
                indication = null,
                onClick = {
                    selectedIds = emptySet()
                    onDesktopBlankTap()
                },
                onLongClick = {
                    menuAnchorPx = null
                    showDesktopMenu = true
                }
            )
    ) {
        val areaW = maxWidth.value
        val areaH = maxHeight.value
        val cellW = resolvedBoxW + spacing
        val cellH = resolvedBoxH + spacing
        val rowsPerColumn = ((areaH - 16f) / cellH).toInt().coerceAtLeast(3)

        fun snapToGrid(rawX: Float, rawY: Float): Offset {
            val maxX = (areaW - resolvedBoxW - 8f).coerceAtLeast(8f)
            val maxY = (areaH - resolvedBoxH - 8f).coerceAtLeast(8f)
            if (!alignIconsToGrid) {
                return Offset(rawX.coerceIn(8f, maxX), rawY.coerceIn(8f, maxY))
            }
            val col = ((rawX - 10f) / cellW).roundToInt().coerceAtLeast(0)
            val row = ((rawY - 10f) / cellH).roundToInt().coerceIn(0, rowsPerColumn - 1)
            val snappedX = (10f + col * cellW).coerceIn(8f, maxX)
            val snappedY = (10f + row * cellH).coerceIn(8f, maxY)
            return Offset(snappedX, snappedY)
        }

        val resolvedPositions = remember(
            shortcuts, posMap, rowsPerColumn, cellW, cellH, areaW, areaH, resolvedBoxW, resolvedBoxH, alignIconsToGrid
        ) {
            shortcuts.mapIndexed { idx, item ->
                val defaultCol = idx / rowsPerColumn
                val defaultRow = idx % rowsPerColumn
                val saved = posMap[item.id]
                val rawX = saved?.xDp ?: (10f + defaultCol * cellW)
                val rawY = saved?.yDp ?: (10f + defaultRow * cellH)
                val finalPos = if (saved != null && alignIconsToGrid) {
                    snapToGrid(rawX, rawY)
                } else {
                    Offset(
                        rawX.coerceIn(8f, (areaW - resolvedBoxW - 8f).coerceAtLeast(8f)),
                        rawY.coerceIn(8f, (areaH - resolvedBoxH - 8f).coerceAtLeast(8f))
                    )
                }
                item.id to finalPos
            }.toMap()
        }

        // Background Marquee Drag-to-Select Layer (primary button only)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(shortcuts, resolvedPositions, resolvedBoxW, resolvedBoxH) {
                    detectDragGestures(
                        onDragStart = { start ->
                            onDesktopBlankTap()
                            marqueeStart = start
                            marqueeEnd = start
                            selectedIds = emptySet()
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val current = change.position
                            marqueeEnd = current
                            val s = marqueeStart ?: return@detectDragGestures
                            val selRect = Rect(
                                left = min(s.x, current.x),
                                top = min(s.y, current.y),
                                right = max(s.x, current.x),
                                bottom = max(s.y, current.y)
                            )
                            val boxWPx = with(density) { resolvedBoxW.dp.toPx() }
                            val boxHPx = with(density) { resolvedBoxH.dp.toPx() }
                            val hits = resolvedPositions.entries.mapNotNull { (id, posDp) ->
                                val ix = with(density) { posDp.x.dp.toPx() }
                                val iy = with(density) { posDp.y.dp.toPx() }
                                val iconRect = Rect(ix, iy, ix + boxWPx, iy + boxHPx)
                                if (selRect.overlaps(iconRect)) id else null
                            }.toSet()
                            selectedIds = hits
                        },
                        onDragEnd = {
                            marqueeStart = null
                            marqueeEnd = null
                        },
                        onDragCancel = {
                            marqueeStart = null
                            marqueeEnd = null
                        }
                    )
                }
        )

        if (showIcons) {
            shortcuts.forEach { item ->
                val initialPos = resolvedPositions[item.id] ?: Offset(10f, 10f)
                val isPinnedTaskbar = isItemPinnedToTaskbar(item)
                val boundShortcut = currentShortcutFor(item)
                DraggableDesktopShortcutTile(
                    item = item,
                    initialX = initialPos.x,
                    initialY = initialPos.y,
                    maxW = areaW,
                    maxH = areaH,
                    boxWidthDp = resolvedBoxW,
                    boxHeightDp = resolvedBoxH,
                    iconDp = resolvedIconDp,
                    isSelected = item.id in selectedIds,
                    multiSelectedCount = selectedIds.size,
                    singleClickToOpen = singleClickToOpen,
                    lockDesktopIcons = lockDesktopIcons,
                    isPinnedToTaskbar = isPinnedTaskbar,
                    shortcutHint = boundShortcut?.let { shortcutKeyLabel(it.keyCode) },
                    onSelect = { selectedIds = setOf(item.id) },
                    onOpen = {
                        selectedIds = setOf(item.id)
                        openItem(item)
                    },
                    onOpenAllSelected = {
                        shortcuts.filter { it.id in selectedIds }.take(4).forEach(::openItem)
                    },
                    onDragFinished = { rawX, rawY ->
                        val snapped = snapToGrid(rawX, rawY)
                        onSaveIconPosition(item.id, snapped.x, snapped.y)
                        snapped
                    },
                    onTogglePinTaskbar = { toggleItemTaskbarPin(item) },
                    onAssignShortcutClick = { shortcutAssignItem = item },
                    onOpenAppInfo = item.androidPackage?.let { pkg -> { onOpenAndroidAppInfo(pkg) } },
                    onHideFromDesktop = { onHideDesktopIcon(item.id, item.label) },
                    onUninstallWebApp = item.webApp?.let { app -> { onUninstallWebApp(app) } },
                    onShowProperties = { propertiesItem = item }
                )
            }
        }

        // Translucent Blue Windows Marquee Selection Rectangle
        val mStart = marqueeStart
        val mEnd = marqueeEnd
        if (mStart != null && mEnd != null) {
            val primaryBlue = MaterialTheme.colorScheme.primary
            Canvas(modifier = Modifier.fillMaxSize().testTag("desktop_marquee_box")) {
                val left = min(mStart.x, mEnd.x)
                val top = min(mStart.y, mEnd.y)
                val w = max(mStart.x, mEnd.x) - left
                val h = max(mStart.y, mEnd.y) - top
                drawRect(
                    color = primaryBlue.copy(alpha = 0.24f),
                    topLeft = Offset(left, top),
                    size = Size(w, h)
                )
                drawRect(
                    color = primaryBlue.copy(alpha = 0.88f),
                    topLeft = Offset(left, top),
                    size = Size(w, h),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }

        // Authentic Windows 11 Desktop Right-Click Context Menu anchored at mouse cursor
        val anchorModifier = menuAnchorPx?.let { anchor ->
            val maxXPx = with(density) { (areaW.dp.toPx() - 24f).coerceAtLeast(0f) }
            val maxYPx = with(density) { (areaH.dp.toPx() - 24f).coerceAtLeast(0f) }
            Modifier.offset {
                IntOffset(
                    anchor.x.coerceIn(0f, maxXPx).roundToInt(),
                    anchor.y.coerceIn(0f, maxYPx).roundToInt()
                )
            }
        } ?: Modifier.align(Alignment.Center)
        Box(modifier = anchorModifier) {
            DropdownMenu(
                expanded = showDesktopMenu,
                onDismissRequest = { showDesktopMenu = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Win11ContextQuickStrip(
                    actions = listOf(
                        ContextStripAction(Icons.Rounded.Refresh, "Refresh") {
                            showDesktopMenu = false; onRefreshDesktop()
                        },
                        ContextStripAction(Icons.Rounded.CreateNewFolder, "Folder") {
                            showDesktopMenu = false; onCreateNewFolder()
                        },
                        ContextStripAction(Icons.Rounded.StickyNote2, "Sticky") {
                            showDesktopMenu = false; onAddStickyNote()
                        },
                        ContextStripAction(Icons.Rounded.Settings, "Settings") {
                            showDesktopMenu = false; onOpenSystemApp(AppKind.SETTINGS)
                        }
                    )
                )
                HorizontalDivider()
                if (selectedIds.size > 1) {
                    DropdownMenuItem(
                        text = { Text("Open Selected (${selectedIds.size})", color = Color.White) },
                        leadingIcon = { Icon(Icons.Rounded.Launch, contentDescription = null, tint = Color.White) },
                        onClick = {
                            showDesktopMenu = false
                            shortcuts.filter { it.id in selectedIds }.take(4).forEach(::openItem)
                        }
                    )
                    HorizontalDivider()
                }
                DropdownMenuItem(
                    text = { Text("Auto-Arrange Icons", color = Color.White) },
                    leadingIcon = { Icon(Icons.Rounded.AutoAwesomeMosaic, contentDescription = null, tint = Color.White) },
                    onClick = { showDesktopMenu = false; onAutoArrangeIcons() }
                )
                DropdownMenuItem(
                    text = { Text("Align Icons to Grid", color = Color.White) },
                    leadingIcon = { Icon(Icons.Rounded.GridOn, contentDescription = null, tint = Color.White) },
                    trailingIcon = {
                        if (alignIconsToGrid) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    },
                    onClick = { showDesktopMenu = false; onToggleAlignToGrid() }
                )
                DropdownMenuItem(
                    text = { Text(if (lockDesktopIcons) "Unlock Desktop Icons" else "Lock Desktop Icons", color = Color.White) },
                    leadingIcon = {
                        Icon(
                            if (lockDesktopIcons) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = if (lockDesktopIcons) MaterialTheme.colorScheme.primary else Color.White
                        )
                    },
                    onClick = { showDesktopMenu = false; onToggleLockIcons() }
                )
                if (hiddenDesktopIconIds.isNotEmpty()) {
                    DropdownMenuItem(
                        text = { Text("Restore Hidden Icons (${hiddenDesktopIconIds.size})", color = MaterialTheme.colorScheme.primary) },
                        leadingIcon = { Icon(Icons.Rounded.Restore, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        onClick = { showDesktopMenu = false; onRestoreHiddenIcons() }
                    )
                }
                DropdownMenuItem(
                    text = { Text(if (showIcons) "Hide Desktop Icons" else "Show Desktop Icons", color = Color.White) },
                    leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null, tint = Color.White) },
                    onClick = { showDesktopMenu = false; onToggleShowIcons() }
                )
                DropdownMenuItem(
                    text = { Text(if (showWidgets) "Hide Desktop Widgets" else "Show Desktop Widgets", color = Color.White) },
                    leadingIcon = { Icon(Icons.Rounded.Widgets, contentDescription = null, tint = Color.White) },
                    onClick = { showDesktopMenu = false; onToggleShowWidgets() }
                )
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("New Text Document", color = Color.White) },
                    leadingIcon = { Icon(Icons.Rounded.NoteAdd, contentDescription = null, tint = Color.White) },
                    onClick = { showDesktopMenu = false; onCreateNewNote() }
                )
                DropdownMenuItem(
                    text = { Text("Run Command", color = Color.White) },
                    leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White) },
                    trailingIcon = { Win11ShortcutHint("Win+R") },
                    onClick = { showDesktopMenu = false; onOpenRunDialog() }
                )
                DropdownMenuItem(
                    text = { Text("Clipboard History", color = Color.White) },
                    leadingIcon = { Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = Color.White) },
                    trailingIcon = { Win11ShortcutHint("Win+V") },
                    onClick = { showDesktopMenu = false; onOpenClipboard() }
                )
                DropdownMenuItem(
                    text = { Text("Open in PowerShell", color = Color.White) },
                    leadingIcon = { Icon(Icons.Rounded.Terminal, contentDescription = null, tint = Color.White) },
                    onClick = { showDesktopMenu = false; onOpenSystemApp(AppKind.TERMINAL) }
                )
                HorizontalDivider()
                val nextSize = when (iconSize) {
                    DesktopIconSize.SMALL -> DesktopIconSize.MEDIUM
                    DesktopIconSize.MEDIUM -> DesktopIconSize.LARGE
                    DesktopIconSize.LARGE -> DesktopIconSize.SMALL
                }
                DropdownMenuItem(
                    text = { Text("View: ${nextSize.label}", color = Color.White) },
                    leadingIcon = { Icon(Icons.Rounded.ViewModule, contentDescription = null, tint = Color.White) },
                    onClick = { showDesktopMenu = false; onSetIconSize(nextSize) }
                )
                DropdownMenuItem(
                    text = { Text("Personalize & TV Display", color = Color.White) },
                    leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null, tint = Color.White) },
                    onClick = { showDesktopMenu = false; onOpenSystemApp(AppKind.SETTINGS) }
                )
            }
        }
    }

    // Quick Assign Keyboard Shortcut Dialog directly from Right-Click Menu
    shortcutAssignItem?.let { item ->
        QuickAssignShortcutDialog(
            appLabel = item.label,
            existingShortcuts = customShortcuts,
            onPickKey = { keyCode ->
                val binding = when {
                    item.webApp != null -> CustomShortcutBinding(keyCode, ShortcutTargetType.WEB_APP, item.webApp.id, item.label)
                    item.androidPackage != null -> CustomShortcutBinding(keyCode, ShortcutTargetType.ANDROID_APP, item.androidPackage, item.label)
                    item.kind != null -> CustomShortcutBinding(keyCode, ShortcutTargetType.SYSTEM, item.kind.name, item.label)
                    else -> null
                }
                if (binding != null) onAssignShortcut(binding)
                shortcutAssignItem = null
            },
            onDismiss = { shortcutAssignItem = null }
        )
    }

    // Windows-style Properties Dialog
    propertiesItem?.let { item ->
        DesktopItemPropertiesDialog(
            item = item,
            isPinnedTaskbar = isItemPinnedToTaskbar(item),
            shortcutHint = currentShortcutFor(item)?.let { shortcutKeyLabel(it.keyCode) } ?: "Not assigned",
            onOpen = {
                propertiesItem = null
                openItem(item)
            },
            onDismiss = { propertiesItem = null }
        )
    }
}

@Composable
private fun DraggableDesktopShortcutTile(
    item: DesktopShortcutItem,
    initialX: Float,
    initialY: Float,
    maxW: Float,
    maxH: Float,
    boxWidthDp: Float,
    boxHeightDp: Float,
    iconDp: Float,
    isSelected: Boolean,
    multiSelectedCount: Int,
    singleClickToOpen: Boolean,
    lockDesktopIcons: Boolean,
    isPinnedToTaskbar: Boolean,
    shortcutHint: String?,
    onSelect: () -> Unit,
    onOpen: () -> Unit,
    onOpenAllSelected: () -> Unit,
    onDragFinished: (Float, Float) -> Offset,
    onTogglePinTaskbar: () -> Unit,
    onAssignShortcutClick: () -> Unit,
    onOpenAppInfo: (() -> Unit)?,
    onHideFromDesktop: () -> Unit,
    onUninstallWebApp: (() -> Unit)?,
    onShowProperties: () -> Unit
) {
    val density = LocalDensity.current
    var xDp by remember(item.id, initialX) { mutableFloatStateOf(initialX) }
    var yDp by remember(item.id, initialY) { mutableFloatStateOf(initialY) }
    var showItemMenu by remember { mutableStateOf(false) }
    var lastClickTimeMs by remember { mutableLongStateOf(0L) }

    val currentSingleClick by rememberUpdatedState(singleClickToOpen)
    val currentLockIcons by rememberUpdatedState(lockDesktopIcons)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnOpen by rememberUpdatedState(onOpen)
    val currentOnDragFinished by rememberUpdatedState(onDragFinished)

    val clampedX = xDp.coerceIn(8f, (maxW - boxWidthDp - 8f).coerceAtLeast(8f))
    val clampedY = yDp.coerceIn(8f, (maxH - boxHeightDp - 8f).coerceAtLeast(8f))

    Box(
        modifier = Modifier.offset {
            with(density) {
                IntOffset(clampedX.dp.toPx().roundToInt(), clampedY.dp.toPx().roundToInt())
            }
        }
    ) {
        Column(
            modifier = Modifier
                .width(boxWidthDp.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)
                    else Color.Transparent
                )
                .desktopHover(RoundedCornerShape(8.dp), Color.White.copy(alpha = 0.14f))
                .border(
                    width = if (isSelected) 1.dp else 0.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f) else Color.Transparent,
                    shape = RoundedCornerShape(8.dp)
                )
                // Unified mouse/touch gesture handler:
                // - Right-click ONLY opens context menu (NEVER opens app or drags icon)
                // - Left-click ONLY opens/selects, and dragging requires >18dp deliberate movement
                .pointerInput(item.id) {
                    val dragThresholdPx = with(density) { 18.dp.toPx() }
                    awaitEachGesture {
                        val downEvent = awaitPointerEvent(PointerEventPass.Initial)
                        val downChange = downEvent.changes.firstOrNull() ?: return@awaitEachGesture
                        if (!downChange.pressed) return@awaitEachGesture

                        // 1. Secondary (Right) Mouse Button -> ONLY open context menu, consume until release
                        if (downEvent.buttons.isSecondaryPressed) {
                            downEvent.changes.forEach { it.consume() }
                            currentOnSelect()
                            showItemMenu = true
                            while (true) {
                                val next = awaitPointerEvent(PointerEventPass.Initial)
                                next.changes.forEach { it.consume() }
                                if (next.type == PointerEventType.Release || !next.buttons.isSecondaryPressed) break
                            }
                            return@awaitEachGesture
                        }

                        // 2. Ignore non-primary mouse buttons (middle click, etc.)
                        val isPrimaryOrTouch = downEvent.buttons.isPrimaryPressed || downChange.type == PointerType.Touch
                        if (!isPrimaryOrTouch) return@awaitEachGesture

                        downChange.consume()
                        val startPos = downChange.position
                        var isDragging = false

                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == downChange.id } ?: break

                            if (event.buttons.isSecondaryPressed) {
                                event.changes.forEach { it.consume() }
                                currentOnSelect()
                                showItemMenu = true
                                return@awaitEachGesture
                            }

                            if (!change.pressed) {
                                change.consume()
                                break
                            }

                            val delta = change.positionChange()
                            if (!isDragging && !currentLockIcons) {
                                val totalDist = hypot(
                                    (change.position.x - startPos.x).toDouble(),
                                    (change.position.y - startPos.y).toDouble()
                                ).toFloat()
                                if (totalDist >= dragThresholdPx) {
                                    isDragging = true
                                    currentOnSelect()
                                }
                            }

                            if (isDragging) {
                                change.consume()
                                with(density) {
                                    xDp += delta.x.toDp().value
                                    yDp += delta.y.toDp().value
                                }
                            }
                        }

                        if (isDragging) {
                            val snapped = currentOnDragFinished(xDp, yDp)
                            xDp = snapped.x
                            yDp = snapped.y
                        } else {
                            // Clean primary left-click
                            val now = System.currentTimeMillis()
                            val isDoubleClick = (now - lastClickTimeMs) < 380L
                            lastClickTimeMs = now
                            if (currentSingleClick || isDoubleClick) {
                                currentOnOpen()
                            } else {
                                currentOnSelect()
                            }
                        }
                    }
                }
                .padding(horizontal = 4.dp, vertical = 5.dp)
                .testTag("desktop_icon_${item.id}"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (item.androidPackage != null) {
                AndroidDrawableIcon(
                    drawable = item.androidIcon,
                    contentDescription = item.label,
                    size = iconDp.dp
                )
            } else if (item.kind != null) {
                SystemAppIconBadge(
                    kind = item.kind,
                    size = iconDp.dp,
                    webAppIconUrl = item.webApp?.iconUrl,
                    webAppAccentHex = item.webApp?.accentHex ?: 0xFF3898FF
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.85f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 4f
                    )
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }

        // Authentic Rich Windows 11 Icon Context Menu
        DropdownMenu(
            expanded = showItemMenu,
            onDismissRequest = { showItemMenu = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            val strip = buildList {
                add(ContextStripAction(Icons.Rounded.Launch, "Open") { showItemMenu = false; onOpen() })
                add(
                    ContextStripAction(
                        Icons.Rounded.PushPin,
                        if (isPinnedToTaskbar) "Unpin" else "Pin Bar"
                    ) { showItemMenu = false; onTogglePinTaskbar() }
                )
                add(
                    ContextStripAction(Icons.Rounded.Keyboard, shortcutHint ?: "Key") {
                        showItemMenu = false; onAssignShortcutClick()
                    }
                )
                add(
                    ContextStripAction(Icons.Rounded.Info, "Info") {
                        showItemMenu = false; onShowProperties()
                    }
                )
            }
            Win11ContextQuickStrip(strip)
            HorizontalDivider()

            DropdownMenuItem(
                text = { Text("Open ${item.label}", color = Color.White, fontWeight = FontWeight.Medium) },
                leadingIcon = { Icon(Icons.Rounded.Launch, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                trailingIcon = { Win11ShortcutHint("Enter") },
                onClick = { showItemMenu = false; onOpen() }
            )
            if (isSelected && multiSelectedCount > 1) {
                DropdownMenuItem(
                    text = { Text("Open All Selected ($multiSelectedCount)", color = Color.White) },
                    leadingIcon = { Icon(Icons.Rounded.Launch, contentDescription = null, tint = Color.White) },
                    onClick = { showItemMenu = false; onOpenAllSelected() }
                )
            }
            DropdownMenuItem(
                text = {
                    Text(
                        if (isPinnedToTaskbar) "Unpin from Taskbar" else "Pin to Taskbar",
                        color = Color.White
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.PushPin,
                        contentDescription = null,
                        tint = if (isPinnedToTaskbar) MaterialTheme.colorScheme.primary else Color.White
                    )
                },
                onClick = { showItemMenu = false; onTogglePinTaskbar() }
            )
            DropdownMenuItem(
                text = {
                    Text(
                        if (shortcutHint != null) "Shortcut Key ($shortcutHint)" else "Assign Shortcut Key (F2–F12)",
                        color = Color.White
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Keyboard, contentDescription = null, tint = Color.White) },
                trailingIcon = shortcutHint?.let { { Win11ShortcutHint(it) } },
                onClick = { showItemMenu = false; onAssignShortcutClick() }
            )
            if (onOpenAppInfo != null) {
                DropdownMenuItem(
                    text = { Text("Android App Info & Storage", color = Color.White) },
                    leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null, tint = Color.White) },
                    onClick = { showItemMenu = false; onOpenAppInfo() }
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Hide from Desktop", color = Color.White) },
                leadingIcon = { Icon(Icons.Rounded.VisibilityOff, contentDescription = null, tint = Color.White) },
                onClick = { showItemMenu = false; onHideFromDesktop() }
            )
            if (onUninstallWebApp != null) {
                DropdownMenuItem(
                    text = { Text("Uninstall Web App", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                    trailingIcon = { Win11ShortcutHint("Del") },
                    onClick = { showItemMenu = false; onUninstallWebApp() }
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Properties", color = Color.White) },
                leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null, tint = Color.White) },
                onClick = { showItemMenu = false; onShowProperties() }
            )
        }
    }
}

@Composable
private fun QuickAssignShortcutDialog(
    appLabel: String,
    existingShortcuts: List<CustomShortcutBinding>,
    onPickKey: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val mapByKey = remember(existingShortcuts) { existingShortcuts.associateBy { it.keyCode } }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF292929),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Text(
                text = "Assign Shortcut for $appLabel",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pick a Function key (F2–F12) to launch this app from anywhere:",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB8B8B8)
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                ) {
                    items(ASSIGNABLE_FUNCTION_KEYS, key = { it.first }) { (code, keyLabel) ->
                        val existing = mapByKey[code]
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (existing != null) Color(0xFF323232) else Color(0xFF212121),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    1.dp,
                                    if (existing != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                    else Color(0xFF424242),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onPickKey(code) }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = keyLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                                Text(
                                    text = existing?.label ?: "Free",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (existing != null) MaterialTheme.colorScheme.primary else Color(0xFFB8B8B8),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.White)
            }
        }
    )
}

@Composable
private fun DesktopItemPropertiesDialog(
    item: DesktopShortcutItem,
    isPinnedTaskbar: Boolean,
    shortcutHint: String,
    onOpen: () -> Unit,
    onDismiss: () -> Unit
) {
    val typeLabel = when {
        item.webApp != null -> "Bansify Web Application"
        item.androidPackage != null -> "Installed Android / TV App"
        else -> "Bansify Built-in System App"
    }
    val targetLabel = when {
        item.webApp != null -> item.webApp.url
        item.androidPackage != null -> item.androidPackage
        else -> "bansify://system/${item.kind?.name?.lowercase() ?: "app"}"
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF292929),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (item.androidPackage != null) {
                    AndroidDrawableIcon(item.androidIcon, item.label, size = 34.dp)
                } else if (item.kind != null) {
                    SystemAppIconBadge(
                        kind = item.kind,
                        size = 34.dp,
                        webAppIconUrl = item.webApp?.iconUrl,
                        webAppAccentHex = item.webApp?.accentHex ?: 0xFF3898FF
                    )
                }
                Text(
                    text = "${item.label} Properties",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PropertyLine("Type", typeLabel)
                PropertyLine("Target", targetLabel)
                PropertyLine("Taskbar", if (isPinnedTaskbar) "Pinned" else "Not pinned")
                PropertyLine("Shortcut Key", shortcutHint)
            }
        },
        confirmButton = {
            TextButton(onClick = onOpen) { Text("Open", color = MaterialTheme.colorScheme.primary) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = Color.White) }
        }
    )
}

@Composable
private fun PropertyLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFFB8B8B8))
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), color = Color.White)
    }
}
