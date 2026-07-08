package com.honneybuu.tool.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.honneybuu.tool.domain.models.BuildStatus
import com.honneybuu.tool.domain.models.GeneratorType
import com.honneybuu.tool.ui.viewmodels.BaukastenViewModel

/**
 * BaukastenScreen - Baukasten-Generator & Feature-Injection UI
 *
 * Zeigt:
 * 1. Generator-Typ Auswahl (CREATE_NEW / INJECT_EXISTING)
 * 2. Konfigurations-Eingabefelder
 * 3. Feature-Auswahl mit Switches
 * 4. Build-Prozess mit Fortschrittsanzeige
 * 5. Ergebnis-Anzeige mit Öffnen/Teilen-Buttons
 */
@Composable
fun BaukastenScreen(
    viewModel: BaukastenViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit = {}
) {
    val config by viewModel.config.collectAsState()
    val buildStatus by viewModel.buildStatus.collectAsState()
    val availableFeatures by viewModel.availableFeatures.collectAsState()
    val selectedFeatures by viewModel.selectedFeatures.collectAsState()
    val buildResult by viewModel.buildResult.collectAsState()
    val previewInfo by viewModel.previewInfo.collectAsState()
    val postBuildAction by viewModel.postBuildAction.collectAsState()

    val isBuilding = buildStatus !is BuildStatus.Idle && buildStatus !is BuildStatus.Success && buildStatus !is BuildStatus.Error

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // === Header ===
        Text(
            "🏗️ Baukasten-Generator",
            fontSize = 24.sp,
            style = MaterialTheme.typography.headlineMedium
        )

        // === Generator-Typ Auswahl ===
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Generator-Typ", style = MaterialTheme.typography.labelLarge)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FilterChip(
                        selected = config.type == GeneratorType.CREATE_NEW,
                        onClick = { viewModel.setGeneratorType(GeneratorType.CREATE_NEW) },
                        label = { Text("Neue App") },
                        leadingIcon = if (config.type == GeneratorType.CREATE_NEW) {
                            { Icon(Icons.Default.Check, null) }
                        } else null,
                        modifier = Modifier.weight(1f)
                    )

                    FilterChip(
                        selected = config.type == GeneratorType.INJECT_EXISTING,
                        onClick = { viewModel.setGeneratorType(GeneratorType.INJECT_EXISTING) },
                        label = { Text("Feature-Injection") },
                        leadingIcon = if (config.type == GeneratorType.INJECT_EXISTING) {
                            { Icon(Icons.Default.Check, null) }
                        } else null,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // === Konfiguration ===
        if (!isBuilding) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Konfiguration", style = MaterialTheme.typography.labelLarge)

                    // Package-Name
                    OutlinedTextField(
                        value = config.targetPackageName,
                        onValueChange = { viewModel.setPackageName(it) },
                        label = { Text("Package-Name") },
                        placeholder = { Text("z.B. com.example.myapp") },
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Default.Settings, null) },
                        singleLine = true
                    )

                    // App-Name
                    OutlinedTextField(
                        value = config.appName,
                        onValueChange = { viewModel.setAppName(it) },
                        label = { Text("App-Name") },
                        placeholder = { Text("z.B. Meine App") },
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Default.Edit, null) },
                        singleLine = true
                    )

                    // Version
                    OutlinedTextField(
                        value = config.appVersion,
                        onValueChange = { viewModel.setAppVersion(it) },
                        label = { Text("Version") },
                        placeholder = { Text("1.0.0") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )

                    // Options
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Switch(
                            checked = config.autoSign,
                            onCheckedChange = { viewModel.setAutoSign(it) }
                        )
                        Text("Auto-Signierung")
                    }

                    // Kompression-Level
                    Column {
                        Text("Kompression: ${config.compressionLevel}")
                        Slider(
                            value = config.compressionLevel.toFloat(),
                            onValueChange = { viewModel.setCompressionLevel(it.toInt()) },
                            valueRange = 0f..9f,
                            steps = 8,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // === Feature-Auswahl ===
        if (!isBuilding && availableFeatures.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Verfügbare Features", style = MaterialTheme.typography.labelLarge)
                    Text(
                        "${selectedFeatures.size} von ${availableFeatures.size} ausgewählt",
                        style = MaterialTheme.typography.labelSmall
                    )

                    availableFeatures.forEach { feature ->
                        FeatureItem(
                            feature = feature,
                            isSelected = selectedFeatures.any { it.id == feature.id },
                            onToggle = { viewModel.toggleFeature(feature) }
                        )
                    }
                }
            }
        }

        // === Vorschau ===
        if (!isBuilding && previewInfo.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                )
            ) {
                SelectionContainer {
                    Text(
                        previewInfo,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp
                    )
                }
            }
        }

        // === Build-Status ===
        when (buildStatus) {
            is BuildStatus.Idle -> {
                // Build-Button
                Button(
                    onClick = { viewModel.startBuild() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    enabled = !isBuilding
                ) {
                    Icon(Icons.Default.Build, null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Build starten")
                }
            }

            is BuildStatus.PreparingTemplate,
            is BuildStatus.ExtractingMasterTemplate,
            is BuildStatus.PatchingManifest,
            is BuildStatus.ReplacingAppIcon,
            is BuildStatus.Repacking,
            is BuildStatus.Signing -> {
                // Progress Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator()
                        Text(
                            buildStatusToString(buildStatus),
                            style = MaterialTheme.typography.labelLarge
                        )
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }

                Button(
                    onClick = { viewModel.cancelBuild() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text("Abbrechen")
                }
            }

            is BuildStatus.InjectingFeatures -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator()
                        Text(
                            "Injiziere: ${(buildStatus as BuildStatus.InjectingFeatures).featureName}",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            is BuildStatus.PatchingResources -> {
                val status = buildStatus as BuildStatus.PatchingResources
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "Patche Ressourcen: ${status.current}/${status.total}",
                            style = MaterialTheme.typography.labelLarge
                        )
                        LinearProgressIndicator(
                            progress = { status.current.toFloat() / status.total.toFloat() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            is BuildStatus.Success -> {
                val result = buildStatus as BuildStatus.Success
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            null,
                            modifier = Modifier
                                .size(48.dp)
                                .align(Alignment.CenterHorizontally),
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            "✅ Build erfolgreich!",
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                        Text(
                            "APK gespeichert unter:\n${result.outputFile.absolutePath}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { viewModel.openResultApk() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary
                        )
                    ) {
                        Icon(Icons.Default.OpenInBrowser, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Öffnen")
                    }

                    Button(
                        onClick = { viewModel.shareResultApk() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Teilen")
                    }
                }

                Button(
                    onClick = { onNavigateBack() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Text("Zurück")
                }
            }

            is BuildStatus.Error -> {
                val error = buildStatus as BuildStatus.Error
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Default.Error,
                            null,
                            modifier = Modifier
                                .size(48.dp)
                                .align(Alignment.CenterHorizontally),
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            "❌ Build fehlgeschlagen",
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                        Text(
                            error.message,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                Button(
                    onClick = { viewModel.cancelBuild() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Versuchen Sie es erneut")
                }
            }
        }
    }

    // === Post-Build Dialog ===
    if (postBuildAction != null) {
        PostBuildWithLogcatDialog(
            action = postBuildAction,
            onInstallAndLaunch = { apkFile, packageName ->
                // TODO: Integration mit BackgroundInstaller + LogcatViewModel
                viewModel.dismissPostBuildDialog()
            },
            onOpenLogcat = { packageName ->
                // TODO: Navigate zu LogcatScreen
                viewModel.dismissPostBuildDialog()
            },
            onShare = { apkFile ->
                viewModel.shareResultApk()
                viewModel.dismissPostBuildDialog()
            },
            onCancel = {
                viewModel.dismissPostBuildDialog()
            }
        )
    }
}

/**
 * Feature Item - Zeige Feature mit Toggle-Switch
 */
@Composable
private fun FeatureItem(
    feature: com.honneybuu.tool.domain.models.BaukastenFeature,
    isSelected: Boolean,
    onToggle: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected)
                MaterialTheme.colorScheme.secondaryContainer
            else
                MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggle() }
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    feature.name,
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    feature.description,
                    style = MaterialTheme.typography.labelSmall
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = {},
                        label = { Text(feature.category, fontSize = 9.sp) }
                    )
                    AssistChip(
                        onClick = {},
                        label = { Text("v${feature.version}", fontSize = 9.sp) }
                    )
                }
            }
        }
    }
}

/**
 * Konvertiere BuildStatus zu String für Anzeige
 */
private fun buildStatusToString(status: BuildStatus): String {
    return when (status) {
        is BuildStatus.PreparingTemplate -> "Bereite Template vor..."
        is BuildStatus.ExtractingMasterTemplate -> "Extrahiere Master-Template..."
        is BuildStatus.PatchingManifest -> "Patche Manifest..."
        is BuildStatus.PatchingResources -> "Patche Ressourcen: ${status.current}/${status.total}"
        is BuildStatus.ReplacingAppIcon -> "Ersetze App-Icon..."
        is BuildStatus.InjectingFeatures -> "Injiziere: ${status.featureName}"
        is BuildStatus.Repacking -> "Packe APK neu..."
        is BuildStatus.Signing -> "Signiere APK..."
        else -> "Wird verarbeitet..."
    }
}
