package com.honneybuu.tool.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.honneybuu.tool.domain.models.ClipboardOperation
import com.honneybuu.tool.domain.models.ClipboardState
import com.honneybuu.tool.domain.models.FilePaneState
import com.honneybuu.tool.ui.viewmodels.CarouselViewModel
import java.io.File

/**
 * Multi-Pane-Karussell-Screen
 * Zeigt exakt zwei vertikale Spalten (Panes) nebeneinander mit horizontalem Swiping
 * Unterstützt Cross-Card Datenfluss via Clipboard (Klick, Swipe, Paste)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MultiPaneCarouselScreen(
    viewModel: CarouselViewModel = hiltViewModel(),
    onNavigateToAdvancedFeatures: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    // Berechnet die exakte Displaybreite, um sie sauber durch 2 zu teilen
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val paneWidth = screenWidth / 2

    val pagerState = rememberPagerState(pageCount = { uiState.panes.size })

    Scaffold(
        bottomBar = {
            BottomAppBar(
                actions = {
                    // Der magische Button zum Anhängen neuer Panes (Karten)
                    IconButton(onClick = { viewModel.addNewPane() }) {
                        Icon(Icons.Default.Star, contentDescription = "Karte hinzufügen")
                    }

                    // Visueller Indikator, ob sich etwas im globalen Clipboard befindet
                    if (uiState.clipboard.sourceFiles.isNotEmpty()) {
                        Row(
                            modifier = Modifier.padding(start = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Clipboard geladen",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                            Text(
                                text = "${uiState.clipboard.sourceFiles.size} Item(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Clipboard leeren Button (wenn gefüllt)
                    if (uiState.clipboard.sourceFiles.isNotEmpty()) {
                        IconButton(onClick = { viewModel.clearClipboard() }) {
                            Icon(Icons.Default.Close, contentDescription = "Clipboard leeren")
                        }
                    }
                },
                floatingActionButton = {
                    // Schneller Absprung in deine Advanced Features
                    FloatingActionButton(onClick = onNavigateToAdvancedFeatures) {
                        Icon(Icons.Default.Add, contentDescription = "Advanced Features")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (uiState.panes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Keine Panes verfügbar. Drücke das Stern-Icon um zu starten.")
            }
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                pageSize = androidx.compose.foundation.pager.PageSize.Fixed(paneWidth),
                beyondViewportPageCount = 2 // Lädt umliegende Panes für butterweiches Swipen im Speicher vor
            ) { page ->
                if (page < uiState.panes.size) {
                    val paneState = uiState.panes[page]

                    // Render der einzelnen Dateimanager-Spalte
                    FilePaneComponent(
                        paneState = paneState,
                        clipboardState = uiState.clipboard,
                        onDirectoryClick = { dir -> viewModel.navigateToDirectory(paneState.id, dir) },
                        onFileLongClick = { file ->
                            viewModel.setClipboard(listOf(file), ClipboardOperation.COPY, paneState.id)
                        },
                        onPasteExecute = { viewModel.pasteClipboard(paneState.currentPath) }
                    )
                }
            }
        }
    }
}

/**
 * Einzelne Dateimanager-Spalte (Pane)
 * Zeigt den aktuellen Pfad, Dateiliste und Navigations-/Paste-Funktionalität
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FilePaneComponent(
    paneState: FilePaneState,
    clipboardState: ClipboardState,
    onDirectoryClick: (File) -> Unit,
    onFileLongClick: (File) -> Unit,
    onPasteExecute: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header: Zeigt den aktuellen Pfad der Karte an
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = paneState.currentPath.absolutePath,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(8.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (paneState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (paneState.errorMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Fehler: ${paneState.errorMessage}",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                // Dateiliste der Karte
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 1.dp)
                ) {
                    // "Ordner nach oben" Navigation
                    val parentFile = paneState.currentPath.parentFile
                    if (parentFile != null) {
                        item {
                            ListItem(
                                headlineContent = { Text("..") },
                                leadingContent = {
                                    Icon(Icons.Default.FolderOpen, contentDescription = "Zurück")
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onDirectoryClick(parentFile) }
                            )
                        }
                    }

                    items(paneState.filesList) { file ->
                        ListItem(
                            headlineContent = { Text(file.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            supportingContent = {
                                Text(
                                    text = if (file.isDirectory) "Ordner" else "${file.length()} B",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            leadingContent = {
                                Icon(
                                    imageVector = if (file.isDirectory) Icons.Default.Folder else Icons.Default.InsertDriveFile,
                                    contentDescription = null,
                                    tint = if (file.isDirectory) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = {
                                        if (file.isDirectory) onDirectoryClick(file)
                                        // Hier klinkt sich später dein Dex/Smali-Vorschau-Editor ein
                                    },
                                    onLongClick = { onFileLongClick(file) }
                                )
                        )
                    }
                }
            }
        }

        // Floating Paste Button: Erscheint NUR innerhalb des Zielordners,
        // wenn Daten im Clipboard liegen und die Quelle NICHT diese Karte selbst ist.
        if (clipboardState.sourceFiles.isNotEmpty() && clipboardState.sourcePaneId != paneState.id) {
            ExtendedFloatingActionButton(
                onClick = onPasteExecute,
                icon = { Icon(Icons.Default.ContentPaste, contentDescription = "Hier einfügen") },
                text = { Text("Einfügen") },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        }
    }
}
