package com.bansify.computer.ui.desktop

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bansify.computer.data.local.DeletedStickyNoteEntity
import com.bansify.computer.data.local.ScheduleTableRowEntity
import com.bansify.computer.data.local.TodoItemEntity
import com.bansify.computer.model.DesktopSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val SCHEDULE_TAG_COLORS = listOf(
    0xFF3898FFL, // Blue
    0xFF10B981L, // Emerald
    0xFFF59E0BL, // Amber
    0xFFEF4444L, // Crimson
    0xFFA855F7L, // Purple
    0xFFEC4899L  // Pink
)

@Composable
fun StudyScheduleTableCard(
    rows: List<ScheduleTableRowEntity>,
    settings: DesktopSettings,
    onAddRow: (col1: String, col2: String, tagColorHex: Long) -> Unit,
    onUpdateRow: (ScheduleTableRowEntity) -> Unit,
    onDeleteRow: (String) -> Unit,
    onClearRows: () -> Unit,
    onUpdateTableMeta: (title: String, col1Header: String, col2Header: String) -> Unit,
    onSetTableWidthDp: (Int) -> Unit,
    onSetTableHeightDp: (Int) -> Unit,
    onSetTableCol1WeightPercent: (Int) -> Unit,
    onHideTable: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingRow by remember { mutableStateOf<ScheduleTableRowEntity?>(null) }
    var showAddRowDialog by remember { mutableStateOf(false) }
    var showCustomizeDialog by remember { mutableStateOf(false) }

    val col1Weight = (settings.desktopTableCol1WeightPercent.coerceIn(25, 55)) / 100f
    val col2Weight = (1f - col1Weight).coerceAtLeast(0.40f)
    val maxBodyHeight = (settings.desktopTableHeightDp.coerceIn(140, 460) - 74).coerceAtLeast(80).dp

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF212121).copy(alpha = 0.88f),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
            .testTag("desktop_schedule_table_card")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Card Title Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TableChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = settings.desktopTableTitle.ifBlank { "Exam Schedule" },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .clickable { showAddRowDialog = true }
                            .testTag("schedule_table_add_row")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add Row", tint = Color.White, modifier = Modifier.size(13.dp))
                            Text("Add", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
                        }
                    }
                    IconButton(
                        onClick = { showCustomizeDialog = true },
                        modifier = Modifier.size(26.dp).testTag("schedule_table_customize")
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Customize Table", tint = Color(0xFFD4D4D4), modifier = Modifier.size(15.dp))
                    }
                    IconButton(
                        onClick = onHideTable,
                        modifier = Modifier.size(24.dp).testTag("schedule_table_hide")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Hide Table", tint = Color(0xFFA8A8A8), modifier = Modifier.size(14.dp))
                    }
                }
            }

            // Column Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF2D2D2D))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = settings.desktopTableCol1Header.ifBlank { "Date" },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(col1Weight)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = settings.desktopTableCol2Header.ifBlank { "Exam / Subject" },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(col2Weight)
                )
                Spacer(modifier = Modifier.width(22.dp))
            }

            // Rows Body (scrollable up to user-customized height)
            if (rows.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 68.dp, max = maxBodyHeight)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF282828).copy(alpha = 0.7f))
                        .clickable { showAddRowDialog = true }
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No entries yet — click + Add to log dates & exams",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB8B8B8)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxBodyHeight)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color(0xFF2A2A2A))
                                .desktopHover(RoundedCornerShape(9.dp), Color.White.copy(alpha = 0.08f))
                                .clickable { editingRow = row }
                                .padding(horizontal = 9.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(col1Weight),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Color(row.tagColorHex))
                                )
                                Text(
                                    text = row.col1Text,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFFE5E5E5),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = row.col2Text,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(col2Weight)
                            )
                            IconButton(
                                onClick = { onDeleteRow(row.id) },
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete Row",
                                    tint = Color(0xFFA3A3A3),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddRowDialog || editingRow != null) {
        ScheduleRowEditorDialog(
            existing = editingRow,
            col1Label = settings.desktopTableCol1Header.ifBlank { "Date" },
            col2Label = settings.desktopTableCol2Header.ifBlank { "Exam / Subject" },
            onSave = { c1, c2, colorHex ->
                val cur = editingRow
                if (cur != null) {
                    onUpdateRow(cur.copy(col1Text = c1, col2Text = c2, tagColorHex = colorHex))
                } else {
                    onAddRow(c1, c2, colorHex)
                }
                showAddRowDialog = false
                editingRow = null
            },
            onDismiss = {
                showAddRowDialog = false
                editingRow = null
            }
        )
    }

    if (showCustomizeDialog) {
        TableCustomizeDialog(
            settings = settings,
            rowCount = rows.size,
            onSaveMeta = onUpdateTableMeta,
            onSetWidthDp = onSetTableWidthDp,
            onSetHeightDp = onSetTableHeightDp,
            onSetCol1Weight = onSetTableCol1WeightPercent,
            onClearAllRows = onClearRows,
            onDismiss = { showCustomizeDialog = false }
        )
    }
}

