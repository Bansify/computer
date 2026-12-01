package com.bansify.computer.data.repository

import com.bansify.computer.data.local.BansifyDatabase
import com.bansify.computer.data.local.BookmarkEntity
import com.bansify.computer.data.local.BrowserHistoryEntity
import com.bansify.computer.data.local.ClipboardEntryEntity
import com.bansify.computer.data.local.DesktopIconPositionEntity
import com.bansify.computer.data.local.DeletedStickyNoteEntity
import com.bansify.computer.data.local.DownloadRecordEntity
import com.bansify.computer.data.local.InstalledWebAppEntity
import com.bansify.computer.data.local.PinnedAndroidAppEntity
import com.bansify.computer.data.local.ScheduleTableRowEntity
import com.bansify.computer.data.local.StickyNoteEntity
import com.bansify.computer.data.local.TodoItemEntity
import com.bansify.computer.model.StoreCatalogApp
import kotlinx.coroutines.flow.Flow

class BansifyRepository(db: BansifyDatabase) {
    private val webAppDao = db.webAppDao()
    private val bookmarkDao = db.bookmarkDao()
    private val historyDao = db.historyDao()
    private val downloadDao = db.downloadDao()
    private val iconPositionDao = db.iconPositionDao()
    private val pinnedAndroidDao = db.pinnedAndroidAppDao()
    private val clipboardDao = db.clipboardDao()
    private val stickyNoteDao = db.stickyNoteDao()
    private val deletedStickyNoteDao = db.deletedStickyNoteDao()
    private val scheduleTableRowDao = db.scheduleTableRowDao()
    private val todoItemDao = db.todoItemDao()

    val installedWebApps: Flow<List<InstalledWebAppEntity>> = webAppDao.getAllWebApps()
    val bookmarks: Flow<List<BookmarkEntity>> = bookmarkDao.getAllBookmarks()
    val history: Flow<List<BrowserHistoryEntity>> = historyDao.getRecentHistory()
    val downloads: Flow<List<DownloadRecordEntity>> = downloadDao.getAllDownloads()
    val iconPositions: Flow<List<DesktopIconPositionEntity>> = iconPositionDao.getAllPositions()
    val pinnedAndroidApps: Flow<List<PinnedAndroidAppEntity>> = pinnedAndroidDao.getAllPinned()
    val clipboardHistory: Flow<List<ClipboardEntryEntity>> = clipboardDao.getEntries()
    val stickyNotes: Flow<List<StickyNoteEntity>> = stickyNoteDao.getAllNotes()
    val deletedStickyNotes: Flow<List<DeletedStickyNoteEntity>> = deletedStickyNoteDao.getDeletedNotes()
    val scheduleRows: Flow<List<ScheduleTableRowEntity>> = scheduleTableRowDao.getAllRows()
    val todoItems: Flow<List<TodoItemEntity>> = todoItemDao.getAllTodos()

    suspend fun installWebApp(app: InstalledWebAppEntity) = webAppDao.upsert(app)

    suspend fun uninstallWebApp(id: String) = webAppDao.deleteById(id)

    suspend fun setWebAppPinnedToTaskbar(id: String, pinned: Boolean) =
        webAppDao.setPinnedToTaskbar(id, pinned)

    suspend fun setWebAppPinnedToDesktop(id: String, pinned: Boolean) =
        webAppDao.setPinnedToDesktop(id, pinned)

    suspend fun toggleBookmark(title: String, url: String, faviconUrl: String): Boolean {
        val existing = bookmarkDao.getByUrl(url)
        return if (existing != null) {
            bookmarkDao.deleteByUrl(url)
            false
        } else {
            bookmarkDao.insert(BookmarkEntity(title = title, url = url, faviconUrl = faviconUrl))
            true
        }
    }

    suspend fun deleteBookmark(id: Long) = bookmarkDao.deleteById(id)

    suspend fun recordHistory(title: String, url: String, faviconUrl: String) {
        if (url.isBlank() || !WebMetadataFetcher.isSafeWebUrl(url)) return
        historyDao.insert(BrowserHistoryEntity(title = title.ifBlank { url }, url = url, faviconUrl = faviconUrl))
    }

    suspend fun clearHistory() = historyDao.clearAll()

