package com.honneybuu.tool.domain.models

import java.io.File
import java.util.UUID

/**
 * Generator-Typen für Baukasten-System
 * CREATE_NEW: Komplett neue App aus Template
 * INJECT_EXISTING: Features in bestehende APK einbinden
 */
enum class GeneratorType {
    CREATE_NEW,
    INJECT_EXISTING
}

/**
 * Verfügbare modulare Features für Injection/Generation
 * Inspiriert von: Android-Mod-Menu, ReVanced-Patcher
 */
data class BaukastenFeature(
    val id: String = UUID.randomUUID().toString(),
    val name: String,                    // z.B. "In-Game Mod-Menü", "Anti-Root Bypass"
    val description: String,             // Beschreibung des Features
    val category: String = "general",    // "ui", "security", "network", "gameplay"
    val isEnabled: Boolean = false,      // Ob Feature aktuell aktiviert ist
    val smaliFiles: Map<String, String> = emptyMap(),  // Map<className, smaliCode>
    val configJson: String? = null,      // Optional: JSON-Konfiguration
    val resourcesDir: File? = null,      // Optional: Ressourcen (Bilder, etc.)
    val requiresRoot: Boolean = false,   // Benötigt Root-Access
    val version: String = "1.0.0",       // Feature-Version
    val author: String = "BUU"          // Feature-Autor
)

/**
 * Konfiguration für einen Build-Auftrag (Generator oder Injector)
 */
data class GeneratorConfig(
    val id: String = UUID.randomUUID().toString(),
    val type: GeneratorType,              // CREATE_NEW oder INJECT_EXISTING
    val targetApk: File? = null,          // Nur für INJECT_EXISTING
    val targetPackageName: String,        // z.B. "com.example.myapp"
    val appName: String,                  // Sichtbarer App-Name
    val appVersion: String = "1.0.0",    // Version
    val iconPath: String? = null,         // Path zu Icon-Datei
    val selectedFeatures: List<BaukastenFeature> = emptyList(),
    val outputDirectory: File? = null,    // Wo soll die finale APK gespeichert werden?
    val autoSign: Boolean = true,         // Automatisch signieren
    val compressionLevel: Int = 6,        // ZIP-Kompression (0-9)
    val deleteSource: Boolean = false     // Source-APK nach Build löschen?
)

/**
 * Build-Status für Fortschrittsanzeige
 */
sealed class BuildStatus {
    object Idle : BuildStatus()
    object PreparingTemplate : BuildStatus()
    object ExtractingMasterTemplate : BuildStatus()
    object PatchingManifest : BuildStatus()
    data class PatchingResources(val current: Int, val total: Int) : BuildStatus()
    object ReplacingAppIcon : BuildStatus()
    data class InjectingFeatures(val featureName: String) : BuildStatus()
    object Repacking : BuildStatus()
    object Signing : BuildStatus()
    data class Success(val outputFile: File) : BuildStatus()
    data class Error(val message: String, val exception: Throwable? = null) : BuildStatus()
}

/**
 * Template-Typen für App-Generierung
 */
sealed class TemplateType {
    object EmptyApp : TemplateType()
    object GameTemplate : TemplateType()
    object ToolTemplate : TemplateType()
    object CustomTemplate : TemplateType()
}

/**
 * Master-Template-Info
 */
data class MasterTemplate(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: TemplateType,
    val apkFile: File,                   // Hinterlegte APK im Assets
    val basePackageName: String,         // Basis-Package der Template
    val minSdkVersion: Int = 24,
    val targetSdkVersion: Int = 35,
    val permissions: List<String> = emptyList()
)

/**
 * App-Manifest-Daten für Patching
 */
data class AndroidManifestData(
    val packageName: String,
    val versionCode: Int = 1,
    val versionName: String = "1.0.0",
    val appName: String,
    val activities: List<ActivityData> = emptyList(),
    val permissions: List<String> = emptyList(),
    val usesFeatures: List<String> = emptyList()
)

/**
 * Activity-Info für Manifest-Manipulation
 */
data class ActivityData(
    val name: String,                    // z.B. "MainActivity"
    val exported: Boolean = false,
    val intentFilters: List<IntentFilter> = emptyList()
)

/**
 * Intent-Filter für Activities
 */
data class IntentFilter(
    val action: String,
    val category: String? = null,
    val data: String? = null
)

/**
 * Ergebnis eines Build-Prozesses
 */
data class BaukastenBuildResult(
    val success: Boolean,
    val outputFile: File? = null,
    val message: String,
    val buildTimeMs: Long = 0,
    val appliedFeatures: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val errors: List<String> = emptyList()
)
