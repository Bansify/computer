package com.bansify.computer.ui.apps

import android.media.MediaPlayer
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.bansify.computer.data.repository.ExplorerItem
import com.bansify.computer.data.repository.FileSystemManager
import com.bansify.computer.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

@Composable
fun MediaViewerApp(
    fileSystemManager: FileSystemManager,
    initialFilePath: String?,
    onEditInNotepad: (String) -> Unit,
    onTitleChanged: (String) -> Unit
) {
    var activeRelPath by remember { mutableStateOf(initialFilePath) }
    var availableFiles by remember { mutableStateOf<List<ExplorerItem>>(emptyList()) }
    var showPicker by remember { mutableStateOf(initialFilePath.isNullOrBlank()) }

    LaunchedEffect(showPicker) {
        if (showPicker) {
            val folders = listOf("Documents", "Downloads", "Pictures", "Music", "Videos", "Desktop")
            val collected = mutableListOf<ExplorerItem>()
            folders.forEach { folder ->
                collected.addAll(fileSystemManager.listDirectory(folder).filterNot { it.isDirectory })
            }
            availableFiles = collected
        }
    }

    LaunchedEffect(activeRelPath) {
        activeRelPath?.let { onTitleChanged("${it.substringAfterLast("/")} - Media Viewer") }
    }

    val safeFile: File? = remember(activeRelPath) {
        activeRelPath?.let { runCatching { fileSystemManager.resolveSafeFile(it) }.getOrNull() }
    }
    val ext = remember(activeRelPath) { activeRelPath?.substringAfterLast(".", "")?.lowercase().orEmpty() }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        // Top Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { showPicker = !showPicker },
                modifier = Modifier.testTag("mediaviewer_open_picker")
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (showPicker) "Close File Picker" else "Open File")
            }

            Text(
                text = activeRelPath?.let { "C:\\${it.replace("/", "\\")}" } ?: "Select a photo, video, audio, or Markdown document",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )

            if (!activeRelPath.isNullOrBlank() && ext in setOf("md", "html", "htm", "txt", "json")) {
                IconButton(onClick = { onEditInNotepad(activeRelPath!!) }) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit in Notepad")
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            if (showPicker || safeFile == null || !safeFile.exists()) {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Text(
                        text = "Bansify Media & Document Library",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = "Photos (.jpg, .png, .webp), Videos (.mp4, .mkv), Audio (.mp3, .wav) & Markdown (.md) from BansifyDrive",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (availableFiles.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No files found yet. Download media via Bansify Browser or create notes in File Explorer.")
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(availableFiles, key = { it.relativePath }) { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .clickable {
                                            activeRelPath = item.relativePath
                                            showPicker = false
                                        }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val icon = when (item.extension) {
                                        "jpg", "jpeg", "png", "webp", "gif", "bmp" -> Icons.Rounded.Image
                                        "mp4", "mkv", "webm", "3gp" -> Icons.Rounded.Movie
                                        "mp3", "wav", "ogg", "m4a" -> Icons.Rounded.Audiotrack
                                        else -> Icons.Rounded.Description
                                    }
                                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            text = "C:\\${item.relativePath.replace("/", "\\")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                when (ext) {
                    "jpg", "jpeg", "png", "webp", "gif", "bmp" -> PhotoViewerPane(file = safeFile)
                    "mp4", "mkv", "webm", "3gp" -> VideoPlayerPane(file = safeFile)
                    "mp3", "wav", "ogg", "m4a" -> AudioPlayerPane(file = safeFile)
                    else -> MarkdownReaderPane(fileSystemManager = fileSystemManager, relativePath = activeRelPath!!)
                }
            }
        }
    }
}

