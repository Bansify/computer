package com.bansify.computer

import android.app.Application
import android.content.ComponentCallbacks2
import android.graphics.Bitmap
import android.os.Build
import coil.Coil
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.bansify.computer.ui.desktop.AppIconBitmapCache
import com.bansify.computer.ui.desktop.WallpaperBitmapCache
import java.io.File

/**
 * Memory-conscious Application entry point for low-RAM Android TV boxes (2 GB RAM).
 * - Bounds Coil's MemoryCache to 6 MB (instead of default ~25% of Dalvik heap = 50-64 MB)
 *   and enables RGB_565 + hardware bitmaps.
 * - Responds to onTrimMemory / onLowMemory to release icon, preview, Coil, and hidden wallpaper caches
 *   so backgrounded launcher memory does not bloat ZRAM swap.
 */
class BansifyApplication : Application(), ImageLoaderFactory {

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizeBytes(6 * 1024 * 1024) // Strict 6 MB cap for WebApp icons & thumbnails
                    .weakReferencesEnabled(false)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "bansify_img_cache"))
                    .maxSizeBytes(16L * 1024L * 1024L)
                    .build()
            }
            .bitmapConfig(Bitmap.Config.RGB_565)
            .allowRgb565(true)
            .allowHardware(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            .crossfade(false)
            .build()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> {
                // UI is hidden (e.g., user switched to Brave or YouTube) or system is under memory pressure:
                // drop all non-essential image/icon/preview caches to prevent ZRAM swap growth.
                runCatching { Coil.imageLoader(this).memoryCache?.clear() }
                AppIconBitmapCache.clear()
                WallpaperBitmapCache.clearPreviews()
                if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
                    level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
                ) {
                    WallpaperBitmapCache.clearAll()
                }
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
                runCatching { Coil.imageLoader(this).memoryCache?.clear() }
                AppIconBitmapCache.trimHalf()
                WallpaperBitmapCache.clearPreviews()
            }
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        runCatching { Coil.imageLoader(this).memoryCache?.clear() }
        AppIconBitmapCache.clear()
        WallpaperBitmapCache.clearAll()
    }
}
