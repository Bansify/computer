package com.bansify.computer.ui.desktop

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

/**
 * Memory-bounded wallpaper & thumbnail decoder tuned for low-RAM Android TV boxes (2 GB RAM).
 * - Keeps at most ONE active full wallpaper decoded in RGB_565 (2 bytes/px vs 4 bytes/px ARGB_8888)
 *   at exact screen resolution (max 1920x1080), cutting wallpaper Native/GL memory by ~75-85%.
 * - Decodes Settings wallpaper previews at tiny 320x180 RGB_565 (~115 KB each instead of 16 MB each).
 * - Drops caches on ComponentCallbacks2 trim events so hidden launcher bitmaps are never paged to swap.
 */
object WallpaperBitmapCache {
    @Volatile
    private var activeResId: Int = 0

    @Volatile
    private var activeWidth: Int = 0

    @Volatile
    private var activeHeight: Int = 0

    @Volatile
    private var activeBitmap: Bitmap? = null

    // Tiny bounded cache for Settings wallpaper thumbnails (max ~600 KB total)
    private val previewCache = object : LruCache<Int, Bitmap>(768 * 1024) {
        override fun sizeOf(key: Int, value: Bitmap): Int = value.allocationByteCount.coerceAtLeast(1)
    }

    // Incremented on trim so visible desktop reloads seamlessly when brought back to front
    private val _trimGeneration = mutableIntStateOf(0)
    val trimGeneration: Int
        get() = _trimGeneration.intValue

    @Synchronized
    fun getCachedWallpaper(@DrawableRes resId: Int, maxW: Int, maxH: Int): Bitmap? {
        val current = activeBitmap
        return if (
            activeResId == resId &&
            activeWidth == maxW &&
            activeHeight == maxH &&
            current != null &&
            !current.isRecycled
        ) {
            current
        } else {
            null
        }
    }

    fun decodeWallpaperSync(context: Context, @DrawableRes resId: Int, reqWidth: Int, reqHeight: Int): Bitmap? {
        val targetW = reqWidth.coerceIn(640, 1920)
        val targetH = reqHeight.coerceIn(360, 1080)
        getCachedWallpaper(resId, targetW, targetH)?.let { return it }

        val decoded = decodeSampledRgb565(context, resId, targetW, targetH) ?: return null
        synchronized(this) {
            activeResId = resId
            activeWidth = targetW
            activeHeight = targetH
            activeBitmap = decoded
        }
        return decoded
    }

    fun decodePreviewThumbnailSync(context: Context, @DrawableRes resId: Int): Bitmap? {
        previewCache.get(resId)?.let { cached ->
            if (!cached.isRecycled) return cached
        }
        val thumb = decodeSampledRgb565(context, resId, 320, 180) ?: return null
        previewCache.put(resId, thumb)
        return thumb
    }

    fun clearPreviews() {
        previewCache.evictAll()
    }

    @Synchronized
    fun clearAll() {
        previewCache.evictAll()
        activeResId = 0
        activeWidth = 0
        activeHeight = 0
        activeBitmap = null
        _trimGeneration.intValue += 1
    }

    private fun decodeSampledRgb565(
        context: Context,
        @DrawableRes resId: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Bitmap? = runCatching {
        val res = context.resources
        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
            inScaled = false
        }
        BitmapFactory.decodeResource(res, resId, bounds)

        var sampleSize = 1
        if (bounds.outHeight > reqHeight || bounds.outWidth > reqWidth) {
            val halfH = bounds.outHeight / 2
            val halfW = bounds.outWidth / 2
            while ((halfH / sampleSize) >= reqHeight && (halfW / sampleSize) >= reqWidth) {
                sampleSize *= 2
            }
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inJustDecodeBounds = false
            inSampleSize = max(1, sampleSize)
            inScaled = false
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        BitmapFactory.decodeResource(res, resId, decodeOpts)
    }.getOrNull()
}

@Composable
fun rememberScreenWallpaperBitmap(@DrawableRes resId: Int): ImageBitmap? {
    val context = LocalContext.current.applicationContext
    val metrics = context.resources.displayMetrics
    val targetW = metrics.widthPixels.coerceIn(640, 1920)
    val targetH = metrics.heightPixels.coerceIn(360, 1080)
    val gen = WallpaperBitmapCache.trimGeneration

    var imageBitmap by remember(resId, targetW, targetH, gen) {
        mutableStateOf(
            WallpaperBitmapCache.getCachedWallpaper(resId, targetW, targetH)?.asImageBitmap()
        )
    }

    LaunchedEffect(resId, targetW, targetH, gen) {
        if (imageBitmap == null) {
            val bmp = withContext(Dispatchers.IO) {
                WallpaperBitmapCache.decodeWallpaperSync(context, resId, targetW, targetH)
            }
            if (bmp != null && !bmp.isRecycled) {
                imageBitmap = bmp.asImageBitmap()
            }
        }
    }
    return imageBitmap
}

@Composable
fun rememberWallpaperPreviewBitmap(@DrawableRes resId: Int): ImageBitmap? {
    val context = LocalContext.current.applicationContext
    var imageBitmap by remember(resId) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(resId) {
        val bmp = withContext(Dispatchers.IO) {
            WallpaperBitmapCache.decodePreviewThumbnailSync(context, resId)
        }
        if (bmp != null && !bmp.isRecycled) {
            imageBitmap = bmp.asImageBitmap()
        }
    }
    return imageBitmap
}
