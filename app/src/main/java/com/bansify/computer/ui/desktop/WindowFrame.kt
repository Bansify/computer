package com.bansify.computer.ui.desktop

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.bansify.computer.model.AppKind
import com.bansify.computer.model.DesktopWindow
import com.bansify.computer.model.WindowSnapState
import com.bansify.computer.ui.theme.WinCloseRed
import kotlin.math.roundToInt

@Composable
fun DesktopWindowFrame(
    window: DesktopWindow,
    isActive: Boolean,
    acrylicEnabled: Boolean,
    desktopWidthDp: Dp,
    desktopHeightDp: Dp,
    onFocus: () -> Unit,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onSnap: (WindowSnapState) -> Unit,
    onClose: () -> Unit,
    onDrag: (dxDp: Float, dyDp: Float) -> Unit,
    onDragSnapPreview: (WindowSnapState?) -> Unit,
    onDragSnapCommit: () -> Unit,
    onResizeEdges: (dLeftDp: Float, dTopDp: Float, dRightDp: Float, dBottomDp: Float) -> Unit,
    titleBarActions: (@Composable RowScope.() -> Unit)? = null,
    fillHostContainer: Boolean = false,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val compactViewport = desktopWidthDp < 600.dp
    val effectiveSnap = if (compactViewport) WindowSnapState.MAXIMIZED else window.snapState

    var isActivelyDragging by remember { mutableStateOf(false) }
    var pointerScreenXDp by remember { mutableFloatStateOf(0f) }
    var pointerScreenYDp by remember { mutableFloatStateOf(0f) }

    // Smooth Windows 11 entrance animation
    var entered by remember(window.id) { mutableStateOf(false) }
    LaunchedEffect(window.id) { entered = true }
    val enterScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.94f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 460f),
        label = "win_enter_scale"
    )
    val enterAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = spring(stiffness = 500f),
        label = "win_enter_alpha"
    )

    val targetX: Dp
    val targetY: Dp
    val targetW: Dp
    val targetH: Dp

    when (effectiveSnap) {
        WindowSnapState.MAXIMIZED -> {
            targetX = 0.dp; targetY = 0.dp; targetW = desktopWidthDp; targetH = desktopHeightDp
        }
        WindowSnapState.SNAP_LEFT -> {
            targetX = 0.dp; targetY = 0.dp; targetW = desktopWidthDp / 2f; targetH = desktopHeightDp
        }
        WindowSnapState.SNAP_RIGHT -> {
            targetX = desktopWidthDp / 2f; targetY = 0.dp; targetW = desktopWidthDp / 2f; targetH = desktopHeightDp
        }
        WindowSnapState.SNAP_TOP_LEFT -> {
            targetX = 0.dp; targetY = 0.dp; targetW = desktopWidthDp / 2f; targetH = desktopHeightDp / 2f
        }
        WindowSnapState.SNAP_TOP_RIGHT -> {
            targetX = desktopWidthDp / 2f; targetY = 0.dp; targetW = desktopWidthDp / 2f; targetH = desktopHeightDp / 2f
        }
        WindowSnapState.SNAP_BOTTOM_LEFT -> {
            targetX = 0.dp; targetY = desktopHeightDp / 2f; targetW = desktopWidthDp / 2f; targetH = desktopHeightDp / 2f
        }
        WindowSnapState.SNAP_BOTTOM_RIGHT -> {
            targetX = desktopWidthDp / 2f; targetY = desktopHeightDp / 2f; targetW = desktopWidthDp / 2f; targetH = desktopHeightDp / 2f
        }
        WindowSnapState.SNAP_LEFT_THIRD -> {
            targetX = 0.dp; targetY = 0.dp; targetW = desktopWidthDp / 3f; targetH = desktopHeightDp
        }
        WindowSnapState.SNAP_CENTER_THIRD -> {
            targetX = desktopWidthDp / 3f; targetY = 0.dp; targetW = desktopWidthDp / 3f; targetH = desktopHeightDp
        }
        WindowSnapState.SNAP_RIGHT_THIRD -> {
            targetX = (desktopWidthDp / 3f) * 2f; targetY = 0.dp; targetW = desktopWidthDp / 3f; targetH = desktopHeightDp
        }
        WindowSnapState.NORMAL -> {
            val clampedW = window.widthDp.dp.coerceIn(320.dp, desktopWidthDp.coerceAtLeast(320.dp))
            val clampedH = window.heightDp.dp.coerceIn(240.dp, desktopHeightDp.coerceAtLeast(240.dp))
            val maxOffsetX = (desktopWidthDp - 120.dp).coerceAtLeast(0.dp)
            val maxOffsetY = (desktopHeightDp - 72.dp).coerceAtLeast(0.dp)
            targetX = window.xDp.dp.coerceIn((-clampedW / 2f), maxOffsetX)
            targetY = window.yDp.dp.coerceIn(0.dp, maxOffsetY)
            targetW = clampedW
            targetH = clampedH
        }
    }

    // Smooth snap transitions, zero-latency direct tracking while dragging/resizing
    val animX by animateDpAsState(targetX, spring(stiffness = 620f), label = "wx")
    val animY by animateDpAsState(targetY, spring(stiffness = 620f), label = "wy")
    val animW by animateDpAsState(targetW, spring(stiffness = 620f), label = "ww")
    val animH by animateDpAsState(targetH, spring(stiffness = 620f), label = "wh")

    val renderX = if (isActivelyDragging || effectiveSnap == WindowSnapState.NORMAL) targetX else animX
    val renderY = if (isActivelyDragging || effectiveSnap == WindowSnapState.NORMAL) targetY else animY
    val renderW = if (isActivelyDragging || effectiveSnap == WindowSnapState.NORMAL) targetW else animW
    val renderH = if (isActivelyDragging || effectiveSnap == WindowSnapState.NORMAL) targetH else animH

    val windowShape = if (effectiveSnap == WindowSnapState.MAXIMIZED) {
        RoundedCornerShape(0.dp)
    } else {
        RoundedCornerShape(12.dp)
    }

    // Layered neutral charcoal window chrome (crisp depth separation between active and background windows)
    val borderBrush = if (isActive) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.14f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            )
        )
    }

    val titlebarBrush = if (isActive) {
        Brush.verticalGradient(
            listOf(
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (acrylicEnabled) 0.96f else 1f),
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (acrylicEnabled) 0.92f else 1f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = if (acrylicEnabled) 0.94f else 0.98f),
                MaterialTheme.colorScheme.surface.copy(alpha = if (acrylicEnabled) 0.92f else 0.98f)
            )
        )
    }

    val titleContentAlpha = if (isActive) 1f else 0.64f
    val titlebarHeight = 44.dp
    var showSnapMenu by remember { mutableStateOf(false) }

    // Keep live drag/focus references so pointerInput(window.id) NEVER cancels mid-drag when unsnapping!
    val currentTargetX by rememberUpdatedState(targetX)
    val currentTargetY by rememberUpdatedState(targetY)
    val currentDeskW by rememberUpdatedState(desktopWidthDp)
    val currentDeskH by rememberUpdatedState(desktopHeightDp)
    val currentCompact by rememberUpdatedState(compactViewport)
    val currentIsActive by rememberUpdatedState(isActive)
    val currentOnFocus by rememberUpdatedState(onFocus)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragSnapPreview by rememberUpdatedState(onDragSnapPreview)
    val currentOnDragSnapCommit by rememberUpdatedState(onDragSnapCommit)
    val currentOnToggleMaximize by rememberUpdatedState(onToggleMaximize)
    val currentOnResizeEdges by rememberUpdatedState(onResizeEdges)

    val hostSizeModifier = if (fillHostContainer) {
        Modifier.fillMaxSize()
    } else {
        Modifier
            .offset {
                with(density) {
                    IntOffset(renderX.toPx().roundToInt(), renderY.toPx().roundToInt())
                }
            }
            .size(width = renderW, height = renderH)
            .graphicsLayer {
                scaleX = enterScale
                scaleY = enterScale
                alpha = enterAlpha
            }
    }

    Box(
        modifier = hostSizeModifier
            .shadow(
                elevation = if (isActive) 28.dp else 10.dp,
                shape = windowShape,
                clip = false
            )
            .clip(windowShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = if (effectiveSnap == WindowSnapState.MAXIMIZED) 0.dp else if (isActive) 1.2.dp else 1.dp,
                brush = borderBrush,
                shape = windowShape
            )
            // Focus/raise unfocused window immediately on first click ANYWHERE inside (without consuming child clicks)
            .pointerInput(window.id) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        if (ev.type == PointerEventType.Press && !currentIsActive) {
                            currentOnFocus()
                        }
                    }
                }
            }
            .testTag("window_${window.kind.name.lowercase()}")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Authentic Windows 11 Layered Charcoal Title Bar (44dp) with optional unified app actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(titlebarHeight)
                    .background(titlebarBrush)
                    .onMouseRightClick { showSnapMenu = true }
                    .pointerInput(window.id, fillHostContainer) {
                        var dragAnchorLocal = androidx.compose.ui.geometry.Offset.Zero
                        detectDragGestures(
                            onDragStart = { startOffset ->
                                currentOnFocus()
                                isActivelyDragging = true
                                dragAnchorLocal = startOffset
                                with(density) {
                                    pointerScreenXDp = currentTargetX.value + startOffset.x.toDp().value
                                    pointerScreenYDp = currentTargetY.value + startOffset.y.toDp().value
                                }
                                if (!currentCompact) {
                                    currentOnDragSnapPreview(null)
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                with(density) {
                                    val rawDx = if (fillHostContainer) change.position.x - dragAnchorLocal.x else dragAmount.x
                                    val rawDy = if (fillHostContainer) change.position.y - dragAnchorLocal.y else dragAmount.y
                                    val dx = rawDx.toDp().value
                                    val dy = rawDy.toDp().value
                                    if (dx != 0f || dy != 0f) {
                                        pointerScreenXDp += dx
                                        pointerScreenYDp += dy
                                        currentOnDrag(dx, dy)
                                    }
                                    if (!currentCompact && !fillHostContainer) {
                                        val candidate = detectAeroSnapZone(
                                            px = pointerScreenXDp,
                                            py = pointerScreenYDp,
                                            deskW = currentDeskW.value,
                                            deskH = currentDeskH.value
                                        )
                                        currentOnDragSnapPreview(candidate)
                                    }
                                }
                            },
                            onDragEnd = {
                                isActivelyDragging = false
                                if (!fillHostContainer) {
                                    currentOnDragSnapCommit()
                                }
                            },
                            onDragCancel = {
                                isActivelyDragging = false
                                currentOnDragSnapPreview(null)
                            }
                        )
                    }
                    .pointerInput(window.id) {
                        detectTapGestures(
                            onDoubleTap = { if (!currentCompact) currentOnToggleMaximize() },
                            onTap = { currentOnFocus() }
                        )
                    }
                    .padding(start = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (window.kind == AppKind.WEB_APP) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(18.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(window.webAppAccentHex))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Box(modifier = Modifier.graphicsLayer { alpha = titleContentAlpha }) {
                    SystemAppIconBadge(
                        kind = window.kind,
                        size = 24.dp,
                        webAppIconUrl = window.webAppIconUrl,
                        webAppAccentHex = window.webAppAccentHex
                    )
                }
                Spacer(modifier = Modifier.width(9.dp))
                Text(
                    text = window.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = titleContentAlpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                // Optional Unified Titlebar Controls (e.g., Web App Back/Forward/Reload + Options menu)
                if (titleBarActions != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        titleBarActions()
                    }
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .width(1.dp)
                            .height(20.dp)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                    )
                }

                // Visual Windows 11 Big-Screen Snap Layout Picker
                if (!compactViewport) {
                    Box {
                        WindowsTooltipAnchor(tooltip = "Snap Layouts", yOffsetDp = 46.dp) {
                            WindowControlButton(
                                onClick = { showSnapMenu = true },
                                contentDescription = "Snap Layouts",
                                testTag = "window_snap_${window.id}"
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerticalSplit,
                                    contentDescription = "Snap Layouts",
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = titleContentAlpha * 0.85f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showSnapMenu,
                            onDismissRequest = { showSnapMenu = false }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Big-Screen Snap Layouts",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .size(width = 76.dp, height = 44.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                                            .padding(3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        SnapZoneTile(Modifier.weight(1f).fillMaxSize()) {
                                            showSnapMenu = false; onSnap(WindowSnapState.SNAP_LEFT)
                                        }
                                        SnapZoneTile(Modifier.weight(1f).fillMaxSize()) {
                                            showSnapMenu = false; onSnap(WindowSnapState.SNAP_RIGHT)
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .size(width = 90.dp, height = 44.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                                            .padding(3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        SnapZoneTile(Modifier.weight(1f).fillMaxSize()) {
                                            showSnapMenu = false; onSnap(WindowSnapState.SNAP_LEFT_THIRD)
                                        }
                                        SnapZoneTile(Modifier.weight(1f).fillMaxSize()) {
                                            showSnapMenu = false; onSnap(WindowSnapState.SNAP_CENTER_THIRD)
                                        }
                                        SnapZoneTile(Modifier.weight(1f).fillMaxSize()) {
                                            showSnapMenu = false; onSnap(WindowSnapState.SNAP_RIGHT_THIRD)
                                        }
                                    }
                                }
                                Column(
                                    modifier = Modifier
                                        .size(width = 176.dp, height = 56.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                                        .padding(3.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        SnapZoneTile(Modifier.weight(1f).fillMaxSize(), "TL") {
                                            showSnapMenu = false; onSnap(WindowSnapState.SNAP_TOP_LEFT)
                                        }
                                        SnapZoneTile(Modifier.weight(1f).fillMaxSize(), "TR") {
                                            showSnapMenu = false; onSnap(WindowSnapState.SNAP_TOP_RIGHT)
                                        }
                                    }
                                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        SnapZoneTile(Modifier.weight(1f).fillMaxSize(), "BL") {
                                            showSnapMenu = false; onSnap(WindowSnapState.SNAP_BOTTOM_LEFT)
                                        }
                                        SnapZoneTile(Modifier.weight(1f).fillMaxSize(), "BR") {
                                            showSnapMenu = false; onSnap(WindowSnapState.SNAP_BOTTOM_RIGHT)
                                        }
                                    }
                                }
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Maximize Fullscreen") },
                                trailingIcon = { Win11ShortcutHint("Win+Up") },
                                onClick = { showSnapMenu = false; onSnap(WindowSnapState.MAXIMIZED) }
                            )
                            DropdownMenuItem(
                                text = { Text("Restore Floating") },
                                onClick = { showSnapMenu = false; onSnap(WindowSnapState.NORMAL) }
                            )
                            DropdownMenuItem(
                                text = { Text("Close Window", color = MaterialTheme.colorScheme.error) },
                                trailingIcon = { Win11ShortcutHint("Alt+F4") },
                                onClick = { showSnapMenu = false; onClose() }
                            )
                        }
                    }
                }

                // Minimize
                WindowsTooltipAnchor(tooltip = "Minimize (Win+Down)", yOffsetDp = 46.dp) {
                    WindowControlButton(
                        onClick = onMinimize,
                        contentDescription = "Minimize",
                        testTag = "window_minimize_${window.id}"
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Minimize,
                            contentDescription = "Minimize",
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = titleContentAlpha),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                // Maximize / Restore
                if (!compactViewport) {
                    WindowsTooltipAnchor(
                        tooltip = if (effectiveSnap == WindowSnapState.MAXIMIZED) "Restore Down" else "Maximize (Win+Up)",
                        yOffsetDp = 46.dp
                    ) {
                        WindowControlButton(
                            onClick = onToggleMaximize,
                            contentDescription = if (effectiveSnap == WindowSnapState.MAXIMIZED) "Restore" else "Maximize",
                            testTag = "window_maximize_${window.id}"
                        ) {
                            Icon(
                                imageVector = if (effectiveSnap == WindowSnapState.MAXIMIZED)
                                    Icons.Rounded.FilterNone else Icons.Rounded.CropSquare,
                                contentDescription = "Maximize or Restore",
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = titleContentAlpha),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                // Close (wider 48dp target, clean transparent rest state, crisp #E81123 red hover fill)
                WindowsTooltipAnchor(tooltip = "Close (Alt+F4)", yOffsetDp = 46.dp) {
                    WindowControlButton(
                        onClick = onClose,
                        contentDescription = "Close Window",
                        isClose = true,
                        testTag = "window_close_${window.id}"
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = titleContentAlpha),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))

            // Window Body
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                content()
            }
        }

        // Window Resize Edges & Corners (positioned cleanly clear of 44dp titlebar & caption/action controls!)
        if (effectiveSnap == WindowSnapState.NORMAL && !compactViewport) {
            val edgeThickness = 8.dp
            val cornerSize = 18.dp
            val topEdgeEndClearance = if (titleBarActions != null) 340.dp else 204.dp

            // Left Edge
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .padding(vertical = cornerSize)
                    .width(edgeThickness)
                    .pointerInput(window.id) {
                        detectDragGestures(onDragStart = { currentOnFocus() }) { change, drag ->
                            change.consume()
                            with(density) { currentOnResizeEdges(drag.x.toDp().value, 0f, 0f, 0f) }
                        }
                    }
            )
            // Right Edge (starts below 44dp titlebar so Close button is 100% unobstructed)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(top = titlebarHeight, bottom = cornerSize)
                    .width(edgeThickness)
                    .pointerInput(window.id) {
                        detectDragGestures(onDragStart = { currentOnFocus() }) { change, drag ->
                            change.consume()
                            with(density) { currentOnResizeEdges(0f, 0f, drag.x.toDp().value, 0f) }
                        }
                    }
            )
            // Top Edge (ends cleanly before titlebar actions + 4x48dp window controls)
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(start = cornerSize, end = topEdgeEndClearance)
                    .height(6.dp)
                    .pointerInput(window.id) {
                        detectDragGestures(onDragStart = { currentOnFocus() }) { change, drag ->
                            change.consume()
                            with(density) { currentOnResizeEdges(0f, drag.y.toDp().value, 0f, 0f) }
                        }
                    }
            )
            // Bottom Edge
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = cornerSize)
                    .height(edgeThickness)
                    .pointerInput(window.id) {
                        detectDragGestures(onDragStart = { currentOnFocus() }) { change, drag ->
                            change.consume()
                            with(density) { currentOnResizeEdges(0f, 0f, 0f, drag.y.toDp().value) }
                        }
                    }
            )
            // Top-Left Corner
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(cornerSize)
                    .pointerInput(window.id) {
                        detectDragGestures(onDragStart = { currentOnFocus() }) { change, drag ->
                            change.consume()
                            with(density) { currentOnResizeEdges(drag.x.toDp().value, drag.y.toDp().value, 0f, 0f) }
                        }
                    }
            )
            // Bottom-Left Corner
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(cornerSize)
                    .pointerInput(window.id) {
                        detectDragGestures(onDragStart = { currentOnFocus() }) { change, drag ->
                            change.consume()
                            with(density) { currentOnResizeEdges(drag.x.toDp().value, 0f, 0f, drag.y.toDp().value) }
                        }
                    }
            )
            // Bottom-Right Corner with subtle grip icon
            Surface(
                color = Color.Transparent,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(22.dp)
                    .pointerInput(window.id) {
                        detectDragGestures(onDragStart = { currentOnFocus() }) { change, drag ->
                            change.consume()
                            with(density) { currentOnResizeEdges(0f, 0f, drag.x.toDp().value, drag.y.toDp().value) }
                        }
                    }
            ) {
                Box(contentAlignment = Alignment.BottomEnd, modifier = Modifier.padding(3.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = "Resize window",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

/**
 * Computes Windows 11 Aero Snap target when dragging a window near screen edges, corners, or Top Snap Bar.
 */
private fun detectAeroSnapZone(px: Float, py: Float, deskW: Float, deskH: Float): WindowSnapState? {
    val edge = 28f
    val cornerH = 96f
    return when {
        // Left edge & corners
        px <= edge && py <= cornerH -> WindowSnapState.SNAP_TOP_LEFT
        px <= edge && py >= deskH - cornerH -> WindowSnapState.SNAP_BOTTOM_LEFT
        px <= edge -> WindowSnapState.SNAP_LEFT
        // Right edge & corners
        px >= deskW - edge && py <= cornerH -> WindowSnapState.SNAP_TOP_RIGHT
        px >= deskW - edge && py >= deskH - cornerH -> WindowSnapState.SNAP_BOTTOM_RIGHT
        px >= deskW - edge -> WindowSnapState.SNAP_RIGHT
        // Top-Center Windows 11 Snap Drop Bar zones
        py <= 44f -> {
            val relX = (px / deskW.coerceAtLeast(1f)).coerceIn(0f, 1f)
            when {
                relX < 0.30f -> WindowSnapState.SNAP_LEFT_THIRD
                relX < 0.44f -> WindowSnapState.SNAP_LEFT
                relX <= 0.56f -> WindowSnapState.MAXIMIZED
                relX < 0.70f -> WindowSnapState.SNAP_RIGHT
                else -> WindowSnapState.SNAP_RIGHT_THIRD
            }
        }
        else -> null
    }
}

@Composable
private fun SnapZoneTile(
    modifier: Modifier,
    label: String? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            .desktopHover(RoundedCornerShape(4.dp), MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (label != null) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun WindowControlButton(
    onClick: () -> Unit,
    contentDescription: String,
    isClose: Boolean = false,
    testTag: String,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 44.dp)
            .background(Color.Transparent)
            .desktopHover(
                RoundedCornerShape(0.dp),
                if (isClose) WinCloseRed else Color.White.copy(alpha = 0.12f)
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
