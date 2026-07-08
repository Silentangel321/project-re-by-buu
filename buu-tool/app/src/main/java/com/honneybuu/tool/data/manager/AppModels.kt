package com.honneybuu.tool.data.manager

import android.graphics.Drawable
import java.io.File
import java.util.UUID

/**
 * Domain-Modelle für App-Management & Installation
 * Inspiriert von: AppManager, AuroraStore, Matlog
 */

// ============================================================================
// INSTALLED APP MODELS
// ============================================================================

/**
 * Repräsentiert eine installierte Android-App
 * @param packageName Eindeutige Kennung (z.B. "com.example.app")
 * @param appName Anzeigename (z.B. "Meine App")
 * @param icon App-Icon als Drawable (null falls nicht verfügbar)
 * @param sourceDir Pfad zur Basis-APK (meist /data/app/.../*.apk)
 * @param versionName Version (z.B. "1.2.3")
 * @param versionCode Internal version
 * @param isSystemApp true wenn System-App, false wenn User-App
 * @param isEnabled true wenn App enabled, false wenn deaktiviert
 * @param pid Process-ID wenn laufend, null sonst
 */
data class InstalledApp(
    val packageName: String,
    val appName: String,
    val icon: Drawable? = null,
    val sourceDir: String,
    val versionName: String = "1.0",
    val versionCode: Int = 1,
    val isSystemApp: Boolean = false,
    val isEnabled: Boolean = true,
    val pid: Int? = null
)

/**
 * Modell für APK-Extraktions-Ergebnis
 */
data class ExtractedApk(
    val id: String = UUID.randomUUID().toString(),
    val originalApp: InstalledApp,
    val extractedFile: File,
    val extractedAt: Long = System.currentTimeMillis(),
    val isModified: Boolean = false
)

// ============================================================================
// INSTALLATION MODELS
// ============================================================================

/**
 * Installationsstatus für Background-Installation
 */
sealed class InstallStatus {
    data object Idle : InstallStatus()
    data class Preparing : InstallStatus()
    data class Reading(val bytesRead: Long, val totalBytes: Long) : InstallStatus()
    data class Installing(val progress: Int) : InstallStatus()
    data class Success(val packageName: String) : InstallStatus()
    data class Error(val message: String, val throwable: Throwable? = null) : InstallStatus()
}

/**
 * Konfiguration für APK-Installation
 */
data class InstallConfig(
    val apkFile: File,
    val packageName: String? = null,
    val useRoot: Boolean = false,
    val autoStart: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Ergebnis einer erfolgreichen Installation
 */
data class InstallResult(
    val packageName: String,
    val installTime: Long,
    val isRoot: Boolean,
    val needsReboot: Boolean = false
)

// ============================================================================
// LOGCAT MODELS
// ============================================================================

/**
 * Log-Level Enumeration
 */
enum class LogLevel {
    VERBOSE,
    DEBUG,
    INFO,
    WARNING,
    ERROR,
    FATAL
}

/**
 * Einzelne Log-Zeile aus Logcat
 * @param pid Process-ID der Quellapp
 * @param tid Thread-ID
 * @param level Log-Level (V/D/I/W/E/F)
 * @param tag Tag (z.B. "ActivityManager")
 * @param message Log-Nachricht
 * @param timestamp Zeitstempel (HH:MM:SS.mmm oder MS seit Boot)
 */
data class LogcatEntry(
    val pid: Int,
    val tid: Int,
    val level: LogLevel,
    val tag: String,
    val message: String,
    val timestamp: String,
    val id: String = UUID.randomUUID().toString()
)

/**
 * Logcat-Stream-Konfiguration
 */
data class LogcatConfig(
    val packageName: String,
    val targetPid: Int? = null,
    val filters: List<String> = emptyList(),  // z.B. ["*:W", "TAG:D"]
    val clearBeforeStart: Boolean = false,
    val bufferSize: Int = 1000  // Max. Zeilen im Buffer
)

/**
 * Logcat-Stream-Status
 */
sealed class LogcatStatus {
    data object Idle : LogcatStatus()
    data object Starting : LogcatStatus()
    data class Streaming(val lineCount: Int = 0) : LogcatStatus()
    data class Paused(val lineCount: Int = 0) : LogcatStatus()
    data class Error(val message: String) : LogcatStatus()
}

/**
 * Aggregierte Logcat-Statistik
 */
data class LogcatStats(
    val totalLines: Int = 0,
    val errorCount: Int = 0,
    val warningCount: Int = 0,
    val infoCount: Int = 0,
    val debugCount: Int = 0,
    val startTime: Long = System.currentTimeMillis(),
    val endTime: Long? = null
)

// ============================================================================
// APP MANAGER MODELS
// ============================================================================

/**
 * Gesamter State für App-Manager-Pane
 */
data class AppManagerState(
    val installedApps: List<InstalledApp> = emptyList(),
    val filteredApps: List<InstalledApp> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val searchQuery: String = "",
    val showSystemApps: Boolean = false,
    val selectedApp: InstalledApp? = null
)

/**
 * Gesamter State für Logcat-Screen
 */
data class LogcatViewState(
    val config: LogcatConfig? = null,
    val status: LogcatStatus = LogcatStatus.Idle,
    val entries: List<LogcatEntry> = emptyList(),
    val stats: LogcatStats = LogcatStats(),
    val autoScroll: Boolean = true,
    val paused: Boolean = false
)

/**
 * Post-Build-Dialog Modell (nach erfolgreicher BaukastenEngine Build)
 */
data class PostBuildAction(
    val outputApkFile: File,
    val packageName: String,
    val appName: String,
    val buildTimeMs: Long,
    val canInstall: Boolean = true,
    val canExtractOriginal: Boolean = false
)
