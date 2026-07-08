package com.honneybuu.tool.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.honneybuu.tool.ui.components.BuuBrandHeader
import com.honneybuu.tool.ui.components.PulsingPanel
import com.honneybuu.tool.ui.state.BuuToolSession
import com.honneybuu.tool.ui.tr

@Composable
fun DashboardScreen(
    onNavigateToCarousel: () -> Unit = {}
) {
    val projectCards = listOf(
        tr(
            "Files" to "Explorer panes now support nested folder navigation, filters, sorting, file details and text/code previews.",
            "Dateien" to "Explorer-Panes unterstützen jetzt Unterordner-Navigation, Filter, Sortierung, Datei-Details und Text-/Code-Vorschauen."
        ),
        tr(
            "APK Inspector" to "Read-only analysis with Summary, Components, Resources, Security, search and export as MD/JSON/TXT/HTML.",
            "APK-Inspektor" to "Read-only-Analyse mit Summary, Components, Resources, Security, Suche und Export als MD/JSON/TXT/HTML."
        ),
        tr(
            "Jobs & Logs" to "Queue, pulsing progress indicators, finished jobs and logs are available in the jobs section.",
            "Jobs & Protokolle" to "Warteschlange, Fortschrittsanzeigen, abgeschlossene Jobs und Protokolle sind im Jobs-Bereich verfügbar."
        ),
        tr(
            "Settings" to "A dedicated settings area offers workspace, signing, appearance and utility sections with theme sharing.",
            "Einstellungen" to "Ein eigener Einstellungsbereich bietet Workspace-, Signing-, Appearance- und Utility-Sektionen mit Theme-Sharing."
        )
    )

    LazyColumn(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BuuBrandHeader(
                title = "BUU TOOL",
                subtitle = tr(
                    "Builder • Inspector • Workspace — purple core, green accents, theme presets and safe RE workflows.",
                    "Builder • Inspector • Workspace — lila Basis, grüne Akzente, Theme-Presets und sichere RE-Workflows."
                ),
                badge = "HONNEYBUUMODZDEVELOPMENTTEAM"
            )
        }

        item {
            Text(
                text = tr("Current Status", "Aktueller Status"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SmallStatusCard(tr("File", "Datei"), BuuToolSession.lastPickedFileName ?: "—", Modifier.weight(1f))
                SmallStatusCard(tr("Folder", "Ordner"), BuuToolSession.lastPickedFolderName ?: "—", Modifier.weight(1f))
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SmallStatusCard("APK", BuuToolSession.lastApkPackage ?: BuuToolSession.lastApkName ?: "—", Modifier.weight(1f))
                SmallStatusCard(tr("Nickname", "Nickname"), BuuToolSession.lastGeneratedNickname ?: "—", Modifier.weight(1f))
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SmallStatusCard(tr("Favorites", "Favoriten"), BuuToolSession.favoriteFolders.size.toString(), Modifier.weight(1f))
                SmallStatusCard(tr("Jobs", "Jobs"), BuuToolSession.queuedJobs.size.toString(), Modifier.weight(1f))
            }
        }

        item {
            Text(
                text = tr("Project Overview", "Projektübersicht"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        items(projectCards) { item ->
            PulsingPanel {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(item.first, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(item.second, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            Text(
                text = tr("Recent Activity", "Letzte Aktionen"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (BuuToolSession.recentEvents.isEmpty()) {
            item {
                PulsingPanel {
                    Text(tr("No actions logged yet.", "Noch keine Aktionen protokolliert."), modifier = Modifier.padding(18.dp))
                }
            }
        } else {
            items(BuuToolSession.recentEvents) { event ->
                PulsingPanel {
                    Text(text = event, modifier = Modifier.padding(16.dp))
                }
            }
        }
    }
}

@Composable
private fun SmallStatusCard(title: String, value: String, modifier: Modifier = Modifier) {
    PulsingPanel(modifier = modifier) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
        }
    }
}

private fun tr(en: Pair<String, String>, de: Pair<String, String>): Pair<String, String> {
    return if (BuuToolSession.useGerman) de else en
}
