package com.honneybuu.tool.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.honneybuu.tool.ui.viewmodels.SmaliViewModel
import com.honneybuu.tool.ui.viewmodels.DexViewModel
import com.honneybuu.tool.ui.viewmodels.ArscViewModel
import com.honneybuu.tool.ui.viewmodels.ManifestViewModel

/**
 * Smali Viewer Screen
 */
@Composable
fun SmaliViewerScreen(
    viewModel: SmaliViewModel = hiltViewModel(),
    filePath: String? = null
) {
    val smaliCode by viewModel.smaliCode.collectAsState()
    val lineNumbers by viewModel.lineNumbers.collectAsState()
    val scrollState = rememberScrollState()

    LaunchedEffect(filePath) {
        if (filePath != null) {
            viewModel.loadSmaliFile(filePath)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Toolbar
        TopAppBar(
            title = { Text("Smali Viewer") },
            navigationIcon = {
                IconButton(onClick = { }) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        // Smali Code Display
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x1e1e1e))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(scrollState)
            ) {
                // Line Numbers
                SelectionContainer(modifier = Modifier.background(Color(0x252526))) {
                    LazyColumn(
                        modifier = Modifier
                            .width(50.dp)
                            .padding(8.dp)
                    ) {
                        items(lineNumbers) { lineNum ->
                            Text(
                                text = lineNum.toString(),
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0x858585),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp)
                            )
                        }
                    }
                }

                // Code
                SelectionContainer {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x1e1e1e))
                            .padding(8.dp)
                    ) {
                        val lines = smaliCode.split("\n")
                        items(lines) { line ->
                            SmaliCodeLine(line)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmaliCodeLine(line: String) {
    // Smali Syntax Highlighting
    val keywords = setOf(".method", ".field", ".class", "invoke", "return", "if", "const")
    val parts = mutableListOf<Pair<String, Color>>()

    var currentWord = ""
    var currentColor = Color(0xd4d4d4) // Default

    for (char in line) {
        if (char.isWhitespace() || char in "():;,{}[]") {
            if (currentWord.isNotEmpty()) {
                currentColor = when {
                    currentWord in keywords -> Color(0x569cd6) // Blue
                    currentWord.startsWith("0x") -> Color(0xb5cea8) // Green (hex)
                    else -> Color(0xd4d4d4)
                }
                parts.add(currentWord to currentColor)
                currentWord = ""
            }
            parts.add(char.toString() to Color(0xd4d4d4))
        } else {
            currentWord += char
        }
    }

    Row {
        parts.forEach { (text, color) ->
            Text(
                text = text,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                color = color
            )
        }
    }
}

/**
 * DEX Browser Screen
 */
@Composable
fun DexBrowserScreen(
    viewModel: DexViewModel = hiltViewModel(),
    filePath: String? = null
) {
    val classCount by viewModel.classCount.collectAsState()
    val classes by viewModel.classes.collectAsState()
    val parseState by viewModel.parseState.collectAsState()

    LaunchedEffect(filePath) {
        if (filePath != null) {
            viewModel.parseDex(filePath)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("DEX Browser") })

        when (parseState) {
            is com.honneybuu.tool.domain.models.AppState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is com.honneybuu.tool.domain.models.AppState.Success -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    item {
                        Text("Klassen: $classCount", style = MaterialTheme.typography.headlineSmall)
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    items(classes) { cls ->
                        ClassCard(cls)
                    }
                }
            }
            is com.honneybuu.tool.domain.models.AppState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Fehler beim Parsing")
                }
            }
            else -> {}
        }
    }
}

@Composable
private fun ClassCard(className: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
    ) {
        Text(
            text = className,
            modifier = Modifier.padding(12.dp),
            fontFamily = FontFamily.Monospace
        )
    }
}

/**
 * ARSC Editor Screen
 */
@Composable
fun ArscEditorScreen(
    viewModel: ArscViewModel = hiltViewModel(),
    filePath: String? = null
) {
    val resourceCount by viewModel.resourceCount.collectAsState()
    val resources by viewModel.resources.collectAsState()

    LaunchedEffect(filePath) {
        if (filePath != null) {
            viewModel.parseArsc(filePath)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("Ressourcen Editor") })

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            item {
                Text("Ressourcen: $resourceCount", style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(8.dp))
            }

            items(resources) { res ->
                ResourceItem(res)
            }
        }
    }
}

@Composable
private fun ResourceItem(resource: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
    ) {
        Text(
            text = resource,
            modifier = Modifier.padding(12.dp),
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}

/**
 * Manifest Editor Screen
 */
@Composable
fun ManifestEditorScreen(
    viewModel: ManifestViewModel = hiltViewModel(),
    filePath: String? = null
) {
    val manifestXml by viewModel.manifestXml.collectAsState()
    val activities by viewModel.activities.collectAsState()

    LaunchedEffect(filePath) {
        if (filePath != null) {
            viewModel.parseManifest(filePath)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text("AndroidManifest.xml") })

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            item {
                Text("Activities: ${activities.size}", style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(8.dp))
            }

            items(activities) { activity ->
                ActivityItem(activity)
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text("XML:", style = MaterialTheme.typography.headlineSmall)
            }

            item {
                SelectionContainer {
                    Text(
                        text = manifestXml,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xf5f5f5))
                            .padding(8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityItem(activity: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
    ) {
        Text(
            text = activity,
            modifier = Modifier.padding(12.dp)
        )
    }
}
