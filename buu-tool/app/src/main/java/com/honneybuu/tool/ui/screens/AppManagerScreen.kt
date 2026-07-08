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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.honneybuu.tool.data.manager.InstalledApp
import com.honneybuu.tool.ui.viewmodels.AppManagerViewModel

/**
 * App-Manager Pane für Carousel
 * Zeigt installierte Apps, ermöglicht Extraktion
 */
@Composable
fun AppManagerPane(
    viewModel: AppManagerViewModel = hiltViewModel(),
    onAppSelected: (InstalledApp) -> Unit = {},
    onExtractApk: (InstalledApp) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val appManagerState by viewModel.appManagerState.collectAsState()
    val selectedApps by viewModel.selectedApps.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        AppManagerHeader(
            itemCount = appManagerState.filteredApps.size,
            showSystemApps = appManagerState.showSystemApps,
            onToggleSystemApps = { viewModel.toggleSystemApps() }
        )

        // Search Bar
        SearchBar(
            query = appManagerState.searchQuery,
            onQueryChange = { viewModel.searchApps(it) }
        )

        // Loading State
        if (appManagerState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Column
        }

        // Error State
        if (appManagerState.error != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "❌ ${appManagerState.error}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            return@Column
        }

        // App List
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(appManagerState.filteredApps) { app ->
                AppListItem(
                    app = app,
                    isSelected = selectedApps.contains(app),
                    onSelect = { viewModel.selectAppForExtraction(app) },
                    onExtract = { onExtractApk(app) },
                    onTap = { onAppSelected(app) }
                )
            }
        }
    }
}

@Composable
private fun AppManagerHeader(
    itemCount: Int,
    showSystemApps: Boolean,
    onToggleSystemApps: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "📱 $itemCount Apps",
            style = MaterialTheme.typography.titleMedium
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = showSystemApps,
                onClick = onToggleSystemApps,
                label = { Text("System Apps") },
                leadingIcon = if (showSystemApps) {
                    { Icon(Icons.Default.Check, contentDescription = null) }
                } else {
                    null
                }
            )
        }
    }
}

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        placeholder = { Text("Suchen...") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Default.Clear, contentDescription = null)
                }
            }
        },
        singleLine = true
    )
}

@Composable
private fun AppListItem(
    app: InstalledApp,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onExtract: () -> Unit,
    onTap: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onTap() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Checkbox
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onSelect() },
                modifier = Modifier.size(24.dp)
            )

            // Icon
            if (app.icon != null) {
                AsyncImage(
                    model = app.icon,
                    contentDescription = null,
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small
                        ),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Android,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp)
                )
            }

            // App Info
            Column(
                modifier = Modifier
                    .weight(1f)
            ) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.bodyLarge,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1
                )
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1
                )
                Text(
                    text = app.versionName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            // Extract Button
            IconButton(onClick = onExtract) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = "APK extrahieren",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
