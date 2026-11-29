package com.bansify.computer.ui.desktop

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.bansify.computer.model.AppKind

@Composable
fun BansifyLogoIcon(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    ComposeCanvas(modifier = modifier.size(size)) {
        val gap = this.size.width * 0.08f
        val cell = (this.size.width - gap) / 2f
        val radius = CornerRadius(cell * 0.18f, cell * 0.18f)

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
    size: Dp = 36.dp,
    webAppIconUrl: String? = null,
    webAppAccentHex: Long = 0xFF3898FF,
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

    val shape = RoundedCornerShape(size * 0.26f)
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
            listOf(Color(0xFF64748B), Color(0xFF334155)),
            Icons.Rounded.DeleteOutline
        )
        AppKind.NOTEPAD -> Pair(
            listOf(Color(0xFF38BDF8), Color(0xFF0284C7)),
            Icons.Rounded.Description
        )
        AppKind.CALCULATOR -> Pair(
            listOf(Color(0xFF475569), Color(0xFF1E293B)),
            Icons.Rounded.Calculate
        )
        AppKind.TERMINAL -> Pair(
            listOf(Color(0xFF111827), Color(0xFF030712)),
            Icons.Rounded.Terminal
        )
        AppKind.SETTINGS -> Pair(
            listOf(Color(0xFF6366F1), Color(0xFF4338CA)),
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
            listOf(Color(0xFF3898FF), Color(0xFF2563EB)),
            Icons.Rounded.Language
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(colors))
            .border(1.dp, Color.White.copy(alpha = 0.22f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = kind.name,
            tint = Color.White,
            modifier = Modifier.size(size * 0.58f)
        )
    }
}

@Composable
fun WebAppIconBadge(
    iconUrl: String?,
    accentColor: Color,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(size * 0.26f)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        accentColor.copy(alpha = 0.28f),
                        Color(0xFF111827).copy(alpha = 0.88f)
                    )
                )
            )
            .border(1.dp, accentColor.copy(alpha = 0.55f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Language,
            contentDescription = null,
            tint = accentColor.copy(alpha = 0.85f),
            modifier = Modifier.size(size * 0.52f)
        )
        if (!iconUrl.isNullOrBlank()) {
            AsyncImage(
                model = iconUrl,
                contentDescription = "Web app icon",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(size * 0.16f)
                    .clip(RoundedCornerShape(size * 0.16f))
            )
        }
    }
}

@Composable
fun AndroidDrawableIcon(
    drawable: Drawable?,
    contentDescription: String,
    size: Dp = 38.dp,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(drawable) { drawable?.toSafeBitmap() }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(size * 0.24f)),
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(0xFF22C55E)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}

private object AppIconBitmapCache {
    private const val MAX_CACHE_BYTES = 6 * 1024 * 1024 // 6 MB cap for low-RAM Smart TVs
    private val cache = object : LruCache<Int, Bitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: Int, value: Bitmap): Int = value.allocationByteCount.coerceAtLeast(1)
    }

    fun getOrRender(drawable: Drawable): Bitmap? {
        val key = System.identityHashCode(drawable)
        cache.get(key)?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        val rendered = runCatching {
            if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
                val src = drawable.bitmap
                if (src.width <= 96 && src.height <= 96) {
                    src
                } else {
                    Bitmap.createScaledBitmap(src, 96, 96, true)
                }
            } else {
                val w = drawable.intrinsicWidth.coerceIn(48, 96)
                val h = drawable.intrinsicHeight.coerceIn(48, 96)
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                drawable.setBounds(0, 0, canvas.width, canvas.height)
                drawable.draw(canvas)
                bmp
            }
        }.getOrNull() ?: return null
        cache.put(key, rendered)
        return rendered
    }
}

private fun Drawable.toSafeBitmap(): Bitmap? = AppIconBitmapCache.getOrRender(this)
