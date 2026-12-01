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
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.bansify.computer.data.local.DeletedStickyNoteEntity
import com.bansify.computer.data.local.ScheduleTableRowEntity
import com.bansify.computer.data.local.StickyNoteEntity
import com.bansify.computer.data.local.TodoItemEntity
import com.bansify.computer.model.DesktopSettings
import com.bansify.computer.model.SystemTelemetry
import com.bansify.computer.viewmodel.DesktopViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun DesktopWidgetsLayer(
    telemetry: SystemTelemetry,
    stickyNotes: List<StickyNoteEntity>,
    deletedStickyNotes: List<DeletedStickyNoteEntity>,
    scheduleRows: List<ScheduleTableRowEntity>,
    todoItems: List<TodoItemEntity>,
    settings: DesktopSettings,
    workspaceWidthDp: Dp,
    workspaceHeightDp: Dp,
    onSetAlarm: (String, String, Boolean) -> Unit,
    onToggleAlarm: () -> Unit,
    onClearAlarm: () -> Unit,
    onTestAlarm: (String) -> Unit,
    onAddStickyNote: () -> Unit,
    onUpdateStickyNote: (StickyNoteEntity) -> Unit,
    onDeleteStickyNote: (String) -> Unit,
    onRestoreDeletedStickyNote: (DeletedStickyNoteEntity) -> Unit,
    onPermanentlyDeleteTrashedNote: (String) -> Unit,
    onClearDeletedStickyNotes: () -> Unit,
    onAddScheduleRow: (String, String, Long) -> Unit,
    onUpdateScheduleRow: (ScheduleTableRowEntity) -> Unit,
    onDeleteScheduleRow: (String) -> Unit,
    onClearScheduleRows: () -> Unit,
    onUpdateTableMeta: (String, String, String) -> Unit,
    onSetTableWidthDp: (Int) -> Unit,
    onSetTableHeightDp: (Int) -> Unit,
    onSetTableCol1WeightPercent: (Int) -> Unit,
    onToggleShowTable: () -> Unit,
    onAddTodoItem: (String) -> Unit,
    onToggleTodoItem: (String, Boolean) -> Unit,
    onDeleteTodoItem: (String) -> Unit,
    onClearCompletedTodos: () -> Unit,
    onToggleShowTodo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val alarmTime = settings.desktopAlarmTime
    val alarmLabel = settings.desktopAlarmLabel
    val alarmEnabled = settings.desktopAlarmEnabled

    var timeMain by remember { mutableStateOf("") }
    var timeSeconds by remember { mutableStateOf("") }
    var amPmText by remember { mutableStateOf("") }
    var dayText by remember { mutableStateOf("") }
    var fullDateText by remember { mutableStateOf("") }
    var greetingText by remember { mutableStateOf("Welcome") }
    var systemNextAlarmText by remember { mutableStateOf<String?>(null) }
    var alarmCountdownText by remember { mutableStateOf<String?>(null) }
    var showAlarmDialog by remember { mutableStateOf(false) }
    var showTrashDialog by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, alarmTime, alarmEnabled) {
        val tfMain = SimpleDateFormat("hh:mm", Locale.getDefault())
        val tfSec = SimpleDateFormat("ss", Locale.getDefault())
        val tfAmPm = SimpleDateFormat("a", Locale.getDefault())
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

                val calNow = Calendar.getInstance()
                val hour = calNow.get(Calendar.HOUR_OF_DAY)
                greetingText = when (hour) {
                    in 5..11 -> "Good Morning"
                    in 12..16 -> "Good Afternoon"
                    in 17..20 -> "Good Evening"
                    else -> "Good Night"
                }

                // Compute live countdown for active Bansify Desktop Alarm
                alarmCountdownText = if (alarmEnabled && alarmTime.isNotBlank()) {
                    computeAlarmCountdown(calNow, alarmTime)
                } else null

                // Read Android system alarm every 30s instead of every 1s to cut Binder traffic
                if (tickCount % 30 == 0) {
                    val sysAlarm = runCatching {
                        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                        am?.nextAlarmClock?.triggerTime?.let { alarmFmt.format(Date(it)) }
                    }.getOrNull()
                    systemNextAlarmText = sysAlarm
                }
                tickCount++
                delay(1000L)
            }
        }
    }

    val scaleFactor = (settings.widgetScalePercent.coerceIn(80, 130)) / 100f
    val rightPanelWidth = (272f * scaleFactor).dp.coerceIn(228.dp, 350.dp)
    val leftStudyColumnWidth = settings.desktopTableWidthDp.dp.coerceIn(220.dp, 520.dp)
    val hasStudyWidgetsVisible = settings.showDesktopTable || settings.showDesktopTodo
    val showSideBySideStudyColumn = workspaceWidthDp >= 780.dp && hasStudyWidgetsVisible

    Box(modifier = modifier.fillMaxSize()) {
        if (workspaceWidthDp >= 520.dp) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 14.dp, end = 16.dp, bottom = 12.dp)
                    .fillMaxHeight(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                // SECOND COLUMN (IMMEDIATELY LEFT OF CLOCK COLUMN): Customizable Exam/Schedule Table & To-Do List
                if (showSideBySideStudyColumn) {
                    Column(
                        modifier = Modifier
                            .width(leftStudyColumnWidth)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .testTag("desktop_study_widgets_column"),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (settings.showDesktopTable) {
                            StudyScheduleTableCard(
                                rows = scheduleRows,
                                settings = settings,
                                onAddRow = onAddScheduleRow,
                                onUpdateRow = onUpdateScheduleRow,
                                onDeleteRow = onDeleteScheduleRow,
                                onClearRows = onClearScheduleRows,
                                onUpdateTableMeta = onUpdateTableMeta,
                                onSetTableWidthDp = onSetTableWidthDp,
                                onSetTableHeightDp = onSetTableHeightDp,
                                onSetTableCol1WeightPercent = onSetTableCol1WeightPercent,
                                onHideTable = onToggleShowTable
                            )
                        }
                        if (settings.showDesktopTodo) {
                            DesktopTodoListCard(
                                items = todoItems,
                                maxHeightDp = settings.desktopTodoHeightDp,
                                onAddTodo = onAddTodoItem,
                                onToggleTodo = onToggleTodoItem,
                                onDeleteTodo = onDeleteTodoItem,
                                onClearCompleted = onClearCompletedTodos,
                                onHideTodo = onToggleShowTodo
                            )
                        }
                    }
                }

                // RIGHT-MOST COLUMN: Detailed Clock/Alarm, System/Quick Tools & Auto-Arranged Sticky Notes
                Column(
                    modifier = Modifier
                        .width(rightPanelWidth)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .testTag("desktop_widgets_panel"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Detailed Clock, Prominent Seconds, Day, Date & Working Alarm Widget
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF212121).copy(alpha = 0.88f),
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

                            // Large Digital Time + Prominent Ticking Seconds (slightly smaller than hh:mm) + AM/PM
                            val mainFontSize = (38f * scaleFactor.coerceIn(0.86f, 1.15f)).sp
                            val secondsFontSize = (30f * scaleFactor.coerceIn(0.86f, 1.15f)).sp
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = timeMain,
                                    fontSize = mainFontSize,
                                    fontWeight = FontWeight.Light,
                                    color = Color.White,
                                    lineHeight = (40f * scaleFactor.coerceIn(0.86f, 1.15f)).sp,
                                    maxLines = 1
                                )
                                Text(
                                    text = ":$timeSeconds",
                                    fontSize = secondsFontSize,
                                    fontWeight = FontWeight.Light,
                                    color = Color(0xFFD8D8D8),
                                    lineHeight = (34f * scaleFactor.coerceIn(0.86f, 1.15f)).sp,
                                    maxLines = 1,
                                    modifier = Modifier.padding(bottom = 2.dp).testTag("clock_seconds_text")
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = amPmText,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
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

                            // Interactive Working Desktop Alarm Row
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
                                                alarmTime.isNotBlank() -> "${format12Hour(alarmTime)} • $alarmLabel"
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
                                                alarmEnabled && alarmTime.isNotBlank() ->
                                                    alarmCountdownText?.let { "Rings in $it • Tap to edit" } ?: "Active • Tap to edit"
                                                alarmTime.isNotBlank() -> "Paused • Tap to edit"
                                                else -> "Tap to set working alarm"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = if (alarmEnabled && alarmTime.isNotBlank()) Color(0xFF34D399) else Color(0xFFB8B8B8),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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
                                            .testTag("widget_alarm_toggle")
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

                            // Two Quick Action Buttons Directly Under Clock/Alarm: Exam Table & To-Do List
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                QuickActionPill(
                                    icon = Icons.Rounded.TableChart,
                                    label = "Table (${scheduleRows.size})",
                                    active = settings.showDesktopTable,
                                    onClick = onToggleShowTable,
                                    modifier = Modifier.weight(1f).testTag("clock_toggle_table_btn")
                                )
                                QuickActionPill(
                                    icon = Icons.Rounded.Checklist,
                                    label = "To-Do (${todoItems.count { !it.isDone }})",
                                    active = settings.showDesktopTodo,
                                    onClick = onToggleShowTodo,
                                    modifier = Modifier.weight(1f).testTag("clock_toggle_todo_btn")
                                )
                            }
                        }
                    }

                    // 2. System Monitor & Sticky Note Controls (Replaced Work / Cinema / 4-Grid with Note & Trash Controls)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF212121).copy(alpha = 0.88f),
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
                                    text = "System & Notes Tools",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White
                                )
                                Text(
                                    text = "${stickyNotes.size}/${DesktopViewModel.MAX_STICKY_NOTES} notes",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = Color(0xFFB8B8B8)
                                )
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

                            // Sticky Notes Actions Row (Add Note + Restore Deleted Trash)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                QuickActionPill(
                                    icon = Icons.Rounded.Add,
                                    label = "New Note",
                                    active = stickyNotes.size < DesktopViewModel.MAX_STICKY_NOTES,
                                    onClick = onAddStickyNote,
                                    modifier = Modifier.weight(1f).testTag("widget_add_sticky_note")
                                )
                                QuickActionPill(
                                    icon = Icons.Rounded.RestoreFromTrash,
                                    label = "Trash (${deletedStickyNotes.size})",
                                    active = deletedStickyNotes.isNotEmpty(),
                                    activeColor = Color(0xFF475569),
                                    onClick = { showTrashDialog = true },
                                    modifier = Modifier.weight(1f).testTag("widget_open_notes_trash")
                                )
                            }
                        }
                    }

                    // Fallback on narrower screens (< 780dp): stack Table & To-Do cleanly inside right column
                    if (!showSideBySideStudyColumn && hasStudyWidgetsVisible) {
                        if (settings.showDesktopTable) {
                            StudyScheduleTableCard(
                                rows = scheduleRows,
                                settings = settings,
                                onAddRow = onAddScheduleRow,
                                onUpdateRow = onUpdateScheduleRow,
                                onDeleteRow = onDeleteScheduleRow,
                                onClearRows = onClearScheduleRows,
                                onUpdateTableMeta = onUpdateTableMeta,
                                onSetTableWidthDp = onSetTableWidthDp,
                                onSetTableHeightDp = onSetTableHeightDp,
                                onSetTableCol1WeightPercent = onSetTableCol1WeightPercent,
                                onHideTable = onToggleShowTable
                            )
                        }
                        if (settings.showDesktopTodo) {
                            DesktopTodoListCard(
                                items = todoItems,
                                maxHeightDp = settings.desktopTodoHeightDp,
                                onAddTodo = onAddTodoItem,
                                onToggleTodo = onToggleTodoItem,
                                onDeleteTodo = onDeleteTodoItem,
                                onClearCompleted = onClearCompletedTodos,
                                onHideTodo = onToggleShowTodo
                            )
                        }
                    }

                    // 3. Auto-Arranged Sticky Notes Directly Below the Clock & System Widgets (Max 10, 10 Colors)
                    if (stickyNotes.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sticky Notes (${stickyNotes.size}/${DesktopViewModel.MAX_STICKY_NOTES})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            if (deletedStickyNotes.isNotEmpty()) {
                                Text(
                                    text = "Restore (${deletedStickyNotes.size})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable { showTrashDialog = true }
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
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
            onTestRing = { label ->
                showAlarmDialog = false
                onTestAlarm(label)
            },
            onClear = {
                onClearAlarm()
                showAlarmDialog = false
            },
            onDismiss = { showAlarmDialog = false }
        )
    }

    if (showTrashDialog) {
        DeletedStickyNotesDialog(
            deletedNotes = deletedStickyNotes,
            activeNoteCount = stickyNotes.size,
            maxActiveNotes = DesktopViewModel.MAX_STICKY_NOTES,
            onRestore = onRestoreDeletedStickyNote,
            onDeleteForever = onPermanentlyDeleteTrashedNote,
            onClearTrash = onClearDeletedStickyNotes,
            onDismiss = { showTrashDialog = false }
        )
    }
}

