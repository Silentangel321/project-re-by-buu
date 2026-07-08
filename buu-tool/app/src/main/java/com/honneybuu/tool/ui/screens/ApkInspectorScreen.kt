package com.honneybuu.tool.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.honneybuu.tool.ui.components.BuuBrandHeader
import com.honneybuu.tool.ui.state.BuuToolSession
import com.honneybuu.tool.ui.utils.ApkAnalysis
import com.honneybuu.tool.ui.utils.analyzeApk
import com.honneybuu.tool.ui.utils.buildApkReportHtml
import com.honneybuu.tool.ui.utils.buildApkReportJson
import com.honneybuu.tool.ui.utils.buildApkReportMarkdown
import com.honneybuu.tool.ui.utils.buildApkReportText
import com.honneybuu.tool.ui.utils.formatBytes
import com.honneybuu.tool.ui.utils.persistUriPermission
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class InspectorSection(val label: String) {
    SUMMARY("Summary"),
    COMPONENTS("Components"),
    RESOURCES("Resources"),
    SECURITY("Security")
}

@Composable
fun ApkInspectorScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var analysis by remember { mutableStateOf<ApkAnalysis?>(null) }
    var markdownReport by remember { mutableStateOf<String?>(null) }
    var jsonReport by remember { mutableStateOf<String?>(null) }
    var textReport by remember { mutableStateOf<String?>(null) }
    var htmlReport by remember { mutableStateOf<String?>(null) }
    var activeSection by remember { mutableStateOf(InspectorSection.SUMMARY) }
    var searchQuery by remember { mutableStateOf("") }

    val markdownExportLauncher = rememberLauncherForActivityResult(CreateDocument("text/markdown")) { uri ->
        val content = markdownReport
        if (uri != null && content != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(content) }
            }.onSuccess {
                BuuToolSession.addEvent("Markdown-Report exportiert")
            }.onFailure {
                errorMessage = it.message ?: "Export fehlgeschlagen"
            }
        }
    }

    val jsonExportLauncher = rememberLauncherForActivityResult(CreateDocument("application/json")) { uri ->
        val content = jsonReport
        if (uri != null && content != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(content) }
            }.onSuccess {
                BuuToolSession.addEvent("JSON-Report exportiert")
            }.onFailure {
                errorMessage = it.message ?: "Export fehlgeschlagen"
            }
        }
    }

    val textExportLauncher = rememberLauncherForActivityResult(CreateDocument("text/plain")) { uri ->
        val content = textReport
        if (uri != null && content != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(content) }
            }.onSuccess {
                BuuToolSession.addEvent("TXT-Report exportiert")
            }.onFailure {
                errorMessage = it.message ?: "Export fehlgeschlagen"
            }
        }
    }

    val htmlExportLauncher = rememberLauncherForActivityResult(CreateDocument("text/html")) { uri ->
        val content = htmlReport
        if (uri != null && content != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(content) }
            }.onSuccess {
                BuuToolSession.addEvent("HTML-Report exportiert")
            }.onFailure {
                errorMessage = it.message ?: "Export fehlgeschlagen"
            }
        }
    }

    val apkPicker = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if (uri != null) {
            persistUriPermission(context, uri)
            isLoading = true
            errorMessage = null
            val jobId = BuuToolSession.enqueueJob("APK Analyse gestartet", uri.toString(), 0.15f)

            scope.launch {
                BuuToolSession.updateJobProgress(jobId, 0.45f)
                val result = withContext(Dispatchers.IO) {
                    runCatching { analyzeApk(context, uri.toString()) }
                }
                result
                    .onSuccess { apk ->
                        BuuToolSession.updateJobProgress(jobId, 0.82f)
                        analysis = apk
                        markdownReport = buildApkReportMarkdown(apk)
                        jsonReport = buildApkReportJson(apk)
                        textReport = buildApkReportText(apk)
                        htmlReport = buildApkReportHtml(apk)
                        BuuToolSession.lastApkName = apk.fileName
                        BuuToolSession.lastApkPackage = apk.packageName
                        BuuToolSession.addEvent("APK analysiert: ${apk.fileName}")
                        BuuToolSession.completeJob(jobId)
                    }
                    .onFailure { error ->
                        errorMessage = error.message ?: "Analyse fehlgeschlagen"
                        BuuToolSession.completeJob(jobId)
                    }
                isLoading = false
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
                title = "APK Inspector",
                subtitle = "Inspector-Detailansicht mit Summary, Components, Resources und Security, Suche sowie Export als MD, JSON, TXT und HTML.",
                badge = "BUU INSPECTOR"
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream", "*/*")) }) {
                    Text(if (isLoading) "Analysiere…" else "APK auswählen")
                }
                OutlinedButton(onClick = {
                    val base = safeReportName(analysis)
                    if (markdownReport != null) markdownExportLauncher.launch("$base.md")
                }) { Text("MD") }
                OutlinedButton(onClick = {
                    val base = safeReportName(analysis)
                    if (jsonReport != null) jsonExportLauncher.launch("$base.json")
                }) { Text("JSON") }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = {
                    val base = safeReportName(analysis)
                    if (textReport != null) textExportLauncher.launch("$base.txt")
                }) { Text("TXT") }
                OutlinedButton(onClick = {
                    val base = safeReportName(analysis)
                    if (htmlReport != null) htmlExportLauncher.launch("$base.html")
                }) { Text("HTML") }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InspectorSection.entries.forEach { section ->
                    OutlinedButton(onClick = { activeSection = section }) {
                        Text(if (activeSection == section) "✓ ${section.label}" else section.label)
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Inspector-Suche") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }

        if (errorMessage != null) {
            item {
                DetailCard(title = "Fehler") { Text(errorMessage ?: "Unbekannter Fehler") }
            }
        }

        analysis?.let { apk ->
            when (activeSection) {
                InspectorSection.SUMMARY -> {
                    item {
                        DetailLinesCard(
                            title = "Datei",
                            pairs = listOf(
                                "Name" to apk.fileName,
                                "Größe" to formatBytes(apk.fileSizeBytes),
                                "SHA-256" to apk.sha256,
                                "Package" to (apk.packageName ?: "—")
                            ),
                            query = searchQuery
                        )
                    }
                    item {
                        DetailLinesCard(
                            title = "Paketinformationen",
                            pairs = listOf(
                                "App" to (apk.appLabel ?: "—"),
                                "Version" to (apk.versionName ?: "—"),
                                "VersionCode" to (apk.versionCode?.toString() ?: "—"),
                                "minSdk" to (apk.minSdk?.toString() ?: "—"),
                                "targetSdk" to (apk.targetSdk?.toString() ?: "—"),
                                "Debuggable" to if (apk.isDebuggable) "ja" else "nein",
                                "TestOnly" to if (apk.isTestOnly) "ja" else "nein"
                            ),
                            query = searchQuery
                        )
                    }
                    item {
                        DetailLinesCard(
                            title = "Manifest / AXML",
                            pairs = listOf(
                                "Manifest vorhanden" to if (apk.hasManifest) "ja" else "nein",
                                "Manifest-Größe" to formatBytes(apk.manifestSizeBytes),
                                "XML-Einträge" to apk.xmlEntryCount.toString(),
                                "Assets-Einträge" to apk.assetEntryCount.toString()
                            ),
                            query = searchQuery
                        )
                    }
                }
                InspectorSection.COMPONENTS -> {
                    item {
                        DetailLinesCard(
                            title = "Komponentenübersicht",
                            pairs = listOf(
                                "Activities" to apk.activityCount.toString(),
                                "Services" to apk.serviceCount.toString(),
                                "Receivers" to apk.receiverCount.toString(),
                                "Providers" to apk.providerCount.toString()
                            ),
                            query = searchQuery
                        )
                    }
                    item { ComponentListCard("Activities", apk.activityNames, searchQuery) }
                    item { ComponentListCard("Services", apk.serviceNames, searchQuery) }
                    item { ComponentListCard("Receivers", apk.receiverNames, searchQuery) }
                    item { ComponentListCard("Providers", apk.providerNames, searchQuery) }
                }
                InspectorSection.RESOURCES -> {
                    item {
                        DetailLinesCard(
                            title = "Archiv-Struktur",
                            pairs = listOf(
                                "ZIP-Einträge" to apk.entryCount.toString(),
                                "DEX-Dateien" to apk.dexCount.toString(),
                                "resources.arsc" to if (apk.hasResourcesArsc) "ja" else "nein",
                                "Native ABIs" to if (apk.nativeLibAbis.isEmpty()) "—" else apk.nativeLibAbis.joinToString()
                            ),
                            query = searchQuery
                        )
                    }
                    item { ComponentListCard("Resource-Gruppen", apk.resourceFolderSummary, searchQuery) }
                    item { ComponentListCard("Beispiel-Ressourcen", apk.sampleResourceEntries, searchQuery) }
                }
                InspectorSection.SECURITY -> {
                    item {
                        ComponentListCard(
                            title = "Berechtigungen (${apk.requestedPermissions.size})",
                            items = if (apk.requestedPermissions.isEmpty()) listOf("Keine Berechtigungen erkannt") else apk.requestedPermissions,
                            query = searchQuery
                        )
                    }
                    item {
                        ComponentListCard(
                            title = "Signer SHA-256 (${apk.signerSha256.size})",
                            items = if (apk.signerSha256.isEmpty()) listOf("Keine Signaturdaten verfügbar") else apk.signerSha256,
                            query = searchQuery
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailCard(title: String, content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun DetailLinesCard(title: String, pairs: List<Pair<String, String>>, query: String) {
    val filtered = pairs.filter { query.isBlank() || it.first.contains(query, true) || it.second.contains(query, true) }
    DetailCard(title = title) {
        if (filtered.isEmpty()) {
            Text("Keine Treffer")
        } else {
            filtered.forEach { (label, value) -> DetailLine(label, value) }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ComponentListCard(title: String, items: List<String>, query: String) {
    val filtered = items.filter { query.isBlank() || it.contains(query, ignoreCase = true) }
    DetailCard(title = title) {
        if (filtered.isEmpty()) {
            Text("Keine Treffer")
        } else {
            filtered.forEach { item ->
                Card(shape = RoundedCornerShape(14.dp)) {
                    Text(text = item, modifier = Modifier.padding(12.dp))
                }
            }
        }
    }
}

private fun safeReportName(analysis: ApkAnalysis?): String {
    return (analysis?.packageName ?: analysis?.fileName ?: "buu_apk_report")
        .replace('/', '_')
        .replace(' ', '_')
}
