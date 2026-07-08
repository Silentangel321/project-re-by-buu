package com.honneybuu.tool.ui.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.honneybuu.tool.data.debug.LiveLogcatService
import com.honneybuu.tool.data.manager.LogcatEntry
import com.honneybuu.tool.data.manager.LogcatViewState
import com.honneybuu.tool.data.manager.LogcatConfig
import com.honneybuu.tool.data.manager.LogcatStatus
import com.honneybuu.tool.data.manager.LogcatStats
import com.honneybuu.tool.data.manager.LogLevel
import javax.inject.Inject

/**
 * ViewModel für Live-Logcat-Stream
 * Verwaltet: Logcat-Connection, Log-Streaming, Filtering
 * Nutzt SavedStateHandle für Rotation-Recovery
 */
@HiltViewModel
class LogcatViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val logcatService: LiveLogcatService
) : ViewModel() {

    // State
    private val _viewState = MutableStateFlow(LogcatViewState())
    val viewState: StateFlow<LogcatViewState> = _viewState.asStateFlow()

    private val _filteredEntries = MutableStateFlow<List<LogcatEntry>>(emptyList())
    val filteredEntries: StateFlow<List<LogcatEntry>> = _filteredEntries.asStateFlow()

    // Streaming Control
    private var streamingJob: Job? = null

    init {
        restoreState()
    }

    /**
     * Starte Logcat-Stream für eine App
     * @param packageName Package-Name zum Streamen
     * @param targetPid Optional: Filter nach spezifischer PID
     * @param clearBefore true um Logcat vorher zu clearen
     */
    fun startLogcatStream(
        packageName: String,
        targetPid: Int? = null,
        clearBefore: Boolean = false
    ) {
        // Stoppe bestehenden Stream
        stopLogcatStream()

        val config = LogcatConfig(
            packageName = packageName,
            targetPid = targetPid,
            clearBeforeStart = clearBefore
        )

        _viewState.value = _viewState.value.copy(
            config = config,
            status = LogcatStatus.Starting
        )

        streamingJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                _viewState.value = _viewState.value.copy(
                    status = LogcatStatus.Streaming()
                )

                logcatService.streamLogs(
                    packageName = packageName,
                    targetPid = targetPid,
                    clearBefore = clearBefore
                ).collect { entry ->
                    addLogEntry(entry, packageName)
                }
            } catch (e: Exception) {
                _viewState.value = _viewState.value.copy(
                    status = LogcatStatus.Error(e.message ?: "Unbekannter Fehler")
                )
            }
        }
    }

    /**
     * Stoppe Logcat-Stream
     */
    fun stopLogcatStream() {
        streamingJob?.cancel()
        streamingJob = null

        _viewState.value = _viewState.value.copy(
            status = LogcatStatus.Idle
        )
    }

    /**
     * Pausiere Logcat-Stream (ohne zu beenden)
     */
    fun pauseLogcatStream() {
        streamingJob?.cancel()
        streamingJob = null

        val currentState = _viewState.value
        _viewState.value = currentState.copy(
            status = LogcatStatus.Paused(
                lineCount = currentState.entries.size
            ),
            paused = true
        )
    }

    /**
     * Fortsetzen des pausiert Streams
     */
    fun resumeLogcatStream() {
        val config = _viewState.value.config
        if (config != null) {
            startLogcatStream(
                packageName = config.packageName,
                targetPid = config.targetPid
            )
        }
    }

    /**
     * Füge einen Log-Eintrag hinzu und update Stats
     */
    private fun addLogEntry(entry: LogcatEntry, packageName: String) {
        val currentState = _viewState.value

        // Begrenze auf maximal BufferSize (neueste behalten)
        val entries = (currentState.entries + entry).takeLast(currentState.config?.bufferSize ?: 1000)

        // Update Stats
        val stats = currentState.stats.copy(
            totalLines = entries.size,
            errorCount = entries.count { it.level == LogLevel.ERROR },
            warningCount = entries.count { it.level == LogLevel.WARNING },
            infoCount = entries.count { it.level == LogLevel.INFO },
            debugCount = entries.count { it.level == LogLevel.DEBUG }
        )

        _viewState.value = currentState.copy(
            entries = entries,
            stats = stats,
            status = LogcatStatus.Streaming(
                lineCount = entries.size
            )
        )

        // Update gefilterte Einträge
        applyFilters()
    }

    /**
     * Filtere Logs nach Level
     */
    fun filterByLevel(level: LogLevel) {
        // Diese würde UI-seitig durch einen Filter-State gelöst
        applyFilters()
    }

    /**
     * Filtere Logs nach Tag (z.B. "ActivityManager")
     */
    fun filterByTag(tag: String) {
        applyFilters()
    }

    /**
     * Wende aktuelle Filter an
     */
    private fun applyFilters() {
        val entries = _viewState.value.entries

        // Hier könnte man komplexere Filter-Logik implementieren
        // Für jetzt: zeige alle
        _filteredEntries.value = entries
    }

    /**
     * Cleane alle Logs und reset Stats
     */
    fun clearLogs() {
        _viewState.value = _viewState.value.copy(
            entries = emptyList(),
            stats = LogcatStats(),
            status = LogcatStatus.Idle
        )

        _filteredEntries.value = emptyList()

        viewModelScope.launch(Dispatchers.IO) {
            logcatService.clearLogcat()
        }
    }

    /**
     * Exportiere Logs zu Datei
     */
    fun exportLogs(fileName: String): String? {
        var result: String? = null

        viewModelScope.launch(Dispatchers.IO) {
            result = logcatService.exportLogs(
                fileName = fileName,
                packageName = _viewState.value.config?.packageName
            )
        }

        return result
    }

    /**
     * Toggle Auto-Scroll
     */
    fun toggleAutoScroll() {
        _viewState.value = _viewState.value.copy(
            autoScroll = !_viewState.value.autoScroll
        )
    }

    /**
     * Restore State auf Rotation
     */
    private fun restoreState() {
        try {
            val packageName = savedStateHandle.get<String>("packageName")
            val targetPid = savedStateHandle.get<Int>("targetPid")
            val autoScroll = savedStateHandle.get<Boolean>("autoScroll") ?: true

            _viewState.value = _viewState.value.copy(
                autoScroll = autoScroll
            )

            // Auto-Start Stream wenn Package-Name gespeichert
            if (packageName != null) {
                startLogcatStream(packageName, targetPid)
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
        stopLogcatStream()

        savedStateHandle["packageName"] = _viewState.value.config?.packageName
        savedStateHandle["targetPid"] = _viewState.value.config?.targetPid
        savedStateHandle["autoScroll"] = _viewState.value.autoScroll
    }
}
