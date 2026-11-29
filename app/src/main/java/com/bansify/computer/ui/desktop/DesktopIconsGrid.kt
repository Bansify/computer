package com.bansify.computer.ui.desktop

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.bansify.computer.data.local.DesktopIconPositionEntity
import com.bansify.computer.data.local.InstalledWebAppEntity
import com.bansify.computer.data.local.PinnedAndroidAppEntity
import com.bansify.computer.model.AppKind
import com.bansify.computer.model.DesktopIconSize
import com.bansify.computer.model.InstalledAndroidApp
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
    singleClickToOpen: Boolean,
    onOpenSystemApp: (AppKind) -> Unit,
    onOpenWebApp: (InstalledWebAppEntity) -> Unit,
    onLaunchAndroidApp: (String) -> Unit,
    onTogglePinWebApp: (InstalledWebAppEntity) -> Unit,
    onUninstallWebApp: (InstalledWebAppEntity) -> Unit,
    onUnpinAndroidApp: (String) -> Unit,
    onSaveIconPosition: (String, Float, Float) -> Unit,
    onAutoArrangeIcons: () -> Unit,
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

    // Rubber-band / Marquee Selection Box state (in px)
    var marqueeStart by remember { mutableStateOf<Offset?>(null) }
    var marqueeEnd by remember { mutableStateOf<Offset?>(null) }

    val androidByPkg = remember(allAndroidApps) { allAndroidApps.associateBy { it.packageName } }
    val posMap = remember(savedPositions) { savedPositions.associateBy { it.iconId } }

    val shortcuts = remember(installedWebApps, allAndroidApps, pinnedAndroidApps, androidByPkg) {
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
        // Automatically display ALL installed Android & TV apps on the desktop alongside Bansify apps
        val seenPackages = mutableSetOf<String>()
        val androidShortcuts = buildList {
            // Preserve explicitly pinned apps first, then append all remaining installed Android apps alphabetically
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
        builtIn + webShortcuts + androidShortcuts
    }

    fun openItem(item: DesktopShortcutItem) {
        when {
            item.webApp != null -> onOpenWebApp(item.webApp)
            item.androidPackage != null -> onLaunchAndroidApp(item.androidPackage)
            item.kind != null -> onOpenSystemApp(item.kind)
        }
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
        val cellW = iconSize.boxDp + 4f
        val cellH = iconSize.boxDp + 6f
        val rowsPerColumn = ((areaH - 16f) / cellH).toInt().coerceAtLeast(3)

        val resolvedPositions = remember(shortcuts, posMap, rowsPerColumn, cellW, cellH, areaW, areaH, iconSize) {
            shortcuts.mapIndexed { idx, item ->
                val defaultCol = idx / rowsPerColumn
                val defaultRow = idx % rowsPerColumn
                val saved = posMap[item.id]
                val rawX = saved?.xDp ?: (10f + defaultCol * cellW)
                val rawY = saved?.yDp ?: (10f + defaultRow * cellH)
                item.id to Offset(
                    rawX.coerceIn(8f, (areaW - iconSize.boxDp - 8f).coerceAtLeast(8f)),
                    rawY.coerceIn(8f, (areaH - iconSize.boxDp - 8f).coerceAtLeast(8f))
                )
            }.toMap()
        }

        // Background Marquee Drag-to-Select Layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(shortcuts, resolvedPositions, iconSize) {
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
                            val boxPx = with(density) { iconSize.boxDp.dp.toPx() }
                            val hits = resolvedPositions.entries.mapNotNull { (id, posDp) ->
                                val ix = with(density) { posDp.x.dp.toPx() }
                                val iy = with(density) { posDp.y.dp.toPx() }
                                val iconRect = Rect(ix, iy, ix + boxPx, iy + boxPx)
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
                val initialPos = resolvedPositions[item.id] ?: Offset(12f, 12f)
                DraggableDesktopShortcutTile(
                    item = item,
                    initialX = initialPos.x,
                    initialY = initialPos.y,
                    maxW = areaW,
                    maxH = areaH,
                    iconSize = iconSize,
                    isSelected = item.id in selectedIds,
                    multiSelectedCount = selectedIds.size,
                    singleClickToOpen = singleClickToOpen,
                    onSelect = { selectedIds = setOf(item.id) },
                    onOpen = {
                        selectedIds = setOf(item.id)
                        openItem(item)
                    },
                    onOpenAllSelected = {
                        shortcuts.filter { it.id in selectedIds }.take(4).forEach(::openItem)
                    },
                    onDragSaved = { nx, ny -> onSaveIconPosition(item.id, nx, ny) },
                    onTogglePinWebApp = item.webApp?.let { app -> { onTogglePinWebApp(app) } },
                    onUninstallWebApp = item.webApp?.let { app -> { onUninstallWebApp(app) } },
                    onUnpinAndroidApp = item.androidPackage?.let { pkg -> { onUnpinAndroidApp(pkg) } }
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
                onDismissRequest = { showDesktopMenu = false }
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
                        text = { Text("Open Selected (${selectedIds.size})") },
                        leadingIcon = { Icon(Icons.Rounded.Launch, contentDescription = null) },
                        onClick = {
                            showDesktopMenu = false
                            shortcuts.filter { it.id in selectedIds }.take(4).forEach(::openItem)
                        }
                    )
                    HorizontalDivider()
                }
                DropdownMenuItem(
                    text = { Text("Auto-Arrange Icons") },
                    leadingIcon = { Icon(Icons.Rounded.AutoAwesomeMosaic, contentDescription = null) },
                    onClick = { showDesktopMenu = false; onAutoArrangeIcons() }
                )
                DropdownMenuItem(
                    text = { Text(if (showIcons) "Hide Desktop Icons" else "Show Desktop Icons") },
                    leadingIcon = { Icon(Icons.Rounded.Visibility, contentDescription = null) },
                    onClick = { showDesktopMenu = false; onToggleShowIcons() }
                )
                DropdownMenuItem(
                    text = { Text(if (showWidgets) "Hide Desktop Widgets" else "Show Desktop Widgets") },
                    leadingIcon = { Icon(Icons.Rounded.Widgets, contentDescription = null) },
                    onClick = { showDesktopMenu = false; onToggleShowWidgets() }
                )
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("New Text Document") },
                    leadingIcon = { Icon(Icons.Rounded.NoteAdd, contentDescription = null) },
                    onClick = { showDesktopMenu = false; onCreateNewNote() }
                )
                DropdownMenuItem(
                    text = { Text("Run Command") },
                    leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                    trailingIcon = { Win11ShortcutHint("Win+R") },
                    onClick = { showDesktopMenu = false; onOpenRunDialog() }
                )
                DropdownMenuItem(
                    text = { Text("Clipboard History") },
                    leadingIcon = { Icon(Icons.Rounded.ContentPaste, contentDescription = null) },
                    trailingIcon = { Win11ShortcutHint("Win+V") },
                    onClick = { showDesktopMenu = false; onOpenClipboard() }
                )
                DropdownMenuItem(
                    text = { Text("Open in PowerShell") },
                    leadingIcon = { Icon(Icons.Rounded.Terminal, contentDescription = null) },
                    onClick = { showDesktopMenu = false; onOpenSystemApp(AppKind.TERMINAL) }
                )
                HorizontalDivider()
                val nextSize = when (iconSize) {
                    DesktopIconSize.SMALL -> DesktopIconSize.MEDIUM
                    DesktopIconSize.MEDIUM -> DesktopIconSize.LARGE
                    DesktopIconSize.LARGE -> DesktopIconSize.SMALL
                }
                DropdownMenuItem(
                    text = { Text("View: ${nextSize.label}") },
                    leadingIcon = { Icon(Icons.Rounded.ViewModule, contentDescription = null) },
                    onClick = { showDesktopMenu = false; onSetIconSize(nextSize) }
                )
                DropdownMenuItem(
                    text = { Text("Personalize & TV Display") },
                    leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                    onClick = { showDesktopMenu = false; onOpenSystemApp(AppKind.SETTINGS) }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DraggableDesktopShortcutTile(
    item: DesktopShortcutItem,
    initialX: Float,
    initialY: Float,
    maxW: Float,
    maxH: Float,
    iconSize: DesktopIconSize,
    isSelected: Boolean,
    multiSelectedCount: Int,
    singleClickToOpen: Boolean,
    onSelect: () -> Unit,
    onOpen: () -> Unit,
    onOpenAllSelected: () -> Unit,
    onDragSaved: (Float, Float) -> Unit,
    onTogglePinWebApp: (() -> Unit)?,
    onUninstallWebApp: (() -> Unit)?,
    onUnpinAndroidApp: (() -> Unit)?
) {
    val density = LocalDensity.current
    var xDp by remember(item.id, initialX) { mutableFloatStateOf(initialX) }
    var yDp by remember(item.id, initialY) { mutableFloatStateOf(initialY) }
    var showItemMenu by remember { mutableStateOf(false) }

    val clampedX = xDp.coerceIn(8f, (maxW - iconSize.boxDp - 8f).coerceAtLeast(8f))
    val clampedY = yDp.coerceIn(8f, (maxH - iconSize.boxDp - 8f).coerceAtLeast(8f))

    Box(
        modifier = Modifier.offset {
            with(density) {
                IntOffset(clampedX.dp.toPx().roundToInt(), clampedY.dp.toPx().roundToInt())
            }
        }
    ) {
        Column(
            modifier = Modifier
                .width(iconSize.boxDp.dp)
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
                .onMouseRightClick {
                    if (!isSelected) onSelect()
                    showItemMenu = true
                }
                .pointerInput(item.id) {
                    detectDragGestures(
                        onDragStart = { onSelect() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            with(density) {
                                xDp += dragAmount.x.toDp().value
                                yDp += dragAmount.y.toDp().value
                            }
                        },
                        onDragEnd = { onDragSaved(xDp, yDp) }
                    )
                }
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { if (singleClickToOpen) onOpen() else onSelect() },
                    onDoubleClick = onOpen,
                    onLongClick = {
                        if (!isSelected) onSelect()
                        showItemMenu = true
                    }
                )
                .padding(horizontal = 4.dp, vertical = 5.dp)
                .testTag("desktop_icon_${item.id}"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (item.androidPackage != null) {
                AndroidDrawableIcon(
                    drawable = item.androidIcon,
                    contentDescription = item.label,
                    size = iconSize.iconDp.dp
                )
            } else if (item.kind != null) {
                SystemAppIconBadge(
                    kind = item.kind,
                    size = iconSize.iconDp.dp,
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

        DropdownMenu(
            expanded = showItemMenu,
            onDismissRequest = { showItemMenu = false }
        ) {
            val strip = buildList {
                add(ContextStripAction(Icons.Rounded.Launch, "Open") { showItemMenu = false; onOpen() })
                if (onTogglePinWebApp != null && item.webApp != null) {
                    add(ContextStripAction(Icons.Rounded.PushPin, if (item.webApp.pinnedToTaskbar) "Unpin" else "Pin") {
                        showItemMenu = false; onTogglePinWebApp()
                    })
                }
                if (onUnpinAndroidApp != null) {
                    add(ContextStripAction(Icons.Rounded.Delete, "Unpin", MaterialTheme.colorScheme.error) {
                        showItemMenu = false; onUnpinAndroidApp()
                    })
                }
                if (onUninstallWebApp != null) {
                    add(ContextStripAction(Icons.Rounded.Delete, "Remove", MaterialTheme.colorScheme.error) {
                        showItemMenu = false; onUninstallWebApp()
                    })
                }
            }
            Win11ContextQuickStrip(strip)
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Open ${item.label}") },
                trailingIcon = { Win11ShortcutHint("Enter") },
                onClick = { showItemMenu = false; onOpen() }
            )
            if (isSelected && multiSelectedCount > 1) {
                DropdownMenuItem(
                    text = { Text("Open All Selected ($multiSelectedCount)") },
                    onClick = { showItemMenu = false; onOpenAllSelected() }
                )
            }
            if (onTogglePinWebApp != null && item.webApp != null) {
                DropdownMenuItem(
                    text = { Text(if (item.webApp.pinnedToTaskbar) "Unpin from Taskbar" else "Pin to Taskbar") },
                    leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                    onClick = { showItemMenu = false; onTogglePinWebApp() }
                )
            }
            if (onUninstallWebApp != null) {
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("Uninstall App", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                    trailingIcon = { Win11ShortcutHint("Del") },
                    onClick = { showItemMenu = false; onUninstallWebApp() }
                )
            }
        }
    }
}
