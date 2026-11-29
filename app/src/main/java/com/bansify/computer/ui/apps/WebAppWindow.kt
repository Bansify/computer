package com.bansify.computer.ui.apps

import android.annotation.SuppressLint
import android.os.Build
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.bansify.computer.data.repository.WebMetadataFetcher
import com.bansify.computer.ui.desktop.WindowsTooltipAnchor
import com.bansify.computer.ui.desktop.desktopHover

const val DESKTOP_CHROME_UA =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

/**
 * Shared controller connecting a floating Web App's unified titlebar controls
 * (Back/Forward/Reload + Options menu) to its underlying WebView without a second toolbar row.
 */
@Stable
class WebAppTitleBarController(
    val initialUrl: String,
    initialDesktopMode: Boolean,
    val onOpenInBrowser: (String) -> Unit
) {
    internal var webView: WebView? = null
    var currentUrl by mutableStateOf(initialUrl)
    var canGoBack by mutableStateOf(false)
    var canGoForward by mutableStateOf(false)
    var isLoading by mutableStateOf(true)
    var progress by mutableIntStateOf(0)
    var desktopMode by mutableStateOf(initialDesktopMode)
    var zoomPercent by mutableIntStateOf(100)

    fun goBack() {
        webView?.goBack()
    }

    fun goForward() {
        webView?.goForward()
    }

    fun reload() {
        webView?.reload()
    }

    fun goHome() {
        if (WebMetadataFetcher.isSafeWebUrl(initialUrl)) {
            webView?.loadUrl(initialUrl)
        }
    }

    fun zoomOut() {
        zoomPercent = (zoomPercent - 10).coerceAtLeast(60)
        webView?.settings?.textZoom = zoomPercent
    }

    fun zoomIn() {
        zoomPercent = (zoomPercent + 10).coerceAtMost(180)
        webView?.settings?.textZoom = zoomPercent
    }

    fun toggleDesktopMode() {
        desktopMode = !desktopMode
        webView?.let { wv ->
            wv.settings.userAgentString = if (desktopMode) DESKTOP_CHROME_UA else null
            wv.settings.useWideViewPort = desktopMode
            wv.settings.loadWithOverviewMode = desktopMode
            wv.reload()
        }
    }

    fun openCurrentInBrowser() {
        onOpenInBrowser(currentUrl)
    }
}

/**
 * Compact Web App navigation + Options menu integrated directly into DesktopWindowFrame's single 44dp titlebar.
 */
@Composable
fun WebAppTitleBarActions(
    controller: WebAppTitleBarController,
    accentColor: Color
) {
    var showOptionsMenu by remember { mutableStateOf(false) }

    TitleBarCompactAction(
        icon = Icons.AutoMirrored.Rounded.ArrowBack,
        contentDescription = "Back",
        enabled = controller.canGoBack,
        onClick = { controller.goBack() }
    )
    TitleBarCompactAction(
        icon = Icons.AutoMirrored.Rounded.ArrowForward,
        contentDescription = "Forward",
        enabled = controller.canGoForward,
        onClick = { controller.goForward() }
    )
    TitleBarCompactAction(
        icon = Icons.Rounded.Refresh,
        contentDescription = "Reload",
        enabled = true,
        onClick = { controller.reload() }
    )

    Box {
        WindowsTooltipAnchor(tooltip = "App Options", yOffsetDp = 44.dp) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .desktopHover(CircleShape, Color.White.copy(alpha = 0.12f))
                    .clickable { showOptionsMenu = true }
                    .testTag("webapp_options_menu"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Web App Options",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        DropdownMenu(
            expanded = showOptionsMenu,
            onDismissRequest = { showOptionsMenu = false }
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                Text(
                    text = WebMetadataFetcher.extractHost(controller.currentUrl),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("App Home") },
                leadingIcon = { Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(18.dp)) },
                onClick = { showOptionsMenu = false; controller.goHome() }
            )
            // Inline Zoom Control Row inside Options Menu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Zoom", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = { controller.zoomOut() }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out", modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = "${controller.zoomPercent}%",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = { controller.zoomIn() }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in", modifier = Modifier.size(16.dp))
                    }
                }
            }
            DropdownMenuItem(
                text = { Text(if (controller.desktopMode) "Desktop Site (Active)" else "Mobile Site (Active)") },
                leadingIcon = {
                    Icon(
                        imageVector = if (controller.desktopMode) Icons.Rounded.Computer else Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        tint = if (controller.desktopMode) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = { showOptionsMenu = false; controller.toggleDesktopMode() },
                modifier = Modifier.testTag("webapp_toggle_ua")
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Open in Bansify Browser") },
                leadingIcon = { Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp)) },
                onClick = { showOptionsMenu = false; controller.openCurrentInBrowser() }
            )
        }
    }
}

