package com.bansify.computer.ui.desktop

import android.app.AlarmManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.bansify.computer.data.local.StickyNoteEntity
import com.bansify.computer.model.SystemTelemetry
import com.bansify.computer.model.WorkspacePreset
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun DesktopWidgetsLayer(
    telemetry: SystemTelemetry,
    stickyNotes: List<StickyNoteEntity>,
    workspaceWidthDp: Dp,
    workspaceHeightDp: Dp,
    widgetScalePercent: Int,
    alarmTime: String,
    alarmLabel: String,
    alarmEnabled: Boolean,
    onSetAlarm: (String, String, Boolean) -> Unit,
    onToggleAlarm: () -> Unit,
    onClearAlarm: () -> Unit,
    onTriggerAlarm: (String, String) -> Unit,
    onAddStickyNote: () -> Unit,
    onUpdateStickyNote: (StickyNoteEntity) -> Unit,
    onDeleteStickyNote: (String) -> Unit,
    onApplyPreset: (WorkspacePreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var timeMain by remember { mutableStateOf("") }
    var timeSeconds by remember { mutableStateOf("") }
    var amPmText by remember { mutableStateOf("") }
    var dayText by remember { mutableStateOf("") }
    var fullDateText by remember { mutableStateOf("") }
    var greetingText by remember { mutableStateOf("Welcome") }
    var systemNextAlarmText by remember { mutableStateOf<String?>(null) }
    var lastFiredMinute by remember { mutableStateOf("") }
    var showAlarmDialog by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, alarmTime, alarmEnabled, alarmLabel) {
        val tfMain = SimpleDateFormat("hh:mm", Locale.getDefault())
        val tfSec = SimpleDateFormat("ss", Locale.getDefault())
        val tfAmPm = SimpleDateFormat("a", Locale.getDefault())
        val tf24 = SimpleDateFormat("HH:mm", Locale.US)
        val dfDay = SimpleDateFormat("EEEE", Locale.getDefault())
        val dfFull = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault())
        val alarmFmt = SimpleDateFormat("EEE, hh:mm a", Locale.getDefault())

        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var tickCount = 0
            while (true) {
                val now = Date()
                timeMain = tfMain.format(now)
                timeSeconds = tfSec.format(now)
                amPmText = tfAmPm.format(now).uppercase(Locale.getDefault())
                dayText = dfDay.format(now)
                fullDateText = dfFull.format(now)

                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                greetingText = when (hour) {
                    in 5..11 -> "Good Morning"
                    in 12..16 -> "Good Afternoon"
                    in 17..20 -> "Good Evening"
                    else -> "Good Night"
                }

                // Read Android system alarm every 30s instead of every 1s to cut Binder traffic
                if (tickCount % 30 == 0) {
                    val sysAlarm = runCatching {
                        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                        am?.nextAlarmClock?.triggerTime?.let { alarmFmt.format(Date(it)) }
                    }.getOrNull()
                    systemNextAlarmText = sysAlarm
                }
                tickCount++

                // Check built-in Bansify desktop alarm match
                if (alarmEnabled && alarmTime.isNotBlank()) {
                    val cur24 = tf24.format(now)
                    if (cur24 == alarmTime && lastFiredMinute != cur24) {
                        lastFiredMinute = cur24
                        onTriggerAlarm(alarmLabel, "$timeMain $amPmText")
                    }
                }

                delay(1000L)
            }
        }
    }

    val scaleFactor = (widgetScalePercent.coerceIn(80, 130)) / 100f
    val panelWidth = (264f * scaleFactor).dp.coerceIn(220.dp, 340.dp)

    Box(modifier = modifier.fillMaxSize()) {
        // Right-side Docked TV Clock, Detailed Telemetry & Auto-Arranged Sticky Notes Column
        if (workspaceWidthDp >= 520.dp) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 14.dp, end = 16.dp, bottom = 12.dp)
                    .width(panelWidth)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .testTag("desktop_widgets_panel"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Detailed Clock, Day, Date & Alarm Widget
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF212121).copy(alpha = 0.86f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = greetingText,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF323232)
                            ) {
                                Text(
                                    text = dayText.uppercase(Locale.getDefault()),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }

                        // Large Digital Time + Seconds + AM/PM
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = timeMain,
                                fontSize = (40f * scaleFactor.coerceIn(0.88f, 1.15f)).sp,
                                fontWeight = FontWeight.Light,
                                color = Color.White,
                                lineHeight = 42.sp
                            )
                            Column(
                                modifier = Modifier.padding(bottom = 5.dp),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = ":$timeSeconds",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                    color = Color(0xFFD0D0D0)
                                )
                                Text(
                                    text = amPmText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Text(
                            text = "$dayText, $fullDateText",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = Color(0xFFE0E0E0)
                        )

                        HorizontalDivider(
                            color = Color.White.copy(alpha = 0.10f),
                            modifier = Modifier.padding(vertical = 2.dp)
                        )

                        // Interactive Alarm Row (Bansify Alarm + System Alarm Status)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF2B2B2B))
                                .desktopHover(RoundedCornerShape(10.dp), Color.White.copy(alpha = 0.08f))
                                .clickable { showAlarmDialog = true }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .testTag("widget_alarm_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = when {
                                        alarmEnabled && alarmTime.isNotBlank() -> Icons.Rounded.AlarmOn
                                        alarmTime.isNotBlank() -> Icons.Rounded.AlarmOff
                                        else -> Icons.Rounded.Alarm
                                    },
                                    contentDescription = "Alarm",
                                    tint = if (alarmEnabled && alarmTime.isNotBlank()) MaterialTheme.colorScheme.primary
                                    else Color(0xFFB8B8B8),
                                    modifier = Modifier.size(16.dp)
                                )
                                Column {
                                    Text(
                                        text = when {
                                            alarmTime.isNotBlank() -> "$alarmTime • $alarmLabel"
                                            systemNextAlarmText != null -> "System: $systemNextAlarmText"
                                            else -> "Set Desktop Alarm"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when {
                                            alarmEnabled && alarmTime.isNotBlank() -> "Active • Click to edit"
                                            alarmTime.isNotBlank() -> "Paused • Click to edit"
                                            else -> "Click to set reminder time"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = Color(0xFFB8B8B8),
                                        maxLines = 1
                                    )
                                }
                            }
                            if (alarmTime.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (alarmEnabled) MaterialTheme.colorScheme.primary else Color(0xFF3D3D3D),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(onClick = onToggleAlarm)
                                ) {
                                    Text(
                                        text = if (alarmEnabled) "ON" else "OFF",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Detailed Live System Monitor & Quick Modes Widget (Crisp Pure White Text)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF212121).copy(alpha = 0.86f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "System & Quick Modes",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onAddStickyNote)
                                    .testTag("widget_add_sticky_note")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = "Add Sticky Note",
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Note",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        // RAM Usage Bar
                        val ramFrac = (telemetry.ramPercent / 100f).coerceIn(0f, 1f)
                        val ramUsedGb = telemetry.ramUsedMb / 1024f
                        val ramTotalGb = telemetry.ramTotalMb / 1024f
                        WidgetMetricBar(
                            icon = Icons.Rounded.Memory,
                            label = "RAM ${telemetry.ramPercent}%",
                            detail = String.format(Locale.US, "%.1f / %.1f GB", ramUsedGb, ramTotalGb),
                            progress = ramFrac,
                            barColor = if (telemetry.ramPercent >= 80) Color(0xFFF59E0B) else MaterialTheme.colorScheme.primary
                        )

                        // Storage Bar
                        val storageFreeGb = (telemetry.storageTotalGb - telemetry.storageUsedGb).coerceAtLeast(0f)
                        val storageFrac = if (telemetry.storageTotalGb > 0f) {
                            (telemetry.storageUsedGb / telemetry.storageTotalGb).coerceIn(0f, 1f)
                        } else 0f
                        WidgetMetricBar(
                            icon = Icons.Rounded.Storage,
                            label = String.format(Locale.US, "Free %.0f GB", storageFreeGb),
                            detail = String.format(Locale.US, "Total %.0f GB", telemetry.storageTotalGb),
                            progress = storageFrac,
                            barColor = Color(0xFF10B981)
                        )

                        // Network + Volume Status Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WidgetStatusChip(
                                icon = if (telemetry.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                                text = telemetry.networkLabel,
                                modifier = Modifier.weight(1f)
                            )
                            WidgetStatusChip(
                                icon = Icons.Rounded.VolumeUp,
                                text = "Vol ${telemetry.volumePercent}%",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // 1-Click Workspace Presets (Pure White Text on Charcoal Pills)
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

                // 3. Auto-Arranged Sticky Notes Directly Below the Clock & System Widgets
                if (stickyNotes.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sticky Notes (${stickyNotes.size})",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "Auto-Arranged",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color(0xFFB8B8B8)
                        )
                    }

                    stickyNotes.forEach { note ->
                        DockedStickyNoteCard(
                            note = note,
                            onUpdate = onUpdateStickyNote,
                            onDelete = { onDeleteStickyNote(note.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAlarmDialog) {
        DesktopAlarmDialog(
            initialTime = alarmTime.ifBlank { "07:00" },
            initialLabel = alarmLabel.ifBlank { "Study / Reminder" },
            initialEnabled = if (alarmTime.isBlank()) true else alarmEnabled,
            onSave = { time, label, enabled ->
                onSetAlarm(time, label, enabled)
                showAlarmDialog = false
            },
            onClear = {
                onClearAlarm()
                showAlarmDialog = false
            },
            onDismiss = { showAlarmDialog = false }
        )
    }
}

@Composable
private fun WidgetMetricBar(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    detail: String,
    progress: Float,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(icon, contentDescription = null, tint = barColor, modifier = Modifier.size(13.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = Color(0xFFB8B8B8)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF343434))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0.03f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(barColor)
            )
        }
    }
}

@Composable
private fun WidgetStatusChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF2B2B2B))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PresetPill(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF323232),
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(8.dp))
            .desktopHover(RoundedCornerShape(8.dp), Color.White.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White
            )
        }
    }
}

