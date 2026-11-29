package com.bansify.computer.ui.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bansify.computer.data.local.StickyNoteEntity
import com.bansify.computer.model.SystemTelemetry
import com.bansify.computer.model.WorkspacePreset
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun DesktopWidgetsLayer(
    telemetry: SystemTelemetry,
    stickyNotes: List<StickyNoteEntity>,
    workspaceWidthDp: Dp,
    workspaceHeightDp: Dp,
    onAddStickyNote: () -> Unit,
    onUpdateStickyNote: (StickyNoteEntity) -> Unit,
    onDeleteStickyNote: (String) -> Unit,
    onApplyPreset: (WorkspacePreset) -> Unit,
    modifier: Modifier = Modifier
) {
    var timeText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val tf = SimpleDateFormat("hh:mm", Locale.getDefault())
        val df = SimpleDateFormat("EEEE, MMM d", Locale.getDefault())
        while (true) {
            val now = Date()
            timeText = tf.format(now)
            dateText = df.format(now)
            delay(5000L)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Right-side Couch Clock & Telemetry Widget Panel (shown on medium/TV screens)
        if (workspaceWidthDp >= 560.dp) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 18.dp, end = 18.dp)
                    .width(248.dp)
                    .testTag("desktop_widgets_panel"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Big TV Clock Widget
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = timeText,
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Light,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Live System Monitor Mini-Widget
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "System & Quick Modes",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .clickable(onClick = onAddStickyNote)
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                                    .testTag("widget_add_sticky_note"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add Sticky Note", modifier = Modifier.size(13.dp))
                                Text("Note", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MiniStatChip(Icons.Rounded.Memory, "RAM ${telemetry.ramPercent}%")
                            MiniStatChip(
                                Icons.Rounded.Storage,
                                String.format(Locale.US, "%.0fGB", telemetry.storageTotalGb - telemetry.storageUsedGb)
                            )
                            MiniStatChip(Icons.Rounded.Wifi, telemetry.networkLabel)
                        }

                        // 1-Click Workspace Presets right on the wallpaper
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PresetPill("Work", Modifier.weight(1f)) { onApplyPreset(WorkspacePreset.WORK) }
                            PresetPill("Cinema", Modifier.weight(1f)) { onApplyPreset(WorkspacePreset.CINEMA) }
                            PresetPill("4-Grid", Modifier.weight(1f)) { onApplyPreset(WorkspacePreset.MULTITASK) }
                        }
                    }
                }
            }
        }

        // Draggable Floating Sticky Notes
        stickyNotes.forEach { note ->
            FloatingStickyNoteCard(
                note = note,
                maxW = workspaceWidthDp,
                maxH = workspaceHeightDp,
                onUpdate = onUpdateStickyNote,
                onDelete = { onDeleteStickyNote(note.id) }
            )
        }
    }
}

@Composable
private fun MiniStatChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PresetPill(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
            .desktopHover(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium))
    }
}

@Composable
private fun FloatingStickyNoteCard(
    note: StickyNoteEntity,
    maxW: Dp,
    maxH: Dp,
    onUpdate: (StickyNoteEntity) -> Unit,
    onDelete: () -> Unit
) {
    val density = LocalDensity.current
    var posX by remember(note.id) { mutableFloatStateOf(note.xDp) }
    var posY by remember(note.id) { mutableFloatStateOf(note.yDp) }
    var draftText by remember(note.id) { mutableStateOf(note.content) }

    val noteBg = Color(note.colorHex)
    val palette = listOf(0xFFFDE047L, 0xFF67E8F9L, 0xFFFDA4AFL, 0xFF86EFACL)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = noteBg.copy(alpha = 0.94f),
        modifier = Modifier
            .offset {
                with(density) {
                    val clampedX = posX.coerceIn(12f, (maxW.value - 220f).coerceAtLeast(12f))
                    val clampedY = posY.coerceIn(12f, (maxH.value - 180f).coerceAtLeast(12f))
                    IntOffset(clampedX.dp.toPx().roundToInt(), clampedY.dp.toPx().roundToInt())
                }
            }
            .width(210.dp)
            .height(172.dp)
            .shadow(12.dp, RoundedCornerShape(12.dp))
            .testTag("sticky_note_${note.id}")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Draggable Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.10f))
                    .pointerInput(note.id) {
                        detectDragGestures(
                            onDrag = { change, dragAmount ->
                                change.consume()
                                with(density) {
                                    posX += dragAmount.x.toDp().value
                                    posY += dragAmount.y.toDp().value
                                }
                            },
                            onDragEnd = {
                                onUpdate(note.copy(content = draftText, xDp = posX, yDp = posY))
                            }
                        )
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        Icons.Rounded.StickyNote2,
                        contentDescription = null,
                        tint = Color(0xFF1E293B),
                        modifier = Modifier.size(14.dp)
                    )
                    palette.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(1.dp, Color.Black.copy(alpha = 0.35f), CircleShape)
                                .clickable { onUpdate(note.copy(colorHex = hex, content = draftText, xDp = posX, yDp = posY)) }
                        )
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(22.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Delete Note", tint = Color(0xFF1E293B), modifier = Modifier.size(14.dp))
                }
            }

            BasicTextField(
                value = draftText,
                onValueChange = {
                    draftText = it
                    onUpdate(note.copy(content = it, xDp = posX, yDp = posY))
                },
                textStyle = TextStyle(
                    color = Color(0xFF0F172A),
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                ),
                cursorBrush = SolidColor(Color(0xFF0F172A)),
                decorationBox = { inner ->
                    Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                        if (draftText.isEmpty()) {
                            Text(
                                text = "Type a quick note...",
                                color = Color(0xFF0F172A).copy(alpha = 0.45f),
                                fontSize = 13.sp
                            )
                        }
                        inner()
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
