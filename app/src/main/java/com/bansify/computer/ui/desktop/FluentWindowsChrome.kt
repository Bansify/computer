package com.bansify.computer.ui.desktop

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.bansify.computer.model.WindowSnapState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Authentic Windows 11 Mica / Acrylic surface modifier with layered translucent glass tint,
 * crisp 1dp inner highlight rim, and elevated ambient drop shadow.
 */
fun Modifier.fluentAcrylicSurface(
    shape: Shape,
    baseColor: Color,
    borderColor: Color,
    elevation: Dp = 20.dp,
    acrylicEnabled: Boolean = true
): Modifier = this
    .shadow(elevation = elevation, shape = shape, clip = false)
    .clip(shape)
    .background(
        if (acrylicEnabled) {
            Brush.verticalGradient(
                listOf(
                    baseColor.copy(alpha = 0.88f),
                    baseColor.copy(alpha = 0.94f)
                )
            )
        } else {
            Brush.verticalGradient(listOf(baseColor, baseColor))
        }
    )
    .border(
        width = 1.dp,
        brush = Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (acrylicEnabled) 0.24f else 0.12f),
                borderColor.copy(alpha = 0.45f)
            )
        ),
        shape = shape
    )

/**
 * Applies hardware-accelerated blur on Android 12+ (API 31+) with safe graceful fallback on older TVs.
 */
fun Modifier.optionalWallpaperBlur(radius: Dp, enabled: Boolean = true): Modifier =
    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        this.blur(radius)
    } else {
        this
    }

/**
 * Subtle Windows 11 hover tooltip pill shown above taskbar / titlebar controls when hovered with a mouse.
 */
