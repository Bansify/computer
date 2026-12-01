package com.bansify.computer.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        InstalledWebAppEntity::class,
        BookmarkEntity::class,
        BrowserHistoryEntity::class,
        DownloadRecordEntity::class,
        DesktopIconPositionEntity::class,
        PinnedAndroidAppEntity::class,
        ClipboardEntryEntity::class,
        StickyNoteEntity::class,
        DeletedStickyNoteEntity::class,
        ScheduleTableRowEntity::class,
        TodoItemEntity::class
    ],
    version = 3,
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
    abstract fun deletedStickyNoteDao(): DeletedStickyNoteDao
    abstract fun scheduleTableRowDao(): ScheduleTableRowDao
    abstract fun todoItemDao(): TodoItemDao

    companion object {
        @Volatile
        private var INSTANCE: BansifyDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `deleted_sticky_notes` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `colorHex` INTEGER NOT NULL,
                        `deletedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `schedule_table_rows` (
                        `id` TEXT NOT NULL,
                        `col1Text` TEXT NOT NULL,
                        `col2Text` TEXT NOT NULL,
                        `tagColorHex` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `todo_items` (
                        `id` TEXT NOT NULL,
                        `text` TEXT NOT NULL,
                        `isDone` INTEGER NOT NULL,
                        `priority` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): BansifyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BansifyDatabase::class.java,
                    "bansify_computer_db"
                ).addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
