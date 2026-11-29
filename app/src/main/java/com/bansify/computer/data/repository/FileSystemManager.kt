package com.bansify.computer.data.repository

import android.content.Context
import android.os.Environment
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class ExplorerItem(
    val name: String,
    val relativePath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val extension: String
)

data class StorageStats(
    val totalGb: Float,
    val usedGb: Float,
    val freeGb: Float,
    val percentUsed: Float
)

class FileSystemManager(context: Context) {

    val rootDir: File = File(context.filesDir, "BansifyDrive")
    private val rootCanonical: String = runCatching { rootDir.canonicalPath }.getOrDefault(rootDir.absolutePath)
    private val deviceRootDir: File = Environment.getExternalStorageDirectory()
    private val deviceRootCanonical: String = runCatching { deviceRootDir.canonicalPath }.getOrDefault(deviceRootDir.absolutePath)

    companion object {
        const val DEVICE_STORAGE_PREFIX = "DeviceStorage"
    }

    suspend fun ensureDefaultFilesAsync() = withContext(Dispatchers.IO) {
        runCatching {
            if (!rootDir.exists()) rootDir.mkdirs()
            ensureStandardDirectories()
        }
    }

    private fun ensureStandardDirectories() {
        val defaults = listOf(
            "Desktop",
            "Documents",
            "Downloads",
            "Pictures",
            "Music",
            "Videos",
            "Recycle Bin"
        )
        defaults.forEach { folder ->
            val dir = File(rootDir, folder)
            if (!dir.exists()) dir.mkdirs()
        }

        val welcomeFile = File(rootDir, "Documents/Welcome to Bansify Computer.txt")
        if (!welcomeFile.exists()) {
            welcomeFile.writeText(
                """
                Welcome to Bansify Computer OS!
                ================================
                
                Tips for Smart TV & Keyboard/Mouse Users:
                - Drag any window titlebar to move it freely across your screen.
                - Use Snap Left / Snap Right / Maximize controls for multitasking.
                - Open Bansify Store to install YouTube, Netflix, Spotify, Canva, Photopea & more as Windows-style apps.
                - Open Bansify Browser (Chrome clone) and click the Install icon in the address bar to turn ANY website into a desktop app with auto-fetched icon & name.
                - Press Task View on the taskbar (or Ctrl+Shift+D) to create and switch Virtual Desktops.
                - Right-click anywhere on the desktop for quick actions.
                """.trimIndent()
            )
        }

        val shortcutsNote = File(rootDir, "Desktop/Quick Shortcuts.txt")
        if (!shortcutsNote.exists()) {
            shortcutsNote.writeText(
                """
                Bansify Computer Keyboard Shortcuts
                -----------------------------------
                Meta / F1          : Toggle Start Menu
                Win + R / Ctrl+R   : Run Command Dialog
                Win + V / Ctrl+Sh+V: Clipboard History
                Win + D            : Show / Hide Desktop
                Win + L            : Lock Screen
                Win + Left/Right   : Snap Active Window Left / Right
                Win + Up / Down    : Maximize / Minimize Active Window
                Alt + Tab          : Visual Window Switcher
                Alt + F4 / Ctrl+W  : Close Focused Window
                Ctrl + Shift + D   : Virtual Desktops (Task View)
                Escape             : Dismiss Flyouts / Wake Screensaver
                """.trimIndent()
            )
        }

        val tvGuide = File(rootDir, "Documents/Smart TV Keyboard Guide.md")
        if (!tvGuide.exists()) {
            tvGuide.writeText(
                """
                # Bansify Computer — Smart TV Pro Guide

                Welcome to your big-screen Android Windows Desktop!

                ## Mouse & Right-Click Tips
                - **Right-click** anywhere on the wallpaper to auto-arrange icons, toggle Widgets, or open Personalization.
                - **Drag** desktop icons freely to organize your workspace — positions save automatically.
                - Hover over any window's **Snap** icon to arrange 2-pane, 3-pane, or 4-corner TV layouts.

                ## TV Display Calibration
                - Open **Settings > Display & TV** to adjust **Overscan Safe Area** if your TV crops edges.
                - Increase **UI Scale (up to 150%)** for effortless reading from the couch.
                - Enable **Auto-Hide Taskbar** and **OLED Ambient Screensaver** for cinema mode.

                ## Built-in Apps
                - **Bansify Store**: 25+ famous desktop web apps (YouTube, Netflix, Spotify, Canva, Photopea...).
                - **Bansify Browser**: Ad/Popup blocker, Incognito tabs, Downloads to C:\Downloads, and 1-click website-to-app installer.
                - **Media & Document Viewer**: Click any image, video, audio, or Markdown file in File Explorer to preview it natively.
                """.trimIndent()
            )
        }
    }

