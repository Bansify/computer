package com.bansify.computer.ui.apps

import android.annotation.SuppressLint
import android.os.Build
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.InstallDesktop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.bansify.computer.data.local.BookmarkEntity
import com.bansify.computer.data.local.BrowserHistoryEntity
import com.bansify.computer.data.local.DownloadRecordEntity
import com.bansify.computer.data.local.InstalledWebAppEntity
import com.bansify.computer.data.repository.AdBlockEngine
import com.bansify.computer.data.repository.WebMetadataFetcher
import com.bansify.computer.model.BrowserTab
import com.bansify.computer.ui.desktop.WebAppIconBadge
import com.bansify.computer.ui.desktop.desktopHover
import com.bansify.computer.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

private data class QuickDialSite(val name: String, val url: String, val accentHex: Long)

private val defaultSpeedDial = listOf(
    QuickDialSite("Google", "https://www.google.com", 0xFF4285F4),
    QuickDialSite("YouTube", "https://www.youtube.com", 0xFFFF0033),
    QuickDialSite("Wikipedia", "https://www.wikipedia.org", 0xFF64748B),
    QuickDialSite("GitHub", "https://github.com", 0xFF6E40C9),
    QuickDialSite("ChatGPT", "https://chatgpt.com", 0xFF10A37F),
    QuickDialSite("Spotify", "https://open.spotify.com", 0xFF1DB954),
    QuickDialSite("Canva", "https://www.canva.com", 0xFF00C4CC),
    QuickDialSite("Reddit", "https://www.reddit.com", 0xFFFF4500)
)

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun BansifyBrowserApp(
    pendingUrl: String?,
    onConsumePendingUrl: () -> Unit,
    adBlockerEnabled: Boolean,
    onToggleAdBlocker: () -> Unit,
    bookmarks: List<BookmarkEntity>,
    history: List<BrowserHistoryEntity>,
    downloads: List<DownloadRecordEntity>,
    installedWebApps: List<InstalledWebAppEntity>,
    onToggleBookmark: (title: String, url: String, faviconUrl: String) -> Unit,
    onRecordHistory: (title: String, url: String, faviconUrl: String) -> Unit,
    onClearHistory: () -> Unit,
    onStartDownload: (url: String, contentDisposition: String?, mimeType: String?) -> Unit,
    onClearDownloads: () -> Unit,
    onOpenDownloadsFolder: () -> Unit,
    onOpenDownloadedFile: (String) -> Unit,
    onInstallWebApp: (name: String, url: String, iconUrl: String, pinDesktop: Boolean, pinTaskbar: Boolean, desktopUa: Boolean) -> Unit,
    onOpenWebApp: (InstalledWebAppEntity) -> Unit,
    onWindowFocusRequest: () -> Unit = {}
) {
    val tabs = remember { mutableStateListOf(BrowserTab(id = "tab_1", title = "New Tab", url = "")) }
    var activeTabId by remember { mutableStateOf("tab_1") }
    val webViews = remember { mutableStateMapOf<String, WebView>() }
    val crashedTabIds = remember { mutableStateMapOf<String, Boolean>() }
    var tabReloadNonce by remember { mutableIntStateOf(0) }

    // Keep live references inside long-lived WebViewClient closures (fixes stale AdBlocker toggle!)
    val currentAdBlockerEnabled by rememberUpdatedState(adBlockerEnabled)
    val currentOnStartDownload by rememberUpdatedState(onStartDownload)
    val currentOnRecordHistory by rememberUpdatedState(onRecordHistory)
    val currentOnWindowFocusRequest by rememberUpdatedState(onWindowFocusRequest)

    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    var addressInput by remember(activeTab.id, activeTab.url) { mutableStateOf(activeTab.url) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showHistoryPanel by remember { mutableStateOf(false) }
    var showBookmarksPanel by remember { mutableStateOf(false) }
    var showDownloadsPanel by remember { mutableStateOf(false) }
    var showInstallDialog by remember { mutableStateOf(false) }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    fun safeDestroyWebView(wv: WebView?) {
        if (wv == null) return
        runCatching {
            wv.onPause()
            wv.stopLoading()
            wv.loadUrl("about:blank")
            wv.clearHistory()
            wv.removeAllViews()
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.destroy()
        }
    }

    fun updateTab(id: String, transform: (BrowserTab) -> BrowserTab) {
        val idx = tabs.indexOfFirst { it.id == id }
        if (idx >= 0) tabs[idx] = transform(tabs[idx])
    }

    fun navigateCurrentTab(rawInput: String) {
        val normalized = WebMetadataFetcher.normalizeBrowserInput(rawInput)
        if (normalized.isBlank()) return
        val host = WebMetadataFetcher.extractHost(normalized)
        val fav = WebMetadataFetcher.buildGoogleFaviconUrl(host)
        updateTab(activeTab.id) {
            it.copy(
                url = normalized,
                title = it.title.takeIf { t -> t != "New Tab" && t != "Incognito Tab" }
                    ?: WebMetadataFetcher.friendlyNameFromHost(host),
                faviconUrl = fav,
                isLoading = true,
                progress = 15,
                blockedAdsCount = 0
            )
        }
        addressInput = normalized
        showHistoryPanel = false
        showBookmarksPanel = false
        showDownloadsPanel = false
        webViews[activeTab.id]?.loadUrl(normalized)
    }

    fun openNewTab(url: String = "", incognito: Boolean = false) {
        val newId = "tab_${UUID.randomUUID().toString().take(6)}"
        val norm = if (url.isNotBlank()) WebMetadataFetcher.normalizeBrowserInput(url) else ""
        val host = if (norm.isNotBlank()) WebMetadataFetcher.extractHost(norm) else ""
        tabs.add(
            BrowserTab(
                id = newId,
                title = when {
                    norm.isNotBlank() -> WebMetadataFetcher.friendlyNameFromHost(host)
                    incognito -> "Incognito Tab"
                    else -> "New Tab"
                },
                url = norm,
                faviconUrl = if (host.isNotBlank()) WebMetadataFetcher.buildGoogleFaviconUrl(host) else null,
                isLoading = norm.isNotBlank(),
                isIncognito = incognito
            )
        )
        activeTabId = newId
        showHistoryPanel = false
        showBookmarksPanel = false
        showDownloadsPanel = false
    }

    fun closeTab(id: String) {
        crashedTabIds.remove(id)
        val removedView = webViews.remove(id)
        if (tabs.size <= 1) {
            updateTab(id) { BrowserTab(id = id, title = "New Tab", url = "") }
            safeDestroyWebView(removedView)
            return
        }
        val idx = tabs.indexOfFirst { it.id == id }
        tabs.removeAll { it.id == id }
        if (activeTabId == id) {
            activeTabId = tabs[(idx - 1).coerceAtLeast(0)].id
        }
        safeDestroyWebView(removedView)
    }

    LaunchedEffect(pendingUrl) {
        if (!pendingUrl.isNullOrBlank()) {
            if (activeTab.url.isBlank()) navigateCurrentTab(pendingUrl)
            else openNewTab(pendingUrl)
            onConsumePendingUrl()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { customViewCallback?.onCustomViewHidden() }
            val toDestroy = webViews.values.toList()
            webViews.clear()
            toDestroy.forEach { safeDestroyWebView(it) }
        }
    }

    val isBookmarked = remember(activeTab.url, bookmarks) {
        activeTab.url.isNotBlank() && bookmarks.any { it.url == activeTab.url }
    }

    // Authentic Chrome Dark Mode charcoal hierarchy (#171717 tab strip -> #292929 active tab & toolbar -> #1B1B1B pill omnibox -> #212121 page)
    val chromeStripBg = if (activeTab.isIncognito) Color(0xFF141414) else Color(0xFF171717)
    val chromeToolbarBg = if (activeTab.isIncognito) Color(0xFF242424) else Color(0xFF292929)
    val chromeOmniboxBg = if (activeTab.isIncognito) Color(0xFF181818) else Color(0xFF1B1B1B)
    val chromeDivider = Color(0xFF3A3A3A)

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Authentic Chrome Tab Strip (curved-top active tab merges seamlessly into #292929 toolbar)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .background(chromeStripBg)
                    .padding(start = 8.dp, end = 8.dp, top = 6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    tabs.forEachIndexed { idx, tab ->
                        val isSelected = tab.id == activeTab.id
                        val nextSelected = tabs.getOrNull(idx + 1)?.id == activeTab.id
                        val tabShape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
                        Row(
                            modifier = Modifier
                                .width(196.dp)
                                .height(34.dp)
                                .clip(tabShape)
                                .background(
                                    if (isSelected) chromeToolbarBg
                                    else Color.Transparent
                                )
                                .desktopHover(
                                    tabShape,
                                    if (isSelected) Color.Transparent else Color.White.copy(alpha = 0.08f)
                                )
                                .clickable {
                                    activeTabId = tab.id
                                    showHistoryPanel = false
                                    showBookmarksPanel = false
                                    showDownloadsPanel = false
                                }
                                .padding(horizontal = 10.dp)
                                .testTag("browser_tab_${tab.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            when {
                                tab.isLoading -> CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                tab.isIncognito -> Icon(
                                    Icons.Rounded.PrivacyTip,
                                    contentDescription = "Incognito",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                !tab.faviconUrl.isNullOrBlank() -> WebAppIconBadge(
                                    iconUrl = tab.faviconUrl,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    size = 16.dp
                                )
                                else -> Icon(
                                    Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = Color(0xFFB8B8B8),
                                    modifier = Modifier.size(15.dp)
                                )
                            }

                            Text(
                                text = tab.title,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (isSelected) Color.White else Color(0xFFC2C2C2),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .desktopHover(CircleShape, Color.White.copy(alpha = 0.14f))
                                    .clickable { closeTab(tab.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close tab",
                                    tint = if (isSelected) Color.White.copy(alpha = 0.85f) else Color(0xFF9E9E9E),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        if (!isSelected && !nextSelected && idx < tabs.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .padding(bottom = 8.dp)
                                    .width(1.dp)
                                    .height(16.dp)
                                    .background(Color(0xFF3A3A3A))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    // Chrome Circular '+' New Tab Button
                    Box(
                        modifier = Modifier
                            .padding(bottom = 4.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .desktopHover(CircleShape, Color.White.copy(alpha = 0.12f))
                            .clickable { openNewTab(incognito = false) }
                            .testTag("browser_new_tab_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "New Tab", tint = Color.White, modifier = Modifier.size(17.dp))
                    }

                    // Quick Incognito Tab Button
                    Box(
                        modifier = Modifier
                            .padding(bottom = 4.dp, start = 2.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .desktopHover(CircleShape, Color.White.copy(alpha = 0.12f))
                            .clickable { openNewTab(incognito = true) }
                            .testTag("browser_new_incognito_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.PrivacyTip,
                            contentDescription = "New Incognito Tab",
                            tint = Color(0xFFC8C8C8),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // 2. Authentic Chrome Navigation & Pill Omnibox Toolbar (#292929)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .background(chromeToolbarBg)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                IconButton(onClick = { webViews[activeTab.id]?.goBack() }, enabled = activeTab.canGoBack, modifier = Modifier.size(34.dp).clip(CircleShape).desktopHover(CircleShape, Color.White.copy(alpha = 0.10f))) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = if (activeTab.canGoBack) Color.White else Color.White.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = { webViews[activeTab.id]?.goForward() }, enabled = activeTab.canGoForward, modifier = Modifier.size(34.dp).clip(CircleShape).desktopHover(CircleShape, Color.White.copy(alpha = 0.10f))) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Forward",
                        tint = if (activeTab.canGoForward) Color.White else Color.White.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = {
                        if (activeTab.isLoading) webViews[activeTab.id]?.stopLoading()
                        else webViews[activeTab.id]?.reload()
                    },
                    modifier = Modifier.size(34.dp).clip(CircleShape).desktopHover(CircleShape, Color.White.copy(alpha = 0.10f))
                ) {
                    Icon(
                        if (activeTab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                        contentDescription = "Reload",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = {
                        updateTab(activeTab.id) {
                            it.copy(url = "", title = if (it.isIncognito) "Incognito Tab" else "New Tab", faviconUrl = null, isLoading = false)
                        }
                        addressInput = ""
                    },
                    modifier = Modifier.size(34.dp).clip(CircleShape).desktopHover(CircleShape, Color.White.copy(alpha = 0.10f))
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = "Home", tint = Color.White, modifier = Modifier.size(18.dp))
                }

                // Full-Pill Chrome Omnibox (#1B1B1B) with inline Install WebApp + Bookmark Star inside the right edge
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(chromeOmniboxBg)
                        .border(1.dp, Color(0xFF3E3E3E), RoundedCornerShape(17.dp))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (activeTab.isIncognito) Icons.Rounded.PrivacyTip
                        else if (activeTab.url.startsWith("https://")) Icons.Rounded.Lock else Icons.Rounded.Search,
                        contentDescription = "Security status",
                        tint = when {
                            activeTab.isIncognito -> Color.White
                            activeTab.url.startsWith("https://") -> Color(0xFF22C55E)
                            else -> Color(0xFFB0B0B0)
                        },
                        modifier = Modifier.size(15.dp)
                    )

                    BasicTextField(
                        value = addressInput,
                        onValueChange = { addressInput = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White,
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { navigateCurrentTab(addressInput) }),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (addressInput.isEmpty()) {
                                    Text(
                                        text = if (activeTab.isIncognito) "Private browsing — history is not saved..."
                                        else "Search Google or type a URL",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF9E9E9E)
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("browser_omnibox_input")
                    )

                    // Inline Chrome Omnibox Install-as-App icon
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .desktopHover(CircleShape, Color.White.copy(alpha = 0.12f))
                            .clickable { showInstallDialog = true }
                            .testTag("browser_install_webapp_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.InstallDesktop,
                            contentDescription = "Install Website as Desktop App",
                            tint = Color(0xFFD0D0D0),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Inline Chrome Omnibox Bookmark Star
                    if (activeTab.url.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .desktopHover(CircleShape, Color.White.copy(alpha = 0.12f))
                                .clickable {
                                    val host = WebMetadataFetcher.extractHost(activeTab.url)
                                    onToggleBookmark(
                                        activeTab.title,
                                        activeTab.url,
                                        activeTab.faviconUrl ?: WebMetadataFetcher.buildGoogleFaviconUrl(host)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = "Bookmark page",
                                tint = if (isBookmarked) MaterialTheme.colorScheme.primary else Color(0xFFD0D0D0),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                // Ad & Popup Blocker Shield Pill
                Row(
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            if (adBlockerEnabled) Color(0xFF16C784).copy(alpha = 0.22f)
                            else Color(0xFF353535)
                        )
                        .clickable(onClick = onToggleAdBlocker)
                        .padding(horizontal = 8.dp)
                        .testTag("browser_adblock_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = "Ad & Popup Blocker",
                        tint = if (adBlockerEnabled) Color(0xFF22C55E) else Color(0xFFB8B8B8),
                        modifier = Modifier.size(15.dp)
                    )
                    if (adBlockerEnabled && activeTab.blockedAdsCount > 0) {
                        Text(
                            text = "${activeTab.blockedAdsCount}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF22C55E)
                        )
                    }
                }

                // Downloads Manager Button
                IconButton(
                    onClick = {
                        showDownloadsPanel = !showDownloadsPanel
                        showHistoryPanel = false
                        showBookmarksPanel = false
                    },
                    modifier = Modifier.size(34.dp).clip(CircleShape).desktopHover(CircleShape, Color.White.copy(alpha = 0.10f)).testTag("browser_downloads_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Downloads Manager",
                        tint = if (showDownloadsPanel) MaterialTheme.colorScheme.primary else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Desktop / Mobile UA Toggle
                IconButton(
                    onClick = {
                        val nextDesktop = !activeTab.desktopMode
                        updateTab(activeTab.id) { it.copy(desktopMode = nextDesktop) }
                        webViews[activeTab.id]?.let { wv ->
                            wv.settings.userAgentString = if (nextDesktop) DESKTOP_CHROME_UA else null
                            wv.settings.useWideViewPort = nextDesktop
                            wv.settings.loadWithOverviewMode = nextDesktop
                            wv.reload()
                        }
                    },
                    modifier = Modifier.size(34.dp).clip(CircleShape).desktopHover(CircleShape, Color.White.copy(alpha = 0.10f))
                ) {
                    Icon(
                        imageVector = if (activeTab.desktopMode) Icons.Rounded.Computer else Icons.Rounded.PhoneAndroid,
                        contentDescription = "Toggle Desktop Site",
                        tint = if (activeTab.desktopMode) Color.White else Color(0xFF9E9E9E),
                        modifier = Modifier.size(18.dp)
                    )
                }

                // 3-Dot Chrome Menu
                Box {
                    IconButton(
                        onClick = { showOverflowMenu = true },
                        modifier = Modifier.size(34.dp).clip(CircleShape).desktopHover(CircleShape, Color.White.copy(alpha = 0.10f)).testTag("browser_menu_button")
                    ) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Browser Menu", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = showOverflowMenu, onDismissRequest = { showOverflowMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("New Tab") },
                            leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            onClick = { showOverflowMenu = false; openNewTab(incognito = false) }
                        )
                        DropdownMenuItem(
                            text = { Text("New Incognito Tab") },
                            leadingIcon = { Icon(Icons.Rounded.PrivacyTip, contentDescription = null) },
                            onClick = { showOverflowMenu = false; openNewTab(incognito = true) }
                        )
                        DropdownMenuItem(
                            text = { Text("Install Website as Desktop App...") },
                            leadingIcon = { Icon(Icons.Rounded.InstallDesktop, contentDescription = null) },
                            onClick = { showOverflowMenu = false; showInstallDialog = true }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(if (adBlockerEnabled) "Ad & Popup Blocker: ON" else "Ad & Popup Blocker: OFF") },
                            leadingIcon = { Icon(Icons.Rounded.Shield, contentDescription = null) },
                            onClick = { showOverflowMenu = false; onToggleAdBlocker() }
                        )
                        DropdownMenuItem(
                            text = { Text("Downloads (${downloads.size})") },
                            leadingIcon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                showDownloadsPanel = true; showBookmarksPanel = false; showHistoryPanel = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Bookmarks (${bookmarks.size})") },
                            leadingIcon = { Icon(Icons.Rounded.Bookmark, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                showBookmarksPanel = true; showHistoryPanel = false; showDownloadsPanel = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("History (${history.size})") },
                            leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                showHistoryPanel = true; showBookmarksPanel = false; showDownloadsPanel = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Clear Browsing History") },
                            leadingIcon = { Icon(Icons.Rounded.DeleteSweep, contentDescription = null) },
                            onClick = { showOverflowMenu = false; onClearHistory() }
                        )
                    }
                }
            }

            // 3. Slim Chrome Bookmarks Bar (#292929)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .background(chromeToolbarBg)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (bookmarks.isEmpty()) {
                    defaultSpeedDial.take(6).forEach { site ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .desktopHover(RoundedCornerShape(12.dp), Color.White.copy(alpha = 0.10f))
                                .clickable { navigateCurrentTab(site.url) }
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WebAppIconBadge(
                                iconUrl = WebMetadataFetcher.buildGoogleFaviconUrl(WebMetadataFetcher.extractHost(site.url)),
                                accentColor = Color(site.accentHex),
                                size = 14.dp
                            )
                            Text(site.name, style = MaterialTheme.typography.labelSmall, color = Color(0xFFE0E0E0))
                        }
                    }
                } else {
                    bookmarks.forEach { bm ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .desktopHover(RoundedCornerShape(12.dp), Color.White.copy(alpha = 0.10f))
                                .clickable { navigateCurrentTab(bm.url) }
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WebAppIconBadge(iconUrl = bm.faviconUrl, accentColor = MaterialTheme.colorScheme.primary, size = 14.dp)
                            Text(bm.title.take(22), style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                }
            }

            if (activeTab.isLoading && activeTab.progress in 1..99) {
                LinearProgressIndicator(progress = { activeTab.progress / 100f }, modifier = Modifier.fillMaxWidth().height(2.dp))
            } else {
                HorizontalDivider(color = chromeDivider)
            }

            // 4. Browser Viewport
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                when {
                    showDownloadsPanel -> {
                        BrowserDownloadsPanel(
                            downloads = downloads,
                            onOpenDownloadsFolder = onOpenDownloadsFolder,
                            onOpenFile = onOpenDownloadedFile,
                            onClear = onClearDownloads,
                            onClose = { showDownloadsPanel = false }
                        )
                    }
                    showHistoryPanel -> {
                        BrowserListPanel(
                            title = "Browsing History",
                            emptyMessage = "No visited pages recorded yet.",
                            items = history.map { Triple(it.title, it.url, it.faviconUrl) },
                            onSelectUrl = { navigateCurrentTab(it) },
                            onClose = { showHistoryPanel = false },
                            actionLabel = "Clear All",
                            onAction = onClearHistory
                        )
                    }
                    showBookmarksPanel -> {
                        BrowserListPanel(
                            title = "Saved Bookmarks",
                            emptyMessage = "Click the bookmark star in the address bar to save favorite pages.",
                            items = bookmarks.map { Triple(it.title, it.url, it.faviconUrl) },
                            onSelectUrl = { navigateCurrentTab(it) },
                            onClose = { showBookmarksPanel = false }
                        )
                    }
                    activeTab.url.isBlank() -> {
                        ChromeNewTabPage(
                            isIncognito = activeTab.isIncognito,
                            installedWebApps = installedWebApps,
                            onSearchOrUrl = { navigateCurrentTab(it) },
                            onOpenWebApp = onOpenWebApp,
                            onInstallCustomClick = { showInstallDialog = true }
                        )
                    }
                    crashedTabIds[activeTab.id] == true -> {
                        Box(
                            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(38.dp)
                                )
                                Text(
                                    text = "This tab ran out of memory",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = "Bansify isolated the web process crash so your desktop stayed running smoothly.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Button(onClick = {
                                    crashedTabIds.remove(activeTab.id)
                                    tabReloadNonce++
                                }) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Reload Tab")
                                }
                            }
                        }
                    }
                    else -> {
                        val tabId = activeTab.id
                        val tabIsIncognito = activeTab.isIncognito
                        val tabDesktopMode = activeTab.desktopMode
                        val tabInitialUrl = activeTab.url

                        key(tabId, tabReloadNonce) {
                            AndroidView(
                                factory = { context ->
                                    val cached = webViews[tabId]
                                    if (cached != null) {
                                        // Prevent IllegalStateException: The specified child already has a parent
                                        (cached.parent as? ViewGroup)?.removeView(cached)
                                        cached
                                    } else {
                                        WebView(context).apply {
                                            layoutParams = ViewGroup.LayoutParams(
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                ViewGroup.LayoutParams.MATCH_PARENT
                                            )
                                            configureSecureDesktopWebView(this, tabDesktopMode)

                                            // Raise unfocused browser window immediately when clicking inside WebView
                                            setOnTouchListener { _, event ->
                                                if (event?.action == MotionEvent.ACTION_DOWN) {
                                                    currentOnWindowFocusRequest()
                                                }
                                                false
                                            }

                                            setDownloadListener { dlUrl, _, contentDisposition, mimeType, _ ->
                                                currentOnStartDownload(dlUrl, contentDisposition, mimeType)
                                            }

                                            webViewClient = object : WebViewClient() {
                                                override fun shouldInterceptRequest(
                                                    view: WebView?,
                                                    request: WebResourceRequest?
                                                ): WebResourceResponse? {
                                                    val reqUrl = request?.url?.toString()
                                                    if (currentAdBlockerEnabled && AdBlockEngine.shouldBlockUrl(reqUrl)) {
                                                        view?.post {
                                                            updateTab(tabId) {
                                                                it.copy(blockedAdsCount = it.blockedAdsCount + 1)
                                                            }
                                                        }
                                                        return AdBlockEngine.emptyBlockedResponse()
                                                    }
                                                    return super.shouldInterceptRequest(view, request)
                                                }

                                                override fun shouldOverrideUrlLoading(
                                                    view: WebView?,
                                                    request: WebResourceRequest?
                                                ): Boolean {
                                                    val target = request?.url?.toString() ?: return true
                                                    if (currentAdBlockerEnabled && AdBlockEngine.shouldBlockUrl(target)) {
                                                        return true
                                                    }
                                                    return !WebMetadataFetcher.isSafeWebUrl(target)
                                                }

                                                override fun onPageFinished(view: WebView?, url: String?) {
                                                    val finishedUrl = url ?: return
                                                    val host = WebMetadataFetcher.extractHost(finishedUrl)
                                                    val fav = WebMetadataFetcher.buildGoogleFaviconUrl(host)
                                                    val pageTitle = view?.title?.takeIf { it.isNotBlank() }
                                                        ?: WebMetadataFetcher.friendlyNameFromHost(host)
                                                    updateTab(tabId) {
                                                        it.copy(
                                                            url = finishedUrl,
                                                            title = pageTitle,
                                                            faviconUrl = fav,
                                                            isLoading = false,
                                                            progress = 100,
                                                            canGoBack = view?.canGoBack() == true,
                                                            canGoForward = view?.canGoForward() == true
                                                        )
                                                    }
                                                    if (!tabIsIncognito) {
                                                        currentOnRecordHistory(pageTitle, finishedUrl, fav)
                                                    }
                                                }

                                                override fun onRenderProcessGone(
                                                    view: WebView?,
                                                    detail: RenderProcessGoneDetail?
                                                ): Boolean {
                                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                                        detail?.didCrash()
                                                    }
                                                    val deadView = webViews.remove(tabId) ?: view
                                                    safeDestroyWebView(deadView)
                                                    crashedTabIds[tabId] = true
                                                    updateTab(tabId) { it.copy(isLoading = false) }
                                                    // Return true so Android never terminates the launcher process
                                                    return true
                                                }
                                            }

                                            webChromeClient = object : WebChromeClient() {
                                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                                    updateTab(tabId) {
                                                        it.copy(progress = newProgress, isLoading = newProgress < 100)
                                                    }
                                                }

                                                override fun onReceivedTitle(view: WebView?, title: String?) {
                                                    if (!title.isNullOrBlank()) {
                                                        updateTab(tabId) { it.copy(title = title) }
                                                    }
                                                }

                                                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                                    customFullscreenView = view
                                                    customViewCallback = callback
                                                }

                                                override fun onHideCustomView() {
                                                    customFullscreenView = null
                                                    customViewCallback?.onCustomViewHidden()
                                                    customViewCallback = null
                                                }
                                            }

                                            if (WebMetadataFetcher.isSafeWebUrl(tabInitialUrl)) {
                                                loadUrl(tabInitialUrl)
                                            }
                                            webViews[tabId] = this
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }

        customFullscreenView?.let { fsView ->
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                AndroidView(
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            (fsView.parent as? ViewGroup)?.removeView(fsView)
                            addView(fsView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = {
                        customFullscreenView = null
                        customViewCallback?.onCustomViewHidden()
                        customViewCallback = null
                    },
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.65f))
                ) {
                    Icon(Icons.Rounded.CloseFullscreen, contentDescription = "Exit Fullscreen", tint = Color.White)
                }
            }
        }
    }

    if (showInstallDialog) {
        InstallWebAppDialog(
            initialUrl = activeTab.url.ifBlank { "https://" },
            initialTitle = activeTab.title.takeIf { it != "New Tab" && it != "Incognito Tab" } ?: "",
            initialIconUrl = activeTab.faviconUrl ?: "",
            onDismiss = { showInstallDialog = false },
            onConfirmInstall = { name, url, iconUrl, pinDesktop, pinTaskbar, desktopUa ->
                showInstallDialog = false
                onInstallWebApp(name, url, iconUrl, pinDesktop, pinTaskbar, desktopUa)
            }
        )
    }
}

@Composable
private fun BrowserDownloadsPanel(
    downloads: List<DownloadRecordEntity>,
    onOpenDownloadsFolder: () -> Unit,
    onOpenFile: (String) -> Unit,
    onClear: () -> Unit,
    onClose: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Downloads (C:\\Downloads)", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpenDownloadsFolder) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Show in Explorer")
                }
                if (downloads.isNotEmpty()) {
                    OutlinedButton(onClick = onClear) { Text("Clear List") }
                }
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Close Downloads") }
            }
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        if (downloads.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "No downloads yet. Any file you download in Bansify Browser saves directly into C:\\Downloads.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(downloads, key = { it.id }) { dl ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable(enabled = dl.status == "Completed") { onOpenFile(dl.relativePath) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dl.fileName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${dl.status} • ${formatDownloadSize(dl.sizeBytes)} • C:\\${dl.relativePath.replace("/", "\\")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (dl.status == "Completed") {
                            TextButton(onClick = { onOpenFile(dl.relativePath) }) { Text("Open") }
                        }
                    }
                }
            }
        }
    }
}

private fun formatDownloadSize(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
    bytes >= 1024 -> "${bytes / 1024} KB"
    else -> "$bytes B"
}

@Composable
private fun ChromeNewTabPage(
    isIncognito: Boolean,
    installedWebApps: List<InstalledWebAppEntity>,
    onSearchOrUrl: (String) -> Unit,
    onOpenWebApp: (InstalledWebAppEntity) -> Unit,
    onInstallCustomClick: () -> Unit
) {
    var query by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isIncognito) Color(0xFF1A1A1A) else MaterialTheme.colorScheme.surface)
            .padding(horizontal = 24.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (isIncognito) "Incognito Mode" else "Bansify Browser",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White
        )
        Text(
            text = if (isIncognito) "Private session active • Pages visited here are not recorded in History"
            else "Ad & Popup Blocker active • Downloads to C:\\Downloads • Install any site as a Windows app",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(0.75f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(23.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(23.dp))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFFB8B8B8), modifier = Modifier.size(20.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { onSearchOrUrl(query) }),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search Google or type a URL",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF9E9E9E)
                                )
                            }
                            inner()
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Button(
                onClick = onInstallCustomClick,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.height(46.dp).testTag("ntp_install_custom_app")
            ) {
                Icon(Icons.Rounded.InstallDesktop, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Install Any Site")
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 104.dp),
            contentPadding = PaddingValues(6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(0.85f).weight(1f)
        ) {
            items(defaultSpeedDial, key = { it.url }) { site ->
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .desktopHover(RoundedCornerShape(12.dp), Color.White.copy(alpha = 0.08f))
                        .clickable { onSearchOrUrl(site.url) }
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    WebAppIconBadge(
                        iconUrl = WebMetadataFetcher.buildGoogleFaviconUrl(WebMetadataFetcher.extractHost(site.url)),
                        accentColor = Color(site.accentHex),
                        size = 42.dp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(site.name, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
            }

            items(installedWebApps.take(8), key = { "inst_${it.id}" }) { app ->
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .desktopHover(RoundedCornerShape(12.dp), Color.White.copy(alpha = 0.10f))
                        .clickable { onOpenWebApp(app) }
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    WebAppIconBadge(iconUrl = app.iconUrl, accentColor = Color(app.accentHex), size = 42.dp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(app.name, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun BrowserListPanel(
    title: String,
    emptyMessage: String,
    items: List<Triple<String, String, String>>,
    onSelectUrl: (String) -> Unit,
    onClose: () -> Unit,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (actionLabel != null && onAction != null) OutlinedButton(onClick = onAction) { Text(actionLabel) }
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = "Close Panel") }
            }
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        if (items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(emptyMessage, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(items) { (itemTitle, url, fav) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { onSelectUrl(url) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WebAppIconBadge(iconUrl = fav, accentColor = MaterialTheme.colorScheme.primary, size = 28.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(itemTitle, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InstallWebAppDialog(
    initialUrl: String,
    initialTitle: String,
    initialIconUrl: String,
    onDismiss: () -> Unit,
    onConfirmInstall: (name: String, url: String, iconUrl: String, pinDesktop: Boolean, pinTaskbar: Boolean, desktopUa: Boolean) -> Unit
) {
    var urlInput by remember { mutableStateOf(initialUrl) }
    var appNameInput by remember { mutableStateOf(initialTitle) }
    var iconUrlInput by remember { mutableStateOf(initialIconUrl) }
    var pinToDesktop by remember { mutableStateOf(true) }
    var pinToTaskbar by remember { mutableStateOf(true) }
    var useDesktopMode by remember { mutableStateOf(true) }
    var isFetching by remember { mutableStateOf(false) }
    var fetchStatus by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    fun runAutoFetch() {
        val candidate = urlInput.trim()
        if (candidate.isBlank() || candidate == "https://") {
            fetchStatus = "Enter a website URL first (e.g. https://canva.com)"
            return
        }
        scope.launch {
            isFetching = true
            fetchStatus = "Auto-fetching icon & app name..."
            val meta = WebMetadataFetcher.fetchMetadata(candidate, appNameInput.takeIf { it.isNotBlank() })
            urlInput = meta.normalizedUrl
            appNameInput = meta.suggestedName
            iconUrlInput = meta.iconUrl
            isFetching = false
            fetchStatus = "Fetched metadata from ${meta.host} — you can edit name or icon below."
        }
    }

    LaunchedEffect(Unit) {
        if (initialUrl.length > 10 && WebMetadataFetcher.isSafeWebUrl(initialUrl)) runAutoFetch()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WebAppIconBadge(iconUrl = iconUrlInput.takeIf { it.isNotBlank() }, accentColor = MaterialTheme.colorScheme.primary, size = 42.dp)
                Column {
                    Text("Install Website as Desktop App", style = MaterialTheme.typography.titleMedium)
                    Text("Runs as a native-style Windows WebApp window", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("Website URL") },
                        placeholder = { Text("https://example.com") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("install_dialog_url_input")
                    )
                    OutlinedButton(
                        onClick = { runAutoFetch() },
                        enabled = !isFetching,
                        modifier = Modifier.testTag("install_dialog_autofetch_button")
                    ) {
                        if (isFetching) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Auto-Fetch")
                        }
                    }
                }

                if (fetchStatus != null) {
                    Text(fetchStatus!!, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }

                OutlinedTextField(
                    value = appNameInput,
                    onValueChange = { appNameInput = it },
                    label = { Text("App Name (Auto-detected or Manual)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("install_dialog_name_input")
                )

                OutlinedTextField(
                    value = iconUrlInput,
                    onValueChange = { iconUrlInput = it },
                    label = { Text("Icon URL (Auto-fetched Favicon / Custom PNG)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = pinToDesktop, onCheckedChange = { pinToDesktop = it })
                    Text("Create Desktop Shortcut", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = pinToTaskbar, onCheckedChange = { pinToTaskbar = it })
                    Text("Pin to Taskbar", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = useDesktopMode, onCheckedChange = { useDesktopMode = it })
                    Text("Use Desktop PC Mode (Recommended for TV)", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmInstall(
                        appNameInput.ifBlank { WebMetadataFetcher.friendlyNameFromHost(WebMetadataFetcher.extractHost(urlInput)) },
                        urlInput,
                        iconUrlInput,
                        pinToDesktop,
                        pinToTaskbar,
                        useDesktopMode
                    )
                },
                enabled = urlInput.trim().length > 4 && urlInput.trim() != "https://",
                modifier = Modifier.testTag("install_dialog_confirm_button")
            ) { Text("Install App") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