@Composable
private fun ScheduleRowEditorDialog(
    existing: ScheduleTableRowEntity?,
    col1Label: String,
    col2Label: String,
    onSave: (String, String, Long) -> Unit,
    onDismiss: () -> Unit
) {
    var col1 by remember(existing) { mutableStateOf(existing?.col1Text ?: "") }
    var col2 by remember(existing) { mutableStateOf(existing?.col2Text ?: "") }
    var selectedColor by remember(existing) { mutableLongStateOf(existing?.tagColorHex ?: SCHEDULE_TAG_COLORS.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF282828),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = if (existing == null) Icons.Rounded.Add else Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (existing == null) "Add Table Entry" else "Edit Table Entry",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = col1,
                    onValueChange = { col1 = it },
                    label = { Text(col1Label, color = Color(0xFFB8B8B8)) },
                    placeholder = { Text("e.g. 14 Mar", color = Color(0xFF888888)) },
                    singleLine = true,
                    colors = darkFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("schedule_row_col1_input")
                )
                OutlinedTextField(
                    value = col2,
                    onValueChange = { col2 = it },
                    label = { Text(col2Label, color = Color(0xFFB8B8B8)) },
                    placeholder = { Text("e.g. Physics Final Exam", color = Color(0xFF888888)) },
                    singleLine = true,
                    colors = darkFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("schedule_row_col2_input")
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Tag Color", style = MaterialTheme.typography.labelSmall, color = Color(0xFFD0D0D0))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SCHEDULE_TAG_COLORS.forEach { hex ->
                            val isSelected = selectedColor == hex
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.25f),
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColor = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(col1.trim(), col2.trim(), selectedColor) },
                enabled = col1.isNotBlank() || col2.isNotBlank(),
                modifier = Modifier.testTag("schedule_row_save_btn")
            ) {
                Text(if (existing == null) "Add Entry" else "Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = Color(0xFFD0D0D0)) }
        }
    )
}

