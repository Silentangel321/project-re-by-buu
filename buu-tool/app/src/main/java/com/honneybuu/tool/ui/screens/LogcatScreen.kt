package com.honneybuu.tool.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.honneybuu.tool.data.manager.LogcatEntry
import com.honneybuu.tool.data.manager.LogcatStatus
import com.honneybuu.tool.data.manager.LogLevel
import com.honneybuu.tool.ui.viewmodels.LogcatViewModel

/**
 * Live-Logcat Screen mit Farbcodierung
 * Zeigt Logs in Echtzeit mit auto-scroll
 * Inspiriert von: Matlog (pluscubed/matlog)
 */
@Composable
fun LogcatScreen(
    packageName: String,
    targetPid: Int? = null,
    viewModel: LogcatViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit = {}
) {
    val viewState by viewModel.viewState.collectAsState()
    val filteredEntries by viewModel.filteredEntries.collectAsState()
    val listState = rememberLazyListState()

    // Auto-scroll to bottom
    LaunchedEffect(filteredEntries.size) {
        if (viewState.autoScroll && filteredEntries.isNotEmpty()) {
            listState.animateScrollToItem(filteredEntries.size - 1)
        }
    }

    // Auto-start stream auf erster Load
    LaunchedEffect(packageName) {
        if (viewState.status == LogcatStatus.Idle) {
            viewModel.startLogcatStream(packageName, targetPid, clearBefore = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        LogcatHeader(
            packageName = packageName,
            onBack = onNavigateBack
        )

        // Status Bar
        StatusBar(
            status = viewState.status,
            lineCount = filteredEntries.size
        )

        // Logs
        Box(modifier = Modifier.weight(1f)) {
            if (filteredEntries.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    when (viewState.status) {
                        is LogcatStatus.Starting -> {
                            CircularProgressIndicator()
                        }
                        is LogcatStatus.Error -> {
                            Text(
                                text = "❌ ${(viewState.status as LogcatStatus.Error).message}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        else -> {
                            Text(
                                text = "⏳ Warte auf Logs...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = PaddingValues(8.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    items(filteredEntries) { entry ->
                        LogcatLogLine(entry = entry)
                    }
                }
            }
        }

        // Control Bar
        ControlBar(
            isPaused = viewState.paused,
            onPause = { viewModel.pauseLogcatStream() },
            onResume = { viewModel.resumeLogcatStream() },
            onClear = { viewModel.clearLogs() },
            onToggleAutoScroll = { viewModel.toggleAutoScroll() },
            autoScrollEnabled = viewState.autoScroll
        )

        // Stats Bar
        StatsBar(stats = viewState.stats)
    }
}

@Composable
private fun LogcatHeader(
    packageName: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Zurück")
            }

            Column {
                Text(
                    text = "🔍 Logcat",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = packageName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StatusBar(
    status: LogcatStatus,
    lineCount: Int
) {
    val statusText = when (status) {
        is LogcatStatus.Idle -> "⏹️ Gestoppt"
        is LogcatStatus.Starting -> "⏳ Wird gestartet..."
        is LogcatStatus.Streaming -> "🟢 Läuft ($lineCount Zeilen)"
        is LogcatStatus.Paused -> "⏸️ Pausiert ($lineCount Zeilen)"
        is LogcatStatus.Error -> "❌ Fehler"
    }

    val bgColor = when (status) {
        is LogcatStatus.Streaming -> Color(0xFF4CAF50)
        is LogcatStatus.Paused -> Color(0xFFFFC107)
        is LogcatStatus.Error -> Color(0xFFf44336)
        else -> Color(0xFF9E9E9E)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White
        )
    }
}

@Composable
private fun LogcatLogLine(entry: LogcatEntry) {
    val bgColor = when (entry.level) {
        LogLevel.ERROR, LogLevel.FATAL -> Color(0xFFFFEBEE)
        LogLevel.WARNING -> Color(0xFFFFF3E0)
        LogLevel.INFO -> Color(0xFFE3F2FD)
        LogLevel.DEBUG, LogLevel.VERBOSE -> Color(0xFFF5F5F5)
    }

    val textColor = when (entry.level) {
        LogLevel.ERROR, LogLevel.FATAL -> Color(0xFFD32F2F)
        LogLevel.WARNING -> Color(0xFFF57C00)
        LogLevel.INFO -> Color(0xFF1976D2)
        LogLevel.DEBUG -> Color(0xFF7B1FA2)
        LogLevel.VERBOSE -> Color(0xFF616161)
    }

    val levelIcon = when (entry.level) {
        LogLevel.VERBOSE -> "V"
        LogLevel.DEBUG -> "D"
        LogLevel.INFO -> "I"
        LogLevel.WARNING -> "W"
        LogLevel.ERROR -> "E"
        LogLevel.FATAL -> "F"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Level Badge
        Text(
            text = levelIcon,
            modifier = Modifier
                .background(textColor, shape = MaterialTheme.shapes.small)
                .padding(2.dp),
            color = Color.White,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace
        )

        // Timestamp
        Text(
            text = entry.timestamp,
            modifier = Modifier.width(90.dp),
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontFamily = FontFamily.Monospace,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1
        )

        // PID/TID
        Text(
            text = "${entry.pid}/${entry.tid}",
            modifier = Modifier.width(60.dp),
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontFamily = FontFamily.Monospace,
            fontSize = 8.sp
        )

        // Tag
        Text(
            text = entry.tag,
            modifier = Modifier.width(60.dp),
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontFamily = FontFamily.Monospace,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1
        )

        // Message
        Text(
            text = entry.message,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontFamily = FontFamily.Monospace,
            overflow = TextOverflow.Ellipsis,
            maxLines = 2
        )
    }
}

@Composable
private fun ControlBar(
    isPaused: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onClear: () -> Unit,
    onToggleAutoScroll: () -> Unit,
    autoScrollEnabled: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (isPaused) {
            IconButton(onClick = onResume) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Fortsetzen")
            }
        } else {
            IconButton(onClick = onPause) {
                Icon(Icons.Default.Pause, contentDescription = "Pausieren")
            }
        }

        IconButton(onClick = onClear) {
            Icon(Icons.Default.DeleteSweep, contentDescription = "Clearen")
        }

        IconButton(onClick = onToggleAutoScroll) {
            Icon(
                imageVector = if (autoScrollEnabled) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                contentDescription = "Auto-Scroll"
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        IconButton(onClick = {}) {
            Icon(Icons.Default.FileDownload, contentDescription = "Exportieren")
        }
    }
}

@Composable
private fun StatsBar(stats: com.honneybuu.tool.data.manager.LogcatStats) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StatChip(label = "Total", value = stats.totalLines.toString())
        StatChip(label = "Errors", value = stats.errorCount.toString(), color = Color(0xFFD32F2F))
        StatChip(label = "Warnings", value = stats.warningCount.toString(), color = Color(0xFFF57C00))
        StatChip(label = "Info", value = stats.infoCount.toString(), color = Color(0xFF1976D2))
        StatChip(label = "Debug", value = stats.debugCount.toString(), color = Color(0xFF7B1FA2))
    }
}

@Composable
private fun StatChip(
    label: String,
    value: String,
    color: Color = MaterialTheme.colorScheme.primary
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .background(color.copy(alpha = 0.1f), shape = MaterialTheme.shapes.small)
            .padding(4.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}