@Composable
private fun DockedStickyNoteCard(
    note: StickyNoteEntity,
    onUpdate: (StickyNoteEntity) -> Unit,
    onDelete: () -> Unit
) {
    var draftText by remember(note.id) { mutableStateOf(note.content) }
    val noteBg = Color(note.colorHex)
    val palette = listOf(0xFFFDE047L, 0xFF67E8F9L, 0xFFFDA4AFL, 0xFF86EFACL)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = noteBg.copy(alpha = 0.95f),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 128.dp, max = 168.dp)
            .shadow(10.dp, RoundedCornerShape(12.dp))
            .testTag("sticky_note_${note.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Color Picker & Delete Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.10f))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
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
                                .clickable { onUpdate(note.copy(colorHex = hex, content = draftText)) }
                        )
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(22.dp)) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Delete Note",
                        tint = Color(0xFF1E293B),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            BasicTextField(
                value = draftText,
                onValueChange = {
                    draftText = it
                    onUpdate(note.copy(content = it))
                },
                textStyle = TextStyle(
                    color = Color(0xFF0F172A),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium
                ),
                cursorBrush = SolidColor(Color(0xFF0F172A)),
                decorationBox = { inner ->
                    Box(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                        if (draftText.isEmpty()) {
                            Text(
                                text = "Type a quick note...",
                                color = Color(0xFF0F172A).copy(alpha = 0.48f),
                                fontSize = 13.sp
                            )
                        }
                        inner()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 96.dp)
            )
        }
    }
}