@Composable
private fun TableCustomizeDialog(
    settings: DesktopSettings,
    rowCount: Int,
    onSaveMeta: (String, String, String) -> Unit,
    onSetWidthDp: (Int) -> Unit,
    onSetHeightDp: (Int) -> Unit,
    onSetCol1Weight: (Int) -> Unit,
    onClearAllRows: () -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(settings.desktopTableTitle) { mutableStateOf(settings.desktopTableTitle) }
    var col1Header by remember(settings.desktopTableCol1Header) { mutableStateOf(settings.desktopTableCol1Header) }
    var col2Header by remember(settings.desktopTableCol2Header) { mutableStateOf(settings.desktopTableCol2Header) }
    var widthDp by remember(settings.desktopTableWidthDp) { mutableIntStateOf(settings.desktopTableWidthDp) }
    var heightDp by remember(settings.desktopTableHeightDp) { mutableIntStateOf(settings.desktopTableHeightDp) }
    var col1Pct by remember(settings.desktopTableCol1WeightPercent) { mutableIntStateOf(settings.desktopTableCol1WeightPercent) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF282828),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Text("Customize Table Widget", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Table Title", color = Color(0xFFB8B8B8)) },
                    singleLine = true,
                    colors = darkFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = col1Header,
                        onValueChange = { col1Header = it },
                        label = { Text("Left Column", color = Color(0xFFB8B8B8)) },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = col2Header,
                        onValueChange = { col2Header = it },
                        label = { Text("Right Column", color = Color(0xFFB8B8B8)) },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Width Slider
                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Table & Column Width", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        Text("${widthDp} dp", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = widthDp.toFloat(),
                        onValueChange = {
                            val snapped = (it / 10f).roundToInt() * 10
                            widthDp = snapped
                            onSetWidthDp(snapped)
                        },
                        valueRange = 220f..520f
                    )
                }

                // Height Slider
                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Table Max Height (Length)", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        Text("${heightDp} dp", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = heightDp.toFloat(),
                        onValueChange = {
                            val snapped = (it / 10f).roundToInt() * 10
                            heightDp = snapped
                            onSetHeightDp(snapped)
                        },
                        valueRange = 140f..460f
                    )
                }

                // Left Column Split Slider
                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Left Column Width Split", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        Text("${col1Pct}% / ${100 - col1Pct}%", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = col1Pct.toFloat(),
                        onValueChange = {
                            val snapped = (it / 5f).roundToInt() * 5
                            col1Pct = snapped
                            onSetCol1Weight(snapped)
                        },
                        valueRange = 25f..55f
                    )
                }

                if (rowCount > 0) {
                    TextButton(onClick = { onClearAllRows(); onDismiss() }) {
                        Text("Clear All $rowCount Entries", color = Color(0xFFEF4444))
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSaveMeta(title, col1Header, col2Header)
                onDismiss()
            }) {
                Text("Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = Color(0xFFD0D0D0)) }
        }
    )
}

@Composable
fun DesktopTodoListCard(
    items: List<TodoItemEntity>,
    maxHeightDp: Int,
    onAddTodo: (String) -> Unit,
    onToggleTodo: (String, Boolean) -> Unit,
    onDeleteTodo: (String) -> Unit,
    onClearCompleted: () -> Unit,
    onHideTodo: () -> Unit,
    modifier: Modifier = Modifier
) {
    var draftText by remember { mutableStateOf("") }
    val doneCount = remember(items) { items.count { it.isDone } }
    val listMaxHeight = (maxHeightDp.coerceIn(140, 420) - 82).coerceAtLeast(72).dp

    fun submitDraft() {
        val clean = draftText.trim()
        if (clean.isNotEmpty()) {
            onAddTodo(clean)
            draftText = ""
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF212121).copy(alpha = 0.88f),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
            .testTag("desktop_todo_list_card")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Checklist,
                        contentDescription = null,
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "To-Do List",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                    if (items.isNotEmpty()) {
                        Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFF323232)) {
                            Text(
                                text = "$doneCount/${items.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = Color(0xFF10B981),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (doneCount > 0) {
                        Text(
                            text = "Clear Done",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                            color = Color(0xFFF59E0B),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onClearCompleted)
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                .testTag("todo_clear_done")
                        )
                    }
                    IconButton(onClick = onHideTodo, modifier = Modifier.size(24.dp).testTag("todo_hide")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Hide To-Do", tint = Color(0xFFA8A8A8), modifier = Modifier.size(14.dp))
                    }
                }
            }

            // Inline Quick-Add Input Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFF2C2C2C))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(9.dp))
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BasicTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitDraft() }),
                    decorationBox = { inner ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (draftText.isEmpty()) {
                                Text(
                                    text = "Add a task & press Enter...",
                                    color = Color(0xFF9A9A9A),
                                    fontSize = 12.sp
                                )
                            }
                            inner()
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("todo_quick_input")
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (draftText.isNotBlank()) Color(0xFF10B981) else Color(0xFF3A3A3A),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { submitDraft() }
                        .testTag("todo_add_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add Task",
                        tint = Color.White,
                        modifier = Modifier.padding(4.dp).size(14.dp)
                    )
                }
            }

            // Task Items List
            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "All clear! Add study tasks or daily goals above.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFA8A8A8)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = listMaxHeight)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    items.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color(0xFF2A2A2A).copy(alpha = if (item.isDone) 0.65f else 1f))
                                .clickable { onToggleTodo(item.id, !item.isDone) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (item.isDone) Color(0xFF10B981) else Color.Transparent)
                                    .border(
                                        width = 1.5.dp,
                                        color = if (item.isDone) Color(0xFF10B981) else Color(0xFF8E8E8E),
                                        shape = RoundedCornerShape(5.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (item.isDone) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                }
                            }
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (item.isDone) Color(0xFF9A9A9A) else Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onDeleteTodo(item.id) },
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete Task",
                                    tint = Color(0xFF9A9A9A),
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

