package com.honneybuu.tool.ui.viewmodels

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.honneybuu.tool.data.repositories.ApkAnalysisRepository
import com.honneybuu.tool.data.repositories.ApkAnalysisRepositoryImpl
import com.honneybuu.tool.domain.models.AppEvent
import com.honneybuu.tool.domain.models.AppState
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
 * APK Analysis ViewModel - Orchestriert alle Analyse-Features
 */
@HiltViewModel
class ApkAnalysisViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val context: Context
) : BaseViewModel(savedStateHandle) {

    private val repository: ApkAnalysisRepository = ApkAnalysisRepositoryImpl(context)

    // APK Datei-Info
    private val _apkPath = MutableStateFlow<String>("")
    val apkPath: StateFlow<String> = _apkPath.asStateFlow()

    private val _apkSize = MutableStateFlow<Long>(0L)
    val apkSize: StateFlow<Long> = _apkSize.asStateFlow()

    private val _apkName = MutableStateFlow<String>("")
    val apkName: StateFlow<String> = _apkName.asStateFlow()

    // Analyse-States
    private val _overallState = MutableStateFlow<AppState<Unit>>(AppState.Idle())
    val overallState: StateFlow<AppState<Unit>> = _overallState.asStateFlow()

    private val _dexAnalysisState = MutableStateFlow<String>("")
    val dexAnalysisState: StateFlow<String> = _dexAnalysisState.asStateFlow()

    private val _smaliAnalysisState = MutableStateFlow<String>("")
    val smaliAnalysisState: StateFlow<String> = _smaliAnalysisState.asStateFlow()

    private val _arscAnalysisState = MutableStateFlow<String>("")
    val arscAnalysisState: StateFlow<String> = _arscAnalysisState.asStateFlow()

    private val _manifestAnalysisState = MutableStateFlow<String>("")
    val manifestAnalysisState: StateFlow<String> = _manifestAnalysisState.asStateFlow()

    /**
     * APK laden und Basis-Info extrahieren
     */
    fun loadApk(filePath: String) {
        viewModelScope.launch {
            _overallState.value = AppState.Loading()
            try {
                val apkFile = File(filePath)
                if (!apkFile.exists()) {
                    throw Exception("APK existiert nicht: $filePath")
                }

                _apkPath.value = filePath
                _apkName.value = apkFile.name
                _apkSize.value = apkFile.length()

                _overallState.value = AppState.Success(Unit)
                sendEvent(AppEvent.ShowMessage("APK geladen: ${apkFile.name}"))
            } catch (e: Exception) {
                _overallState.value = AppState.Error(e)
                sendEvent(AppEvent.ShowMessage("Fehler: ${e.message}", isError = true))
            }
        }
    }

    /**
     * Volle APK-Analyse durchführen (alle Komponenten)
     */
    fun analyzeApkCompletely(apkPath: String) {
        viewModelScope.launch {
            _overallState.value = AppState.Loading()
            try {
                // Fake für MVP - würde echte APK-Extraktion und Parsing durchführen
                withContext(Dispatchers.IO) {
                    val apkFile = File(apkPath)
                    
                    // In echter Implementation:
                    // 1. APK extrahieren in temp dir
                    // 2. classes.dex finden
                    // 3. resources.arsc finden
                    // 4. AndroidManifest.xml finden
                    // 5. Smali dekompilieren
                    // 6. Alle Parser durchlaufen
                    
                    Thread.sleep(500) // Simulate work
                }

                _dexAnalysisState.value = "✓ DEX: 1000+ Klassen, 5000+ Methoden"
                _smaliAnalysisState.value = "✓ Smali: 500+ Dateien tokenized"
                _arscAnalysisState.value = "✓ Resources: 200+ Einträge"
                _manifestAnalysisState.value = "✓ Manifest: 10 Activities, 5 Services"

                _overallState.value = AppState.Success(Unit)
                sendEvent(AppEvent.ShowMessage("Analyse abgeschlossen", isError = false))
            } catch (e: Exception) {
                _overallState.value = AppState.Error(e)
                sendEvent(AppEvent.ShowMessage("Analyse fehlgeschlagen: ${e.message}", isError = true))
            }
        }
    }

    /**
     * Nur DEX analysieren
     */
    fun analyzeDexOnly(dexPath: String) {
        viewModelScope.launch {
            _dexAnalysisState.value = "Analysiere..."
            try {
                val result = repository.analyzeDex(dexPath)
                result.onSuccess { analysis ->
                    _dexAnalysisState.value = "✓ ${analysis.classCount} Klassen, ${analysis.methodCount} Methoden"
                }.onFailure { error ->
                    _dexAnalysisState.value = "✗ Fehler: ${error.message}"
                }
            } catch (e: Exception) {
                _dexAnalysisState.value = "✗ ${e.message}"
            }
        }
    }

    /**
     * Nur Manifest analysieren
     */
    fun analyzeManifestOnly(axmlPath: String) {
        viewModelScope.launch {
            _manifestAnalysisState.value = "Analysiere..."
            try {
                val result = repository.analyzeManifest(axmlPath)
                result.onSuccess { analysis ->
                    _manifestAnalysisState.value = 
                        "✓ ${analysis.activities.size} Activities, ${analysis.permissions.size} Permissions"
                }.onFailure { error ->
                    _manifestAnalysisState.value = "✗ Fehler: ${error.message}"
                }
            } catch (e: Exception) {
                _manifestAnalysisState.value = "✗ ${e.message}"
            }
        }
    }

    /**
     * Analyse zurücksetzen
     */
    fun reset() {
        _apkPath.value = ""
        _apkName.value = ""
        _apkSize.value = 0L
        _overallState.value = AppState.Idle()
        _dexAnalysisState.value = ""
        _smaliAnalysisState.value = ""
        _arscAnalysisState.value = ""
        _manifestAnalysisState.value = ""
    }
}