@Composable
private fun TitleBarCompactAction(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    WindowsTooltipAnchor(tooltip = contentDescription, yOffsetDp = 44.dp) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .then(
                    if (enabled) Modifier
                        .desktopHover(CircleShape, Color.White.copy(alpha = 0.12f))
                        .clickable(onClick = onClick)
                    else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.34f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun WebAppWindowContent(
    appName: String,
    controller: WebAppTitleBarController,
    accentHex: Long,
    onTitleChanged: (String) -> Unit,
    onWindowFocusRequest: () -> Unit = {}
) {
    var renderCrashed by remember { mutableStateOf(false) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    val currentFocusRequest by rememberUpdatedState(onWindowFocusRequest)
    val currentTitleChanged by rememberUpdatedState(onTitleChanged)
    val accentColor = Color(accentHex)

    DisposableEffect(Unit) {
        onDispose {
            runCatching { customViewCallback?.onCustomViewHidden() }
            val wv = controller.webView
            controller.webView = null
            if (wv != null) {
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
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Slim 2dp loading indicator flush under the unified window titlebar (zero extra toolbar bar!)
            if (controller.isLoading && controller.progress in 1..99) {
                LinearProgressIndicator(
                    progress = { controller.progress / 100f },
                    color = accentColor,
                    modifier = Modifier.fillMaxWidth().height(2.dp)
                )
            }

            // Dedicated Secure WebView Surface with Render-Process Crash Recovery
            if (renderCrashed) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.surface),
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
                            text = "$appName paused to protect system memory",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = "The web renderer ran out of memory or closed unexpectedly. Your desktop stayed safe.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = {
                            renderCrashed = false
                            controller.isLoading = true
                            reloadNonce++
                        }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reload $appName")
                        }
                    }
                }
            } else {
                key(reloadNonce) {
                    AndroidView(
                        factory = { context ->
                            WebView(context).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                configureSecureDesktopWebView(this, controller.desktopMode)

                                // Raise unfocused window immediately when clicking inside WebView
                                setOnTouchListener { _, event ->
                                    if (event?.action == MotionEvent.ACTION_DOWN) {
                                        currentFocusRequest()
                                    }
                                    false
                                }

                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val target = request?.url?.toString() ?: return true
                                        return !WebMetadataFetcher.isSafeWebUrl(target)
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        controller.isLoading = false
                                        url?.let { controller.currentUrl = it }
                                        controller.canGoBack = view?.canGoBack() == true
                                        controller.canGoForward = view?.canGoForward() == true
                                    }

                                    override fun onRenderProcessGone(
                                        view: WebView?,
                                        detail: RenderProcessGoneDetail?
                                    ): Boolean {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                            detail?.didCrash()
                                        }
                                        val crashedView = view ?: controller.webView
                                        controller.webView = null
                                        renderCrashed = true
                                        controller.isLoading = false
                                        if (crashedView != null) {
                                            runCatching {
                                                (crashedView.parent as? ViewGroup)?.removeView(crashedView)
                                                crashedView.destroy()
                                            }
                                        }
                                        // Return true so Android never kills the Bansify launcher process
                                        return true
                                    }
                                }

                                webChromeClient = object : WebChromeClient() {
                                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                        controller.progress = newProgress
                                        controller.isLoading = newProgress < 100
                                    }

                                    override fun onReceivedTitle(view: WebView?, title: String?) {
                                        if (!title.isNullOrBlank()) {
                                            currentTitleChanged("$appName — ${title.take(32)}")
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

                                val loadTarget = controller.currentUrl
                                    .takeIf { WebMetadataFetcher.isSafeWebUrl(it) }
                                    ?: controller.initialUrl
                                if (WebMetadataFetcher.isSafeWebUrl(loadTarget)) {
                                    loadUrl(loadTarget)
                                }
                                controller.webView = this
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }
        }

        // Fullscreen HTML5 Video Overlay (YouTube, Netflix, etc. on Smart TV!)
        customFullscreenView?.let { fsView ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                AndroidView(
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            (fsView.parent as? ViewGroup)?.removeView(fsView)
                            addView(
                                fsView,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    IconButton(onClick = {
                        customFullscreenView = null
                        customViewCallback?.onCustomViewHidden()
                        customViewCallback = null
                    }) {
                        Icon(
                            Icons.Rounded.CloseFullscreen,
                            contentDescription = "Exit Video Fullscreen",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
fun configureSecureDesktopWebView(webView: WebView, desktopMode: Boolean) {
    runCatching {
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
    }
    webView.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = true
        mediaPlaybackRequiresUserGesture = false
        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        builtInZoomControls = true
        displayZoomControls = false
        useWideViewPort = desktopMode
        loadWithOverviewMode = desktopMode
        if (desktopMode) {
            userAgentString = DESKTOP_CHROME_UA
        }
        // Strict security boundaries
        allowFileAccess = false
        allowContentAccess = false
        javaScriptCanOpenWindowsAutomatically = false
        setSupportMultipleWindows(false)
    }
}