    private fun isDeviceStoragePath(relativePath: String): Boolean {
        val cleaned = relativePath.trim().trimStart('/', '\\')
        return cleaned == DEVICE_STORAGE_PREFIX || cleaned.startsWith("$DEVICE_STORAGE_PREFIX/")
    }

    private fun toRelativePath(file: File, inDeviceStorage: Boolean): String {
        val canonical = runCatching { file.canonicalPath }.getOrDefault(file.absolutePath)
        return if (inDeviceStorage) {
            val sub = canonical.removePrefix(deviceRootCanonical).trimStart(File.separatorChar)
            if (sub.isEmpty()) DEVICE_STORAGE_PREFIX else "$DEVICE_STORAGE_PREFIX/$sub"
        } else {
            canonical.removePrefix(rootCanonical).trimStart(File.separatorChar)
        }
    }

    /**
     * Resolves a relative path safely inside BansifyDrive or DeviceStorage with strict canonical boundary check.
     */
    fun resolveSafeFile(relativePath: String): File {
        val cleaned = relativePath.trim().trimStart('/', '\\')
        if (isDeviceStoragePath(cleaned)) {
            val sub = cleaned.removePrefix(DEVICE_STORAGE_PREFIX).trimStart('/', '\\')
            val candidate = if (sub.isEmpty()) deviceRootDir else File(deviceRootDir, sub)
            val canonical = candidate.canonicalFile
            val path = canonical.path
            require(path == deviceRootCanonical || path.startsWith(deviceRootCanonical + File.separator)) {
                "Path escapes Device Storage root"
            }
            return canonical
        }
        val candidate = if (cleaned.isEmpty()) rootDir else File(rootDir, cleaned)
        val canonical = candidate.canonicalFile
        val path = canonical.path
        require(path == rootCanonical || path.startsWith(rootCanonical + File.separator)) {
            "Path escapes BansifyDrive root"
        }
        return canonical
    }

    fun prepareDownloadTarget(fileName: String): Pair<File, String> {
        val safe = sanitizeName(fileName)
        var target = resolveSafeFile("Downloads/$safe")
        if (target.exists()) {
            val stem = target.nameWithoutExtension
            val ext = if (target.extension.isNotEmpty()) ".${target.extension}" else ""
            target = resolveSafeFile("Downloads/${stem}_${System.currentTimeMillis() % 10000}$ext")
        }
        val rel = target.canonicalPath.removePrefix(rootCanonical).trimStart(File.separatorChar)
        return target to rel
    }

    private fun resolveSafe(relativePath: String): File = resolveSafeFile(relativePath)

    private fun sanitizeName(rawName: String): String {
        val clean = rawName.trim()
            .replace("/", "")
            .replace("\\", "")
            .replace("..", "")
            .replace("\u0000", "")
        require(clean.isNotBlank()) { "Name cannot be empty" }
        return clean
    }

