package com.honneybuu.tool.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.honneybuu.tool.ui.components.BuuBrandHeader
import com.honneybuu.tool.ui.components.PulsingPanel
import com.honneybuu.tool.ui.state.BuuToolSession
import com.honneybuu.tool.ui.tr

@Composable
fun ArchivesScreen() {
    var demoJobCounter by remember { mutableStateOf(1) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BuuBrandHeader(
                title = tr("Jobs & Logs", "Jobs & Protokolle"),
                subtitle = tr(
                    "Progress-aware workspace queue inspired by material progress flows.",
                    "Fortschrittsorientierte Workspace-Warteschlange mit materialnahen Progress-Flows."
                ),
                badge = "BUU QUEUE"
            )
        }

        item {
            PulsingPanel {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(tr("Queue Actions", "Warteschlangen-Aktionen"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = tr(
                            "Manage analysis and workspace jobs with progress updates and logs.",
                            "Verwalte Analyse- und Workspace-Jobs mit Fortschrittsanzeigen und Protokollen."
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = {
                            BuuToolSession.enqueueJob(
                                title = tr("Demo Job", "Demo-Job") + " $demoJobCounter",
                                details = tr("Manual test job for queue and logs", "Manueller Testjob für Warteschlange und Protokolle"),
                                progress = 0.22f
                            )
                            demoJobCounter += 1
                        }) { Text(tr("Demo Job", "Demo-Job")) }
                        OutlinedButton(onClick = {
                            BuuToolSession.queuedJobs.firstOrNull()?.let {
                                BuuToolSession.updateJobProgress(it.id, (it.progress + 0.35f).coerceAtMost(1f))
                            }
                        }) { Text(tr("Progress +", "Fortschritt +")) }
                        OutlinedButton(onClick = {
                            BuuToolSession.queuedJobs.firstOrNull()?.let { BuuToolSession.completeJob(it.id) }
                        }) { Text(tr("Finish", "Fertig")) }
                    }
                }
            }
        }

        item {
            SectionPanel(title = tr("Queue", "Warteschlange") + " (${BuuToolSession.queuedJobs.size})") {
                if (BuuToolSession.queuedJobs.isEmpty()) {
                    Text(tr("No open jobs", "Keine offenen Jobs"))
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        BuuToolSession.queuedJobs.forEach { job ->
                            JobPanel(
                                title = job.title,
                                subtitle = "${job.createdAt} · ${job.details}",
                                progress = job.progress,
                                actionLabel = tr("Complete", "Abschließen"),
                                onAction = { BuuToolSession.completeJob(job.id) }
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionPanel(title = tr("Completed", "Abgeschlossen") + " (${BuuToolSession.completedJobs.size})") {
                if (BuuToolSession.completedJobs.isEmpty()) {
                    Text(tr("No completed jobs yet", "Noch keine abgeschlossenen Jobs"))
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        BuuToolSession.completedJobs.take(8).forEach { job ->
                            PulsingPanel {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(job.title, fontWeight = FontWeight.Bold)
                                    Text(text = "${job.createdAt} · ${job.status}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    LinearProgressIndicator(progress = { 1f }, modifier = Modifier.fillMaxWidth())
                                    Text(job.details)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionPanel(title = tr("Logs", "Protokolle") + " (${BuuToolSession.recentEvents.size})") {
                if (BuuToolSession.recentEvents.isEmpty()) {
                    Text(tr("No logs yet", "Noch keine Protokolle vorhanden"))
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        BuuToolSession.recentEvents.forEach { event ->
                            PulsingPanel {
                                Text(text = event, modifier = Modifier.padding(14.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionPanel(title: String, content: @Composable () -> Unit) {
    PulsingPanel(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun JobPanel(title: String, subtitle: String, progress: Float, actionLabel: String, onAction: () -> Unit) {
    PulsingPanel {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(text = subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            Text(tr("Progress", "Fortschritt") + ": ${(progress * 100).toInt()}%")
            OutlinedButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}