    // Downloads
    suspend fun insertDownload(record: DownloadRecordEntity): Long = downloadDao.insert(record)
    suspend fun updateDownloadStatus(id: Long, status: String, sizeBytes: Long, relativePath: String) =
        downloadDao.updateStatus(id, status, sizeBytes, relativePath)
    suspend fun clearDownloads() = downloadDao.clearAll()

    // Desktop icon drag-and-drop coordinates
    suspend fun saveIconPosition(iconId: String, xDp: Float, yDp: Float) =
        iconPositionDao.upsert(DesktopIconPositionEntity(iconId, xDp, yDp))
    suspend fun resetIconPositions() = iconPositionDao.clearAll()

    // Pinned Android apps on Desktop/Taskbar
    suspend fun pinAndroidApp(packageName: String, label: String, pinDesktop: Boolean = true, pinTaskbar: Boolean = false) =
        pinnedAndroidDao.upsert(PinnedAndroidAppEntity(packageName, label, pinDesktop, pinTaskbar))
    suspend fun unpinAndroidApp(packageName: String) = pinnedAndroidDao.deleteByPackage(packageName)

    // Clipboard History
    suspend fun addClipboardEntry(text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        val existing = clipboardDao.findByContent(trimmed)
        if (existing != null) {
            clipboardDao.insert(existing.copy(createdAt = System.currentTimeMillis()))
        } else {
            clipboardDao.insert(ClipboardEntryEntity(content = trimmed.take(4000)))
        }
    }
    suspend fun setClipboardPinned(id: Long, pinned: Boolean) = clipboardDao.setPinned(id, pinned)
    suspend fun deleteClipboardEntry(id: Long) = clipboardDao.deleteById(id)
    suspend fun clearUnpinnedClipboard() = clipboardDao.clearUnpinned()

    // Floating Sticky Notes & Trash History (Max 10 recently deleted)
    suspend fun upsertStickyNote(note: StickyNoteEntity) = stickyNoteDao.upsert(note)

    suspend fun moveStickyNoteToTrash(id: String, maxHistory: Int = 10): Boolean {
        val existing = stickyNoteDao.getById(id) ?: return false
        deletedStickyNoteDao.upsert(
            DeletedStickyNoteEntity(
                id = existing.id,
                title = existing.title,
                content = existing.content,
                colorHex = existing.colorHex,
                deletedAt = System.currentTimeMillis()
            )
        )
        deletedStickyNoteDao.trimToMax(maxHistory)
        stickyNoteDao.deleteById(id)
        return true
    }

    suspend fun restoreDeletedStickyNote(deleted: DeletedStickyNoteEntity) {
        stickyNoteDao.upsert(
            StickyNoteEntity(
                id = deleted.id,
                title = deleted.title,
                content = deleted.content,
                colorHex = deleted.colorHex,
                updatedAt = System.currentTimeMillis()
            )
        )
        deletedStickyNoteDao.deleteById(deleted.id)
    }

    suspend fun permanentlyDeleteTrashedNote(id: String) = deletedStickyNoteDao.deleteById(id)
    suspend fun clearDeletedStickyNotes() = deletedStickyNoteDao.clearAll()

    // Student Schedule / Exam Table Rows
    suspend fun upsertScheduleRow(row: ScheduleTableRowEntity) = scheduleTableRowDao.upsert(row)
    suspend fun deleteScheduleRow(id: String) = scheduleTableRowDao.deleteById(id)
    suspend fun clearScheduleRows() = scheduleTableRowDao.clearAll()

    // Desktop To-Do List Items
    suspend fun upsertTodoItem(item: TodoItemEntity) = todoItemDao.upsert(item)
    suspend fun setTodoItemDone(id: String, isDone: Boolean) = todoItemDao.setDone(id, isDone)
    suspend fun deleteTodoItem(id: String) = todoItemDao.deleteById(id)
    suspend fun clearCompletedTodos() = todoItemDao.clearCompleted()

