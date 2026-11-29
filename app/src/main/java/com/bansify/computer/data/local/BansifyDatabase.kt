package com.bansify.computer.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        InstalledWebAppEntity::class,
        BookmarkEntity::class,
        BrowserHistoryEntity::class,
        DownloadRecordEntity::class,
        DesktopIconPositionEntity::class,
        PinnedAndroidAppEntity::class,
        ClipboardEntryEntity::class,
        StickyNoteEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class BansifyDatabase : RoomDatabase() {
    abstract fun webAppDao(): InstalledWebAppDao
    abstract fun bookmarkDao(): BrowserBookmarkDao
    abstract fun historyDao(): BrowserHistoryDao
    abstract fun downloadDao(): DownloadRecordDao
    abstract fun iconPositionDao(): DesktopIconPositionDao
    abstract fun pinnedAndroidAppDao(): PinnedAndroidAppDao
    abstract fun clipboardDao(): ClipboardHistoryDao
    abstract fun stickyNoteDao(): StickyNoteDao

    companion object {
        @Volatile
        private var INSTANCE: BansifyDatabase? = null

        fun getInstance(context: Context): BansifyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BansifyDatabase::class.java,
                    "bansify_computer_db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