    suspend fun listDirectory(relativePath: String): List<ExplorerItem> = withContext(Dispatchers.IO) {
        val inDevice = isDeviceStoragePath(relativePath)
        val dir = runCatching { resolveSafe(relativePath) }.getOrNull() ?: return@withContext emptyList()
        if (!dir.exists() || !dir.isDirectory) return@withContext emptyList()
        dir.listFiles()
            ?.map { file ->
                val rel = toRelativePath(file, inDevice)
                ExplorerItem(
                    name = file.name,
                    relativePath = rel,
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isDirectory) (file.listFiles()?.size?.toLong() ?: 0L) else file.length(),
                    lastModified = file.lastModified(),
                    extension = if (file.isDirectory) "" else file.extension.lowercase()
                )
            }
            ?.sortedWith(compareByDescending<ExplorerItem> { it.isDirectory }.thenBy { it.name.lowercase() })
            ?: emptyList()
    }

    suspend fun searchFiles(query: String): List<ExplorerItem> = withContext(Dispatchers.IO) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return@withContext emptyList()
        val results = mutableListOf<ExplorerItem>()
        rootDir.walkTopDown()
            .filter { it != rootDir }
            .forEach { file ->
                if (file.name.lowercase().contains(q)) {
                    val rel = file.canonicalPath.removePrefix(rootCanonical).trimStart(File.separatorChar)
                    results.add(
                        ExplorerItem(
                            name = file.name,
                            relativePath = rel,
                            isDirectory = file.isDirectory,
                            sizeBytes = if (file.isDirectory) 0L else file.length(),
                            lastModified = file.lastModified(),
                            extension = if (file.isDirectory) "" else file.extension.lowercase()
                        )
                    )
                }
            }
        results.take(60)
    }

    suspend fun createFolder(parentRelativePath: String, name: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = sanitizeName(name)
            val parent = resolveSafe(parentRelativePath)
            val target = resolveSafe(
                if (parentRelativePath.isBlank()) safeName else "$parentRelativePath/$safeName"
            )
            if (parent.exists() && parent.isDirectory && !target.exists()) {
                target.mkdirs()
            } else false
        }.getOrDefault(false)
    }

    suspend fun createTextFile(parentRelativePath: String, name: String, content: String = ""): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeName = sanitizeName(name)
                val finalName = if (safeName.contains(".")) safeName else "$safeName.txt"
                val relPath = if (parentRelativePath.isBlank()) finalName else "$parentRelativePath/$finalName"
                val target = resolveSafe(relPath)
                target.parentFile?.mkdirs()
                target.writeText(content)
                toRelativePath(target, isDeviceStoragePath(parentRelativePath))
            }.getOrNull()
        }

    suspend fun readTextFile(relativePath: String): String = withContext(Dispatchers.IO) {
        runCatching {
            val file = resolveSafe(relativePath)
            if (file.exists() && file.isFile && file.length() <= 1_000_000) {
                file.readText()
            } else ""
        }.getOrDefault("")
    }

    suspend fun writeTextFile(relativePath: String, content: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val file = resolveSafe(relativePath)
            file.parentFile?.mkdirs()
            file.writeText(content)
            true
        }.getOrDefault(false)
    }

    suspend fun renameItem(relativePath: String, newName: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = sanitizeName(newName)
            val inDevice = isDeviceStoragePath(relativePath)
            val source = resolveSafe(relativePath)
            val parentRel = source.parentFile?.let { toRelativePath(it, inDevice) } ?: ""
            val destRel = if (parentRel.isBlank()) safeName else "$parentRel/$safeName"
            val dest = resolveSafe(destRel)
            source.exists() && !dest.exists() && source.renameTo(dest)
        }.getOrDefault(false)
    }

    suspend fun copyOrMove(sourceRelPath: String, destFolderRelPath: String, move: Boolean): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val source = resolveSafe(sourceRelPath)
                if (!source.exists()) return@runCatching false
                var destName = source.name
                val baseDestRel = if (destFolderRelPath.isBlank()) destName else "$destFolderRelPath/$destName"
                var dest = resolveSafe(baseDestRel)
                if (dest.exists() && dest.canonicalPath != source.canonicalPath) {
                    val stem = source.nameWithoutExtension
                    val ext = if (source.extension.isNotEmpty()) ".${source.extension}" else ""
                    destName = "${stem}_copy$ext"
                    dest = resolveSafe(if (destFolderRelPath.isBlank()) destName else "$destFolderRelPath/$destName")
                }
                if (dest.canonicalPath == source.canonicalPath) return@runCatching false
                if (move) {
                    source.renameTo(dest)
                } else {
                    source.copyRecursively(dest, overwrite = false)
                }
            }.getOrDefault(false)
        }

    suspend fun moveToRecycleBin(relativePath: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val source = resolveSafe(relativePath)
            if (!source.exists()) return@runCatching false
            // Don't delete top-level system folders themselves
            val topProtected = setOf("Desktop", "Documents", "Downloads", "Pictures", "Music", "Videos", "Recycle Bin")
            if (relativePath in topProtected) return@runCatching false
            if (relativePath.startsWith("Recycle Bin/")) {
                source.deleteRecursively()
            } else {
                val target = resolveSafe("Recycle Bin/${System.currentTimeMillis()}_${source.name}")
                source.renameTo(target)
            }
        }.getOrDefault(false)
    }

    suspend fun restoreFromRecycleBin(relativePath: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val source = resolveSafe(relativePath)
            if (!source.exists()) return@runCatching false
            val originalName = source.name.substringAfter("_", source.name)
            val target = resolveSafe("Documents/$originalName")
            source.renameTo(target)
        }.getOrDefault(false)
    }

    suspend fun emptyRecycleBin(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val bin = resolveSafe("Recycle Bin")
            bin.listFiles()?.forEach { it.deleteRecursively() }
            true
        }.getOrDefault(false)
    }

    fun getDeviceStorageStats(): StorageStats {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val totalBytes = stat.totalBytes.toFloat()
            val freeBytes = stat.availableBytes.toFloat()
            val usedBytes = (totalBytes - freeBytes).coerceAtLeast(0f)
            val gb = 1024f * 1024f * 1024f
            StorageStats(
                totalGb = totalBytes / gb,
                usedGb = usedBytes / gb,
                freeGb = freeBytes / gb,
                percentUsed = if (totalBytes > 0f) (usedBytes / totalBytes).coerceIn(0f, 1f) else 0f
            )
        } catch (_: Exception) {
            StorageStats(64f, 18f, 46f, 0.28f)
        }
    }
}
