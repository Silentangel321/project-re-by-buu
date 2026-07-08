package com.honneybuu.tool.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * RE Tools Dashboard - Zentrale Übersicht aller RE-Features
 */
@Composable
fun ReDashboardScreen(
    onNavigate: (String) -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("BUU TOOL - RE Engine") },
            navigationIcon = {
                IconButton(onClick = { }) {
                    Icon(Icons.Filled.Menu, contentDescription = "Menu")
                }
            }
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(reToolsList) { tool ->
                ToolCard(
                    tool = tool,
                    onClick = { onNavigate(tool.route) }
                )
            }
        }
    }
}

data class ReTool(
    val name: String,
    val description: String,
    val icon: ImageVector,
    val route: String,
    val category: String
)

val reToolsList = listOf(
    ReTool(
        name = "APK Analyzer",
        description = "Analysiere APK-Struktur, DEX, Ressourcen",
        icon = Icons.Filled.Search,
        route = "apk_analyzer",
        category = "Analysis"
    ),
    ReTool(
        name = "Smali Viewer",
        description = "Betrachte Smali Bytecode mit Syntax-Highlighting",
        icon = Icons.Filled.Code,
        route = "smali_viewer",
        category = "Code"
    ),
    ReTool(
        name = "DEX Browser",
        description = "Durchsuche Klassen und Methoden",
        icon = Icons.Filled.ListAlt,
        route = "dex_browser",
        category = "Code"
    ),
    ReTool(
        name = "Manifest Editor",
        description = "Bearbeite AndroidManifest.xml",
        icon = Icons.Filled.Edit,
        route = "manifest_editor",
        category = "Resources"
    ),
    ReTool(
        name = "Resources Editor",
        description = "Ändere Strings, Layouts, Farben",
        icon = Icons.Filled.Palette,
        route = "arsc_editor",
        category = "Resources"
    ),
    ReTool(
        name = "APK Repacker",
        description = "Neupacke & signiere APKs",
        icon = Icons.Filled.Build,
        route = "apk_repacker",
        category = "Modification"
    ),
    ReTool(
        name = "Hex Viewer",
        description = "Untersuche Dateien in Hex-Format",
        icon = Icons.Filled.Description,
        route = "hex_viewer",
        category = "Analysis"
    ),
    ReTool(
        name = "Tools",
        description = "Weitere RE-Tools & Utilities",
        icon = Icons.Filled.Miscellaneous,
        route = "tools",
        category = "Utilities"
    )
)

@Composable
private fun ToolCard(tool: ReTool, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = tool.icon,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = tool.name,
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                text = tool.description,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2
            )
            Text(
                text = tool.category,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

/**
 * Tools & Utilities Screen
 */
@Composable
fun ToolsUtilitiesScreen() {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("RE Tools & Utilities") },
            navigationIcon = {
                IconButton(onClick = { }) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(1),
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                listOf(
                    "Bundletool Parser" to "Analysiere AAB (Android App Bundles)",
                    "IL2CPP Dumper" to "Extrahiere Unity IL2CPP Metadata",
                    "String Parser" to "Finde & ersetze Strings in APK",
                    "Permission Analyzer" to "Analysiere APK-Berechtigungen",
                    "Certificate Inspector" to "Prüfe Signing-Zertifikate",
                    "Zipalign Tool" to "Optimiere APK-Größe"
                )
            ) { (name, desc) ->
                ToolUtilityCard(name, desc)
            }
        }
    }
}

@Composable
private fun ToolUtilityCard(name: String, description: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp)
            ) {
                Text(name, style = MaterialTheme.typography.labelMedium)
                Text(description, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