private fun format12Hour(time24: String): String {
    val parts = time24.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: return time24
    val m = parts.getOrNull(1)?.toIntOrNull() ?: return time24
    val amPm = if (h < 12) "AM" else "PM"
    val h12 = when {
        h == 0 -> 12
        h > 12 -> h - 12
        else -> h
    }
    return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
}

private fun computeAlarmCountdown(now: Calendar, alarmTime24: String): String? {
    val parts = alarmTime24.split(":")
    val targetH = parts.getOrNull(0)?.toIntOrNull() ?: return null
    val targetM = parts.getOrNull(1)?.toIntOrNull() ?: return null
    val nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
    val targetMin = targetH * 60 + targetM
    var diff = targetMin - nowMin
    if (diff <= 0) diff += 24 * 60
    val hrs = diff / 60
    val mins = diff % 60
    return when {
        hrs > 0 && mins > 0 -> "${hrs}h ${mins}m"
        hrs > 0 -> "${hrs}h"
        else -> "${mins}m"
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.primary
) {
    val bgColor = if (active) activeColor else Color(0xFF323232)
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, Color.White.copy(alpha = if (active) 0.22f else 0.10f), RoundedCornerShape(8.dp))
            .desktopHover(RoundedCornerShape(8.dp), Color.White.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WidgetMetricBar(
    icon: ImageVector,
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
    icon: ImageVector,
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
private fun DockedStickyNoteCard(
    note: StickyNoteEntity,
    onUpdate: (StickyNoteEntity) -> Unit,
    onDelete: () -> Unit
) {
    var draftText by remember(note.id) { mutableStateOf(note.content) }
    var showPalette by remember(note.id) { mutableStateOf(false) }

    val noteBg = Color(note.colorHex)
    val isDarkBg = noteBg.luminance() < 0.36f
    val inkColor = if (isDarkBg) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val mutedInk = if (isDarkBg) Color(0xFFCBD5E1) else Color(0xFF334155)
    val headerBg = if (isDarkBg) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)

    val palette = DesktopViewModel.STICKY_NOTE_DEFAULT_PALETTE

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = noteBg.copy(alpha = 0.96f),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 124.dp, max = 186.dp)
            .shadow(10.dp, RoundedCornerShape(12.dp))
            .border(
                width = 1.dp,
                color = if (isDarkBg) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.10f),
                shape = RoundedCornerShape(12.dp)
            )
            .testTag("sticky_note_${note.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Color Picker & Delete Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.clickable { showPalette = !showPalette }
                ) {
                    Icon(
                        Icons.Rounded.StickyNote2,
                        contentDescription = "Choose Note Color",
                        tint = inkColor,
                        modifier = Modifier.size(14.dp)
                    )
                    // Show compact preview of first 5 colors, tap to expand all 10
                    palette.take(5).forEach { hex ->
                        ColorDotSwatch(
                            hex = hex,
                            selected = note.colorHex == hex,
                            onDark = isDarkBg,
                            onClick = { onUpdate(note.copy(colorHex = hex, content = draftText)) }
                        )
                    }
                    Text(
                        text = if (showPalette) "▲" else "+5",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = mutedInk,
                        modifier = Modifier.padding(horizontal = 3.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(22.dp)) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Delete Note",
                        tint = inkColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            // Expanded second row of 5 more curated light & dark colors (10 total)
            if (showPalette) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerBg)
                        .padding(start = 10.dp, end = 10.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    palette.drop(5).forEach { hex ->
                        ColorDotSwatch(
                            hex = hex,
                            selected = note.colorHex == hex,
                            onDark = isDarkBg,
                            onClick = {
                                onUpdate(note.copy(colorHex = hex, content = draftText))
                                showPalette = false
                            }
                        )
                    }
                }
            }

            BasicTextField(
                value = draftText,
                onValueChange = {
                    draftText = it
                    onUpdate(note.copy(content = it))
                },
                textStyle = TextStyle(
                    color = inkColor,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Medium
                ),
                cursorBrush = SolidColor(inkColor),
                decorationBox = { inner ->
                    Box(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                        if (draftText.isEmpty()) {
                            Text(
                                text = "Type a quick note...",
                                color = mutedInk.copy(alpha = 0.72f),
                                fontSize = 13.sp
                            )
                        }
                        inner()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 90.dp)
            )
        }
    }
}

