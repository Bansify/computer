package com.bansify.computer.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "installed_web_apps")
data class InstalledWebAppEntity(
    @PrimaryKey val id: String,
    val name: String,
    val url: String,
    val iconUrl: String,
    val category: String = "Web App",
    val accentHex: Long = 0xFF3898FF,
    val pinnedToDesktop: Boolean = true,
    val pinnedToTaskbar: Boolean = false,
    val desktopUserAgent: Boolean = true,
    val installedAt: Long = System.currentTimeMillis(),
    val source: String = "store" // "store" or "browser"
)

@Entity(tableName = "browser_bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val faviconUrl: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "browser_history")
data class BrowserHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val faviconUrl: String,
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "browser_downloads")
data class DownloadRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val url: String,
    val relativePath: String,
    val sizeBytes: Long,
    val status: String, // "Downloading", "Completed", "Failed"
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "desktop_icon_positions")
data class DesktopIconPositionEntity(
    @PrimaryKey val iconId: String,
    val xDp: Float,
    val yDp: Float
)

@Entity(tableName = "pinned_android_apps")
data class PinnedAndroidAppEntity(
    @PrimaryKey val packageName: String,
    val label: String,
    val pinnedToDesktop: Boolean = true,
    val pinnedToTaskbar: Boolean = false
)

@Entity(tableName = "clipboard_history")
data class ClipboardEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sticky_notes")
data class StickyNoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val colorHex: Long = 0xFFFDE68A,
    val xDp: Float = 420f,
    val yDp: Float = 180f,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "deleted_sticky_notes")
data class DeletedStickyNoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val colorHex: Long = 0xFFFDE68A,
    val deletedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "schedule_table_rows")
data class ScheduleTableRowEntity(
    @PrimaryKey val id: String,
    val col1Text: String,
    val col2Text: String,
    val tagColorHex: Long = 0xFF3898FF,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "todo_items")
data class TodoItemEntity(
    @PrimaryKey val id: String,
    val text: String,
    val isDone: Boolean = false,
    val priority: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
