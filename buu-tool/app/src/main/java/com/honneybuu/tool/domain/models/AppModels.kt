package com.honneybuu.tool.domain.models

/**
 * Sealed Class für Type-safe State Management
 * Alle UI States sollten diese Patterns verwenden
 */
sealed class AppState<out T> {
    data class Idle<T> : AppState<T>()
    data class Loading<T> : AppState<T>()
    data class Success<T>(val data: T) : AppState<T>()
    data class Error<T>(val exception: Throwable) : AppState<T>()
}

/**
 * Sealed Class für UI Events
 * Navigation, Messages, etc.
 */
sealed class AppEvent {
    data class ShowMessage(val message: String, val isError: Boolean = false) : AppEvent()
    data class NavigateTo(val screen: String) : AppEvent()
    object GoBack : AppEvent()
    data class ShowDialog(val title: String, val message: String) : AppEvent()
}

/**
 * Sealed Class für Navigation
 */
sealed class Screen(val route: String) {
    object Dashboard : Screen("dashboard")
    object ApkAnalyzer : Screen("apk_analyzer")
    object SmaliViewer : Screen("smali_viewer/{filePath}")
    object DexBrowser : Screen("dex_browser/{filePath}")
    object ArscEditor : Screen("arsc_editor/{filePath}")
    object ManifestEditor : Screen("manifest_editor/{filePath}")
    object ApkRepacker : Screen("apk_repacker")
    object HexViewer : Screen("hex_viewer/{filePath}")
    object Tools : Screen("tools")
    object Settings : Screen("settings")
}
