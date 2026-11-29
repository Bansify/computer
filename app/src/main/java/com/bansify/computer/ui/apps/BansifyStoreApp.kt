package com.bansify.computer.ui.apps

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryAddCheck
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bansify.computer.data.local.InstalledWebAppEntity
import com.bansify.computer.data.repository.BansifyRepository
import com.bansify.computer.model.StoreCatalogApp
import com.bansify.computer.ui.desktop.WebAppIconBadge
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun BansifyStoreApp(
    installedWebApps: List<InstalledWebAppEntity>,
    onInstallStoreApp: (StoreCatalogApp, Boolean) -> Unit,
    onOpenWebApp: (InstalledWebAppEntity) -> Unit,
    onUninstallWebApp: (String, String) -> Unit,
    onTogglePinTaskbar: (InstalledWebAppEntity) -> Unit
) {
    var selectedCategory by remember { mutableStateOf("Home") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedApp by remember { mutableStateOf<StoreCatalogApp?>(null) }
    val installingProgress = remember { mutableStateMapOf<String, Float>() }
    val scope = rememberCoroutineScope()

    val installedById = remember(installedWebApps) { installedWebApps.associateBy { it.id } }

    fun triggerInstall(app: StoreCatalogApp, pinTaskbar: Boolean = false) {
        if (installingProgress.containsKey(app.id)) return
        scope.launch {
            installingProgress[app.id] = 0.18f
            delay(220)
            installingProgress[app.id] = 0.54f
            delay(260)
            installingProgress[app.id] = 0.88f
            delay(220)
            onInstallStoreApp(app, pinTaskbar)
            installingProgress.remove(app.id)
        }
    }

    val filteredCatalog = remember(selectedCategory, searchQuery) {
        val base = when {
            searchQuery.isNotBlank() -> BansifyRepository.storeCatalog.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                    it.category.contains(searchQuery, ignoreCase = true) ||
                    it.tagline.contains(searchQuery, ignoreCase = true)
            }
            selectedCategory == "Home" -> BansifyRepository.storeCatalog
            else -> BansifyRepository.storeCatalog.filter { it.category == selectedCategory }
        }
        base
    }

    Row(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        // Windows Store Left Navigation Rail
        Column(
            modifier = Modifier
                .width(164.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f))
                .padding(vertical = 10.dp, horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Bansify Store",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )

            BansifyRepository.storeCategories.forEach { cat ->
                val active = selectedCategory == cat && selectedApp == null
                val icon = categoryIcon(cat)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (active) MaterialTheme.colorScheme.primaryContainer
                            else Color.Transparent
                        )
                        .clickable {
                            selectedCategory = cat
                            selectedApp = null
                        }
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                        .testTag("store_cat_${cat.lowercase().replace(" ", "_")}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = cat,
                        tint = if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (cat == "Library") "Library (${installedWebApps.size})" else cat,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Main Store Area
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            // Top Search Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedApp != null) {
                    IconButton(onClick = { selectedApp = null }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Store")
                    }
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        selectedApp = null
                    },
                    placeholder = { Text("Search apps like YouTube, Netflix, Spotify, Canva, Photopea...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search Store") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("store_search_input")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            AnimatedContent(
                targetState = Pair(selectedApp, selectedCategory == "Library" && searchQuery.isBlank()),
                label = "store_view"
            ) { (detailApp, isLibrary) ->
                when {
                    detailApp != null -> {
                        StoreAppDetailView(
                            app = detailApp,
                            installedEntity = installedById[detailApp.id],
                            progress = installingProgress[detailApp.id],
                            onInstall = { pinTaskbar -> triggerInstall(detailApp, pinTaskbar) },
                            onOpen = { installedById[detailApp.id]?.let(onOpenWebApp) },
                            onUninstall = { onUninstallWebApp(detailApp.id, detailApp.name) },
                            onTogglePinTaskbar = { installedById[detailApp.id]?.let(onTogglePinTaskbar) }
                        )
                    }
                    isLibrary -> {
                        StoreLibraryView(
                            installedApps = installedWebApps,
                            onOpen = onOpenWebApp,
                            onTogglePin = onTogglePinTaskbar,
                            onUninstall = { onUninstallWebApp(it.id, it.name) }
                        )
                    }
                    else -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Hero Featured Spotlight on Home
                            if (selectedCategory == "Home" && searchQuery.isBlank()) {
                                val featured = remember { BansifyRepository.storeCatalog.filter { it.isFeatured } }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    featured.forEach { feat ->
                                        val isInstalled = installedById.containsKey(feat.id)
                                        val prog = installingProgress[feat.id]
                                        HeroSpotlightCard(
                                            app = feat,
                                            isInstalled = isInstalled,
                                            progress = prog,
                                            onClick = { selectedApp = feat },
                                            onActionClick = {
                                                val entity = installedById[feat.id]
                                                if (entity != null) onOpenWebApp(entity)
                                                else triggerInstall(feat)
                                            }
                                        )
                                    }
                                }
                            }

                            Text(
                                text = if (searchQuery.isNotBlank()) "Results for \"$searchQuery\""
                                else if (selectedCategory == "Home") "Top Desktop Web Apps"
                                else "$selectedCategory Apps",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )

                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 230.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                items(filteredCatalog, key = { it.id }) { app ->
                                    val installedEntity = installedById[app.id]
                                    val prog = installingProgress[app.id]
                                    StoreCatalogCard(
                                        app = app,
                                        isInstalled = installedEntity != null,
                                        progress = prog,
                                        onCardClick = { selectedApp = app },
                                        onActionClick = {
                                            if (installedEntity != null) onOpenWebApp(installedEntity)
                                            else triggerInstall(app)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroSpotlightCard(
    app: StoreCatalogApp,
    isInstalled: Boolean,
    progress: Float?,
    onClick: () -> Unit,
    onActionClick: () -> Unit
) {
    val accent = Color(app.accentHex)
    Box(
        modifier = Modifier
            .width(340.dp)
            .height(148.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.85f),
                        Color(0xFF0F172A)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WebAppIconBadge(iconUrl = app.iconUrl, accentColor = accent, size = 46.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = "${app.category} • ★ ${app.rating}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
            }

            Text(
                text = app.tagline,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.9f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = Color.White
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Windows WebApp",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    Button(
                        onClick = onActionClick,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF0F172A)
                        ),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            text = if (isInstalled) "Open" else "Install",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreCatalogCard(
    app: StoreCatalogApp,
    isInstalled: Boolean,
    progress: Float?,
    onCardClick: () -> Unit,
    onActionClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .clickable(onClick = onCardClick)
            .testTag("store_app_${app.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WebAppIconBadge(
                    iconUrl = app.iconUrl,
                    accentColor = Color(app.accentHex),
                    size = 44.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.developer,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            Icons.Rounded.Star,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "${app.rating} • Free",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = app.tagline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = app.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Button(
                        onClick = onActionClick,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("store_install_${app.id}")
                    ) {
                        Text(
                            text = if (isInstalled) "Open" else "Get",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreAppDetailView(
    app: StoreCatalogApp,
    installedEntity: InstalledWebAppEntity?,
    progress: Float?,
    onInstall: (Boolean) -> Unit,
    onOpen: () -> Unit,
    onUninstall: () -> Unit,
    onTogglePinTaskbar: () -> Unit
) {
    val accent = Color(app.accentHex)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.72f), MaterialTheme.colorScheme.surfaceContainerHigh)
                    )
                )
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                WebAppIconBadge(iconUrl = app.iconUrl, accentColor = accent, size = 76.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = app.name,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "${app.developer} • ${app.category} • ${app.downloadsLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(16.dp))
                        Text(
                            text = "${app.rating} Rating • Runs as Dedicated Windows Desktop WebApp",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Action Buttons Row
        if (progress != null) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Installing ${app.name} into Bansify Desktop...", style = MaterialTheme.typography.labelLarge)
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                )
            }
        } else if (installedEntity != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = onOpen, modifier = Modifier.testTag("store_detail_open")) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Launch App Window")
                }
                OutlinedButton(onClick = onTogglePinTaskbar) {
                    Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (installedEntity.pinnedToTaskbar) "Unpin Taskbar" else "Pin to Taskbar")
                }
                OutlinedButton(onClick = onUninstall) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Uninstall", color = MaterialTheme.colorScheme.error)
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { onInstall(false) }, modifier = Modifier.testTag("store_detail_install")) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Install to Desktop")
                }
                OutlinedButton(onClick = { onInstall(true) }) {
                    Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Install & Pin to Taskbar")
                }
            }
        }

        // Description
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "About this Desktop WebApp",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = app.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Endpoint: ${app.url}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Highlights
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Included Windows Desktop Features",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                app.features.forEach { feat ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(text = feat, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreLibraryView(
    installedApps: List<InstalledWebAppEntity>,
    onOpen: (InstalledWebAppEntity) -> Unit,
    onTogglePin: (InstalledWebAppEntity) -> Unit,
    onUninstall: (InstalledWebAppEntity) -> Unit
) {
    if (installedApps.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    Icons.Rounded.LibraryAddCheck,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(48.dp)
                )
                Text("No web apps installed yet", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Install apps from Bansify Store or turn any website into an app from Bansify Browser.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(installedApps, key = { it.id }) { app ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WebAppIconBadge(
                        iconUrl = app.iconUrl,
                        accentColor = Color(app.accentHex),
                        size = 44.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        Text(
                            text = "${app.url} • via ${if (app.source == "browser") "Bansify Browser" else "Bansify Store"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(onClick = { onOpen(app) }) { Text("Open") }
                    IconButton(onClick = { onTogglePin(app) }) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = "Pin to Taskbar",
                            tint = if (app.pinnedToTaskbar) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onUninstall(app) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Uninstall", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

private fun categoryIcon(cat: String): ImageVector = when (cat) {
    "Home" -> Icons.Rounded.Home
    "Streaming & TV" -> Icons.Rounded.Tv
    "Productivity" -> Icons.Rounded.Work
    "Social" -> Icons.Rounded.Forum
    "AI & Dev" -> Icons.Rounded.Code
    "Music & Media" -> Icons.Rounded.MusicNote
    "Gaming" -> Icons.Rounded.SportsEsports
    "Library" -> Icons.Rounded.LibraryAddCheck
    else -> Icons.Rounded.Apps
}