@Composable
fun DeletedStickyNotesDialog(
    deletedNotes: List<DeletedStickyNoteEntity>,
    activeNoteCount: Int,
    maxActiveNotes: Int,
    onRestore: (DeletedStickyNoteEntity) -> Unit,
    onDeleteForever: (String) -> Unit,
    onClearTrash: () -> Unit,
    onDismiss: () -> Unit
) {
    val timeFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF282828),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Deleted Sticky Notes (${deletedNotes.size}/10)",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Active notes: $activeNoteCount / $maxActiveNotes. Last 10 deleted notes are kept here for 1-click restore.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFB8B8B8)
                )
                if (deletedNotes.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Trash is empty — deleted notes will appear here.", color = Color(0xFFA0A0A0), style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        deletedNotes.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF333333))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(6.dp)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(item.colorHex))
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = item.content.ifBlank { "(Empty Note)" },
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Deleted ${timeFmt.format(Date(item.deletedAt))}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = Color(0xFFB0B0B0)
                                    )
                                }
                                Button(
                                    onClick = { onRestore(item) },
                                    enabled = activeNoteCount < maxActiveNotes,
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text("Restore", fontSize = 11.sp, color = Color.White)
                                }
                                IconButton(
                                    onClick = { onDeleteForever(item.id) },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Forever", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = Color.White) }
        },
        dismissButton = {
            if (deletedNotes.isNotEmpty()) {
                TextButton(onClick = onClearTrash) { Text("Empty Trash", color = Color(0xFFEF4444)) }
            }
        }
    )
}

@Composable
fun RingingAlarmOverlay(
    alarmTitle: String,
    alarmTime: String,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "alarm_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alarm_icon_scale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .testTag("ringing_alarm_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF232323),
            modifier = Modifier
                .width(360.dp)
                .shadow(28.dp, RoundedCornerShape(22.dp))
                .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .scale(pulseScale)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                        .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AlarmOn,
                        contentDescription = "Ringing Alarm",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Text(
                    text = "DESKTOP ALARM",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    ),
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = alarmTime,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )

                Text(
                    text = alarmTitle.ifBlank { "Study / Reminder" },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                    color = Color(0xFFE5E5E5),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                HorizontalDivider(color = Color.White.copy(alpha = 0.12f), modifier = Modifier.padding(vertical = 4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onSnooze,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).testTag("alarm_snooze_button")
                    ) {
                        Icon(Icons.Rounded.Snooze, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Snooze 5m", color = Color.White)
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                        modifier = Modifier.weight(1f).testTag("alarm_dismiss_button")
                    ) {
                        Text("Dismiss", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun darkFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = Color(0xFF525252),
    cursorColor = MaterialTheme.colorScheme.primary
)
