package com.honneybuu.tool.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.honneybuu.tool.ui.navigation.AppScreen
import com.honneybuu.tool.ui.screens.AboutScreen
import com.honneybuu.tool.ui.screens.ApkInspectorScreen
import com.honneybuu.tool.ui.screens.ArchivesScreen
import com.honneybuu.tool.ui.screens.BaukastenScreen
import com.honneybuu.tool.ui.screens.DashboardScreen
import com.honneybuu.tool.ui.screens.FilesScreen
import com.honneybuu.tool.ui.screens.MultiPaneCarouselScreen
import com.honneybuu.tool.ui.screens.ToolsScreen
import com.honneybuu.tool.ui.screens.AppManagerPane
import com.honneybuu.tool.ui.screens.LogcatScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuuToolRoot() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentScreen = AppScreen.bottomBarItems.firstOrNull { screen ->
        currentDestination?.hierarchy?.any { it.route == screen.route } == true
    } ?: AppScreen.Dashboard

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(topBarTitle(currentScreen)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                actions = {
                    IconButton(
                        onClick = {
                            navController.navigate(AppScreen.About.route)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = tr("About", "Über"),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                AppScreen.bottomBarItems.forEach { screen ->
                    val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Text(bottomLabel(screen).take(1)) },
                        label = { Text(bottomLabel(screen)) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppScreen.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AppScreen.Dashboard.route) {
                DashboardScreen(
                    onNavigateToCarousel = {
                        navController.navigate(AppScreen.Carousel.route)
                    }
                )
            }
            composable(AppScreen.Files.route) { FilesScreen() }
            composable(AppScreen.Carousel.route) {
                MultiPaneCarouselScreen(
                    onNavigateToAdvancedFeatures = {
                        navController.navigate(AppScreen.ApkInspector.route)
                    }
                )
            }
            composable(AppScreen.Archives.route) { ArchivesScreen() }
            composable(AppScreen.ApkInspector.route) { ApkInspectorScreen() }
            composable(AppScreen.Tools.route) { ToolsScreen() }
            composable(AppScreen.Baukasten.route) {
                BaukastenScreen(
                    onNavigateBack = {
                        navController.navigateUp()
                    }
                )
            }
            composable(AppScreen.AppManager.route) {
                AppManagerPane(
                    onAppSelected = { app ->
                        navController.navigate(AppScreen.Logcat(app.packageName).route)
                    }
            composable(AppScreen.About.route) {
                AboutScreen()
            }
                )
            }
            composable(AppScreen.Logcat("<placeholder>").route) { backStackEntry ->
                val packageName = backStackEntry.arguments?.getString("packageName") ?: "unknown"
                val pid = backStackEntry.arguments?.getString("pid")?.toIntOrNull()
                LogcatScreen(
                    packageName = packageName,
                    targetPid = pid,
                    onNavigateBack = {
                        navController.navigateUp()
                    }
                )
            }
    AppScreen.About -> tr("About BuuTool", "Über BuuTool")
        }
    }
}

@Composable
private fun topBarTitle(screen: AppScreen): String = when (screen) {
    AppScreen.Dashboard -> tr("BUU TOOL · HonneybuuModzDevelopmentTeam", "BUU TOOL · HonneybuuModzDevelopmentTeam")
    AppScreen.Files -> tr("Files", "Dateien")
    AppScreen.Carousel -> tr("File Manager", "Dateimanager")
    AppScreen.Archives -> tr("Jobs & Logs", "Jobs & Protokolle")
    AppScreen.ApkInspector -> tr("APK Inspector", "APK-Inspektor")
    AppScreen.Tools -> tr("Settings", "Einstellungen")
    AppScreen.Baukasten -> tr("Baukasten Generator", "Baukasten-Generator")
    is AppScreen.BaukastenWithApk -> tr("Feature Injection", "Feature-Injektion")
    AppScreen.AppManager -> tr("App Manager", "App-Manager")
    is AppScreen.Logcat -> tr("Logcat Viewer", "Logcat-Betrachter")
}

@Composable
private fun bottomLabel(screen: AppScreen): String = when (screen) {
    AppScreen.Dashboard -> tr("Home", "Start")
    AppScreen.Files -> tr("Files", "Dateien")
    AppScreen.Carousel -> tr("Carousel", "Karussell")
    AppScreen.Archives -> tr("Jobs", "Jobs")
    AppScreen.ApkInspector -> tr("APK", "APK")
    AppScreen.Tools -> tr("Settings", "Einstellungen")
    AppScreen.About -> tr("About", "Über")
    AppScreen.Baukasten -> tr("Builder", "Builder")
    is AppScreen.BaukastenWithApk -> tr("Inject", "Injection")
    AppScreen.AppManager -> tr("Apps", "Apps")
    is AppScreen.Logcat -> tr("Logs", "Logs")
}
