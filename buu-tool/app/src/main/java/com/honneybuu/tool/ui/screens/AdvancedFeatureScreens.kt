package com.honneybuu.tool.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.honneybuu.tool.data.advanced.*
import com.honneybuu.tool.ui.viewmodels.*
import com.honneybuu.tool.domain.models.AppState

/**
 * Frida Dynamic Instrumentation Screen
 */
@Composable
fun FridaScreen(
    viewModel: FridaViewModel = hiltViewModel()
) {
    val processList by viewModel.processList.collectAsState()
    val serverStatus by viewModel.serverStatus.collectAsState()
    val selectedProcess by viewModel.selectedProcess.collectAsState()
    val hookLogs by viewModel.hookLogs.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadProcessList()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Frida Dynamic Instrumentation") })

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Server Status
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (serverStatus.contains("Online")) 
                            Color(0x1b5e20) else Color(0x424242)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (serverStatus.contains("Online")) 
                                Icons.Filled.CheckCircle else Icons.Filled.HighlightOff,
                            contentDescription = null,
                            tint = Color.White
                        )
                        Text(
                            text = serverStatus,
                            modifier = Modifier.padding(start = 8.dp),
                            color = Color.White
                        )
                    }
                }
            }

            // Start Server Button
            item {
                Button(
                    onClick = { viewModel.startFridaServer() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                    Text("Start Frida Server")
                }
            }

            // Process List
            item {
                Text("Laufende Prozesse:", style = MaterialTheme.typography.titleSmall)
            }

            when (processList) {
                is AppState.Loading -> {
                    item {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is AppState.Success -> {
                    val processes = (processList as AppState.Success).data
                    items(processes) { process ->
                        ProcessCard(
                            process = process,
                            isSelected = selectedProcess?.pid == process.pid,
                            onSelect = { viewModel.selectProcess(process) }
                        )
                    }
                }
                else -> {}
            }

            // Hook Templates
            if (selectedProcess != null) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Hook Templates:", style = MaterialTheme.typography.titleSmall)
                }

                items(
                    listOf(
                        "Disable Network Security" to "disable_net_security",
                        "Log String Operations" to "log_strings",
                        "Bypass SSL Pinning" to "bypass_ssl"
                    )
                ) { (name, hookId) ->
                    Button(
                        onClick = { viewModel.injectHook(hookId) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(name)
                    }
                }
            }

            // Hook Logs
            if (hookLogs.isNotEmpty()) {
                item {
                    Text("Hook Logs:", style = MaterialTheme.typography.titleSmall)
                }

                items(hookLogs.takeLast(10)) { log ->
                    HookLogEntry(log)
                }
            }
        }
    }
}

@Composable
private fun ProcessCard(
    process: ProcessInfo,
    isSelected: Boolean,
    onSelect: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = process.name,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp
            )
            Text(
                text = "PID: ${process.pid} | UID: ${process.uid}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun HookLogEntry(log: HookLog) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = log.level.name,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.width(50.dp)
            )
            Text(
                text = log.message,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Provider Injection Screen
 */
@Composable
fun ProviderInjectionScreen(
    viewModel: ProviderInjectionViewModel = hiltViewModel()
) {
    val injectionProgress by viewModel.injectionProgress.collectAsState()
    val injectionStatus by viewModel.injectionStatus.collectAsState()
    val injectionState by viewModel.injectionState.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("DocumentProvider Injection") })

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "⚠️ Warnung: Injiziert einen Content Provider in fremde APKs",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )

            when (injectionState) {
                is AppState.Idle -> {
                    var targetApk by remember { mutableStateOf("") }
                    var outputApk by remember { mutableStateOf("") }

                    TextField(
                        value = targetApk,
                        onValueChange = { targetApk = it },
                        label = { Text("Target APK Path") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    TextField(
                        value = outputApk,
                        onValueChange = { outputApk = it },
                        label = { Text("Output APK Path") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = { viewModel.injectProvider(targetApk, outputApk) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Provider Injizieren")
                    }
                }

                is AppState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { injectionProgress.toFloat() / 100f },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(injectionStatus)
                        }
                    }
                }

                is AppState.Success -> {
                    Card(modifier = Modifier.fillMaxWidth()) {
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
                            Text("Injection erfolgreich!")
                        }
                    }
                }

                else -> {}
            }
        }
    }
}

