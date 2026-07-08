package com.honneybuu.tool.ui.navigation

sealed class AppScreen(val route: String) {
    data object Dashboard : AppScreen("dashboard")
    data object Files : AppScreen("files")
    data object Carousel : AppScreen("carousel")
    data object Archives : AppScreen("archives")
    data object ApkInspector : AppScreen("apk_inspector")
    data object Tools : AppScreen("tools")
    data object Baukasten : AppScreen("baukasten")
    data class BaukastenWithApk(val apkPath: String) : AppScreen("baukasten/$apkPath")
    data object AppManager : AppScreen("app_manager")
    data class Logcat(val packageName: String, val pid: Int? = null) : AppScreen("logcat/$packageName")
    data object About : AppScreen("about")

    companion object {
        val bottomBarItems = listOf(Dashboard, Files, Archives, ApkInspector, Tools)
        // Carousel ist ein zusätzlicher Screen, der vom Dashboard aus erreichbar ist
        // Baukasten ist ein Feature-Injection/Generator-Screen
        // AppManager zeigt installierte Apps mit Extraktions-Optionen
        // Logcat streamt Live-Logs einer App mit farblicher Hervorhebung
        // About ist ein Informations-Screen mit Social-Media-Links
    }
}
