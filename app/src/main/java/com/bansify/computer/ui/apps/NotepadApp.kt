package com.bansify.computer.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bansify.computer.data.repository.FileSystemManager
import com.bansify.computer.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.launch

@Composable
fun NotepadApp(
    fileSystemManager: FileSystemManager,
    initialFilePath: String?,
    onTitleChanged: (String) -> Unit,
    onToast: (String) -> Unit
) {
    var currentFilePath by remember { mutableStateOf(initialFilePath) }
    var textContent by remember { mutableStateOf("") }
    var fontSizeSp by remember { mutableFloatStateOf(14f) }
    var showSaveAsDialog by remember { mutableStateOf(false) }
    var isModified by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(initialFilePath) {
        if (!initialFilePath.isNullOrBlank()) {
            textContent = fileSystemManager.readTextFile(initialFilePath)
            onTitleChanged("${initialFilePath.substringAfterLast("/")} - Notepad")
        }
    }

    fun saveCurrent() {
        val path = currentFilePath
        if (path.isNullOrBlank()) {
            showSaveAsDialog = true
            return
        }
        scope.launch {
            if (fileSystemManager.writeTextFile(path, textContent)) {
                isModified = false
                onToast("Saved ${path.substringAfterLast("/")}")
            }
        }
    }

    val linesCount = remember(textContent) { textContent.count { it == '\n' } + 1 }
    val wordsCount = remember(textContent) {
        textContent.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        // Menu Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TextButton(onClick = {
                currentFilePath = null
                textContent = ""
                isModified = false
                onTitleChanged("Untitled - Notepad")
            }) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("New")
            }
            TextButton(onClick = { saveCurrent() }, modifier = Modifier.testTag("notepad_save_button")) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Save")
            }
            TextButton(onClick = { showSaveAsDialog = true }) {
                Icon(Icons.Rounded.SaveAs, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Save As")
            }

            Spacer(modifier = Modifier.weight(1f))

            IconButton(
                onClick = { fontSizeSp = (fontSizeSp - 2f).coerceAtLeast(10f) },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(Icons.Rounded.TextDecrease, contentDescription = "Decrease font", modifier = Modifier.size(18.dp))
            }
            Text("${fontSizeSp.toInt()}pt", style = MaterialTheme.typography.labelSmall)
            IconButton(
                onClick = { fontSizeSp = (fontSizeSp + 2f).coerceAtMost(28f) },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(Icons.Rounded.TextIncrease, contentDescription = "Increase font", modifier = Modifier.size(18.dp))
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Editor Surface
        BasicTextField(
            value = textContent,
            onValueChange = {
                textContent = it
                isModified = true
            },
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.45f).sp,
                color = MaterialTheme.colorScheme.onSurface
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(14.dp)
                .testTag("notepad_editor")
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Status Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = (currentFilePath ?: "Unsaved file") + if (isModified) " • Modified" else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Lines: $linesCount  |  Words: $wordsCount  |  Chars: ${textContent.length}  |  UTF-8",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showSaveAsDialog) {
        var fileName by remember {
            mutableStateOf(currentFilePath?.substringAfterLast("/") ?: "MyNote.txt")
        }
        AlertDialog(
            onDismissRequest = { showSaveAsDialog = false },
            title = { Text("Save File to Documents") },
            text = {
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = { Text("File name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSaveAsDialog = false
                        scope.launch {
                            val savedPath = fileSystemManager.createTextFile("Documents", fileName, textContent)
                            if (savedPath != null) {
                                currentFilePath = savedPath
                                isModified = false
                                onTitleChanged("${savedPath.substringAfterLast("/")} - Notepad")
                                onToast("Saved to C:\\Documents\\${savedPath.substringAfterLast("/")}")
                            }
                        }
                    },
                    enabled = fileName.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveAsDialog = false }) { Text("Cancel") }
            }
        )
    }
}
