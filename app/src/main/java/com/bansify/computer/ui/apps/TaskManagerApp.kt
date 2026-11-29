package com.bansify.computer.ui.apps

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bansify.computer.model.DesktopWindow
import com.bansify.computer.model.SystemTelemetry
import com.bansify.computer.ui.desktop.SystemAppIconBadge
import java.util.Locale

@Composable
fun TaskManagerApp(
    windows: List<DesktopWindow>,
    telemetry: SystemTelemetry,
    ramHistory: List<Float>,
    onFocusWindow: (String) -> Unit,
    onEndTask: (String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Processes (${windows.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Performance") })
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (windows.isEmpty()) {
                    item {
                        Text(
                            text = "No foreground app windows currently running.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    items(windows, key = { it.id }) { win ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SystemAppIconBadge(
                                    kind = win.kind,
                                    size = 30.dp,
                                    webAppIconUrl = win.webAppIconUrl,
                                    webAppAccentHex = win.webAppAccentHex
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(win.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "Desktop #${win.desktopId} • ${if (win.isMinimized) "Minimized" else "Running"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(onClick = { onFocusWindow(win.id) }) { Text("Switch") }
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { onEndTask(win.id) },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.testTag("taskmgr_end_${win.id}")
                                ) { Text("End Task") }
                            }
                        }
                    }
                }
            }
        } else {
            val primaryColor = MaterialTheme.colorScheme.primary
            val outlineColor = MaterialTheme.colorScheme.outlineVariant
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricBox(
                        title = "Memory (RAM)",
                        value = "${telemetry.ramPercent}%",
                        subtitle = "${telemetry.ramUsedMb} / ${telemetry.ramTotalMb} MB",
                        modifier = Modifier.weight(1f)
                    )
                    MetricBox(
                        title = "CPU Cores",
                        value = "${telemetry.cpuCores}",
                        subtitle = Build.SUPPORTED_ABIS.firstOrNull() ?: "ARM64",
                        modifier = Modifier.weight(1f)
                    )
                    MetricBox(
                        title = "Storage",
                        value = String.format(Locale.US, "%.1f GB", telemetry.storageUsedGb),
                        subtitle = String.format(Locale.US, "of %.1f GB Total", telemetry.storageTotalGb),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Live RAM Graph
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Live Memory Utilization History",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            // Grid lines
                            for (i in 1..3) {
                                val y = h * (i / 4f)
                                drawLine(outlineColor.copy(alpha = 0.45f), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                            }
                            if (ramHistory.size >= 2) {
                                val stepX = w / (ramHistory.size - 1).coerceAtLeast(1)
                                val linePath = Path()
                                val fillPath = Path()
                                ramHistory.forEachIndexed { idx, value ->
                                    val x = idx * stepX
                                    val y = h - (value.coerceIn(0.02f, 1f) * h)
                                    if (idx == 0) {
                                        linePath.moveTo(x, y)
                                        fillPath.moveTo(x, h)
                                        fillPath.lineTo(x, y)
                                    } else {
                                        linePath.lineTo(x, y)
                                        fillPath.lineTo(x, y)
                                    }
                                }
                                fillPath.lineTo(w, h)
                                fillPath.close()
                                drawPath(
                                    path = fillPath,
                                    brush = Brush.verticalGradient(
                                        listOf(primaryColor.copy(alpha = 0.35f), primaryColor.copy(alpha = 0.02f))
                                    )
                                )
                                drawPath(path = linePath, color = primaryColor, style = Stroke(width = 3f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricBox(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
