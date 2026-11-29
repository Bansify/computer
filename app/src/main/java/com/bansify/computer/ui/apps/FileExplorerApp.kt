package com.bansify.computer.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.bansify.computer.data.repository.ExplorerItem
import com.bansify.computer.data.repository.FileSystemManager
import com.bansify.computer.ui.desktop.ContextStripAction
import com.bansify.computer.ui.desktop.Win11ContextQuickStrip
import com.bansify.computer.ui.desktop.Win11ShortcutHint
import com.bansify.computer.ui.desktop.desktopHover
import com.bansify.computer.ui.desktop.onMouseRightClick
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private data class ClipboardFile(val path: String, val isCut: Boolean)
private data class SidebarPlace(val label: String, val path: String, val icon: ImageVector)
private data class ExplorerTab(
    val id: String,
    val path: String,
    val backStack: List<String> = emptyList()
)

@Composable
fun FileExplorerApp(
    fileSystemManager: FileSystemManager,
    initialPath: String?,
    onOpenTextFile: (relativePath: String) -> Unit,
    onToast: (String) -> Unit
) {
    val places = remember {
        listOf(
            SidebarPlace("This PC", "", Icons.Rounded.Computer),
            SidebarPlace("Device Storage", FileSystemManager.DEVICE_STORAGE_PREFIX, Icons.Rounded.Storage),
            SidebarPlace("Desktop", "Desktop", Icons.Rounded.DesktopWindows),
            SidebarPlace("Documents", "Documents", Icons.Rounded.Description),
            SidebarPlace("Downloads", "Downloads", Icons.Rounded.Download),
            SidebarPlace("Pictures", "Pictures", Icons.Rounded.Image),
            SidebarPlace("Music", "Music", Icons.Rounded.MusicNote),
            SidebarPlace("Videos", "Videos", Icons.Rounded.Movie),
            SidebarPlace("Recycle Bin", "Recycle Bin", Icons.Rounded.Delete)
        )
    }

    // Windows 11 Multi-Tab Explorer State
    val tabs = remember {
        mutableStateListOf(
            ExplorerTab(id = "etab_1", path = initialPath ?: "")
        )
    }
    var activeTabId by remember { mutableStateOf("etab_1") }
    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    val currentPath = activeTab.path

    var items by remember { mutableStateOf<List<ExplorerItem>>(emptyList()) }
    var selectedItem by remember { mutableStateOf<ExplorerItem?>(null) }
    var previewExcerpt by remember { mutableStateOf<String?>(null) }
    var showPreviewPane by remember { mutableStateOf(true) }
    var clipboard by remember { mutableStateOf<ClipboardFile?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var isGridView by remember { mutableStateOf(true) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var contextMenuTarget by remember { mutableStateOf<ExplorerItem?>(null) }

    val storageStats = remember { fileSystemManager.getDeviceStorageStats() }
    val scope = rememberCoroutineScope()

    fun updateActiveTab(transform: (ExplorerTab) -> ExplorerTab) {
        val idx = tabs.indexOfFirst { it.id == activeTab.id }
        if (idx >= 0) tabs[idx] = transform(tabs[idx])
    }

    fun refresh() {
        scope.launch {
            items = if (searchQuery.isNotBlank()) {
                fileSystemManager.searchFiles(searchQuery)
            } else {
                fileSystemManager.listDirectory(currentPath)
            }
            if (selectedItem != null && items.none { it.relativePath == selectedItem?.relativePath }) {
                selectedItem = null
            }
        }
    }

    fun navigateTo(path: String) {
        if (path != currentPath) {
            updateActiveTab { it.copy(path = path, backStack = it.backStack + it.path) }
            selectedItem = null
            searchQuery = ""
        }
    }

    LaunchedEffect(activeTab.id, currentPath, searchQuery) { refresh() }

    // Load live text preview for right-side Preview Pane
    LaunchedEffect(selectedItem?.relativePath) {
        val sel = selectedItem
        if (sel == null || sel.isDirectory) {
            previewExcerpt = null
        } else {
            val ext = sel.name.substringAfterLast(".", "").lowercase()
            if (ext in setOf("txt", "md", "json", "xml", "log", "csv", "kt", "html", "htm")) {
                previewExcerpt = runCatching {
                    fileSystemManager.readTextFile(sel.relativePath).take(600)
                }.getOrNull()
            } else {
                previewExcerpt = null
            }
        }
    }

    val inRecycleBin = currentPath == "Recycle Bin"

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        val compactSidebar = maxWidth < 560.dp
        val canShowPreviewPane = maxWidth >= 700.dp
        val effectiveShowPreview = showPreviewPane && canShowPreviewPane

        Column(modifier = Modifier.fillMaxSize()) {
        // 1. Windows 11 Multi-Tab Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEach { tab ->
                    val isActive = tab.id == activeTab.id
                    val tabLabel = tab.path.substringAfterLast("/").ifBlank { "This PC" }
                    Row(
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isActive) MaterialTheme.colorScheme.surface
                                else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.45f)
                            )
                            .border(
                                width = if (isActive) 1.dp else 0.dp,
                                color = if (isActive) MaterialTheme.colorScheme.outlineVariant else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .desktopHover(RoundedCornerShape(8.dp))
                            .clickable {
                                activeTabId = tab.id
                                selectedItem = null
                                searchQuery = ""
                            }
                            .padding(start = 10.dp, end = 6.dp)
                            .testTag("explorer_tab_${tab.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (tab.path.isBlank()) Icons.Rounded.Computer else Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = if (tab.path.isBlank()) MaterialTheme.colorScheme.primary else Color(0xFFFACC15),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = tabLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (tabs.size > 1) {
                            IconButton(
                                onClick = {
                                    val idx = tabs.indexOfFirst { it.id == tab.id }
                                    tabs.removeAt(idx)
                                    if (activeTabId == tab.id) {
                                        activeTabId = tabs.first().id
                                    }
                                },
                                modifier = Modifier.size(18.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close tab", modifier = Modifier.size(12.dp))
                            }
                        }
                    }
                }
            }
            IconButton(
                onClick = {
                    val newId = "etab_${UUID.randomUUID().toString().take(5)}"
                    tabs.add(ExplorerTab(id = newId, path = ""))
                    activeTabId = newId
                    selectedItem = null
                },
                modifier = Modifier.size(30.dp).testTag("explorer_new_tab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "New Explorer Tab", modifier = Modifier.size(17.dp))
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // 2. Main Sidebar + Workspace + Collapsible Details/Preview Pane
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Left Navigation Sidebar (collapses to compact icon rail on narrow/snapped panes)
            Column(
                modifier = Modifier
                    .width(if (compactSidebar) 54.dp else 164.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f))
                    .verticalScroll(rememberScrollState())
                    .padding(if (compactSidebar) 6.dp else 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
                horizontalAlignment = if (compactSidebar) Alignment.CenterHorizontally else Alignment.Start
            ) {
                if (!compactSidebar) {
                    Text(
                        text = "Quick Access",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                places.forEach { place ->
                    val active = currentPath == place.path && searchQuery.isBlank()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                            .desktopHover(RoundedCornerShape(8.dp))
                            .clickable { navigateTo(place.path) }
                            .padding(horizontal = if (compactSidebar) 0.dp else 10.dp, vertical = 8.dp)
                            .testTag("explorer_place_${place.label.lowercase().replace(" ", "_")}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (compactSidebar) Arrangement.Center else Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = place.icon,
                            contentDescription = place.label,
                            tint = if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        if (!compactSidebar) {
                            Text(
                                text = place.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Main Explorer Workspace
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                // Command Ribbon (left actions horizontally scrollable so nothing clips in narrow panes)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.45f))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                    if (!inRecycleBin) {
                        ExplorerRibbonButton(Icons.Rounded.CreateNewFolder, "New Folder", "explorer_new_folder") {
                            showNewFolderDialog = true
                        }
                        ExplorerRibbonButton(Icons.Rounded.NoteAdd, "New File", "explorer_new_file") {
                            showNewFileDialog = true
                        }
                        ExplorerRibbonButton(Icons.Rounded.ContentCut, "Cut", "explorer_cut", enabled = selectedItem != null) {
                            selectedItem?.let {
                                clipboard = ClipboardFile(it.relativePath, isCut = true)
                                onToast("Cut ${it.name}")
                            }
                        }
                        ExplorerRibbonButton(Icons.Rounded.ContentCopy, "Copy", "explorer_copy", enabled = selectedItem != null) {
                            selectedItem?.let {
                                clipboard = ClipboardFile(it.relativePath, isCut = false)
                                onToast("Copied ${it.name}")
                            }
                        }
                        ExplorerRibbonButton(Icons.Rounded.ContentPaste, "Paste", "explorer_paste", enabled = clipboard != null) {
                            val cb = clipboard ?: return@ExplorerRibbonButton
                            scope.launch {
                                val ok = fileSystemManager.copyOrMove(cb.path, currentPath, cb.isCut)
                                if (ok) {
                                    if (cb.isCut) clipboard = null
                                    refresh()
                                    onToast("Pasted successfully")
                                }
                            }
                        }
                        ExplorerRibbonButton(Icons.Rounded.DriveFileRenameOutline, "Rename", "explorer_rename", enabled = selectedItem != null) {
                            showRenameDialog = true
                        }
                        ExplorerRibbonButton(Icons.Rounded.Delete, "Delete", "explorer_delete", enabled = selectedItem != null) {
                            selectedItem?.let { target ->
                                scope.launch {
                                    if (fileSystemManager.moveToRecycleBin(target.relativePath)) {
                                        selectedItem = null
                                        refresh()
                                        onToast("Moved ${target.name} to Recycle Bin")
                                    }
                                }
                            }
                        }
                    } else {
                        ExplorerRibbonButton(Icons.Rounded.RestoreFromTrash, "Restore", "explorer_restore", enabled = selectedItem != null) {
                            selectedItem?.let { target ->
                                scope.launch {
                                    if (fileSystemManager.restoreFromRecycleBin(target.relativePath)) {
                                        selectedItem = null
                                        refresh()
                                        onToast("Restored to Documents")
                                    }
                                }
                            }
                        }
                        ExplorerRibbonButton(Icons.Rounded.DeleteForever, "Empty Bin", "explorer_empty_bin", enabled = items.isNotEmpty()) {
                            scope.launch {
                                fileSystemManager.emptyRecycleBin()
                                selectedItem = null
                                refresh()
                                onToast("Recycle Bin emptied")
                            }
                        }
                    }
                    }

                    IconButton(
                        onClick = { isGridView = !isGridView },
                        modifier = Modifier.size(34.dp).testTag("explorer_toggle_view")
                    ) {
                        Icon(
                            imageVector = if (isGridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                            contentDescription = "Toggle Grid/List View",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { showPreviewPane = !showPreviewPane },
                        modifier = Modifier.size(34.dp).testTag("explorer_toggle_details")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "Toggle Details & Preview Pane",
                            tint = if (showPreviewPane) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = { refresh() }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", modifier = Modifier.size(18.dp))
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Interactive Clickable Breadcrumb Address Bar & Search
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (activeTab.backStack.isNotEmpty()) {
                                val prev = activeTab.backStack.last()
                                updateActiveTab { it.copy(path = prev, backStack = it.backStack.dropLast(1)) }
                                selectedItem = null
                            }
                        },
                        enabled = activeTab.backStack.isNotEmpty(),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            if (currentPath.isNotBlank()) {
                                val parent = currentPath.substringBeforeLast("/", "")
                                navigateTo(parent)
                            }
                        },
                        enabled = currentPath.isNotBlank(),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Up", modifier = Modifier.size(18.dp))
                    }

                    // Clickable Windows 11 Breadcrumb Path Bar
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        BreadcrumbChip("This PC (C:)") { navigateTo("") }
                        if (currentPath.isNotBlank()) {
                            val segments = currentPath.split("/").filter { it.isNotBlank() }
                            var cumulative = ""
                            segments.forEach { seg ->
                                cumulative = if (cumulative.isEmpty()) seg else "$cumulative/$seg"
                                val targetPath = cumulative
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                BreadcrumbChip(seg) { navigateTo(targetPath) }
                            }
                        }
                    }

                    // Compact 34.dp search pill matching the breadcrumb bar height (never clips text)
                    Row(
                        modifier = Modifier
                            .widthIn(min = 110.dp, max = 180.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search C:\\",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(15.dp)
                                    .clickable { searchQuery = "" }
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // File List / Grid + Optional Right-Side Details & Preview Pane
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        if (currentPath.isBlank() && searchQuery.isBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Storage,
                                        contentDescription = "Local Disk C",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "Local Disk (C:) — Bansify Drive",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        LinearProgressIndicator(
                                            progress = { storageStats.percentUsed },
                                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                                        )
                                        Text(
                                            text = String.format(
                                                Locale.US,
                                                "%.1f GB free of %.1f GB (%.1f GB used on device)",
                                                storageStats.freeGb,
                                                storageStats.totalGb,
                                                storageStats.usedGb
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (items.isEmpty()) {
                            val inDeviceRoot = currentPath == FileSystemManager.DEVICE_STORAGE_PREFIX ||
                                currentPath.startsWith("${FileSystemManager.DEVICE_STORAGE_PREFIX}/")
                            val explorerContext = LocalContext.current
                            val hasAllFiles = com.bansify.computer.service.SystemPermissionsHelper.hasAllFilesAccess(explorerContext)
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                if (inDeviceRoot && !hasAllFiles) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.padding(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Storage,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(40.dp)
                                        )
                                        Text(
                                            text = "All Files Storage Access Required",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Allow Bansify Computer to browse your Android TV / device storage folders.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = {
                                                com.bansify.computer.service.SystemPermissionsHelper.openAllFilesAccessSettings(explorerContext)
                                            }) {
                                                Text("Grant All Files Access")
                                            }
                                            OutlinedButton(onClick = { refresh() }) {
                                                Text("Refresh")
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = if (inRecycleBin) "Recycle Bin is empty." else "This folder is empty.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else if (isGridView) {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 110.dp),
                                contentPadding = PaddingValues(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(items, key = { it.relativePath }) { item ->
                                    val isSelected = selectedItem?.relativePath == item.relativePath
                                    Box {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                                    else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.5f)
                                                )
                                                .desktopHover(RoundedCornerShape(10.dp))
                                                .border(
                                                    1.dp,
                                                    if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .onMouseRightClick {
                                                    selectedItem = item
                                                    contextMenuTarget = item
                                                }
                                                .clickable {
                                                    if (isSelected) {
                                                        if (item.isDirectory) navigateTo(item.relativePath)
                                                        else onOpenTextFile(item.relativePath)
                                                    } else {
                                                        selectedItem = item
                                                    }
                                                }
                                                .padding(10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(
                                                imageVector = fileIconFor(item),
                                                contentDescription = item.name,
                                                tint = fileTintFor(item, MaterialTheme.colorScheme.primary),
                                                modifier = Modifier.size(36.dp)
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                        if (contextMenuTarget?.relativePath == item.relativePath) {
                                            ExplorerItemContextMenu(
                                                item = item,
                                                inRecycleBin = inRecycleBin,
                                                onDismiss = { contextMenuTarget = null },
                                                onOpen = {
                                                    contextMenuTarget = null
                                                    if (item.isDirectory) navigateTo(item.relativePath)
                                                    else onOpenTextFile(item.relativePath)
                                                },
                                                onCut = {
                                                    contextMenuTarget = null
                                                    clipboard = ClipboardFile(item.relativePath, isCut = true)
                                                    onToast("Cut ${item.name}")
                                                },
                                                onCopy = {
                                                    contextMenuTarget = null
                                                    clipboard = ClipboardFile(item.relativePath, isCut = false)
                                                    onToast("Copied ${item.name}")
                                                },
                                                onRename = {
                                                    contextMenuTarget = null
                                                    selectedItem = item
                                                    showRenameDialog = true
                                                },
                                                onDelete = {
                                                    contextMenuTarget = null
                                                    scope.launch {
                                                        if (fileSystemManager.moveToRecycleBin(item.relativePath)) {
                                                            selectedItem = null
                                                            refresh()
                                                            onToast("Moved ${item.name} to Recycle Bin")
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            val dateFmt = remember { SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()) }
                            LazyColumn(
                                contentPadding = PaddingValues(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(items, key = { it.relativePath }) { item ->
                                    val isSelected = selectedItem?.relativePath == item.relativePath
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                                else Color.Transparent
                                            )
                                            .desktopHover(RoundedCornerShape(8.dp))
                                            .onMouseRightClick {
                                                selectedItem = item
                                                contextMenuTarget = item
                                            }
                                            .clickable {
                                                if (isSelected) {
                                                    if (item.isDirectory) navigateTo(item.relativePath)
                                                    else onOpenTextFile(item.relativePath)
                                                } else {
                                                    selectedItem = item
                                                }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = fileIconFor(item),
                                            contentDescription = null,
                                            tint = fileTintFor(item, MaterialTheme.colorScheme.primary),
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = if (item.isDirectory) "${item.sizeBytes} items" else formatFileSize(item.sizeBytes),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.width(76.dp)
                                        )
                                        Text(
                                            text = dateFmt.format(Date(item.lastModified)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Windows 11 Collapsible Right-Side Details & Preview Pane
                    if (effectiveShowPreview) {
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ExplorerDetailsPane(
                            selectedItem = selectedItem,
                            fileSystemManager = fileSystemManager,
                            previewExcerpt = previewExcerpt,
                            onOpen = { item ->
                                if (item.isDirectory) navigateTo(item.relativePath)
                                else onOpenTextFile(item.relativePath)
                            },
                            onRename = { showRenameDialog = true },
                            onCopy = { item ->
                                clipboard = ClipboardFile(item.relativePath, isCut = false)
                                onToast("Copied ${item.name}")
                            }
                        )
                    }
                }

                // Status Bar
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${items.size} item(s)" + (selectedItem?.let { " • Selected: ${it.name}" } ?: " • Click to preview, click again to open"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${tabs.size} tab(s)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        }
    }

    if (showNewFolderDialog) {
        SingleNameDialog(
            title = "Create New Folder",
            placeholder = "Folder name",
            initial = "New Folder",
            onDismiss = { showNewFolderDialog = false },
            onConfirm = { name ->
                showNewFolderDialog = false
                scope.launch {
                    if (fileSystemManager.createFolder(currentPath, name)) {
                        refresh()
                        onToast("Created folder $name")
                    }
                }
            }
        )
    }

    if (showNewFileDialog) {
        SingleNameDialog(
            title = "Create New Text File",
            placeholder = "File name (e.g. notes.txt)",
            initial = "Document.txt",
            onDismiss = { showNewFileDialog = false },
            onConfirm = { name ->
                showNewFileDialog = false
                scope.launch {
                    val created = fileSystemManager.createTextFile(currentPath, name, "")
                    if (created != null) {
                        refresh()
                        onOpenTextFile(created)
                    }
                }
            }
        )
    }

    if (showRenameDialog && selectedItem != null) {
        SingleNameDialog(
            title = "Rename Item",
            placeholder = "New name",
            initial = selectedItem!!.name,
            onDismiss = { showRenameDialog = false },
            onConfirm = { newName ->
                val target = selectedItem!!
                showRenameDialog = false
                scope.launch {
                    if (fileSystemManager.renameItem(target.relativePath, newName)) {
                        selectedItem = null
                        refresh()
                        onToast("Renamed to $newName")
                    }
                }
            }
        )
    }
}

@Composable
private fun ExplorerDetailsPane(
    selectedItem: ExplorerItem?,
    fileSystemManager: FileSystemManager,
    previewExcerpt: String?,
    onOpen: (ExplorerItem) -> Unit,
    onRename: () -> Unit,
    onCopy: (ExplorerItem) -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }
    Column(
        modifier = Modifier
            .width(216.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.4f))
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
            .testTag("explorer_details_pane"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Details & Preview",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary
        )
        if (selectedItem == null) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Select a file or folder to inspect details & preview.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            val ext = selectedItem.name.substringAfterLast(".", "").lowercase()
            val isImage = !selectedItem.isDirectory && ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")
            val imageFile: File? = remember(selectedItem.relativePath, isImage) {
                if (isImage) runCatching { fileSystemManager.resolveSafeFile(selectedItem.relativePath) }.getOrNull() else null
            }

            // Visual Thumbnail / Icon Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (imageFile != null && imageFile.exists()) {
                    val context = LocalContext.current
                    val thumbnailRequest = remember(imageFile.absolutePath) {
                        ImageRequest.Builder(context)
                            .data(imageFile)
                            .size(240, 240)
                            .allowRgb565(true)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = thumbnailRequest,
                        contentDescription = selectedItem.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = fileIconFor(selectedItem),
                        contentDescription = selectedItem.name,
                        tint = fileTintFor(selectedItem, MaterialTheme.colorScheme.primary),
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            Text(
                text = selectedItem.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            DetailMetaRow("Type", if (selectedItem.isDirectory) "File Folder" else "${ext.uppercase().ifBlank { "FILE" }} File")
            DetailMetaRow("Size", if (selectedItem.isDirectory) "${selectedItem.sizeBytes} item(s)" else formatFileSize(selectedItem.sizeBytes))
            DetailMetaRow("Modified", dateFmt.format(Date(selectedItem.lastModified)))
            DetailMetaRow("Location", "C:\\${selectedItem.relativePath.replace("/", "\\")}")

            if (!previewExcerpt.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                ) {
                    Text(
                        text = previewExcerpt,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 8,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            Button(
                onClick = { onOpen(selectedItem) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Launch, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open")
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { onCopy(selectedItem) }, modifier = Modifier.weight(1f)) {
                    Text("Copy", maxLines = 1)
                }
                OutlinedButton(onClick = onRename, modifier = Modifier.weight(1f)) {
                    Text("Rename", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun DetailMetaRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ExplorerItemContextMenu(
    item: ExplorerItem,
    inRecycleBin: Boolean,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onCut: () -> Unit,
    onCopy: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(expanded = true, onDismissRequest = onDismiss) {
        if (!inRecycleBin) {
            Win11ContextQuickStrip(
                actions = listOf(
                    ContextStripAction(Icons.Rounded.ContentCut, "Cut", onClick = onCut),
                    ContextStripAction(Icons.Rounded.ContentCopy, "Copy", onClick = onCopy),
                    ContextStripAction(Icons.Rounded.DriveFileRenameOutline, "Rename", onClick = onRename),
                    ContextStripAction(Icons.Rounded.Delete, "Delete", MaterialTheme.colorScheme.error, onClick = onDelete)
                )
            )
            HorizontalDivider()
        }
        DropdownMenuItem(
            text = { Text("Open ${item.name}") },
            trailingIcon = { Win11ShortcutHint("Enter") },
            onClick = onOpen
        )
        if (!inRecycleBin) {
            DropdownMenuItem(
                text = { Text("Copy") },
                trailingIcon = { Win11ShortcutHint("Ctrl+C") },
                onClick = onCopy
            )
            DropdownMenuItem(
                text = { Text("Rename") },
                trailingIcon = { Win11ShortcutHint("F2") },
                onClick = onRename
            )
            DropdownMenuItem(
                text = { Text("Move to Recycle Bin", color = MaterialTheme.colorScheme.error) },
                trailingIcon = { Win11ShortcutHint("Del") },
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun BreadcrumbChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .desktopHover(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

private fun fileIconFor(item: ExplorerItem): ImageVector {
    if (item.isDirectory) return Icons.Rounded.Folder
    return when (item.name.substringAfterLast(".", "").lowercase()) {
        "jpg", "jpeg", "png", "webp", "gif", "bmp" -> Icons.Rounded.Image
        "mp4", "mkv", "webm", "3gp" -> Icons.Rounded.Movie
        "mp3", "wav", "ogg", "m4a" -> Icons.Rounded.MusicNote
        else -> Icons.Rounded.Description
    }
}

private fun fileTintFor(item: ExplorerItem, primary: Color): Color {
    if (item.isDirectory) return Color(0xFFFACC15)
    return when (item.name.substringAfterLast(".", "").lowercase()) {
        "jpg", "jpeg", "png", "webp", "gif", "bmp" -> Color(0xFFEC4899)
        "mp4", "mkv", "webm", "3gp" -> Color(0xFF8B5CF6)
        "mp3", "wav", "ogg", "m4a" -> Color(0xFF10B981)
        else -> primary
    }
}

@Composable
private fun ExplorerRibbonButton(
    icon: ImageVector,
    label: String,
    testTag: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .desktopHover(RoundedCornerShape(6.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
        )
    }
}

@Composable
private fun SingleNameDialog(
    title: String,
    placeholder: String,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                placeholder = { Text(placeholder) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(value) }, enabled = value.isNotBlank()) { Text("Confirm") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun formatFileSize(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
    bytes >= 1024 -> "${bytes / 1024} KB"
    else -> "$bytes B"
}
