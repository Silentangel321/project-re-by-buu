package com.honneybuu.tool.ui.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.honneybuu.tool.domain.models.VirtualApkFileSystem
import com.honneybuu.tool.domain.models.VirtualFileEditor
import com.honneybuu.tool.domain.models.VirtualPaneState
import com.honneybuu.tool.domain.models.VirtualApkPatchCommand
import com.honneybuu.tool.domain.models.AppEvent
import com.honneybuu.tool.domain.repositories.VirtualApkRepository
import com.honneybuu.tool.domain.repositories.VirtualApkRepackRepository
import com.honneybuu.tool.domain.repositories.VirtualApkPatchRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

/**
 * ViewModel für Virtual APK File System & In-Place Editing
 * Verwaltet:
 * - Montage/Demontage von APKs als virtuelle Dateisysteme
 * - Navigation durch virtuelle Verzeichnisse
 * - In-Memory File Editing (Smali, XML)
 * - Auto-Repack & Signing
 * - AEPatcher Integration
 */
@HiltViewModel
class VirtualApkViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val virtualApkRepo: VirtualApkRepository,
    private val repackRepo: VirtualApkRepackRepository,
    private val patchRepo: VirtualApkPatchRepository
) : BaseViewModel(savedStateHandle) {

    private val _paneState = MutableStateFlow(VirtualPaneState())
    val paneState: StateFlow<VirtualPaneState> = _paneState.asStateFlow()

    // ============ APK MOUNTING ============

    /**
     * Montiert eine APK als virtuelles Dateisystem
     * Wird aufgerufen, wenn User eine APK im Karussell öffnet
     */
    fun mountApk(apkFile: File) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _paneState.value = _paneState.value.copy(isLoading = true)

                val result = virtualApkRepo.mountApk(apkFile)
                result.onSuccess { apkFileSystem ->
                    _paneState.value = _paneState.value.copy(
                        apkFileSystem = apkFileSystem,
                        isLoading = false,
                        errorMessage = null
                    )
                    sendEvent(AppEvent.ShowMessage("APK geladen: ${apkFile.name}"))
                }.onFailure { exception ->
                    _paneState.value = _paneState.value.copy(
                        isLoading = false,
                        errorMessage = "Fehler beim Laden: ${exception.localizedMessage}"
                    )
                    sendEvent(AppEvent.ShowMessage(
                        "Fehler beim Laden der APK: ${exception.localizedMessage}",
                        isError = true
                    ))
                }
            } catch (e: Exception) {
                _paneState.value = _paneState.value.copy(
                    isLoading = false,
                    errorMessage = e.localizedMessage
                )
            }
        }
    }

    /**
     * Demountet die aktuelle APK und bereinigt temp Dateien
     */
    fun unmountApk() {
        viewModelScope.launch(Dispatchers.IO) {
            _paneState.value.apkFileSystem?.let { apkFileSystem ->
                virtualApkRepo.unmountApk(apkFileSystem)
                _paneState.value = VirtualPaneState()
                sendEvent(AppEvent.ShowMessage("APK entladen"))
            }
        }
    }

    // ============ DIRECTORY NAVIGATION ============

    /**
     * Navigiert in ein virtuelles Verzeichnis
     * Lädt die Einträge aus der APK-Struktur
     */
    fun navigateVirtualDirectory(path: String) {
        val apkFS = _paneState.value.apkFileSystem ?: return

        viewModelScope.launch(Dispatchers.IO) {
            try {
                _paneState.value = _paneState.value.copy(isLoading = true)

                val result = virtualApkRepo.listVirtualDirectory(apkFS, path)
                result.onSuccess { entries ->
                    _paneState.value = _paneState.value.copy(
                        currentVirtualPath = path,
                        isLoading = false,
                        errorMessage = null
                    )
                    // Hinweis: Die Entries würden in der UI-Komponente angezeigt werden
                }.onFailure { exception ->
                    _paneState.value = _paneState.value.copy(
                        isLoading = false,
                        errorMessage = "Fehler beim Laden: ${exception.localizedMessage}"
                    )
                }
            } catch (e: Exception) {
                _paneState.value = _paneState.value.copy(isLoading = false)
            }
        }
    }

    // ============ FILE EDITING ============

    /**
     * Öffnet eine Datei zur Bearbeitung
     * Lädt den kompletten Inhalt in den RAM
     */
    fun openVirtualFile(filePath: String) {
        val apkFS = _paneState.value.apkFileSystem ?: return

        viewModelScope.launch(Dispatchers.IO) {
            try {
                _paneState.value = _paneState.value.copy(isLoading = true)

                val result = virtualApkRepo.openVirtualFile(apkFS, filePath)
                result.onSuccess { fileEditor ->
                    _paneState.value = _paneState.value.copy(
                        openedFile = fileEditor,
                        isLoading = false,
                        errorMessage = null
                    )
                    sendEvent(AppEvent.ShowMessage("Datei geöffnet: $filePath"))
                }.onFailure { exception ->
                    _paneState.value = _paneState.value.copy(
                        isLoading = false,
                        errorMessage = "Fehler beim Öffnen: ${exception.localizedMessage}"
                    )
                }
            } catch (e: Exception) {
                _paneState.value = _paneState.value.copy(isLoading = false)
            }
        }
    }

    /**
     * Schließt die gerade editierte Datei
     */
    fun closeVirtualFile() {
        _paneState.value = _paneState.value.copy(openedFile = null)
    }

    /**
     * Speichert Änderungen an der editierten Datei
     * Markiert die APK als "dirty"
     */
    fun saveVirtualFile(updatedContent: String) {
        val openedFile = _paneState.value.openedFile ?: return
        val apkFS = _paneState.value.apkFileSystem ?: return

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val updatedEditor = openedFile.copy(
                    content = updatedContent,
                    isDirty = true
                )

                val result = virtualApkRepo.saveVirtualFile(apkFS, updatedEditor)
                result.onSuccess { newApkFileSystem ->
                    _paneState.value = _paneState.value.copy(
                        apkFileSystem = newApkFileSystem,
                        openedFile = updatedEditor.copy(isDirty = false)
                    )
                    sendEvent(AppEvent.ShowMessage("Datei gespeichert"))
                }.onFailure { exception ->
                    sendEvent(AppEvent.ShowMessage(
                        "Fehler beim Speichern: ${exception.localizedMessage}",
                        isError = true
                    ))
                }
            } catch (e: Exception) {
                sendEvent(AppEvent.ShowMessage("Fehler: ${e.localizedMessage}", isError = true))
            }
        }
    }

    // ============ AUTO-REPACK & SIGN ============

    /**
     * Repackt und signiert eine modifizierte APK
     * Wird aufgerufen wenn die Bearbeitung abgeschlossen ist
     */
    fun repackAndSignModifiedApk(outputFile: File) {
        val apkFS = _paneState.value.apkFileSystem ?: return

        if (!apkFS.isDirty) {
            sendEvent(AppEvent.ShowMessage("Keine Änderungen vorhanden"))
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                _paneState.value = _paneState.value.copy(isLoading = true)

                val result = repackRepo.repackAndSign(
                    apkFS,
                    outputFile,
                    autoGenerateKeystore = true
                )

                result.onSuccess { signedApk ->
                    _paneState.value = _paneState.value.copy(
                        isLoading = false,
                        errorMessage = null
                    )
                    sendEvent(AppEvent.ShowMessage(
                        "APK erfolgreich gepackt und signiert: ${signedApk.absolutePath}"
                    ))
                }.onFailure { exception ->
                    _paneState.value = _paneState.value.copy(
                        isLoading = false,
                        errorMessage = "Fehler beim Repack: ${exception.localizedMessage}"
                    )
                    sendEvent(AppEvent.ShowMessage(
                        "Fehler beim Repack: ${exception.localizedMessage}",
                        isError = true
                    ))
                }
            } catch (e: Exception) {
                _paneState.value = _paneState.value.copy(isLoading = false)
                sendEvent(AppEvent.ShowMessage("Fehler: ${e.localizedMessage}", isError = true))
            }
        }
    }

    // ============ AEPATCHER INTEGRATION ============

    /**
     * Appliziert einen einzelnen Patch auf die virtuelle APK
     */
    fun applyPatch(patch: VirtualApkPatchCommand) {
        val apkFS = _paneState.value.apkFileSystem ?: return

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val result = patchRepo.applyPatch(apkFS, patch)
                result.onSuccess { patchedApkFS ->
                    _paneState.value = _paneState.value.copy(
                        apkFileSystem = patchedApkFS
                    )
                    sendEvent(AppEvent.ShowMessage("Patch angewendet"))
                }.onFailure { exception ->
                    sendEvent(AppEvent.ShowMessage(
                        "Fehler beim Patchen: ${exception.localizedMessage}",
                        isError = true
                    ))
                }
            } catch (e: Exception) {
                sendEvent(AppEvent.ShowMessage("Fehler: ${e.localizedMessage}", isError = true))
            }
        }
    }

    /**
     * Appliziert mehrere Patches hintereinander
     */
    fun applyPatches(patches: List<VirtualApkPatchCommand>) {
        val apkFS = _paneState.value.apkFileSystem ?: return

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val result = patchRepo.applyPatches(apkFS, patches)
                result.onSuccess { patchedApkFS ->
                    _paneState.value = _paneState.value.copy(
                        apkFileSystem = patchedApkFS
                    )
                    sendEvent(AppEvent.ShowMessage("${patches.size} Patches angewendet"))
                }.onFailure { exception ->
                    sendEvent(AppEvent.ShowMessage(
                        "Fehler beim Patchen: ${exception.localizedMessage}",
                        isError = true
                    ))
                }
            } catch (e: Exception) {
                sendEvent(AppEvent.ShowMessage("Fehler: ${e.localizedMessage}", isError = true))
            }
        }
    }

    /**
     * Quick-Patch: Entfernt Standard-Sicherheitschecks
     * Root-Check, Anti-Debug, etc.
     */
    fun applyQuickSecurityBypass() {
        val apkFS = _paneState.value.apkFileSystem ?: return

        viewModelScope.launch(Dispatchers.IO) {
            try {
                _paneState.value = _paneState.value.copy(isLoading = true)

                val result = patchRepo.applyQuickSecurityBypass(apkFS)
                result.onSuccess { patchedApkFS ->
                    _paneState.value = _paneState.value.copy(
                        apkFileSystem = patchedApkFS,
                        isLoading = false
                    )
                    sendEvent(AppEvent.ShowMessage("Security Bypass erfolgreich angewendet"))
                }.onFailure { exception ->
                    _paneState.value = _paneState.value.copy(isLoading = false)
                    sendEvent(AppEvent.ShowMessage(
                        "Fehler: ${exception.localizedMessage}",
                        isError = true
                    ))
                }
            } catch (e: Exception) {
                _paneState.value = _paneState.value.copy(isLoading = false)
            }
        }
    }
}
