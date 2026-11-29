package com.bansify.computer.ui.desktop

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.util.LruCache
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.bansify.computer.model.AppKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun BansifyLogoIcon(
    modifier: Modifier = Modifier,
    size: Dp = 26.dp
) {
    ComposeCanvas(modifier = modifier.size(size)) {
        val gap = this.size.width * 0.08f
        val cell = (this.size.width - gap) / 2f
        val radius = CornerRadius(cell * 0.20f, cell * 0.20f)

        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF4CC9FF), Color(0xFF2589FF))),
            topLeft = Offset(0f, 0f),
            size = Size(cell, cell),
            cornerRadius = radius
        )
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF67E8F9), Color(0xFF38BDF8))),
            topLeft = Offset(cell + gap, 0f),
            size = Size(cell, cell),
            cornerRadius = radius
        )
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF1D4ED8))),
            topLeft = Offset(0f, cell + gap),
            size = Size(cell, cell),
            cornerRadius = radius
        )
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7))),
            topLeft = Offset(cell + gap, cell + gap),
            size = Size(cell, cell),
            cornerRadius = radius
        )
    }
}

@Composable
fun SystemAppIconBadge(
    kind: AppKind,
    size: Dp = 42.dp,
    webAppIconUrl: String? = null,
    webAppAccentHex: Long = 0xFF1E7AE8,
    modifier: Modifier = Modifier
) {
    if (kind == AppKind.WEB_APP) {
        WebAppIconBadge(
            iconUrl = webAppIconUrl,
            accentColor = Color(webAppAccentHex),
            size = size,
            modifier = modifier
        )
        return
    }

    val shape = RoundedCornerShape(size * 0.24f)
    val (colors, icon) = when (kind) {
        AppKind.BANSIFY_STORE -> Pair(
            listOf(Color(0xFF0EA5E9), Color(0xFF2563EB)),
            Icons.Rounded.ShoppingBag
        )
        AppKind.BANSIFY_BROWSER -> Pair(
            listOf(Color(0xFF4285F4), Color(0xFF34A853), Color(0xFFFBBC05)),
            Icons.Rounded.Public
        )
        AppKind.FILE_EXPLORER -> Pair(
            listOf(Color(0xFFFACC15), Color(0xFFD97706)),
            Icons.Rounded.Folder
        )
        AppKind.RECYCLE_BIN -> Pair(
            listOf(Color(0xFF6E6E6E), Color(0xFF444444)),
            Icons.Rounded.DeleteOutline
        )
        AppKind.NOTEPAD -> Pair(
            listOf(Color(0xFF38BDF8), Color(0xFF0284C7)),
            Icons.Rounded.Description
        )
        AppKind.CALCULATOR -> Pair(
            listOf(Color(0xFF525252), Color(0xFF2E2E2E)),
            Icons.Rounded.Calculate
        )
        AppKind.TERMINAL -> Pair(
            listOf(Color(0xFF3A3A3A), Color(0xFF1E1E1E)),
            Icons.Rounded.Terminal
        )
        AppKind.SETTINGS -> Pair(
            listOf(Color(0xFF6366F1), Color(0xFF4F46E5)),
            Icons.Rounded.Settings
        )
        AppKind.TASK_MANAGER -> Pair(
            listOf(Color(0xFF10B981), Color(0xFF047857)),
            Icons.Rounded.MonitorHeart
        )
        AppKind.ANDROID_APPS -> Pair(
            listOf(Color(0xFF22C55E), Color(0xFF15803D)),
            Icons.Rounded.Apps
        )
        AppKind.MEDIA_VIEWER -> Pair(
            listOf(Color(0xFFEC4899), Color(0xFF8B5CF6)),
            Icons.Rounded.PermMedia
        )
        AppKind.WEB_APP -> Pair(
            listOf(Color(0xFF1E7AE8), Color(0xFF2563EB)),
            Icons.Rounded.Language
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(colors)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = kind.name,
            tint = Color.White,
            modifier = Modifier.size(size * 0.68f)
        )
    }
}

