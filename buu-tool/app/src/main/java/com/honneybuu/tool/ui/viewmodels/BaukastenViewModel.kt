package com.honneybuu.tool.ui.viewmodels

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.honneybuu.tool.data.generator.BaukastenEngine
import com.honneybuu.tool.data.manager.PostBuildAction
import com.honneybuu.tool.domain.models.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

/**
 * BaukastenViewModel
 * Orchestriert den gesamten Baukasten-Workflow (Generator + Feature-Injection)
 *
 * State-Management für:
 * - Build-Status (Progress-Anzeige)
 * - Feature-Auswahl
 * - Konfigurations-Parameter
 * - Build-Ergebnisse
 *
 * Integration: Hilt + SavedStateHandle + BaseViewModel + Coroutines
 */
@HiltViewModel
class BaukastenViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val baukastenEngine: BaukastenEngine,
    private val context: Context
) : BaseViewModel(savedStateHandle) {

    // === State Management ===

    // Aktuelle Build-Konfiguration
    private val _config = MutableStateFlow<GeneratorConfig>(
        GeneratorConfig(
            type = GeneratorType.CREATE_NEW,
            targetPackageName = "com.example.myapp",
            appName = "My App"
        )
    )
    val config: StateFlow<GeneratorConfig> = _config.asStateFlow()

    // Build-Status für Fortschrittsanzeige
    private val _buildStatus = MutableStateFlow<BuildStatus>(BuildStatus.Idle)
    val buildStatus: StateFlow<BuildStatus> = _buildStatus.asStateFlow()

    // Verfügbare Features zum Auswählen
    private val _availableFeatures = MutableStateFlow<List<BaukastenFeature>>(emptyList())
    val availableFeatures: StateFlow<List<BaukastenFeature>> = _availableFeatures.asStateFlow()

    // Ausgewählte Features
    private val _selectedFeatures = MutableStateFlow<List<BaukastenFeature>>(emptyList())
    val selectedFeatures: StateFlow<List<BaukastenFeature>> = _selectedFeatures.asStateFlow()

    // Build-Ergebnis
    private val _buildResult = MutableStateFlow<BaukastenBuildResult?>(null)
    val buildResult: StateFlow<BaukastenBuildResult?> = _buildResult.asStateFlow()

    // Vorschau-Informationen
    private val _previewInfo = MutableStateFlow<String>("")
    val previewInfo: StateFlow<String> = _previewInfo.asStateFlow()

    // Post-Build-Action für Dialog (nach erfolgreicher Generierung)
    private val _postBuildAction = MutableStateFlow<PostBuildAction?>(null)
    val postBuildAction: StateFlow<PostBuildAction?> = _postBuildAction.asStateFlow()

    init {
        // Initialisiere verfügbare Features
        loadAvailableFeatures()
        // Lade gespeicherte Konfiguration (falls vorhanden)
        restoreConfig()
    }

    // === Public Methods ===

    /**
     * Setze Generierungs-Typ (CREATE_NEW oder INJECT_EXISTING)
     */
    fun setGeneratorType(type: GeneratorType) {
        _config.value = _config.value.copy(type = type)
        updatePreview()
    }

    /**
     * Setze die Ziel-APK (für INJECT_EXISTING)
     */
    fun setTargetApk(apkFile: File) {
        _config.value = _config.value.copy(targetApk = apkFile)
        updatePreview()
    }

    /**
     * Setze Package-Namen (z.B. "com.example.myapp")
     */
    fun setPackageName(packageName: String) {
        _config.value = _config.value.copy(targetPackageName = packageName)
        updatePreview()
    }

    /**
     * Setze sichtbaren App-Namen
     */
    fun setAppName(appName: String) {
        _config.value = _config.value.copy(appName = appName)
        updatePreview()
    }

    /**
     * Setze App-Version
     */
    fun setAppVersion(version: String) {
        _config.value = _config.value.copy(appVersion = version)
    }

    /**
     * Setze Icon-Datei
     */
    fun setIconPath(iconPath: String) {
        _config.value = _config.value.copy(iconPath = iconPath)
    }

    /**
     * Toggle Feature an/aus
     */
    fun toggleFeature(feature: BaukastenFeature) {
        val isSelected = _selectedFeatures.value.any { it.id == feature.id }
        _selectedFeatures.value = if (isSelected) {
            _selectedFeatures.value.filter { it.id != feature.id }
        } else {
            _selectedFeatures.value + feature
        }
        updateConfig()
        updatePreview()
    }

    /**
     * Wähle mehrere Features aus
     */
    fun selectFeatures(features: List<BaukastenFeature>) {
        _selectedFeatures.value = features
        updateConfig()
        updatePreview()
    }

    /**
     * Setze Ausgabe-Verzeichnis
     */
    fun setOutputDirectory(directory: File) {
        _config.value = _config.value.copy(outputDirectory = directory)
    }

    /**
     * Hauptfunktion: Starte den Build-Prozess
     * Async mit Dispatchers.IO für Thread-Safety
     */
    fun startBuild() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _buildStatus.value = BuildStatus.Idle

                val buildConfig = _config.value.copy(
                    selectedFeatures = _selectedFeatures.value
                )

                baukastenEngine.executeBuild(buildConfig) { status ->
                    _buildStatus.value = status
                }.onSuccess { result ->
                    _buildResult.value = result
                    
                    // Setze PostBuildAction für Dialog
                    _postBuildAction.value = PostBuildAction(
                        outputApkFile = result.outputFile,
                        packageName = _config.value.targetPackageName,
                        appName = _config.value.appName,
                        buildTimeMs = result.buildTimeMs,
                        canInstall = true,
                        canExtractOriginal = _config.value.type == GeneratorType.INJECT_EXISTING
                    )
                    
                    sendEvent(AppEvent.ShowMessage("Build erfolgreich! ${result.message}"))
                }.onFailure { exception ->
                    _buildStatus.value = BuildStatus.Error(exception.message ?: "Unknown error", exception)
                    _postBuildAction.value = null
                    sendEvent(AppEvent.ShowMessage("Build fehlgeschlagen: ${exception.message}", isError = true))
                }
            } catch (e: Exception) {
                _buildStatus.value = BuildStatus.Error(e.message ?: "Unknown error", e)
                _postBuildAction.value = null
                sendEvent(AppEvent.ShowMessage("Fehler: ${e.message}", isError = true))
            }
        }
    }

    /**
     * Abbrechen des aktuellen Build-Prozesses
     */
    fun cancelBuild() {
        _buildStatus.value = BuildStatus.Idle
        sendEvent(AppEvent.ShowMessage("Build abgebrochen"))
    }

    /**
     * Öffne die fertige APK (Datei-Manager oder Installation)
     */
    fun openResultApk() {
        val resultFile = _buildResult.value?.outputFile
        if (resultFile != null && resultFile.exists()) {
            sendEvent(AppEvent.ShowMessage("Öffne: ${resultFile.absolutePath}"))
            // In echter Implementierung: Intent zum Öffnen/Installieren
        } else {
            sendEvent(AppEvent.ShowMessage("Ergebnis-Datei nicht gefunden", isError = true))
        }
    }

    /**
     * Teile die fertige APK
     */
    fun shareResultApk() {
        val resultFile = _buildResult.value?.outputFile
        if (resultFile != null && resultFile.exists()) {
            sendEvent(AppEvent.ShowMessage("Teile: ${resultFile.absolutePath}"))
            // In echter Implementierung: Share-Intent
        }
    }

    /**
     * Cleane Post-Build-Dialog
     */
    fun dismissPostBuildDialog() {
        _postBuildAction.value = null
    }

    /**
     * Setze Auto-Signatur an/aus
     */
    fun setAutoSign(autoSign: Boolean) {
        _config.value = _config.value.copy(autoSign = autoSign)
    }

    /**
     * Setze Kompression-Level (0-9)
     */
    fun setCompressionLevel(level: Int) {
        val clampedLevel = level.coerceIn(0, 9)
        _config.value = _config.value.copy(compressionLevel = clampedLevel)
    }

    // === Private Methods ===

    /**
     * Lade verfügbare Features aus Katalog
     */
    private fun loadAvailableFeatures() {
        viewModelScope.launch(Dispatchers.Default) {
            val features = mutableListOf<BaukastenFeature>()

            // Feature 1: Anti-Root Bypass
            features.add(BaukastenFeature(
                name = "Anti-Root Bypass",
                description = "Entfernt Root-Überprüfungen",
                category = "security",
                isEnabled = false,
                version = "1.0.0"
            ))

            // Feature 2: In-Game Mod-Menü
            features.add(BaukastenFeature(
                name = "Game Mod Menu",
                description = "In-Game Mod-Menü mit Overlays",
                category = "gameplay",
                isEnabled = false,
                version = "2.1.0"
            ))

            // Feature 3: Network Monitor
            features.add(BaukastenFeature(
                name = "Network Monitor",
                description = "Netzwerk-Traffic überwachen",
                category = "network",
                isEnabled = false,
                version = "1.5.0"
            ))

            // Feature 4: File Manager Hook
            features.add(BaukastenFeature(
                name = "Storage Access Hook",
                description = "Unbegrenzter Zugriff auf Speicher",
                category = "security",
                isEnabled = false,
                version = "1.2.0"
            ))

            // Feature 5: Custom Permissions
            features.add(BaukastenFeature(
                name = "Permission Modifier",
                description = "Bearbeite App-Permissions",
                category = "security",
                isEnabled = false,
                version = "1.0.0"
            ))

            _availableFeatures.value = features
        }
    }

    /**
     * Aktualisiere Config mit ausgewählten Features
     */
    private fun updateConfig() {
        _config.value = _config.value.copy(
            selectedFeatures = _selectedFeatures.value
        )
    }

    /**
     * Aktualisiere Vorschau-Text
     */
    private fun updatePreview() {
        viewModelScope.launch(Dispatchers.Default) {
            val preview = buildString {
                append("=== Baukasten-Vorschau ===\n\n")
                append("Typ: ${_config.value.type}\n")
                append("Package: ${_config.value.targetPackageName}\n")
                append("App-Name: ${_config.value.appName}\n")
                append("Version: ${_config.value.appVersion}\n")
                append("Auto-Sign: ${_config.value.autoSign}\n")
                append("\n=== Ausgewählte Features ===\n")
                if (_selectedFeatures.value.isEmpty()) {
                    append("(Keine)")
                } else {
                    _selectedFeatures.value.forEach { feature ->
                        append("✓ ${feature.name}\n")
                    }
                }
            }
            _previewInfo.value = preview
        }
    }

    /**
     * Restore gespeicherte Konfiguration (falls vorhanden)
     */
    private fun restoreConfig() {
        val savedPackageName = savedStateHandle.get<String>("packageName")
        val savedAppName = savedStateHandle.get<String>("appName")

        if (savedPackageName != null) {
            _config.value = _config.value.copy(targetPackageName = savedPackageName)
        }
        if (savedAppName != null) {
            _config.value = _config.value.copy(appName = savedAppName)
        }
    }

    /**
     * Speichere Konfiguration für Rotation-Recovery
     */
    override fun onCleared() {
        savedStateHandle["packageName"] = _config.value.targetPackageName
        savedStateHandle["appName"] = _config.value.appName
        super.onCleared()
    }
}
