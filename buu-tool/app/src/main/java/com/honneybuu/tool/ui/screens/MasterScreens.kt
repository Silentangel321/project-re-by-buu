package com.honneybuu.tool.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.honneybuu.tool.ui.viewmodels.ApkAnalysisViewModel
import com.honneybuu.tool.ui.viewmodels.ApkRepackerViewModel
import com.honneybuu.tool.domain.models.AppState

/**
 * APK Analysis Screen - Haupt-Analyse-Interface
 */
@Composable
fun ApkAnalysisScreen(
    viewModel: ApkAnalysisViewModel = hiltViewModel()
) {
    val apkPath by viewModel.apkPath.collectAsState()
    val apkName by viewModel.apkName.collectAsState()
    val apkSize by viewModel.apkSize.collectAsState()
    val overallState by viewModel.overallState.collectAsState()
    val dexState by viewModel.dexAnalysisState.collectAsState()
    val smaliState by viewModel.smaliAnalysisState.collectAsState()
    val arscState by viewModel.arscAnalysisState.collectAsState()
    val manifestState by viewModel.manifestAnalysisState.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        TopAppBar(
            title = { Text("APK Analyzer") },
            navigationIcon = {
                IconButton(onClick = { }) {
                    Icon(Icons.Filled.Menu, contentDescription = "Menu")
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // APK Info Card
            item {
                if (apkName.isNotEmpty()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = apkName,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Größe: ${formatBytes(apkSize)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Pfad: $apkPath",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            // Action Buttons
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { /* Open File Picker */ },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                        Text("APK Laden")
                    }

                    if (apkName.isNotEmpty()) {
                        Button(
                            onClick = { viewModel.analyzeApkCompletely(apkPath) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                            Text("Analysieren")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Analysis Results
            item {
                when (overallState) {
                    is AppState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    is AppState.Success -> {
                        Text(
                            "Analyse-Ergebnisse:",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    else -> {}
                }
            }

            // Analysis Result Items
            items(
                listOf(
                    "DEX" to dexState,
                    "Smali" to smaliState,
                    "Resources" to arscState,
                    "Manifest" to manifestState
                )
            ) { (title, status) ->
                if (status.isNotEmpty()) {
                    AnalysisResultItem(title, status)
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun AnalysisResultItem(title: String, status: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val icon = if (status.startsWith("✓")) Icons.Filled.CheckCircle else Icons.Filled.Error
            val tint = if (status.startsWith("✓")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error

            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp)
            ) {
                Text(title, style = MaterialTheme.typography.labelMedium)
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                )
            }
        }
    }
}

/**
 * APK Repacker Screen - Repack-Workflow UI
 */
@Composable
fun ApkRepackerScreen(
    viewModel: ApkRepackerViewModel = hiltViewModel()
) {
    val repackState by viewModel.repackState.collectAsState()
    val currentStep by viewModel.currentStep.collectAsState()
    val totalSteps by viewModel.totalSteps.collectAsState()
    val stepStatus by viewModel.stepStatus.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("APK Repacker") })

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("APK Neupacken & Signieren", style = MaterialTheme.typography.headlineSmall)

            when (repackState) {
                is AppState.Idle -> {
                    // Input Form
                    TextField(
                        value = "",
                        onValueChange = {},
                        label = { Text("Input APK") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    TextField(
                        value = "",
                        onValueChange = {},
                        label = { Text("Output APK") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = { viewModel.startRepack("input.apk", "output.apk") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Repacking Starten")
                    }
                }

                is AppState.Loading -> {
                    // Progress Indication
                    Text(
                        "Repack in Progress: Step $currentStep / $totalSteps",
                        style = MaterialTheme.typography.titleSmall
                    )

                    LinearProgressIndicator(
                        progress = { currentStep.toFloat() / totalSteps.toFloat() },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .padding(end = 8.dp)
                                )
                                Text(stepStatus)
                            }
                        }
                    }
                }

                is AppState.Success -> {
                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                "Repack erfolgreich!",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "Die signierte APK ist bereit",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    Button(
                        onClick = { viewModel.reset() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Neuer Repack")
                    }
                }

                is AppState.Error -> {
                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Error,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                "Fehler beim Repack",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }

                    Button(
                        onClick = { viewModel.cancelRepack() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Abbrechen")
                    }
                }
            }
        }
    }
}

/**
 * Utility: Bytes formatieren
 */
fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        bytes < 1024 * 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
        else -> "${bytes / (1024 * 1024 * 1024)} GB"
    }
}