@Composable
fun WebAppIconBadge(
    iconUrl: String?,
    accentColor: Color,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var iconLoaded by remember(iconUrl) { mutableStateOf(false) }
    val fallbackShape = RoundedCornerShape(size * 0.24f)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Show clean fallback badge ONLY while loading or when no icon URL is available
        if (!iconLoaded) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(fallbackShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                accentColor.copy(alpha = 0.85f),
                                accentColor.copy(alpha = 0.55f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.60f)
                )
            }
        }
        if (!iconUrl.isNullOrBlank()) {
            val request = remember(iconUrl) {
                ImageRequest.Builder(context)
                    .data(iconUrl)
                    .size(96, 96)
                    .allowRgb565(true)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = "Web app icon",
                contentScale = ContentScale.Fit,
                onSuccess = { iconLoaded = true },
                onError = { iconLoaded = false },
                modifier = Modifier.size(size)
            )
        }
    }
}

@Composable
fun AndroidDrawableIcon(
    packageName: String,
    contentDescription: String,
    size: Dp = 46.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current.applicationContext
    val gen = AppIconBitmapCache.trimGeneration
    var imageBitmap by remember(packageName, gen) {
        mutableStateOf<ImageBitmap?>(AppIconBitmapCache.getCached(packageName)?.asImageBitmap())
    }

    LaunchedEffect(packageName, gen) {
        if (imageBitmap == null) {
            val bmp = withContext(Dispatchers.IO) {
                AppIconBitmapCache.loadForPackage(context, packageName)
            }
            if (bmp != null && !bmp.isRecycled) {
                imageBitmap = bmp.asImageBitmap()
            }
        }
    }

    val loaded = imageBitmap
    if (loaded != null) {
        // Respect each app icon's natural silhouette (circle, squircle, 3D icon, transparent edges)
        Image(
            bitmap = loaded,
            contentDescription = contentDescription,
            modifier = modifier.size(size),
            contentScale = ContentScale.Fit
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(size * 0.24f))
                .background(Color(0xFF2E2E2E)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = contentDescription,
                tint = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(size * 0.62f)
            )
        }
    }
}

/**
 * Bounded lazy Android app icon cache (3 MB cap, 96x96 max) that loads icons on-demand
 * via PackageManager without retaining heavy Drawables in ViewModel state, and evicts on onTrimMemory.
 */
object AppIconBitmapCache {
    private const val MAX_ICON_PX = 96
    private const val MAX_CACHE_BYTES = 3 * 1024 * 1024 // Strict 3 MB cap (~85 crisp 96x96 icons)

    private val cache = object : LruCache<String, Bitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount.coerceAtLeast(1)
    }

    private val _trimGeneration = mutableIntStateOf(0)
    val trimGeneration: Int
        get() = _trimGeneration.intValue

    fun getCached(packageName: String): Bitmap? {
        val bmp = cache.get(packageName)
        return if (bmp != null && !bmp.isRecycled) bmp else null
    }

    fun loadForPackage(context: Context, packageName: String): Bitmap? {
        getCached(packageName)?.let { return it }
        val rendered = runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
                val src = drawable.bitmap
                if (src.width <= MAX_ICON_PX && src.height <= MAX_ICON_PX) {
                    src.copy(Bitmap.Config.ARGB_8888, false) ?: src
                } else {
                    Bitmap.createScaledBitmap(src, MAX_ICON_PX, MAX_ICON_PX, true)
                }
            } else {
                val w = drawable.intrinsicWidth.coerceIn(48, MAX_ICON_PX)
                val h = drawable.intrinsicHeight.coerceIn(48, MAX_ICON_PX)
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                drawable.setBounds(0, 0, canvas.width, canvas.height)
                drawable.draw(canvas)
                bmp
            }
        }.getOrNull() ?: return null
        cache.put(packageName, rendered)
        return rendered
    }

    fun trimHalf() {
        cache.trimToSize(MAX_CACHE_BYTES / 2)
    }

    fun clear() {
        cache.evictAll()
        _trimGeneration.intValue += 1
    }
}