    companion object {
        val storeCategories = listOf(
            "Home",
            "Streaming & TV",
            "Productivity",
            "Social",
            "AI & Dev",
            "Music & Media",
            "Gaming",
            "Library"
        )

        val storeCatalog: List<StoreCatalogApp> = listOf(
            StoreCatalogApp(
                id = "store_youtube",
                name = "YouTube",
                url = "https://www.youtube.com",
                iconUrl = "https://www.google.com/s2/favicons?domain=youtube.com&sz=128",
                category = "Streaming & TV",
                developer = "Google LLC",
                rating = 4.9f,
                downloadsLabel = "10B+ Users",
                tagline = "Watch videos, live streams & music in desktop theater mode",
                description = "Enjoy the full desktop YouTube experience inside a dedicated Bansify Windows window with keyboard shortcuts, theater layout, playlists, and fullscreen Smart TV playback.",
                accentHex = 0xFFFF0033,
                features = listOf("Full Desktop UI", "Fullscreen TV Video", "Keyboard Playback Controls", "Background Window Support"),
                isFeatured = true
            ),
            StoreCatalogApp(
                id = "store_netflix",
                name = "Netflix",
                url = "https://www.netflix.com",
                iconUrl = "https://www.google.com/s2/favicons?domain=netflix.com&sz=128",
                category = "Streaming & TV",
                developer = "Netflix, Inc.",
                rating = 4.8f,
                downloadsLabel = "1B+ Users",
                tagline = "Movies, series, documentaries & global originals",
                description = "Stream award-winning series, movies, and anime directly in a distraction-free Windows app window on your Smart TV or desktop.",
                accentHex = 0xFFE50914,
                features = listOf("Dedicated App Window", "Smart TV Friendly", "Persistent Login Session", "Quick Snap Multitasking"),
                isFeatured = true
            ),
            StoreCatalogApp(
                id = "store_spotify",
                name = "Spotify",
                url = "https://open.spotify.com",
                iconUrl = "https://www.google.com/s2/favicons?domain=open.spotify.com&sz=128",
                category = "Music & Media",
                developer = "Spotify AB",
                rating = 4.8f,
                downloadsLabel = "1B+ Users",
                tagline = "Millions of songs, podcasts & curated playlists",
                description = "Run Spotify Web Player in its own desktop window while working in Notepad, File Explorer, or Bansify Browser.",
                accentHex = 0xFF1DB954,
                features = listOf("Desktop Web Player", "Playlists & Podcasts", "Minimize to Taskbar", "Snap Side-by-Side"),
                isFeatured = true
            ),
            StoreCatalogApp(
                id = "store_chatgpt",
                name = "ChatGPT",
                url = "https://chatgpt.com",
                iconUrl = "https://www.google.com/s2/favicons?domain=chatgpt.com&sz=128",
                category = "AI & Dev",
                developer = "OpenAI",
                rating = 4.9f,
                downloadsLabel = "500M+ Users",
                tagline = "AI assistant for writing, coding, research & brainstorming",
                description = "Pin ChatGPT to your Windows taskbar and snap it beside your browser or editor for instant desktop productivity.",
                accentHex = 0xFF10A37F,
                features = listOf("Snap Side-by-Side", "Desktop Keyboard Ready", "Persistent Sessions", "Dedicated Window"),
                isFeatured = true
            ),
            StoreCatalogApp(
                id = "store_whatsapp",
                name = "WhatsApp Web",
                url = "https://web.whatsapp.com",
                iconUrl = "https://www.google.com/s2/favicons?domain=web.whatsapp.com&sz=128",
                category = "Social",
                developer = "Meta Platforms",
                rating = 4.7f,
                downloadsLabel = "5B+ Users",
                tagline = "Fast desktop messaging right from your Bansify taskbar",
                description = "Link your phone via QR code and chat smoothly with a physical keyboard inside a dedicated desktop window.",
                accentHex = 0xFF25D366,
                features = listOf("Desktop User-Agent", "QR Code Device Linking", "Full Keyboard Typing", "Pin to Taskbar"),
                isFeatured = true
            ),
            StoreCatalogApp(
                id = "store_canva",
                name = "Canva",
                url = "https://www.canva.com",
                iconUrl = "https://www.google.com/s2/favicons?domain=canva.com&sz=128",
                category = "Productivity",
                developer = "Canva Pty Ltd",
                rating = 4.8f,
                downloadsLabel = "500M+ Users",
                tagline = "Design posters, presentations, thumbnails & videos",
                description = "Full desktop graphic design studio powered by mouse and keyboard inside a sleek resizable Bansify window.",
                accentHex = 0xFF00C4CC,
                features = listOf("Full Mouse Workspace", "Templates & Decks", "Zoom Controls", "Fullscreen Mode")
            ),
            StoreCatalogApp(
                id = "store_photopea",
                name = "Photopea",
                url = "https://www.photopea.com",
                iconUrl = "https://www.google.com/s2/favicons?domain=photopea.com&sz=128",
                category = "Productivity",
                developer = "Ivan Kutskir",
                rating = 4.9f,
                downloadsLabel = "50M+ Users",
                tagline = "Advanced Photoshop-grade PSD, XCF & Sketch editor",
                description = "Edit PSD layers, masks, RAW photos, and vectors natively in desktop mode with full mouse precision.",
                accentHex = 0xFF18A497,
                features = listOf("PSD & RAW Support", "Desktop Shortcuts", "Zero Install Bloat", "High-Res Canvas")
            ),
            StoreCatalogApp(
                id = "store_prime_video",
                name = "Prime Video",
                url = "https://www.primevideo.com",
                iconUrl = "https://www.google.com/s2/favicons?domain=primevideo.com&sz=128",
                category = "Streaming & TV",
                developer = "Amazon",
                rating = 4.6f,
                downloadsLabel = "500M+ Users",
                tagline = "Originals, live sports, movies & TV channels",
                description = "Enjoy Prime Video in desktop mode with seamless Smart TV fullscreen support and windowed browsing.",
                accentHex = 0xFF00A8E1,
                features = listOf("Widescreen Layout", "Fullscreen Video", "Fast Navigation", "Taskbar Pinning")
            ),
            StoreCatalogApp(
                id = "store_hotstar",
                name = "JioHotstar",
                url = "https://www.hotstar.com",
                iconUrl = "https://www.google.com/s2/favicons?domain=hotstar.com&sz=128",
                category = "Streaming & TV",
                developer = "Novi Digital",
                rating = 4.7f,
                downloadsLabel = "500M+ Users",
                tagline = "Live cricket, Bollywood, HBO, Disney & Star shows",
                description = "Stream live sports, movies, and shows right from your Smart TV desktop inside a clean Bansify app window.",
                accentHex = 0xFF1476FF,
                features = listOf("Live Sports & Movies", "Fullscreen Theater", "Mouse Scroll Ready", "Desktop Shortcut")
            ),
            StoreCatalogApp(
                id = "store_twitch",
                name = "Twitch",
                url = "https://www.twitch.tv",
                iconUrl = "https://www.google.com/s2/favicons?domain=twitch.tv&sz=128",
                category = "Streaming & TV",
                developer = "Twitch Interactive",
                rating = 4.7f,
                downloadsLabel = "200M+ Users",
                tagline = "Live gaming streams, esports & creator chat",
                description = "Watch live esports and interact in desktop chat side-by-side with your other open windows.",
                accentHex = 0xFF9146FF,
                features = listOf("Live Chat & Streams", "Theater Mode", "Fullscreen Playback", "Window Snap")
            ),
            StoreCatalogApp(
                id = "store_google_docs",
                name = "Google Docs",
                url = "https://docs.google.com",
                iconUrl = "https://www.google.com/s2/favicons?domain=docs.google.com&sz=128",
                category = "Productivity",
                developer = "Google LLC",
                rating = 4.8f,
                downloadsLabel = "1B+ Users",
                tagline = "Create, format & collaborate on cloud documents",
                description = "Full desktop word processor with keyboard formatting shortcuts and real-time collaboration.",
                accentHex = 0xFF4285F4,
                features = listOf("Desktop Word Processor", "Full Keyboard Support", "Cloud Autosave", "Multi-Window Work")
            ),
            StoreCatalogApp(
                id = "store_google_drive",
                name = "Google Drive",
                url = "https://drive.google.com",
                iconUrl = "https://www.google.com/s2/favicons?domain=drive.google.com&sz=128",
                category = "Productivity",
                developer = "Google LLC",
                rating = 4.8f,
                downloadsLabel = "5B+ Users",
                tagline = "Cloud storage, files, sheets & slides on your desktop",
                description = "Browse and organize all your cloud files alongside Bansify File Explorer.",
                accentHex = 0xFF0F9D58,
                features = listOf("Desktop File Grid", "Docs/Sheets/Slides", "Quick Search", "Pinned Access")
            ),
            StoreCatalogApp(
                id = "store_notion",
                name = "Notion",
                url = "https://www.notion.so",
                iconUrl = "https://www.google.com/s2/favicons?domain=notion.so&sz=128",
                category = "Productivity",
                developer = "Notion Labs",
                rating = 4.8f,
                downloadsLabel = "100M+ Users",
                tagline = "Connected workspace for docs, wikis & projects",
                description = "Manage notes, kanban boards, and databases in a crisp Windows-style desktop window.",
                accentHex = 0xFF6B7280,
                features = listOf("Slash Commands", "Kanban & Wikis", "Dark Theme Native", "Keyboard Friendly")
            ),
            StoreCatalogApp(
                id = "store_office",
                name = "Microsoft 365",
                url = "https://www.office.com",
                iconUrl = "https://www.google.com/s2/favicons?domain=office.com&sz=128",
                category = "Productivity",
                developer = "Microsoft",
                rating = 4.7f,
                downloadsLabel = "1B+ Users",
                tagline = "Word, Excel, PowerPoint & OneDrive for the web",
                description = "Access classic Office web apps inside Bansify Computer for authentic PC productivity.",
                accentHex = 0xFFD83B01,
                features = listOf("Word & Excel Web", "PowerPoint Slides", "OneDrive Sync", "Desktop Toolbar")
            ),
            StoreCatalogApp(
                id = "store_figma",
                name = "Figma",
                url = "https://www.figma.com",
                iconUrl = "https://www.google.com/s2/favicons?domain=figma.com&sz=128",
                category = "Productivity",
                developer = "Figma, Inc.",
                rating = 4.9f,
                downloadsLabel = "50M+ Users",
                tagline = "Collaborative UI design & prototyping canvas",
                description = "Inspect designs, review prototypes, and sketch in FigJam right on your big screen.",
                accentHex = 0xFFA259FF,
                features = listOf("Interactive Prototypes", "Mouse Pan & Zoom", "FigJam Boards", "Fullscreen Canvas")
            ),
            StoreCatalogApp(
                id = "store_telegram",
                name = "Telegram Web",
                url = "https://web.telegram.org",
                iconUrl = "https://www.google.com/s2/favicons?domain=web.telegram.org&sz=128",
                category = "Social",
                developer = "Telegram FZ-LLC",
                rating = 4.8f,
                downloadsLabel = "1B+ Users",
                tagline = "Fast cloud messaging, channels & file sharing",
                description = "Run Telegram's fast desktop web client cleanly alongside your work or streaming windows.",
                accentHex = 0xFF2AABEE,
                features = listOf("Instant Cloud Sync", "Channels & Groups", "Desktop Layout", "Dark Mode Ready")
            ),
            StoreCatalogApp(
                id = "store_instagram",
                name = "Instagram",
                url = "https://www.instagram.com",
                iconUrl = "https://www.google.com/s2/favicons?domain=instagram.com&sz=128",
                category = "Social",
                developer = "Meta Platforms",
                rating = 4.6f,
                downloadsLabel = "5B+ Users",
                tagline = "Reels, stories, direct messages & creator feeds",
                description = "Browse feeds, watch Reels, and reply to DMs comfortably with a keyboard and mouse.",
                accentHex = 0xFFE1306C,
                features = listOf("Desktop Sidebar UI", "Reels & Stories", "DM Keyboard Chat", "Clean Window Frame")
            ),
            StoreCatalogApp(
                id = "store_x",
                name = "X (Twitter)",
                url = "https://x.com",
                iconUrl = "https://www.google.com/s2/favicons?domain=x.com&sz=128",
                category = "Social",
                developer = "X Corp.",
                rating = 4.5f,
                downloadsLabel = "1B+ Users",
                tagline = "Real-time news, live commentary & communities",
                description = "Follow breaking news and live threads in a clean side-snapped desktop window.",
                accentHex = 0xFF1D9BF0,
                features = listOf("Live Timeline", "Snap Left/Right Ready", "Keyboard Shortcuts", "Media Viewer")
            ),
            StoreCatalogApp(
                id = "store_discord",
                name = "Discord",
                url = "https://discord.com/app",
                iconUrl = "https://www.google.com/s2/favicons?domain=discord.com&sz=128",
                category = "Social",
                developer = "Discord Inc.",
                rating = 4.8f,
                downloadsLabel = "500M+ Users",
                tagline = "Servers, community channels, chat & streaming",
                description = "Stay connected with gaming and dev communities in a full desktop Discord window.",
                accentHex = 0xFF5865F2,
                features = listOf("Full Server Sidebar", "Keyboard Navigation", "Taskbar Pinned", "Desktop Mode")
            ),
            StoreCatalogApp(
                id = "store_reddit",
                name = "Reddit",
                url = "https://www.reddit.com",
                iconUrl = "https://www.google.com/s2/favicons?domain=reddit.com&sz=128",
                category = "Social",
                developer = "Reddit, Inc.",
                rating = 4.6f,
                downloadsLabel = "500M+ Users",
                tagline = "Dive into communities, tech news & discussions",
                description = "Browse subreddits cleanly in widescreen desktop mode with smooth mouse scrolling.",
                accentHex = 0xFFFF4500,
                features = listOf("Desktop Feed", "Subreddit Explorer", "Zoom Adjustment", "Fullscreen Media")
            ),
            StoreCatalogApp(
                id = "store_github",
                name = "GitHub",
                url = "https://github.com",
                iconUrl = "https://www.google.com/s2/favicons?domain=github.com&sz=128",
                category = "AI & Dev",
                developer = "GitHub, Inc.",
                rating = 4.9f,
                downloadsLabel = "100M+ Devs",
                tagline = "Code hosting, pull requests, issues & repositories",
                description = "Inspect repositories, review PRs, and explore open-source projects right from your TV or tablet PC.",
                accentHex = 0xFF6E40C9,
                features = listOf("Code Viewer", "PR & Issues", "Desktop Layout", "Quick Navigation")
            ),
            StoreCatalogApp(
                id = "store_claude",
                name = "Claude",
                url = "https://claude.ai",
                iconUrl = "https://www.google.com/s2/favicons?domain=claude.ai&sz=128",
                category = "AI & Dev",
                developer = "Anthropic",
                rating = 4.9f,
                downloadsLabel = "50M+ Users",
                tagline = "Thoughtful AI workspace for analysis & coding",
                description = "Dedicated desktop window for long-form writing, artifact previews, and coding help.",
                accentHex = 0xFFD97757,
                features = listOf("Clean Desktop UI", "Side-by-Side Snap", "Fast Keyboard Chat", "Taskbar Pin")
            ),
            StoreCatalogApp(
                id = "store_soundcloud",
                name = "SoundCloud",
                url = "https://soundcloud.com",
                iconUrl = "https://www.google.com/s2/favicons?domain=soundcloud.com&sz=128",
                category = "Music & Media",
                developer = "SoundCloud Global",
                rating = 4.6f,
                downloadsLabel = "200M+ Users",
                tagline = "Discover indie music, DJ sets & remixes",
                description = "Stream underground mixes and trending tracks in the background while multitasking.",
                accentHex = 0xFFFF5500,
                features = listOf("Waveform Player", "Background Window", "Playlists", "Desktop Controls")
            ),
            StoreCatalogApp(
                id = "store_poki",
                name = "Poki Games",
                url = "https://poki.com",
                iconUrl = "https://www.google.com/s2/favicons?domain=poki.com&sz=128",
                category = "Gaming",
                developer = "Poki B.V.",
                rating = 4.7f,
                downloadsLabel = "100M+ Players",
                tagline = "Instant HTML5 desktop browser games with mouse & keyboard",
                description = "Play hundreds of instant web games with mouse & keyboard right on your Smart TV without downloading huge APKs.",
                accentHex = 0xFF00B8D9,
                features = listOf("Instant WebGL Play", "Mouse & Keyboard", "Fullscreen Mode", "Zero Storage Bloat")
            ),
            StoreCatalogApp(
                id = "store_lichess",
                name = "Lichess",
                url = "https://lichess.org",
                iconUrl = "https://www.google.com/s2/favicons?domain=lichess.org&sz=128",
                category = "Gaming",
                developer = "Lichess.org",
                rating = 4.9f,
                downloadsLabel = "50M+ Players",
                tagline = "Free, open-source online chess & puzzles",
                description = "Play blitz, rapid, and tactical chess puzzles on a huge screen with crisp mouse dragging.",
                accentHex = 0xFFEAB308,
                features = listOf("Mouse Drag Board", "Live Analysis", "Zero Ads", "Desktop Layout")
            )
        )
    }
}
