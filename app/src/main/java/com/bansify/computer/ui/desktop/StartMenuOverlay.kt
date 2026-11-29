package com.bansify.computer.ui.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bansify.computer.data.local.InstalledWebAppEntity
import com.bansify.computer.data.local.PinnedAndroidAppEntity
import com.bansify.computer.model.AppKind
import com.bansify.computer.model.InstalledAndroidApp
import com.bansify.computer.model.WorkspacePreset

private data class PinnedStartApp(
    val id: String,
    val name: String,
    val kind: AppKind,
    val webApp: InstalledWebAppEntity? = null
)

@Composable
fun StartMenuOverlay(
    userName: String,
    computerName: String,
    installedWebApps: List<InstalledWebAppEntity>,
    androidApps: List<InstalledAndroidApp>,
    pinnedAndroidApps: List<PinnedAndroidAppEntity>,
    onOpenSystemApp: (AppKind) -> Unit,
    onOpenWebApp: (InstalledWebAppEntity) -> Unit,
    onLaunchAndroidApp: (String) -> Unit,
    onTogglePinAndroidApp: (InstalledAndroidApp) -> Unit,
    onApplyPreset: (WorkspacePreset) -> Unit,
    onOpenRunDialog: () -> Unit,
    onSearchWeb: (String) -> Unit,
    onLock: () -> Unit,
    onStartScreensaver: () -> Unit,
    onRestartDesktop: () -> Unit,
    onOpenPowerModal: () -> Unit,
    onOpenAndroidSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var showAllAndroidApps by remember { mutableStateOf(false) }

    val pinnedAndroidPkgSet = remember(pinnedAndroidApps) { pinnedAndroidApps.map { it.packageName }.toSet() }

    val pinnedApps = remember(installedWebApps) {
        val system = listOf(
            PinnedStartApp("p_store", "Bansify Store", AppKind.BANSIFY_STORE),
            PinnedStartApp("p_browser", "Bansify Browser", AppKind.BANSIFY_BROWSER),
            PinnedStartApp("p_files", "File Explorer", AppKind.FILE_EXPLORER),
            PinnedStartApp("p_media", "Media Viewer", AppKind.MEDIA_VIEWER),
            PinnedStartApp("p_android", "Android Apps", AppKind.ANDROID_APPS),
            PinnedStartApp("p_notepad", "Notepad", AppKind.NOTEPAD),
            PinnedStartApp("p_calc", "Calculator", AppKind.CALCULATOR),
            PinnedStartApp("p_term", "Terminal", AppKind.TERMINAL),
            PinnedStartApp("p_task", "Task Manager", AppKind.TASK_MANAGER),
            PinnedStartApp("p_settings", "Settings", AppKind.SETTINGS),
            PinnedStartApp("p_bin", "Recycle Bin", AppKind.RECYCLE_BIN)
        )
        val web = installedWebApps.map {
            PinnedStartApp("p_web_${it.id}", it.name, AppKind.WEB_APP, it)
        }
        system + web
    }

    val filteredPinned = remember(searchQuery, pinnedApps) {
        if (searchQuery.isBlank()) pinnedApps
        else pinnedApps.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    val filteredAndroid = remember(searchQuery, androidApps) {
        if (searchQuery.isBlank()) androidApps
        else androidApps.filter {
            it.label.contains(searchQuery, ignoreCase = true) ||
                it.packageName.contains(searchQuery, ignoreCase = true)
        }
    }

    Surface(
        modifier = modifier
            .widthIn(min = 320.dp, max = 600.dp)
            .heightIn(max = 580.dp)
            .shadow(24.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .testTag("start_menu_overlay"),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        "Search apps, web apps, Android TV apps, or web...",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.primary) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    cursorColor = MaterialTheme.colorScheme.primary,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp).testTag("start_search_input")
            )

            // 1-Click Workspace Presets Strip
            if (searchQuery.isBlank() && !showAllAndroidApps) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WorkspacePreset.entries.forEach { preset ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                .desktopHover(RoundedCornerShape(16.dp))
                                .clickable { onApplyPreset(preset) }
                                .padding(horizontal = 11.dp, vertical = 5.dp)
                                .testTag("start_preset_${preset.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                            Text(
                                preset.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when {
                        searchQuery.isNotBlank() -> "Search Results"
                        showAllAndroidApps -> "All Installed Android & TV Apps (${filteredAndroid.size})"
                        else -> "Pinned Apps"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (searchQuery.isBlank()) {
                    TextButton(onClick = { showAllAndroidApps = !showAllAndroidApps }, modifier = Modifier.testTag("start_toggle_all_apps")) {
                        if (showAllAndroidApps) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Back to Pinned")
                        } else {
                            Text("All Android Apps")
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Box(modifier = Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(min = 110.dp, max = 350.dp)) {
                if (showAllAndroidApps && searchQuery.isBlank()) {
                    if (filteredAndroid.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text("No external Android apps detected on this device.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(filteredAndroid, key = { it.packageName }) { app ->
                                val isPinned = app.packageName in pinnedAndroidPkgSet
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .desktopHover(RoundedCornerShape(8.dp))
                                        .clickable { onLaunchAndroidApp(app.packageName) }
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AndroidDrawableIcon(packageName = app.packageName, contentDescription = app.label, size = 34.dp)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (app.isTvApp) {
                                        Icon(Icons.Rounded.Tv, contentDescription = "TV App", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { onTogglePinAndroidApp(app) }, modifier = Modifier.size(30.dp)) {
                                        Icon(
                                            Icons.Rounded.PushPin,
                                            contentDescription = if (isPinned) "Unpin from Desktop" else "Pin to Desktop",
                                            tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 86.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            items(filteredPinned, key = { it.id }) { app ->
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .desktopHover(RoundedCornerShape(10.dp))
                                        .clickable {
                                            if (app.webApp != null) onOpenWebApp(app.webApp)
                                            else onOpenSystemApp(app.kind)
                                        }
                                        .padding(vertical = 8.dp, horizontal = 4.dp)
                                        .testTag("start_pinned_${app.id}"),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    SystemAppIconBadge(
                                        kind = app.kind,
                                        size = 38.dp,
                                        webAppIconUrl = app.webApp?.iconUrl,
                                        webAppAccentHex = app.webApp?.accentHex ?: 0xFF3898FF
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        app.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        if (searchQuery.isNotBlank()) {
                            if (filteredAndroid.isNotEmpty()) {
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                                filteredAndroid.take(5).forEach { androidApp ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onLaunchAndroidApp(androidApp.packageName) }
                                            .padding(horizontal = 20.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AndroidDrawableIcon(androidApp.packageName, androidApp.label, size = 28.dp)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            androidApp.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text("Android App", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSearchWeb(searchQuery) }
                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Public, contentDescription = "Search web", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Search \"$searchQuery\" in Bansify Browser", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Footer: User Profile + Run Button + Power Menu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.8f))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenSystemApp(AppKind.SETTINGS) }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = "User profile", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(userName, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                        Text(computerName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onOpenRunDialog, modifier = Modifier.testTag("start_run_button")) {
                        Text("Run (Win+R)", style = MaterialTheme.typography.labelSmall)
                    }

                    IconButton(onClick = onOpenPowerModal, modifier = Modifier.testTag("start_power_button")) {
                        Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Power options")
                    }
                }
            }
        }
    }
}
