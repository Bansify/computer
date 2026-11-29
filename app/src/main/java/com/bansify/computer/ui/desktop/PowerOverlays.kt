package com.bansify.computer.ui.desktop

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bansify.computer.data.local.ClipboardEntryEntity
import com.bansify.computer.model.DesktopWindow
import com.bansify.computer.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Classic Windows Win+R Run Command Dialog.
 */
@Composable
fun WindowsRunDialog(
    onRun: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var input by remember { mutableStateOf("") }
    val quickSuggestions = listOf("store", "chrome", "explorer", "cmd", "notepad", "calc", "taskmgr", "settings", "media")

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        modifier = modifier
            .width(440.dp)
            .shadow(24.dp, RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .testTag("windows_run_dialog")
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Terminal, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Run (Win + R)", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Run", modifier = Modifier.size(16.dp))
                }
            }

            Text(
                text = "Type the name of an app, website URL, or installed web app, and Bansify will open it for you.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("e.g. chrome, cmd, youtube.com, calc...") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onRun(input) }),
                modifier = Modifier.fillMaxWidth().testTag("run_dialog_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickSuggestions.forEach { cmd ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onRun(cmd) }
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(cmd, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = { onRun(input) }, enabled = input.isNotBlank()) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Open")
                }
            }
        }
    }
}

/**
 * Windows 11 Clipboard History (Win+V) Flyout.
 */
@Composable
fun ClipboardHistoryFlyout(
    entries: List<ClipboardEntryEntity>,
    onCopyBack: (String) -> Unit,
    onTogglePin: (ClipboardEntryEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onClearUnpinned: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        modifier = modifier
            .width(356.dp)
            .heightIn(max = 440.dp)
            .shadow(22.dp, RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .testTag("clipboard_history_flyout")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Clipboard (Win + V)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (entries.isNotEmpty()) {
                        TextButton(onClick = onClearUnpinned) { Text("Clear all") }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", modifier = Modifier.size(16.dp))
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

            if (entries.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Copy text or URLs anywhere in Bansify — they will appear here automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(entries, key = { it.id }) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .desktopHover(RoundedCornerShape(10.dp))
                                .clickable {
                                    onCopyBack(entry.content)
                                    onDismiss()
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp).padding(top = 2.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = entry.content,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onTogglePin(entry) }, modifier = Modifier.size(24.dp)) {
                                Icon(
                                    Icons.Rounded.PushPin,
                                    contentDescription = "Pin",
                                    tint = if (entry.isPinned) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            IconButton(onClick = { onDelete(entry.id) }, modifier = Modifier.size(24.dp)) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Visual Alt+Tab Window Switcher Overlay.
 */
@Composable
fun AltTabSwitcherOverlay(
    windows: List<DesktopWindow>,
    selectedWindowId: String?,
    onSelectWindow: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        modifier = modifier
            .shadow(26.dp, RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .testTag("alt_tab_overlay")
    ) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Switch Window (Alt + Tab • Enter to focus)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                windows.forEach { win ->
                    val selected = win.id == selectedWindowId
                    Column(
                        modifier = Modifier
                            .width(136.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectWindow(win.id) }
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        SystemAppIconBadge(
                            kind = win.kind,
                            size = 42.dp,
                            webAppIconUrl = win.webAppIconUrl,
                            webAppAccentHex = win.webAppAccentHex
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = win.title,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    }
}

/**
 * OLED-Safe Ambient TV Screensaver (prevents Smart TV burn-in by slowly shifting on pure black).
 */
@Composable
fun OledAmbientScreensaver(
    computerName: String,
    onWake: () -> Unit,
    modifier: Modifier = Modifier
) {
    var timeText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    var driftXFraction by remember { mutableFloatStateOf(0.5f) }
    var driftYFraction by remember { mutableFloatStateOf(0.5f) }

    LaunchedEffect(Unit) {
        val tf = SimpleDateFormat("HH:mm", Locale.getDefault())
        val df = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())
        val positions = listOf(
            0.22f to 0.28f,
            0.72f to 0.30f,
            0.50f to 0.52f,
            0.26f to 0.68f,
            0.74f to 0.66f
        )
        var step = 0
        while (true) {
            val now = Date()
            timeText = tf.format(now)
            dateText = df.format(now)
            val (nx, ny) = positions[step % positions.size]
            driftXFraction = nx
            driftYFraction = ny
            step++
            delay(12_000L)
        }
    }

    val animX by animateFloatAsState(targetValue = driftXFraction, animationSpec = tween(2200), label = "oled_x")
    val animY by animateFloatAsState(targetValue = driftYFraction, animationSpec = tween(2200), label = "oled_y")

    val mountedAtMs = remember { android.os.SystemClock.elapsedRealtime() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                var initialPointerPos: androidx.compose.ui.geometry.Offset? = null
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent()
                        val elapsed = android.os.SystemClock.elapsedRealtime() - mountedAtMs
                        if (elapsed < 750L) {
                            // Record resting cursor position during grace period so initial Enter/hover
                            // or button-up from clicking Sleep never wakes the screensaver.
                            ev.changes.firstOrNull()?.let { initialPointerPos = it.position }
                            continue
                        }
                        when (ev.type) {
                            androidx.compose.ui.input.pointer.PointerEventType.Press -> {
                                onWake()
                            }
                            androidx.compose.ui.input.pointer.PointerEventType.Move -> {
                                val pos = ev.changes.firstOrNull()?.position ?: continue
                                val anchor = initialPointerPos
                                if (anchor == null) {
                                    initialPointerPos = pos
                                } else {
                                    val dx = pos.x - anchor.x
                                    val dy = pos.y - anchor.y
                                    if ((dx * dx + dy * dy) > (24f * 24f)) {
                                        onWake()
                                    }
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            }
            .testTag("oled_screensaver")
    ) {
        val offsetX = ((maxWidth.value - 260f).coerceAtLeast(24f)) * animX
        val offsetY = ((maxHeight.value - 150f).coerceAtLeast(24f)) * animY

        Column(
            modifier = Modifier
                .offset(x = offsetX.dp, y = offsetY.dp)
                .width(260.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = timeText,
                fontSize = 64.sp,
                fontWeight = FontWeight.ExtraLight,
                color = Color.White.copy(alpha = 0.82f)
            )
            Text(
                text = dateText,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$computerName • Move mouse or press any key to wake",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.35f)
            )
        }
    }
}
