package com.honneybuu.tool.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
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
import com.honneybuu.tool.domain.models.VirtualFile
import com.honneybuu.tool.domain.models.VirtualFileEditor
import com.honneybuu.tool.domain.models.VirtualPaneState
import com.honneybuu.tool.ui.viewmodels.VirtualApkViewModel
import java.io.File

/**
 * Virtual APK Pane - Zeigt APK-Struktur wie normales Verzeichnis
 * Aber jede Datei kann inline editiert werden
 */
@Composable
fun VirtualApkPane(
    apkFile: File,
    viewModel: VirtualApkViewModel = hiltViewModel(),
    onClose: () -> Unit = {}
) {
    val paneState by viewModel.paneState.collectAsState()

    // Montiere APK beim ersten Laden
    LaunchedEffect(apkFile) {
        viewModel.mountApk(apkFile)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header mit APK-Name und Close Button
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📦 ${paneState.apkFileSystem?.apkName ?: "APK laden..."}",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (paneState.apkFileSystem?.isDirty == true) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Modifiziert",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Schließen")
                    }
                }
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
                        color = MaterialTheme.colorScheme.error
                    )
                }
            } else if (paneState.openedFile != null) {
                // In-Place Editor anzeigen
                VirtualFileEditor(
                    fileEditor = paneState.openedFile!!,
                    onSave = { newContent ->
                        viewModel.saveVirtualFile(newContent)
                    },
                    onClose = {
                        viewModel.closeVirtualFile()
                    },
                    viewModel = viewModel
                )
            } else {
                // File Browser anzeigen
                VirtualApkBrowser(
                    paneState = paneState,
                    onFileClick = { file ->
                        if (!file.isDirectory) {
                            viewModel.openVirtualFile(file.path)
                        } else {
                            viewModel.navigateVirtualDirectory(file.path)
                        }
                    },
                    onQuickPatch = {
                        viewModel.applyQuickSecurityBypass()
                    }
                )
            }
        }
    }
}

/**
 * Virtual APK File Browser
 * Zeigt die Struktur der APK wie ein normaler Dateimanager
 */
@Composable
fun VirtualApkBrowser(
    paneState: VirtualPaneState,
    onFileClick: (VirtualFile) -> Unit = {},
    onQuickPatch: () -> Unit = {}
) {
    val apkFS = paneState.apkFileSystem ?: return

    Column(modifier = Modifier.fillMaxSize()) {
        // Path Bar
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = paneState.currentVirtualPath,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.weight(1f)
                )

                Button(
                    onClick = onQuickPatch,
                    modifier = Modifier.height(32.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        Icons.Default.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Quick Patch", fontSize = 11.sp)
                }
            }
        }

        // File List
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(apkFS.entries) { file ->
                ListItem(
                    headlineContent = {
                        Text(
                            file.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    supportingContent = {
                        Text(
                            text = if (file.isDirectory) "Ordner" else "${file.size} B",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    leadingContent = {
                        Icon(
                            imageVector = if (file.isDirectory) Icons.Default.Folder else Icons.Default.InsertDriveFile,
                            contentDescription = null,
                            tint = if (file.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onFileClick(file) }
                )
            }
        }
    }
}

/**
 * In-Place Smali/XML Text Editor für Virtual APK Dateien
 */
@Composable
fun VirtualFileEditor(
    fileEditor: VirtualFileEditor,
    onSave: (String) -> Unit = {},
    onClose: () -> Unit = {},
    viewModel: VirtualApkViewModel = hiltViewModel()
) {
    var editedContent by remember { mutableStateOf(fileEditor.content) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Editor Header
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = fileEditor.virtualFile.name,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = "Syntax: ${fileEditor.syntax}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onSave(editedContent)
                            onClose()
                        },
                        modifier = Modifier.height(36.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(
                            Icons.Default.Save,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Speichern", fontSize = 11.sp)
                    }

                    OutlinedButton(
                        onClick = onClose,
                        modifier = Modifier.height(36.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Syntax-Highlighting: Einfache Farb-Codierung
        BasicTextField(
            value = editedContent,
            onValueChange = { editedContent = it },
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
                .background(MaterialTheme.colorScheme.surface),
            textStyle = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
        )
    }
}

/**
 * Dialog zum Speichern und Signieren modifizierter APK
 */
@Composable
fun VirtualApkBuildDialog(
    onBuild: (File) -> Unit = {},
    onDismiss: () -> Unit = {},
    viewModel: VirtualApkViewModel = hiltViewModel()
) {
    var outputFileName by remember { mutableStateOf("modified_signed.apk") }
    var isBuilding by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.BuildCircle, contentDescription = null) },
        title = { Text("APK Bauen & Signieren") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Modifizierte Datei(en) in neue APK packen und signieren?")

                OutlinedTextField(
                    value = outputFileName,
                    onValueChange = { outputFileName = it },
                    label = { Text("Output Datei") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (isBuilding) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    isBuilding = true
                    // Hier würde die Build-Logik aufgerufen
                    onBuild(File(outputFileName))
                }
            ) {
                Text("Bauen")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}