@Composable
private fun DesktopAlarmDialog(
    initialTime: String,
    initialLabel: String,
    initialEnabled: Boolean,
    onSave: (String, String, Boolean) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val parts = initialTime.split(":")
    var hour by remember { mutableStateOf(parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 7) }
    var minute by remember { mutableStateOf(parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0) }
    var label by remember { mutableStateOf(initialLabel) }
    var enabled by remember { mutableStateOf(initialEnabled) }

    val formattedTime = String.format(Locale.US, "%02d:%02d", hour, minute)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF292929),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Text("Desktop Clock Alarm", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        TextButton(onClick = { hour = (hour + 1) % 24 }) { Text("+", color = Color.White, fontSize = 18.sp) }
                        Text(String.format(Locale.US, "%02d", hour), fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        TextButton(onClick = { hour = (hour + 23) % 24 }) { Text("−", color = Color.White, fontSize = 18.sp) }
                    }
                    Text(":", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 8.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        TextButton(onClick = { minute = (minute + 5) % 60 }) { Text("+", color = Color.White, fontSize = 18.sp) }
                        Text(String.format(Locale.US, "%02d", minute), fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        TextButton(onClick = { minute = (minute + 55) % 60 }) { Text("−", color = Color.White, fontSize = 18.sp) }
                    }
                }

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Alarm Label", color = Color(0xFFB8B8B8)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = Color(0xFF525252)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Alarm Active ($formattedTime)", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(formattedTime, label, enabled) }) {
                Text("Save Alarm", color = Color.White)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onClear) { Text("Clear", color = Color(0xFFEF4444)) }
                TextButton(onClick = onDismiss) { Text("Cancel", color = Color(0xFFD0D0D0)) }
            }
        }
    )
}