@Composable
private fun ColorDotSwatch(
    hex: Long,
    selected: Boolean,
    onDark: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(if (selected) 15.dp else 13.dp)
            .clip(CircleShape)
            .background(Color(hex))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) {
                    if (onDark) Color.White else Color(0xFF0F172A)
                } else {
                    if (onDark) Color.White.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.35f)
                },
                shape = CircleShape
            )
            .clickable(onClick = onClick)
    )
}

@Composable
private fun DesktopAlarmDialog(
    initialTime: String,
    initialLabel: String,
    initialEnabled: Boolean,
    onSave: (String, String, Boolean) -> Unit,
    onTestRing: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val parts = initialTime.split(":")
    var hour by remember { mutableIntStateOf(parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 7) }
    var minute by remember { mutableIntStateOf(parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0) }
    var label by remember { mutableStateOf(initialLabel) }
    var enabled by remember { mutableStateOf(initialEnabled) }

    val formattedTime24 = String.format(Locale.US, "%02d:%02d", hour, minute)
    val formattedTime12 = format12Hour(formattedTime24)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF292929),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Desktop Clock Alarm",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
                Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)) {
                    Text(
                        text = formattedTime12,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Hour Picker (-1 / +1)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        TextButton(onClick = { hour = (hour + 1) % 24 }) {
                            Text("+1 hr", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Text(
                            String.format(Locale.US, "%02d", hour),
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        TextButton(onClick = { hour = (hour + 23) % 24 }) {
                            Text("−1 hr", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Text(
                        ":",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )

                    // Exact 1-Minute & 5-Minute Stepper
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            TextButton(onClick = { minute = (minute + 1) % 60 }) {
                                Text("+1", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            TextButton(onClick = { minute = (minute + 5) % 60 }) {
                                Text("+5", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Text(
                            String.format(Locale.US, "%02d", minute),
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            TextButton(onClick = { minute = (minute + 59) % 60 }) {
                                Text("−1", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            TextButton(onClick = { minute = (minute + 55) % 60 }) {
                                Text("−5", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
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
                    Text("Alarm Active ($formattedTime12)", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }

                OutlinedButton(
                    onClick = { onTestRing(label.ifBlank { "Study / Reminder" }) },
                    modifier = Modifier.fillMaxWidth().testTag("alarm_test_ring_button")
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Test Ring Now", color = Color.White)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(formattedTime24, label, enabled) }) {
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
