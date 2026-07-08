package com.honneybuu.tool.ui.viewmodels

import android.content.Context
import android.content.pm.PackageManager
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.honneybuu.tool.data.manager.AppRepository
import com.honneybuu.tool.data.manager.AppManagerState
import com.honneybuu.tool.data.manager.ExtractedApk
import com.honneybuu.tool.data.manager.BackgroundInstaller
import com.honneybuu.tool.data.manager.InstallStatus
import com.honneybuu.tool.data.manager.InstalledApp
import java.io.File
import javax.inject.Inject

/**
 * ViewModel für App-Manager & Installation
 * Verwaltet: Installierte App-Liste, APK-Extraktion, Installation
 * Nutzt SavedStateHandle für Rotation-Recovery
 */
@HiltViewModel
class AppManagerViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val context: Context,
    private val packageManager: PackageManager,
    private val backgroundInstaller: BackgroundInstaller
) : ViewModel() {

    // Lazy-init AppRepository (benötigt Context + PM)
    private val appRepository: AppRepository by lazy {
        AppRepository(context, packageManager)
    }

    // State
    private val _appManagerState = MutableStateFlow(AppManagerState())
    val appManagerState: StateFlow<AppManagerState> = _appManagerState.asStateFlow()

    private val _extractProgress = MutableStateFlow(0)
    val extractProgress: StateFlow<Int> = _extractProgress.asStateFlow()

    private val _installStatus = MutableStateFlow<InstallStatus>(InstallStatus.Idle)
    val installStatus: StateFlow<InstallStatus> = _installStatus.asStateFlow()

    private val _selectedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val selectedApps: StateFlow<List<InstalledApp>> = _selectedApps.asStateFlow()

    private val _extractedApks = MutableStateFlow<List<ExtractedApk>>(emptyList())
    val extractedApks: StateFlow<List<ExtractedApk>> = _extractedApks.asStateFlow()

    init {
        // Restore state auf Rotation
        restoreState()

        // Load initial apps
        loadInstalledApps(includeSystemApps = false)
    }

    /**
     * Lade installierte Apps
     * @param includeSystemApps true um System-Apps einzubeziehen
     */
    fun loadInstalledApps(includeSystemApps: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            _appManagerState.value = _appManagerState.value.copy(isLoading = true, error = null)

            try {
                appRepository.getInstalledApps(includeSystemApps).collect { apps ->
                    _appManagerState.value = _appManagerState.value.copy(
                        installedApps = apps,
                        filteredApps = apps,
                        isLoading = false,
                        showSystemApps = includeSystemApps
                    )
                }
            } catch (e: Exception) {
                _appManagerState.value = _appManagerState.value.copy(
                    error = e.message ?: "Fehler beim Laden der Apps",
                    isLoading = false
                )
            }
        }
    }

    /**
     * Suche Apps nach Query
     */
    fun searchApps(query: String) {
        val state = _appManagerState.value
        _appManagerState.value = state.copy(searchQuery = query)

        val filtered = if (query.isEmpty()) {
            state.installedApps
        } else {
            state.installedApps.filter {
                it.appName.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
            }
        }

        _appManagerState.value = state.copy(filteredApps = filtered)
    }

    /**
     * Wähle eine App aus
     */
    fun selectApp(app: InstalledApp) {
        _appManagerState.value = _appManagerState.value.copy(selectedApp = app)
    }

    /**
     * Toggle System-Apps Anzeige
     */
    fun toggleSystemApps() {
        val show = !_appManagerState.value.showSystemApps
        _appManagerState.value = _appManagerState.value.copy(showSystemApps = show)
        loadInstalledApps(show)
    }

    /**
     * Selektiere mehrere Apps zum Extrahieren
     */
    fun selectAppForExtraction(app: InstalledApp) {
        val current = _selectedApps.value.toMutableList()
        if (current.contains(app)) {
            current.remove(app)
        } else {
            current.add(app)
        }
        _selectedApps.value = current
    }

    /**
     * Extrahiere eine einzelne APK
     */
    fun extractApk(app: InstalledApp, targetDir: File) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _extractProgress.value = 25

                val extractedFile = appRepository.extractApk(
                    app = app,
                    targetDir = targetDir,
                    newFileName = "${app.packageName}.apk"
                )

                _extractProgress.value = 100

                val extractedApk = ExtractedApk(
                    originalApp = app,
                    extractedFile = extractedFile
                )

                val current = _extractedApks.value.toMutableList()
                current.add(extractedApk)
                _extractedApks.value = current

                // Reset progress nach 1s
                kotlinx.coroutines.delay(1000)
                _extractProgress.value = 0
            } catch (e: Exception) {
                _appManagerState.value = _appManagerState.value.copy(
                    error = "APK-Extraktion fehlgeschlagen: ${e.message}"
                )
                _extractProgress.value = 0
            }
        }
    }

    /**
     * Extrahiere mehrere APKs
     */
    fun extractMultipleApks(targetDir: File) {
        if (_selectedApps.value.isEmpty()) return

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val selected = _selectedApps.value
                _extractProgress.value = 0

                appRepository.extractMultipleApks(selected, targetDir).collect { extractedApk ->
                    val current = _extractedApks.value.toMutableList()
                    current.add(extractedApk)
                    _extractedApks.value = current

                    val progress = ((_extractedApks.value.size * 100) / selected.size).coerceAtMost(90)
                    _extractProgress.value = progress
                }

                _extractProgress.value = 100

                // Reset nach 1s
                kotlinx.coroutines.delay(1000)
                _extractProgress.value = 0
                _selectedApps.value = emptyList()
            } catch (e: Exception) {
                _appManagerState.value = _appManagerState.value.copy(
                    error = "Extraktion fehlgeschlagen: ${e.message}"
                )
                _extractProgress.value = 0
            }
        }
    }

    /**
     * Installiere eine APK im Hintergrund
     */
    fun installApk(apkFile: File, useRoot: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            backgroundInstaller.installApk(apkFile, useRoot).collect { status ->
                _installStatus.value = status
            }
        }
    }

    /**
     * Starte eine App
     */
    fun launchApp(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            backgroundInstaller.launchApp(packageName)
        }
    }

    /**
     * Cleane extrahierte APKs
     */
    fun cleanExtractedApks(targetDir: File) {
        viewModelScope.launch(Dispatchers.IO) {
            appRepository.cleanExtractedApks(targetDir)
            _extractedApks.value = emptyList()
        }
    }

    /**
     * Lese Permissions einer App
     */
    fun getAppPermissions(packageName: String): List<String> {
        var result: List<String> = emptyList()
        viewModelScope.launch(Dispatchers.IO) {
            result = appRepository.getAppPermissions(packageName)
        }
        return result
    }

    /**
     * Restore State auf Rotation
     */
    private fun restoreState() {
        try {
            val searchQuery = savedStateHandle.get<String>("searchQuery") ?: ""
            val showSystemApps = savedStateHandle.get<Boolean>("showSystemApps") ?: false

            if (searchQuery.isNotEmpty()) {
                searchApps(searchQuery)
            }

            if (showSystemApps) {
                toggleSystemApps()
            }
        } catch (e: Exception) {
            // Fehler ignorieren
        }
    }

    /**
     * Save State vor Rotation
     */
    override fun onCleared() {
        super.onCleared()
        savedStateHandle["searchQuery"] = _appManagerState.value.searchQuery
        savedStateHandle["showSystemApps"] = _appManagerState.value.showSystemApps
    }
}
