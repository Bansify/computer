package com.bansify.computer.ui.apps

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bansify.computer.data.repository.FileSystemManager
import com.bansify.computer.model.AppKind
import com.bansify.computer.model.SystemTelemetry
import com.bansify.computer.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.launch
import java.util.Date

@Composable
fun TerminalApp(
    fileSystemManager: FileSystemManager,
    userName: String,
    computerName: String,
    telemetry: SystemTelemetry,
    onOpenApp: (AppKind) -> Unit,
    onCloseSelf: () -> Unit
) {
    var cwd by remember { mutableStateOf("") }
    var commandInput by remember { mutableStateOf("") }
    val lines = remember {
        mutableStateListOf(
            "Bansify PowerShell 11.0 [com.bansify.computer]",
            "Copyright (C) Bansify Computer OS. All rights reserved.",
            "Type 'help' for available commands.",
            ""
        )
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) listState.animateScrollToItem(lines.lastIndex)
    }

    fun promptPrefix(): String {
        val winPath = if (cwd.isBlank()) "C:\\" else "C:\\${cwd.replace("/", "\\")}"
        return "PS $winPath>"
    }

    fun runCommand(raw: String) {
        val trimmed = raw.trim()
        lines.add("${promptPrefix()} $trimmed")
        if (trimmed.isBlank()) return
        val parts = trimmed.split(Regex("\\s+"))
        val cmd = parts.first().lowercase()
        val arg = trimmed.substringAfter(" ", "").trim()

        scope.launch {
            when (cmd) {
                "help" -> {
                    lines.add("Available Commands:")
                    lines.add("  ls / dir         - List files in current directory")
                    lines.add("  cd <folder>      - Change directory (use 'cd ..' or 'cd /')")
                    lines.add("  pwd              - Print current path")
                    lines.add("  mkdir <name>     - Create a new folder")
                    lines.add("  touch <file>     - Create an empty text file")
                    lines.add("  cat <file>       - Read text file contents")
                    lines.add("  rm <item>        - Move item to Recycle Bin")
                    lines.add("  open <app>       - Launch store, browser, files, notepad, calc, settings, taskmgr")
                    lines.add("  sysinfo          - Show Bansify OS & Android TV hardware specs")
                    lines.add("  whoami / date    - Show user identity or system clock")
                    lines.add("  clear / cls      - Clear terminal screen")
                    lines.add("  exit             - Close Terminal window")
                }
                "clear", "cls" -> lines.clear()
                "pwd" -> lines.add(if (cwd.isBlank()) "C:\\" else "C:\\${cwd.replace("/", "\\")}")
                "whoami" -> lines.add("$computerName\\$userName")
                "ver" -> lines.add("Bansify Computer OS 11.0 (Android ${Build.VERSION.RELEASE} API ${Build.VERSION.SDK_INT})")
                "date" -> lines.add(Date().toString())
                "echo" -> lines.add(arg)
                "ls", "dir" -> {
                    val entries = fileSystemManager.listDirectory(cwd)
                    if (entries.isEmpty()) {
                        lines.add("  <empty directory>")
                    } else {
                        entries.forEach { e ->
                            val tag = if (e.isDirectory) "<DIR>  " else "${e.sizeBytes}B".padEnd(7)
                            lines.add("  $tag ${e.name}")
                        }
                    }
                }
                "cd" -> {
                    when {
                        arg.isBlank() || arg == "/" || arg == "\\" -> cwd = ""
                        arg == ".." -> cwd = cwd.substringBeforeLast("/", "")
                        else -> {
                            val candidate = if (cwd.isBlank()) arg else "$cwd/$arg"
                            val entries = fileSystemManager.listDirectory(cwd)
                            val match = entries.firstOrNull { it.isDirectory && it.name.equals(arg, ignoreCase = true) }
                            if (match != null) {
                                cwd = match.relativePath
                            } else {
                                lines.add("cd: Directory not found: $candidate")
                            }
                        }
                    }
                }
                "mkdir" -> {
                    if (arg.isBlank()) lines.add("Usage: mkdir <folder_name>")
                    else if (fileSystemManager.createFolder(cwd, arg)) lines.add("Created directory: $arg")
                    else lines.add("Failed to create directory: $arg")
                }
                "touch" -> {
                    if (arg.isBlank()) lines.add("Usage: touch <file_name>")
                    else {
                        val created = fileSystemManager.createTextFile(cwd, arg, "")
                        lines.add(if (created != null) "Created file: $created" else "Failed to create file")
                    }
                }
                "cat" -> {
                    if (arg.isBlank()) lines.add("Usage: cat <file_name>")
                    else {
                        val rel = if (cwd.isBlank()) arg else "$cwd/$arg"
                        val content = fileSystemManager.readTextFile(rel)
                        if (content.isBlank()) lines.add("(empty or file not found)")
                        else content.lines().forEach { lines.add(it) }
                    }
                }
                "rm" -> {
                    if (arg.isBlank()) lines.add("Usage: rm <name>")
                    else {
                        val rel = if (cwd.isBlank()) arg else "$cwd/$arg"
                        if (fileSystemManager.moveToRecycleBin(rel)) lines.add("Moved $arg to Recycle Bin")
                        else lines.add("Could not remove $arg")
                    }
                }
                "sysinfo", "neofetch" -> {
                    lines.add("  ╔════════════════════════════════════╗")
                    lines.add("  ║     BANSIFY COMPUTER OS 11.0       ║")
                    lines.add("  ╚════════════════════════════════════╝")
                    lines.add("  Package : com.bansify.computer")
                    lines.add("  Host    : $computerName (${Build.MANUFACTURER} ${Build.MODEL})")
                    lines.add("  Kernel  : Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
                    lines.add("  CPU     : ${telemetry.cpuCores} Cores")
                    lines.add("  Memory  : ${telemetry.ramUsedMb} MB / ${telemetry.ramTotalMb} MB (${telemetry.ramPercent}%)")
                    lines.add("  Network : ${telemetry.networkLabel}")
                }
                "open" -> {
                    when (arg.lowercase()) {
                        "store" -> { onOpenApp(AppKind.BANSIFY_STORE); lines.add("Launching Bansify Store...") }
                        "browser", "chrome" -> { onOpenApp(AppKind.BANSIFY_BROWSER); lines.add("Launching Bansify Browser...") }
                        "files", "explorer" -> { onOpenApp(AppKind.FILE_EXPLORER); lines.add("Launching File Explorer...") }
                        "notepad" -> { onOpenApp(AppKind.NOTEPAD); lines.add("Launching Notepad...") }
                        "calc", "calculator" -> { onOpenApp(AppKind.CALCULATOR); lines.add("Launching Calculator...") }
                        "settings" -> { onOpenApp(AppKind.SETTINGS); lines.add("Launching Settings...") }
                        "taskmgr" -> { onOpenApp(AppKind.TASK_MANAGER); lines.add("Launching Task Manager...") }
                        else -> lines.add("Unknown app '$arg'. Try: store, browser, files, notepad, calc, settings, taskmgr")
                    }
                }
                "exit" -> onCloseSelf()
                else -> lines.add("'$cmd' is not recognized as a Bansify command. Type 'help'.")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF181818))
            .padding(12.dp)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(lines) { line ->
                Text(
                    text = line,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.5.sp,
                    color = when {
                        line.startsWith("PS ") -> Color(0xFF60A5FA)
                        line.contains("╔") || line.contains("║") || line.contains("╚") -> Color(0xFF93C5FD)
                        else -> Color(0xFFF3F3F3)
                    }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = promptPrefix(),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF38BDF8)
            )
            Spacer(modifier = Modifier.width(6.dp))
            BasicTextField(
                value = commandInput,
                onValueChange = { commandInput = it },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 13.sp,
                    color = Color(0xFFF8FAFC)
                ),
                cursorBrush = SolidColor(Color(0xFF38BDF8)),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        val toRun = commandInput
                        commandInput = ""
                        runCommand(toRun)
                    }
                ),
                modifier = Modifier.weight(1f).testTag("terminal_command_input")
            )
        }
    }
}