@Composable
private fun PhotoViewerPane(file: File) {
    var scale by remember(file) { mutableFloatStateOf(1f) }
    var rotation by remember(file) { mutableFloatStateOf(0f) }

    val context = LocalContext.current
    val photoRequest = remember(file.absolutePath) {
        ImageRequest.Builder(context)
            .data(file)
            .size(1920, 1080)
            .allowRgb565(true)
            .crossfade(false)
            .build()
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF161616))) {
        AsyncImage(
            model = photoRequest,
            contentDescription = file.name,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    rotationZ = rotation
                )
        )

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.Black.copy(alpha = 0.72f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(24.dp))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = { scale = (scale - 0.25f).coerceAtLeast(0.5f) }) {
                    Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out", tint = Color.White)
                }
                Text("${(scale * 100).toInt()}%", color = Color.White, style = MaterialTheme.typography.labelMedium)
                IconButton(onClick = { scale = (scale + 0.25f).coerceAtMost(3f) }) {
                    Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in", tint = Color.White)
                }
                IconButton(onClick = { rotation = (rotation + 90f) % 360f }) {
                    Icon(Icons.Rounded.RotateRight, contentDescription = "Rotate", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun VideoPlayerPane(file: File) {
    var videoError by remember(file.absolutePath) { mutableStateOf<String?>(null) }
    var videoViewRef by remember(file.absolutePath) { mutableStateOf<VideoView?>(null) }

    DisposableEffect(file.absolutePath) {
        onDispose {
            runCatching {
                videoViewRef?.stopPlayback()
                videoViewRef?.suspend()
            }
            videoViewRef = null
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        if (videoError != null) {
            Text(
                text = videoError!!,
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(24.dp)
            )
        } else {
            androidx.compose.runtime.key(file.absolutePath) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val controller = MediaController(ctx)
                            controller.setAnchorView(this)
                            setMediaController(controller)
                            setOnErrorListener { _, _, _ ->
                                videoError = "Unable to play this video format (${file.name})."
                                true
                            }
                            setOnPreparedListener { runCatching { start() } }
                            runCatching { setVideoURI(Uri.fromFile(file)) }
                                .onFailure { videoError = "Could not open video file." }
                            videoViewRef = this
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun AudioPlayerPane(file: File) {
    var player by remember(file.absolutePath) { mutableStateOf<MediaPlayer?>(null) }
    var isPrepared by remember(file.absolutePath) { mutableStateOf(false) }
    var isPlaying by remember(file.absolutePath) { mutableStateOf(false) }
    var audioError by remember(file.absolutePath) { mutableStateOf<String?>(null) }
    var positionMs by remember(file.absolutePath) { mutableIntStateOf(0) }
    var durationMs by remember(file.absolutePath) { mutableIntStateOf(1) }

    DisposableEffect(file.absolutePath) {
        val mp = runCatching {
            MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnPreparedListener { prepared ->
                    durationMs = prepared.duration.coerceAtLeast(1)
                    isPrepared = true
                    runCatching {
                        prepared.start()
                        isPlaying = true
                    }
                }
                setOnCompletionListener {
                    isPlaying = false
                }
                setOnErrorListener { _, _, _ ->
                    audioError = "Unable to play audio file (${file.name})."
                    isPlaying = false
                    true
                }
                prepareAsync()
            }
        }.onFailure {
            audioError = "Could not load audio file (${file.name})."
        }.getOrNull()
        player = mp
        onDispose {
            runCatching { mp?.stop() }
            runCatching { mp?.release() }
            player = null
        }
    }

    LaunchedEffect(player, isPlaying, isPrepared) {
        while (isPlaying && isPrepared && player != null) {
            positionMs = runCatching { player?.currentPosition ?: 0 }.getOrDefault(0)
            if (runCatching { player?.isPlaying }.getOrNull() == false) {
                isPlaying = false
            }
            delay(500L)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.width(380.dp).padding(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Audiotrack,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Text(file.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                if (audioError != null) {
                    Text(
                        text = audioError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Slider(
                        value = positionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                        onValueChange = { target ->
                            positionMs = target.toInt()
                            if (isPrepared) runCatching { player?.seekTo(positionMs) }
                        },
                        valueRange = 0f..durationMs.toFloat(),
                        enabled = isPrepared
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatMillis(positionMs), style = MaterialTheme.typography.labelSmall)
                        Text(formatMillis(durationMs), style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(
                        enabled = isPrepared,
                        onClick = {
                            val mp = player ?: return@IconButton
                            runCatching {
                                if (mp.isPlaying) {
                                    mp.pause()
                                    isPlaying = false
                                } else {
                                    mp.start()
                                    isPlaying = true
                                }
                            }
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MarkdownReaderPane(fileSystemManager: FileSystemManager, relativePath: String) {
    var content by remember(relativePath) { mutableStateOf("") }
    LaunchedEffect(relativePath) {
        content = fileSystemManager.readTextFile(relativePath)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        content.lines().forEach { rawLine ->
            val line = rawLine.trimEnd()
            when {
                line.startsWith("# ") -> Text(
                    text = line.removePrefix("# "),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                line.startsWith("## ") -> Text(
                    text = line.removePrefix("## "),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 8.dp)
                )
                line.startsWith("- ") -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("•", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Text(
                        text = line.removePrefix("- ").replace("**", ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                line.startsWith("```") -> Unit
                line.isBlank() -> Spacer(modifier = Modifier.height(4.dp))
                else -> Text(
                    text = line.replace("**", ""),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = if (line.startsWith("    ")) JetBrainsMonoFontFamily else MaterialTheme.typography.bodyMedium.fontFamily
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

private fun formatMillis(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", totalSec / 60, totalSec % 60)
}
