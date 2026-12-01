package com.bansify.computer.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface InstalledWebAppDao {
    @Query("SELECT * FROM installed_web_apps ORDER BY installedAt DESC")
    fun getAllWebApps(): Flow<List<InstalledWebAppEntity>>

    @Query("SELECT * FROM installed_web_apps WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): InstalledWebAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(app: InstalledWebAppEntity)

    @Query("UPDATE installed_web_apps SET pinnedToTaskbar = :pinned WHERE id = :id")
    suspend fun setPinnedToTaskbar(id: String, pinned: Boolean)

    @Query("UPDATE installed_web_apps SET pinnedToDesktop = :pinned WHERE id = :id")
    suspend fun setPinnedToDesktop(id: String, pinned: Boolean)

    @Query("DELETE FROM installed_web_apps WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface BrowserBookmarkDao {
    @Query("SELECT * FROM browser_bookmarks ORDER BY createdAt DESC")
    fun getAllBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM browser_bookmarks WHERE url = :url LIMIT 1")
    suspend fun getByUrl(url: String): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity)

    @Query("DELETE FROM browser_bookmarks WHERE url = :url")
    suspend fun deleteByUrl(url: String)

    @Query("DELETE FROM browser_bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface BrowserHistoryDao {
    @Query("SELECT * FROM browser_history ORDER BY visitedAt DESC LIMIT 100")
    fun getRecentHistory(): Flow<List<BrowserHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: BrowserHistoryEntity)

    @Query("DELETE FROM browser_history")
    suspend fun clearAll()
}

@Dao
interface DownloadRecordDao {
    @Query("SELECT * FROM browser_downloads ORDER BY createdAt DESC LIMIT 80")
    fun getAllDownloads(): Flow<List<DownloadRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: DownloadRecordEntity): Long

    @Query("UPDATE browser_downloads SET status = :status, sizeBytes = :sizeBytes, relativePath = :relativePath WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, sizeBytes: Long, relativePath: String)

    @Query("DELETE FROM browser_downloads")
    suspend fun clearAll()
}

@Dao
interface DesktopIconPositionDao {
    @Query("SELECT * FROM desktop_icon_positions")
    fun getAllPositions(): Flow<List<DesktopIconPositionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(position: DesktopIconPositionEntity)

    @Query("DELETE FROM desktop_icon_positions")
    suspend fun clearAll()
}

@Dao
interface PinnedAndroidAppDao {
    @Query("SELECT * FROM pinned_android_apps ORDER BY label ASC")
    fun getAllPinned(): Flow<List<PinnedAndroidAppEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(app: PinnedAndroidAppEntity)

    @Query("DELETE FROM pinned_android_apps WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)
}

@Dao
interface ClipboardHistoryDao {
    @Query("SELECT * FROM clipboard_history ORDER BY isPinned DESC, createdAt DESC LIMIT 40")
    fun getEntries(): Flow<List<ClipboardEntryEntity>>

    @Query("SELECT * FROM clipboard_history WHERE content = :content LIMIT 1")
    suspend fun findByContent(content: String): ClipboardEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: ClipboardEntryEntity)

    @Query("UPDATE clipboard_history SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("DELETE FROM clipboard_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM clipboard_history WHERE isPinned = 0")
    suspend fun clearUnpinned()
}

@Dao
interface StickyNoteDao {
    @Query("SELECT * FROM sticky_notes ORDER BY updatedAt DESC")
    fun getAllNotes(): Flow<List<StickyNoteEntity>>

    @Query("SELECT * FROM sticky_notes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): StickyNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: StickyNoteEntity)

    @Query("DELETE FROM sticky_notes WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface DeletedStickyNoteDao {
    @Query("SELECT * FROM deleted_sticky_notes ORDER BY deletedAt DESC LIMIT 10")
    fun getDeletedNotes(): Flow<List<DeletedStickyNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: DeletedStickyNoteEntity)

    @Query("DELETE FROM deleted_sticky_notes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM deleted_sticky_notes WHERE id NOT IN (SELECT id FROM deleted_sticky_notes ORDER BY deletedAt DESC LIMIT :limit)")
    suspend fun trimToMax(limit: Int = 10)

    @Query("DELETE FROM deleted_sticky_notes")
    suspend fun clearAll()
}

@Dao
interface ScheduleTableRowDao {
    @Query("SELECT * FROM schedule_table_rows ORDER BY sortOrder ASC, createdAt ASC")
    fun getAllRows(): Flow<List<ScheduleTableRowEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(row: ScheduleTableRowEntity)

    @Query("DELETE FROM schedule_table_rows WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM schedule_table_rows")
    suspend fun clearAll()
}

@Dao
interface TodoItemDao {
    @Query("SELECT * FROM todo_items ORDER BY isDone ASC, createdAt DESC")
    fun getAllTodos(): Flow<List<TodoItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: TodoItemEntity)

    @Query("UPDATE todo_items SET isDone = :isDone WHERE id = :id")
    suspend fun setDone(id: String, isDone: Boolean)

    @Query("DELETE FROM todo_items WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM todo_items WHERE isDone = 1")
    suspend fun clearCompleted()
}
