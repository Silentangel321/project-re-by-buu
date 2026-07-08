package com.honneybuu.tool.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.honneybuu.tool.ui.components.BuuBrandHeader
import com.honneybuu.tool.ui.state.BuuToolSession
import com.honneybuu.tool.ui.state.SavedFolder
import com.honneybuu.tool.ui.utils.FolderChildEntry
import com.honneybuu.tool.ui.utils.PreviewEncoding
import com.honneybuu.tool.ui.utils.SimpleDocumentInfo
import com.honneybuu.tool.ui.utils.SimpleFolderInfo
import com.honneybuu.tool.ui.utils.TextPreviewResult
import com.honneybuu.tool.ui.utils.formatBytes
import com.honneybuu.tool.ui.utils.formatTimestamp
import com.honneybuu.tool.ui.utils.persistUriPermission
import com.honneybuu.tool.ui.utils.queryDocumentInfo
import com.honneybuu.tool.ui.utils.queryFolderInfo
import com.honneybuu.tool.ui.utils.readTextPreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PaneLocation(
    val label: String,
    val uriString: String
)

data class ExplorerPane(
    val id: Int,
    val title: String,
    val currentPath: String,
    val currentUriString: String?,
    val allItems: List<FolderChildEntry>,
    val history: List<PaneLocation>
)

private enum class FileSortMode(val label: String) {
    NAME("Name"),
    TYPE("Typ"),
    SIZE("Größe")
}