/**
 * AEPatcher Screen
 */
@Composable
fun AEPatcherScreen(
    viewModel: AEPatcherViewModel = hiltViewModel()
) {
    val detectedProtections by viewModel.detectedProtections.collectAsState()
    val patchingProgress by viewModel.patchingProgress.collectAsState()
    val analysisState by viewModel.analysisState.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("APK Encryption Patcher") })

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                var dexPath by remember { mutableStateOf("") }
                
                TextField(
                    value = dexPath,
                    onValueChange = { dexPath = it },
                    label = { Text("DEX File Path") },
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { viewModel.analyzeApk(dexPath) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Analysiere APK")
                }
            }

            when (analysisState) {
                is AppState.Loading -> {
                    item {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is AppState.Success -> {
                    if (detectedProtections.isNotEmpty()) {
                        item {
                            Text(
                                "${detectedProtections.size} Protections gefunden",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }

                        items(detectedProtections) { protection ->
                            ProtectionCard(protection)
                        }

                        item {
                            LinearProgressIndicator(
                                progress = { patchingProgress.toFloat() / 100f },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        item {
                            Button(
                                onClick = { viewModel.patchProtections() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Alle Protections Patchen")
                            }
                        }
                    }
                }
                else -> {}
            }
        }
    }
}

@Composable
private fun ProtectionCard(protection: ProtectionDetection) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xffebee)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = protection.type.name,
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    text = "Confidence: ${(protection.confidence * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Text(
                text = protection.description,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

/**
 * Root Access Screen
 */
@Composable
fun RootAccessScreen(
    viewModel: RootAccessViewModel = hiltViewModel()
) {
    val rootStatus by viewModel.rootStatus.collectAsState()
    val commandOutput by viewModel.commandOutput.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Root Access") })

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Button(
                    onClick = { viewModel.checkRootStatus() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Check Root Status")
                }
            }

            rootStatus?.let { status ->
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (status.isRooted) Color(0x1b5e20) else Color(0xb71c1c)
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = if (status.isRooted) "✓ ROOTED" else "✗ NOT ROOTED",
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall
                            )
                            status.rootMethod?.let {
                                Text(
                                    text = "Method: $it",
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            if (rootStatus?.isRooted == true) {
                item {
                    var command by remember { mutableStateOf("") }
                    
                    TextField(
                        value = command,
                        onValueChange = { command = it },
                        label = { Text("Command") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = { viewModel.executeCommand(command) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Execute as Root")
                    }
                }
            }

            commandOutput?.let { output ->
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Output:", style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = output.stdout,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 8.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Storage Glitch Screen
 */
@Composable
fun StorageGlitchScreen(
    viewModel: StorageGlitchViewModel = hiltViewModel()
) {
    val opportunities by viewModel.opportunities.collectAsState()
    val detectionState by viewModel.detectionState.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Storage Glitch") })

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Button(
                    onClick = { viewModel.detectExploits() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Detect Exploits")
                }
            }

            when (detectionState) {
                is AppState.Loading -> {
                    item {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is AppState.Success -> {
                    items(opportunities) { opportunity ->
                        ExploitCard(opportunity)
                    }
                }
                else -> {}
            }
        }
    }
}

@Composable
private fun ExploitCard(opportunity: StorageExploitOpportunity) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = opportunity.packageName,
                style = MaterialTheme.typography.labelSmall
            )
            Text(
                text = "Size: ${opportunity.estimatedSize / (1024 * 1024)}MB",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "Risk: ${opportunity.riskLevel}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