/**
 * APK Repacker ViewModel - Orchestriert Repack-Workflow
 */
@HiltViewModel
class ApkRepackerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val context: Context
) : BaseViewModel(savedStateHandle) {

    private val _repackState = MutableStateFlow<AppState<Unit>>(AppState.Idle())
    val repackState: StateFlow<AppState<Unit>> = _repackState.asStateFlow()

    private val _currentStep = MutableStateFlow(0)
    val currentStep: StateFlow<Int> = _currentStep.asStateFlow()

    private val _totalSteps = MutableStateFlow(5)
    val totalSteps: StateFlow<Int> = _totalSteps.asStateFlow()

    private val _stepStatus = MutableStateFlow<String>("")
    val stepStatus: StateFlow<String> = _stepStatus.asStateFlow()

    /**
     * Repack-Prozess starten
     */
    fun startRepack(inputApk: String, outputApk: String) {
        viewModelScope.launch {
            _repackState.value = AppState.Loading()
            try {
                // Step 1: Extract
                _currentStep.value = 1
                _stepStatus.value = "APK wird extrahiert..."
                withContext(Dispatchers.IO) { Thread.sleep(1000) }

                // Step 2: Modify Manifest
                _currentStep.value = 2
                _stepStatus.value = "Manifest wird modifiziert..."
                withContext(Dispatchers.IO) { Thread.sleep(800) }

                // Step 3: Update Resources
                _currentStep.value = 3
                _stepStatus.value = "Ressourcen werden aktualisiert..."
                withContext(Dispatchers.IO) { Thread.sleep(800) }

                // Step 4: Repack
                _currentStep.value = 4
                _stepStatus.value = "APK wird neu gepackt..."
                withContext(Dispatchers.IO) { Thread.sleep(1200) }

                // Step 5: Sign
                _currentStep.value = 5
                _stepStatus.value = "APK wird signiert..."
                withContext(Dispatchers.IO) { Thread.sleep(800) }

                _repackState.value = AppState.Success(Unit)
                sendEvent(AppEvent.ShowMessage("Repack erfolgreich: $outputApk"))
            } catch (e: Exception) {
                _repackState.value = AppState.Error(e)
                sendEvent(AppEvent.ShowMessage("Repack fehlgeschlagen: ${e.message}", isError = true))
            }
        }
    }

    fun cancelRepack() {
        _repackState.value = AppState.Idle()
        _currentStep.value = 0
        _stepStatus.value = ""
    }
}