@Composable
fun FilesScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedFileInfo by remember { mutableStateOf<SimpleDocumentInfo?>(null) }
    var selectedFolderInfo by remember { mutableStateOf<SimpleFolderInfo?>(null) }
    var selectedEntry by remember { mutableStateOf<FolderChildEntry?>(null) }
    var previewEntry by remember { mutableStateOf<FolderChildEntry?>(null) }
    var previewEncoding by remember { mutableStateOf(PreviewEncoding.AUTO) }
    var previewResult by remember { mutableStateOf<TextPreviewResult?>(null) }
    var previewError by remember { mutableStateOf<String?>(null) }
    var filterQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(FileSortMode.NAME) }
    var panes by remember {
        mutableStateOf(
            listOf(
                ExplorerPane(
                    id = 1,
                    title = "Pane 1",
                    currentPath = "/storage/emulated/0/Download",
                    currentUriString = null,
                    allItems = emptyList(),
                    history = emptyList()
                )
            )
        )
    }

    fun adaptEntries(entries: List<FolderChildEntry>): List<FolderChildEntry> {
        val filteredHidden = entries.filter { BuuToolSession.showHiddenFiles || !it.isHidden }
        val filteredQuery = filteredHidden.filter {
            filterQuery.isBlank() || it.name.contains(filterQuery, ignoreCase = true)
        }
        val sorted = when (sortMode) {
            FileSortMode.NAME -> filteredQuery.sortedWith(
                compareByDescending<FolderChildEntry> { it.isDirectory }.thenBy { it.name.lowercase() }
            )
            FileSortMode.TYPE -> filteredQuery.sortedWith(
                compareByDescending<FolderChildEntry> { it.isDirectory }
                    .thenBy { if (it.isDirectory) "0" else it.name.substringAfterLast('.', "") }
                    .thenBy { it.name.lowercase() }
            )
            FileSortMode.SIZE -> filteredQuery.sortedWith(
                compareByDescending<FolderChildEntry> { it.isDirectory }
                    .thenByDescending { it.sizeBytes ?: -1L }
                    .thenBy { it.name.lowercase() }
            )
        }
        return if (BuuToolSession.compactExplorerMode) sorted.take(10) else sorted.take(30)
    }

    fun addPaneFromFolder(folderInfo: SimpleFolderInfo, label: String = folderInfo.displayName) {
        val nextId = (panes.maxOfOrNull { it.id } ?: 0) + 1
        panes = panes + ExplorerPane(
            id = nextId,
            title = "Pane $nextId",
            currentPath = label,
            currentUriString = folderInfo.uriString,
            allItems = folderInfo.childEntries,
            history = emptyList()
        )
    }

    fun openSavedFolder(savedFolder: SavedFolder) {
        runCatching {
            val info = queryFolderInfo(context, Uri.parse(savedFolder.uriString))
            addPaneFromFolder(info, savedFolder.name)
            BuuToolSession.addEvent("Favorit/Verlauf geöffnet: ${savedFolder.name}")
            val jobId = BuuToolSession.enqueueJob("Ordnerkarte geöffnet", savedFolder.name, 0.5f)
            BuuToolSession.completeJob(jobId)
        }
    }

    fun openFolderInPane(index: Int, entry: FolderChildEntry) {
        runCatching {
            val info = queryFolderInfo(context, Uri.parse(entry.uriString))
            val current = panes[index]
            val updated = current.copy(
                currentPath = entry.name,
                currentUriString = entry.uriString,
                allItems = info.childEntries,
                history = current.currentUriString?.let {
                    current.history + PaneLocation(current.currentPath, it)
                } ?: current.history
            )
            panes = panes.toMutableList().also { it[index] = updated }
            BuuToolSession.addEvent("Unterordner geöffnet: ${entry.name}")
        }
    }

    fun goBackInPane(index: Int) {
        val pane = panes[index]
        val previous = pane.history.lastOrNull() ?: return
        runCatching {
            val info = queryFolderInfo(context, Uri.parse(previous.uriString))
            val updated = pane.copy(
                currentPath = previous.label,
                currentUriString = previous.uriString,
                allItems = info.childEntries,
                history = pane.history.dropLast(1)
            )
            panes = panes.toMutableList().also { it[index] = updated }
            BuuToolSession.addEvent("Pane zurück: ${previous.label}")
        }
    }

    fun canPreview(entry: FolderChildEntry): Boolean {
        if (entry.isDirectory) return false
        val ext = entry.name.substringAfterLast('.', "").lowercase()
        return entry.mimeType?.startsWith("text/") == true || ext in setOf(
            "txt", "xml", "json", "smali", "java", "kt", "properties", "log", "csv", "html", "svg", "md"
        )
    }

    fun loadPreview(entry: FolderChildEntry, encoding: PreviewEncoding) {
        previewEntry = entry
        previewEncoding = encoding
        previewResult = null
        previewError = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { readTextPreview(context, entry.uriString, encoding) }
            }
            result.onSuccess {
                previewResult = it
                BuuToolSession.addEvent("Dateivorschau geladen: ${entry.name}")
            }.onFailure {
                previewError = it.message ?: "Vorschau konnte nicht geladen werden"
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if (uri != null) {
            persistUriPermission(context, uri)
            val info = queryDocumentInfo(context, uri)
            selectedFileInfo = info
            BuuToolSession.rememberFile(info.name, info.uriString)
            BuuToolSession.addEvent("Datei gewählt: ${info.name}")
            val jobId = BuuToolSession.enqueueJob("Datei registriert", info.name, 0.4f)
            BuuToolSession.completeJob(jobId)
        }
    }

    val folderPicker = rememberLauncherForActivityResult(OpenDocumentTree()) { uri ->
        if (uri != null) {
            persistUriPermission(context, uri)
            val info = queryFolderInfo(context, uri)
            selectedFolderInfo = info
            BuuToolSession.rememberFolder(info.displayName, info.uriString)
            BuuToolSession.addEvent("Ordner gewählt: ${info.displayName}")
            val jobId = BuuToolSession.enqueueJob("Ordner eingelesen", info.displayName, 0.55f)
            addPaneFromFolder(info)
            BuuToolSession.completeJob(jobId)
        }
    }

    selectedEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { selectedEntry = null },
            title = { Text("Datei-Details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Name: ${entry.name}")
                    Text("Typ: ${if (entry.isDirectory) "Ordner" else entry.mimeType ?: "Datei"}")
                    Text("Größe: ${if (entry.isDirectory) "—" else formatBytes(entry.sizeBytes)}")
                    Text("Versteckt: ${if (entry.isHidden) "ja" else "nein"}")
                    Text("Geändert: ${formatTimestamp(entry.lastModified)}")
                    Text("URI: ${entry.uriString}")
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedEntry = null }) { Text("Schließen") }
            }
        )
    }

    previewEntry?.let { entry ->
        Dialog(onDismissRequest = { previewEntry = null }) {
            Card(shape = RoundedCornerShape(22.dp)) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Vorschau: ${entry.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(
                            listOf(
                                PreviewEncoding.AUTO,
                                PreviewEncoding.UTF8,
                                PreviewEncoding.UTF8_BOM,
                                PreviewEncoding.UTF16LE,
                                PreviewEncoding.UTF16BE
                            )
                        ) { mode ->
                            OutlinedButton(onClick = { loadPreview(entry, mode) }) {
                                Text(mode.label)
                            }
                        }
                    }
                    if (previewError != null) {
                        Text(previewError ?: "", color = MaterialTheme.colorScheme.error)
                    } else {
                        Text(
                            text = previewResult?.encodingLabel ?: "Lade Vorschau…",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                .padding(12.dp)
                        ) {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                items((previewResult?.content ?: "").lines().take(220)) { line ->
                                    Text(line.ifBlank { " " }, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        if (previewResult?.truncated == true) {
                            Text("Vorschau gekürzt", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    TextButton(onClick = { previewEntry = null }) {
                        Text("Schließen")
                    }
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BuuBrandHeader(
                title = "Files Workspace",
                subtitle = "Explorer-Panes mit Unterordner-Navigation, Filter, Sortierung, Datei-Details und Text-/XML-/JSON-/Smali-Vorschau.",
                badge = "BUU WORKSPACE"
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { filePicker.launch(arrayOf("*/*")) }) { Text("Datei wählen") }
                Button(onClick = { folderPicker.launch(null) }) { Text("Ordner wählen") }
            }
        }

        item {
            Card(shape = RoundedCornerShape(20.dp)) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Sortierung & Filter", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        label = { Text("Dateiname filtern") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FileSortMode.entries.forEach { mode ->
                            OutlinedButton(onClick = { sortMode = mode }) {
                                Text(if (sortMode == mode) "✓ ${mode.label}" else mode.label)
                            }
                        }
                    }
                    Text(
                        text = "Fast Scroll bevorzugt: ${if (BuuToolSession.preferFastScroll) "ja" else "nein"}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        selectedFileInfo?.let { info ->
            item {
                InfoCard(
                    title = "Letzte Datei",
                    lines = listOf(
                        "Name: ${info.name}",
                        "Typ: ${info.mimeType}",
                        "Größe: ${formatBytes(info.sizeBytes)}"
                    )
                )
            }
        }

        selectedFolderInfo?.let { info ->
            item {
                Card(shape = RoundedCornerShape(20.dp)) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Letzter Ordner", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Name: ${info.displayName}")
                        Text("Einträge: ${info.childCount}")
                        Text("Aktive Sortierung: ${sortMode.label}")
                        OutlinedButton(onClick = { BuuToolSession.addFavoriteFolder(info.displayName, info.uriString) }) {
                            Text("Zu Favoriten")
                        }
                    }
                }
            }
        }

        item {
            FolderCollectionCard(
                title = "Favoriten (${BuuToolSession.favoriteFolders.size})",
                emptyText = "Noch keine Favoriten gespeichert.",
                folders = BuuToolSession.favoriteFolders,
                onOpen = ::openSavedFolder
            )
        }

        item {
            FolderCollectionCard(
                title = "Verlauf (${BuuToolSession.recentFolders.size})",
                emptyText = "Noch kein Ordner-Verlauf vorhanden.",
                folders = BuuToolSession.recentFolders,
                onOpen = ::openSavedFolder
            )
        }

        item {
            InfoCard(
                title = "Dateiverlauf (${BuuToolSession.recentFiles.size})",
                lines = if (BuuToolSession.recentFiles.isEmpty()) listOf("Noch keine Dateien ausgewählt") else BuuToolSession.recentFiles.map { it.name }
            )
        }

        item {
            Text("Explorer-Karten", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().height(520.dp)
            ) {
                itemsIndexed(panes, key = { _, pane -> pane.id }) { index, pane ->
                    val visibleItems = adaptEntries(pane.allItems)
                    Card(
                        modifier = Modifier.width(360.dp).fillMaxHeight(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(pane.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(pane.currentPath, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${visibleItems.size} sichtbare Einträge", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { goBackInPane(index) }, enabled = pane.history.isNotEmpty()) { Text("Zurück") }
                                OutlinedButton(onClick = {
                                    if (index > 0) {
                                        val mutable = panes.toMutableList()
                                        val temp = mutable[index - 1]
                                        mutable[index - 1] = mutable[index]
                                        mutable[index] = temp
                                        panes = mutable.toList()
                                        BuuToolSession.addEvent("Explorer-Karten getauscht")
                                    }
                                }) { Text("←") }
                                OutlinedButton(onClick = {
                                    if (index < panes.lastIndex) {
                                        val mutable = panes.toMutableList()
                                        val temp = mutable[index + 1]
                                        mutable[index + 1] = mutable[index]
                                        mutable[index] = temp
                                        panes = mutable.toList()
                                        BuuToolSession.addEvent("Explorer-Karten getauscht")
                                    }
                                }) { Text("→") }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(10.dp)
                            ) {
                                if (visibleItems.isEmpty()) {
                                    Text("Keine Einträge nach aktuellem Filter. Wähle einen Ordner oder passe den Filter an.")
                                } else {
                                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(visibleItems) { item ->
                                            Card(shape = RoundedCornerShape(14.dp)) {
                                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Text((if (item.isDirectory) "📁 " else "📄 ") + item.name, fontWeight = FontWeight.SemiBold)
                                                    Text(
                                                        text = buildString {
                                                            append(if (item.isDirectory) "Ordner" else formatBytes(item.sizeBytes))
                                                            if (item.isHidden) append(" · hidden")
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        if (item.isDirectory) {
                                                            OutlinedButton(onClick = { openFolderInPane(index, item) }) { Text("Öffnen") }
                                                        }
                                                        if (canPreview(item)) {
                                                            OutlinedButton(onClick = { loadPreview(item, PreviewEncoding.AUTO) }) { Text("Vorschau") }
                                                        }
                                                        OutlinedButton(onClick = { selectedEntry = item }) { Text("Details") }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, lines: List<String>) {
    Card(shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            lines.forEach { Text(it) }
        }
    }
}

@Composable
private fun FolderCollectionCard(
    title: String,
    emptyText: String,
    folders: List<SavedFolder>,
    onOpen: (SavedFolder) -> Unit
) {
    Card(shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (folders.isEmpty()) {
                Text(emptyText)
            } else {
                folders.forEach { folder ->
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(folder.name, fontWeight = FontWeight.Bold)
                            Text(folder.uriString, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = { onOpen(folder) }) { Text("Als Pane öffnen") }
                        }
                    }
                }
            }
        }
    }
}
