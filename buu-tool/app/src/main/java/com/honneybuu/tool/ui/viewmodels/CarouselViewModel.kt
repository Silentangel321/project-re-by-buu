package com.honneybuu.tool.ui.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.honneybuu.tool.domain.models.CarouselUiState
import com.honneybuu.tool.domain.models.ClipboardOperation
import com.honneybuu.tool.domain.models.ClipboardState
import com.honneybuu.tool.domain.models.FilePaneState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

/**
 * CarouselViewModel verwaltet die Multi-Pane-Dateimanager-UI
 * - Hält eine Liste von aktiven FilePanes
 * - Verwaltet den globalen Clipboard-State für Cross-Card-Operationen
 * - Stellt Thread-Sichere Dateioperationen über Dispatchers.IO bereit
 * - Integriert sich nahtlos mit dem bestehenden BaseViewModel-Pattern
 */
@HiltViewModel
class CarouselViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle
) : BaseViewModel(savedStateHandle) {

    private val _uiState = MutableStateFlow(CarouselUiState())
    val uiState: StateFlow<CarouselUiState> = _uiState.asStateFlow()

    init {
        // Initialisierung: zwei Standard-Panes starten (klassischer Dual-Pane Manager)
        val defaultRoot = File("/sdcard") // Oder App-spezifisches Root: getExternalFilesDir(null)
        _uiState.value = CarouselUiState(
            panes = listOf(
                FilePaneState(currentPath = defaultRoot),
                FilePaneState(currentPath = defaultRoot)
            )
        )
        refreshAllPanes()
    }

    // ============ PANE MANAGEMENT ============

    /**
     * Neue Karte über das Stern-Icon anhängen
     * Nutzt den Pfad der aktuell am weitesten rechts liegenden Karte als Startpunkt
     */
    fun addNewPane() {
        val currentPanes = _uiState.value.panes.toMutableList()
        val lastPath = currentPanes.lastOrNull()?.currentPath ?: File("/sdcard")

        currentPanes.add(FilePaneState(currentPath = lastPath))
        _uiState.value = _uiState.value.copy(panes = currentPanes)
        refreshPane(currentPanes.lastIndex)
    }

    /**
     * In ein Verzeichnis innerhalb einer Karte navigieren
     * Asynchrones Einlesen des Verzeichnisses via Dispatchers.IO
     */
    fun navigateToDirectory(paneId: String, newPath: File) {
        // Überprüfe, ob newPath ein echtes Verzeichnis ist
        if (!newPath.isDirectory) return

        val updatedPanes = _uiState.value.panes.map { pane ->
            if (pane.id == paneId) {
                pane.copy(currentPath = newPath, isLoading = true)
            } else pane
        }
        _uiState.value = _uiState.value.copy(panes = updatedPanes)

        // Asynchrones Einlesen des Verzeichnisses
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val files = newPath.listFiles()?.toList() ?: emptyList()
                _uiState.value = _uiState.value.copy(
                    panes = _uiState.value.panes.map { pane ->
                        if (pane.id == paneId) {
                            pane.copy(filesList = files, isLoading = false, errorMessage = null)
                        } else pane
                    }
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    panes = _uiState.value.panes.map { pane ->
                        if (pane.id == paneId) {
                            pane.copy(
                                isLoading = false,
                                errorMessage = "Fehler beim Laden: ${e.localizedMessage}"
                            )
                        } else pane
                    }
                )
            }
        }
    }

    // ============ CLIPBOARD MANAGEMENT ============

    /**
     * Aktion auslösen (Long Press / Klick): Dateien ins globale Clipboard packen
     * Ermöglicht Cross-Card-Operationen über Swiping hinweg
     */
    fun setClipboard(
        files: List<File>,
        operation: ClipboardOperation,
        sourcePaneId: String
    ) {
        _uiState.value = _uiState.value.copy(
            clipboard = ClipboardState(
                sourceFiles = files,
                operation = operation,
                sourcePaneId = sourcePaneId
            )
        )
    }

    /**
     * Clipboard leeren (wird nach erfolgreicher Paste aufgerufen)
     */
    fun clearClipboard() {
        _uiState.value = _uiState.value.copy(clipboard = ClipboardState())
    }

    /**
     * Aktion ausführen (Paste): Cross-Card Operation abwickeln
     * - COPY: Kopiert Dateien rekursiv in das Zielverzeichnis
     * - MOVE: Verschiebt Dateien; bei Partition-Grenzen wird Fallback (Copy + Delete) verwendet
     */
    fun pasteClipboard(targetPath: File) {
        val clipboard = _uiState.value.clipboard
        if (clipboard.sourceFiles.isEmpty() || clipboard.operation == null) return

        viewModelScope.launch(Dispatchers.IO) {
            try {
                clipboard.sourceFiles.forEach { file ->
                    val destination = File(targetPath, file.name)

                    when (clipboard.operation) {
                        ClipboardOperation.COPY -> {
                            if (file.isDirectory) {
                                file.copyRecursively(destination, overwrite = true)
                            } else {
                                file.copyTo(destination, overwrite = true)
                            }
                        }

                        ClipboardOperation.MOVE -> {
                            val success = file.renameTo(destination)
                            if (!success) {
                                // Fallback für Partitionsgrenzen
                                if (file.isDirectory) {
                                    file.copyRecursively(destination, overwrite = true)
                                } else {
                                    file.copyTo(destination, overwrite = true)
                                }
                                file.deleteRecursively()
                            }
                        }
                    }
                }

                // Clipboard leeren und Ansichten aktualisieren
                _uiState.value = _uiState.value.copy(clipboard = ClipboardState())
                refreshAllPanes()
            } catch (e: Exception) {
                emitError("Fehler beim Einfügen: ${e.localizedMessage ?: "Unbekannter Fehler"}")
            }
        }
    }

    // ============ PRIVATE HELPER METHODS ============

    private fun refreshAllPanes() {
        _uiState.value.panes.forEachIndexed { index, _ -> refreshPane(index) }
    }

    private fun refreshPane(index: Int) {
        if (index < 0 || index >= _uiState.value.panes.size) return

        val pane = _uiState.value.panes[index]
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val files = pane.currentPath.listFiles()?.toList() ?: emptyList()
                _uiState.value = _uiState.value.copy(
                    panes = _uiState.value.panes.mapIndexed { i, p ->
                        if (i == index) p.copy(filesList = files, isLoading = false) else p
                    }
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    panes = _uiState.value.panes.mapIndexed { i, p ->
                        if (i == index) {
                            p.copy(
                                isLoading = false,
                                errorMessage = "Fehler beim Aktualisieren: ${e.localizedMessage}"
                            )
                        } else p
                    }
                )
            }
        }
    }

    private fun emitError(message: String) {
        viewModelScope.launch {
            sendEvent(com.honneybuu.tool.domain.models.AppEvent.ShowMessage(message, isError = true))
        }
    }
}