@Composable
fun WindowsTooltipAnchor(
    tooltip: String,
    modifier: Modifier = Modifier,
    yOffsetDp: Dp = (-44).dp,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val offsetPx = with(density) { yOffsetDp.roundToPx() }

    Box(modifier = modifier.hoverable(interactionSource)) {
        content()
        if (isHovered && tooltip.isNotBlank()) {
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, offsetPx),
                properties = PopupProperties(focusable = false)
            ) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.96f),
                    modifier = Modifier
                        .shadow(10.dp, RoundedCornerShape(7.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
                ) {
                    Text(
                        text = tooltip,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

/**
 * Aero Snap translucent frosted-glass ghost preview box showing where a dragged window will land.
 */
@Composable
fun AeroSnapGhostOverlay(
    snapPreview: WindowSnapState?,
    desktopWidthDp: Dp,
    desktopHeightDp: Dp,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val visible = snapPreview != null && snapPreview != WindowSnapState.NORMAL

    val bounds = remember(snapPreview, desktopWidthDp, desktopHeightDp) {
        val pad = 8.dp
        val halfW = desktopWidthDp / 2f
        val halfH = desktopHeightDp / 2f
        val thirdW = desktopWidthDp / 3f
        when (snapPreview) {
            WindowSnapState.MAXIMIZED -> QuadBounds(pad, pad, desktopWidthDp - pad * 2, desktopHeightDp - pad * 2)
            WindowSnapState.SNAP_LEFT -> QuadBounds(pad, pad, halfW - pad * 1.5f, desktopHeightDp - pad * 2)
            WindowSnapState.SNAP_RIGHT -> QuadBounds(halfW + pad * 0.5f, pad, halfW - pad * 1.5f, desktopHeightDp - pad * 2)
            WindowSnapState.SNAP_TOP_LEFT -> QuadBounds(pad, pad, halfW - pad * 1.5f, halfH - pad * 1.5f)
            WindowSnapState.SNAP_TOP_RIGHT -> QuadBounds(halfW + pad * 0.5f, pad, halfW - pad * 1.5f, halfH - pad * 1.5f)
            WindowSnapState.SNAP_BOTTOM_LEFT -> QuadBounds(pad, halfH + pad * 0.5f, halfW - pad * 1.5f, halfH - pad * 1.5f)
            WindowSnapState.SNAP_BOTTOM_RIGHT -> QuadBounds(halfW + pad * 0.5f, halfH + pad * 0.5f, halfW - pad * 1.5f, halfH - pad * 1.5f)
            WindowSnapState.SNAP_LEFT_THIRD -> QuadBounds(pad, pad, thirdW - pad * 1.5f, desktopHeightDp - pad * 2)
            WindowSnapState.SNAP_CENTER_THIRD -> QuadBounds(thirdW + pad * 0.5f, pad, thirdW - pad, desktopHeightDp - pad * 2)
            WindowSnapState.SNAP_RIGHT_THIRD -> QuadBounds(thirdW * 2f + pad * 0.5f, pad, thirdW - pad * 1.5f, desktopHeightDp - pad * 2)
            else -> QuadBounds(0.dp, 0.dp, 0.dp, 0.dp)
        }
    }

    val animX by animateDpAsState(bounds.x, spring(stiffness = 520f), label = "snap_x")
    val animY by animateDpAsState(bounds.y, spring(stiffness = 520f), label = "snap_y")
    val animW by animateDpAsState(bounds.w, spring(stiffness = 520f), label = "snap_w")
    val animH by animateDpAsState(bounds.h, spring(stiffness = 520f), label = "snap_h")
    val alpha by animateFloatAsState(if (visible) 1f else 0f, label = "snap_alpha")

    if (alpha > 0.01f) {
        Box(
            modifier = modifier
                .offset {
                    with(density) {
                        IntOffset(animX.toPx().roundToInt(), animY.toPx().roundToInt())
                    }
                }
                .size(width = animW.coerceAtLeast(0.dp), height = animH.coerceAtLeast(0.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f * alpha))
                .border(
                    width = 2.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.82f * alpha),
                    shape = RoundedCornerShape(12.dp)
                )
                .testTag("aero_snap_ghost_preview")
        )
    }
}

private data class QuadBounds(val x: Dp, val y: Dp, val w: Dp, val h: Dp)

/**
 * Windows 11 Top-Center Snap Drop Bar that slides down while dragging any window.
 */
@Composable
fun TopSnapDropBar(
    visible: Boolean,
    activeSnap: WindowSnapState?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp),
            color = Color.Transparent,
            modifier = Modifier
                .fluentAcrylicSurface(
                    shape = RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp),
                    baseColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    borderColor = MaterialTheme.colorScheme.outline,
                    elevation = 16.dp
                )
                .padding(horizontal = 14.dp, vertical = 9.dp)
                .testTag("windows_top_snap_bar")
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 50/50 preview group
                Row(
                    modifier = Modifier
                        .size(width = 66.dp, height = 34.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    SnapBarCell(activeSnap == WindowSnapState.SNAP_LEFT, Modifier.weight(1f).fillMaxSize())
                    SnapBarCell(activeSnap == WindowSnapState.SNAP_RIGHT, Modifier.weight(1f).fillMaxSize())
                }

                // Fullscreen Maximize cell
                Box(
                    modifier = Modifier
                        .size(width = 56.dp, height = 34.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                        .padding(3.dp)
                ) {
                    SnapBarCell(activeSnap == WindowSnapState.MAXIMIZED, Modifier.fillMaxSize())
                }

                // 3-Column TV split preview group
                Row(
                    modifier = Modifier
                        .size(width = 76.dp, height = 34.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    SnapBarCell(activeSnap == WindowSnapState.SNAP_LEFT_THIRD, Modifier.weight(1f).fillMaxSize())
                    SnapBarCell(activeSnap == WindowSnapState.SNAP_CENTER_THIRD, Modifier.weight(1f).fillMaxSize())
                    SnapBarCell(activeSnap == WindowSnapState.SNAP_RIGHT_THIRD, Modifier.weight(1f).fillMaxSize())
                }

                // 4-Corner TV Quadrant preview group
                Column(
                    modifier = Modifier
                        .size(width = 66.dp, height = 34.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                        .padding(3.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        SnapBarCell(activeSnap == WindowSnapState.SNAP_TOP_LEFT, Modifier.weight(1f).fillMaxSize())
                        SnapBarCell(activeSnap == WindowSnapState.SNAP_TOP_RIGHT, Modifier.weight(1f).fillMaxSize())
                    }
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        SnapBarCell(activeSnap == WindowSnapState.SNAP_BOTTOM_LEFT, Modifier.weight(1f).fillMaxSize())
                        SnapBarCell(activeSnap == WindowSnapState.SNAP_BOTTOM_RIGHT, Modifier.weight(1f).fillMaxSize())
                    }
                }
            }
        }
    }
}

@Composable
private fun SnapBarCell(active: Boolean, modifier: Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(
                if (active) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
            )
    )
}

/**
 * Windows 11 Floating Bottom-Center Volume OSD Pill.
 */
@Composable
fun WindowsVolumeOsd(
    volumePercent: Int,
    acrylicEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val icon = when {
        volumePercent <= 0 -> Icons.Rounded.VolumeOff
        volumePercent < 45 -> Icons.Rounded.VolumeDown
        else -> Icons.Rounded.VolumeUp
    }
    Row(
        modifier = modifier
            .width(236.dp)
            .fluentAcrylicSurface(
                shape = RoundedCornerShape(14.dp),
                baseColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                borderColor = MaterialTheme.colorScheme.outline,
                elevation = 18.dp,
                acrylicEnabled = acrylicEnabled
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("windows_volume_osd"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = "Volume",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        LinearProgressIndicator(
            progress = { (volumePercent / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )
        Text(
            text = "$volumePercent",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(28.dp)
        )
    }
}

/**
 * Windows 11 Context Menu Quick-Action Icon Strip (iconic top bar of Cut/Copy/Pin/Delete icons).
 */
data class ContextStripAction(
    val icon: ImageVector,
    val label: String,
    val tint: Color? = null,
    val onClick: () -> Unit
)

@Composable
fun Win11ContextQuickStrip(actions: List<ContextStripAction>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        actions.forEach { act ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .desktopHover(RoundedCornerShape(8.dp))
                    .clickable(onClick = act.onClick)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = act.icon,
                    contentDescription = act.label,
                    tint = act.tint ?: MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = act.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = act.tint ?: MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Right-aligned keyboard shortcut label for authentic Windows 11 context menu items.
 */
@Composable
fun Win11ShortcutHint(shortcut: String) {
    Text(
        text = shortcut,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
    )
}

/**
 * Translucent Windows 11 Power / Sleep / Lock / Restart Action Overlay.
 */
@Composable
fun WindowsPowerModal(
    computerName: String,
    acrylicEnabled: Boolean,
    onSleepScreensaver: () -> Unit,
    onLock: () -> Unit,
    onRestartDesktop: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.52f))
            .clickable(onClick = onDismiss)
            .testTag("windows_power_modal"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(420.dp)
                .fluentAcrylicSurface(
                    shape = RoundedCornerShape(18.dp),
                    baseColor = MaterialTheme.colorScheme.surface,
                    borderColor = MaterialTheme.colorScheme.primary,
                    elevation = 28.dp,
                    acrylicEnabled = acrylicEnabled
                )
                .clickable(enabled = false) {}
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Column {
                    Text("Power Options", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold))
                    Text(computerName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PowerOptionTile(
                    icon = Icons.Rounded.NightlightRound,
                    label = "Sleep",
                    subtitle = "OLED Clock",
                    onClick = onSleepScreensaver,
                    modifier = Modifier.weight(1f).testTag("power_sleep_button")
                )
                PowerOptionTile(
                    icon = Icons.Rounded.Lock,
                    label = "Lock",
                    subtitle = "Sign-In",
                    onClick = onLock,
                    modifier = Modifier.weight(1f).testTag("power_lock_button")
                )
                PowerOptionTile(
                    icon = Icons.Rounded.RestartAlt,
                    label = "Restart",
                    subtitle = "Reset Session",
                    onClick = onRestartDesktop,
                    modifier = Modifier.weight(1f).testTag("power_restart_button")
                )
            }

            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    }
}

@Composable
private fun PowerOptionTile(
    icon: ImageVector,
    label: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .desktopHover(RoundedCornerShape(12.dp), MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
        Text(label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Lightweight Windows-style UI Sound Feedback Synthesizer (zero external audio files needed).
 */
enum class UiSoundKind { STARTUP, NOTIFY, SNAP, ERROR }

object WindowsSoundEngine {
    private val scope = CoroutineScope(Dispatchers.Default)
    @Volatile
    private var alarmRingJob: kotlinx.coroutines.Job? = null
    @Volatile
    private var activeRingtone: android.media.Ringtone? = null

    fun play(kind: UiSoundKind) {
        scope.launch {
            runCatching {
                val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 38)
                try {
                    when (kind) {
                        UiSoundKind.STARTUP -> {
                            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 90)
                            delay(100)
                            tg.startTone(ToneGenerator.TONE_PROP_ACK, 130)
                            delay(160)
                        }
                        UiSoundKind.NOTIFY -> {
                            tg.startTone(ToneGenerator.TONE_PROP_ACK, 110)
                            delay(130)
                        }
                        UiSoundKind.SNAP -> {
                            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 45)
                            delay(65)
                        }
                        UiSoundKind.ERROR -> {
                            tg.startTone(ToneGenerator.TONE_PROP_NACK, 160)
                            delay(190)
                        }
                    }
                } finally {
                    tg.release()
                }
            }
        }
    }

    fun startAlarmRing(context: android.content.Context) {
        stopAlarmRing()
        val appCtx = context.applicationContext
        alarmRingJob = scope.launch {
            val ringtoneStarted = runCatching {
                val uri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)
                    ?: android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
                    ?: android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_RINGTONE)
                val rt = uri?.let { android.media.RingtoneManager.getRingtone(appCtx, it) }
                if (rt != null) {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                        rt.isLooping = true
                    }
                    activeRingtone = rt
                    rt.play()
                    true
                } else false
            }.getOrDefault(false)

            // Always run a clean synthesized chime fallback (essential on AOSP Android TV boxes without alarm ringtones)
            val endTime = System.currentTimeMillis() + 60_000L
            while (System.currentTimeMillis() < endTime) {
                if (ringtoneStarted) {
                    val rt = activeRingtone
                    if (rt != null && !rt.isPlaying) {
                        runCatching { rt.play() }
                    }
                    delay(1200L)
                } else {
                    runCatching {
                        val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 88)
                        try {
                            tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 280)
                            delay(340L)
                            tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 280)
                            delay(340L)
                            tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 260)
                        } finally {
                            delay(300L)
                            tg.release()
                        }
                    }
                    delay(900L)
                }
            }
            stopAlarmRing()
        }
    }

    fun stopAlarmRing() {
        alarmRingJob?.cancel()
        alarmRingJob = null
        runCatching { activeRingtone?.stop() }
        activeRingtone = null
    }
}
