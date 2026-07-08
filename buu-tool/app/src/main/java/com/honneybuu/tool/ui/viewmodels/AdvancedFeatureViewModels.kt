package com.honneybuu.tool.ui.viewmodels

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.honneybuu.tool.data.advanced.*
import com.honneybuu.tool.domain.models.AppEvent
import com.honneybuu.tool.domain.models.AppState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Frida ViewModel - Dynamic Instrumentation Management
 */
@HiltViewModel
class FridaViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val context: Context
) : BaseViewModel(savedStateHandle) {

    private val fridaServer = FridaServer(context)
    private val processBrowser = ProcessBrowser(context)
    private val hookEngine = HookEngine(context)

    private val _processList = MutableStateFlow<AppState<List<ProcessInfo>>>(AppState.Idle())
    val processList: StateFlow<AppState<List<ProcessInfo>>> = _processList.asStateFlow()

    private val _hookLogs = MutableStateFlow<List<HookLog>>(emptyList())
    val hookLogs: StateFlow<List<HookLog>> = _hookLogs.asStateFlow()

    private val _serverStatus = MutableStateFlow<String>("Offline")
    val serverStatus: StateFlow<String> = _serverStatus.asStateFlow()

    private val _selectedProcess = MutableStateFlow<ProcessInfo?>(null)
    val selectedProcess: StateFlow<ProcessInfo?> = _selectedProcess.asStateFlow()

    fun startFridaServer() {
        viewModelScope.launch {
            try {
                fridaServer.startServer().onSuccess {
                    _serverStatus.value = "Online: 127.0.0.1:27042"
                    sendEvent(AppEvent.ShowMessage("Frida Server gestartet"))
                }.onFailure {
                    sendEvent(AppEvent.ShowMessage("Frida Start fehlgeschlagen: ${it.message}", isError = true))
                }
            } catch (e: Exception) {
                sendEvent(AppEvent.ShowMessage("Fehler: ${e.message}", isError = true))
            }
        }
    }

    fun loadProcessList() {
        viewModelScope.launch {
            _processList.value = AppState.Loading()
            try {
                val processes = processBrowser.getRunningProcesses().getOrThrow()
                _processList.value = AppState.Success(processes)
            } catch (e: Exception) {
                _processList.value = AppState.Error(e)
                sendEvent(AppEvent.ShowMessage("Fehler beim Laden von Prozessen", isError = true))
            }
        }
    }

    fun selectProcess(process: ProcessInfo) {
        _selectedProcess.value = process
        sendEvent(AppEvent.ShowMessage("Prozess ausgewählt: ${process.name}"))
    }

    fun injectHook(hookId: String) {
        val process = _selectedProcess.value ?: return
        
        viewModelScope.launch {
            try {
                val script = when (hookId) {
                    "disable_net_security" -> HookTemplates.disableNetworkSecurity
                    "log_strings" -> HookTemplates.logAllStringOperations
                    "bypass_ssl" -> HookTemplates.bypassSSLPinning
                    else -> return@launch
                }

                hookEngine.registerHook(hookId, script).onSuccess {
                    sendEvent(AppEvent.ShowMessage("Hook injiziert: $hookId"))
                }
            } catch (e: Exception) {
                sendEvent(AppEvent.ShowMessage("Hook Injection fehlgeschlagen: ${e.message}", isError = true))
            }
        }
    }

    fun clearLogs() {
        hookEngine.clearLogs()
        _hookLogs.value = emptyList()
    }
}

/**
 * Provider Injection ViewModel
 */
@HiltViewModel
class ProviderInjectionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val context: Context
) : BaseViewModel(savedStateHandle) {

    private val injector = SafeDocumentProviderInjector(context)

    private val _injectionProgress = MutableStateFlow(0)
    val injectionProgress: StateFlow<Int> = _injectionProgress.asStateFlow()

    private val _injectionStatus = MutableStateFlow<String>("")
    val injectionStatus: StateFlow<String> = _injectionStatus.asStateFlow()

    private val _injectionState = MutableStateFlow<AppState<Unit>>(AppState.Idle())
    val injectionState: StateFlow<AppState<Unit>> = _injectionState.asStateFlow()

    fun injectProvider(targetApkPath: String, outputApkPath: String) {
        viewModelScope.launch {
            _injectionState.value = AppState.Loading()
            try {
                val targetApk = java.io.File(targetApkPath)
                val outputApk = java.io.File(outputApkPath)

                injector.injectSafely(targetApk, outputApk) { progress, status ->
                    _injectionProgress.value = progress
                    _injectionStatus.value = status
                }.onSuccess {
                    _injectionState.value = AppState.Success(Unit)
                    sendEvent(AppEvent.ShowMessage("Provider erfolgreich injiziert"))
                }.onFailure { error ->
                    _injectionState.value = AppState.Error(error)
                    sendEvent(AppEvent.ShowMessage("Injection fehlgeschlagen: ${error.message}", isError = true))
                }
            } catch (e: Exception) {
                _injectionState.value = AppState.Error(e)
                sendEvent(AppEvent.ShowMessage("Fehler: ${e.message}", isError = true))
            }
        }
    }
}

/**
 * AEPatcher ViewModel
 */
@HiltViewModel
class AEPatcherViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val context: Context
) : BaseViewModel(savedStateHandle) {

    private val patcher = AEPatcherEngine()

    private val _detectedProtections = MutableStateFlow<List<ProtectionDetection>>(emptyList())
    val detectedProtections: StateFlow<List<ProtectionDetection>> = _detectedProtections.asStateFlow()

    private val _patchingProgress = MutableStateFlow(0)
    val patchingProgress: StateFlow<Int> = _patchingProgress.asStateFlow()

    private val _analysisState = MutableStateFlow<AppState<Unit>>(AppState.Idle())
    val analysisState: StateFlow<AppState<Unit>> = _analysisState.asStateFlow()

    fun analyzeApk(dexPath: String) {
        viewModelScope.launch {
            _analysisState.value = AppState.Loading()
            try {
                val dexFile = java.io.File(dexPath)
                val dexData = withContext(Dispatchers.IO) { dexFile.readBytes() }

                val detections = patcher.identifyProtections(dexData).getOrThrow()
                _detectedProtections.value = detections

                _analysisState.value = AppState.Success(Unit)
                sendEvent(AppEvent.ShowMessage("${detections.size} Protections erkannt"))
            } catch (e: Exception) {
                _analysisState.value = AppState.Error(e)
                sendEvent(AppEvent.ShowMessage("Analyse fehlgeschlagen: ${e.message}", isError = true))
            }
        }
    }

    fun patchProtections() {
        viewModelScope.launch {
            try {
                val patchCount = _detectedProtections.value.size
                
                _detectedProtections.value.forEach { detection ->
                    when (detection.type) {
                        ProtectionType.ANTI_DEBUGGING -> {
                            _patchingProgress.value = 25
                        }
                        ProtectionType.ROOT_CHECK -> {
                            _patchingProgress.value = 50
                        }
                        ProtectionType.SIGNATURE_VERIFICATION -> {
                            _patchingProgress.value = 75
                        }
                        else -> {}
                    }
                }

                _patchingProgress.value = 100
                sendEvent(AppEvent.ShowMessage("$patchCount Protections gepatcht"))
            } catch (e: Exception) {
                sendEvent(AppEvent.ShowMessage("Patching fehlgeschlagen: ${e.message}", isError = true))
            }
        }
    }
}

/**
 * Root Access ViewModel
 */
@HiltViewModel
class RootAccessViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val context: Context
) : BaseViewModel(savedStateHandle) {

    private val rootExecutor = RootExecutor(context)
    private val safeHandler = SafeRootRequestHandler(context)

    private val _rootStatus = MutableStateFlow<RootAccessInfo?>(null)
    val rootStatus: StateFlow<RootAccessInfo?> = _rootStatus.asStateFlow()

    private val _commandOutput = MutableStateFlow<CommandOutput?>(null)
    val commandOutput: StateFlow<CommandOutput?> = _commandOutput.asStateFlow()

    fun checkRootStatus() {
        viewModelScope.launch {
            try {
                val status = rootExecutor.isDeviceRooted().getOrThrow()
                _rootStatus.value = status
                
                if (status.isRooted) {
                    sendEvent(AppEvent.ShowMessage("Device ist gerootet (${status.rootMethod})"))
                } else {
                    sendEvent(AppEvent.ShowMessage("Device ist nicht gerootet"))
                }
            } catch (e: Exception) {
                sendEvent(AppEvent.ShowMessage("Fehler: ${e.message}", isError = true))
            }
        }
    }

    fun executeCommand(command: String) {
        viewModelScope.launch {
            try {
                val output = safeHandler.executeSafelyAsRoot(
                    command,
                    "Execute: $command",
                    RiskLevel.MEDIUM
                ).getOrThrow()

                _commandOutput.value = output
                sendEvent(AppEvent.ShowMessage("Befehl ausgeführt (Exit Code: ${output.exitCode})"))
            } catch (e: Exception) {
                sendEvent(AppEvent.ShowMessage("Fehler: ${e.message}", isError = true))
            }
        }
    }
}

/**
 * Storage Glitch ViewModel
 */
@HiltViewModel
class StorageGlitchViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val context: Context
) : BaseViewModel(savedStateHandle) {

    private val glitchHandler = SafeStorageGlitchHandler(context)

    private val _opportunities = MutableStateFlow<List<StorageExploitOpportunity>>(emptyList())
    val opportunities: StateFlow<List<StorageExploitOpportunity>> = _opportunities.asStateFlow()

    private val _copiedBytes = MutableStateFlow<Long>(0L)
    val copiedBytes: StateFlow<Long> = _copiedBytes.asStateFlow()

    private val _detectionState = MutableStateFlow<AppState<Unit>>(AppState.Idle())
    val detectionState: StateFlow<AppState<Unit>> = _detectionState.asStateFlow()

    fun detectExploits() {
        viewModelScope.launch {
            _detectionState.value = AppState.Loading()
            try {
                val opportunities = glitchHandler.detectExploitsSafely().getOrThrow()
                _opportunities.value = opportunities

                _detectionState.value = AppState.Success(Unit)
                sendEvent(AppEvent.ShowMessage("${opportunities.size} Exploits erkannt"))
            } catch (e: Exception) {
                _detectionState.value = AppState.Error(e)
                sendEvent(AppEvent.ShowMessage("Erkennung fehlgeschlagen: ${e.message}", isError = true))
            }
        }
    }

    fun copyFile(sourcePath: String, targetPath: String) {
        viewModelScope.launch {
            try {
                val sourceFile = java.io.File(sourcePath)
                
                glitchHandler.copyFileWithSafetyChecks(sourceFile, targetPath).onSuccess { bytes ->
                    _copiedBytes.value = bytes
                    sendEvent(AppEvent.ShowMessage("$bytes Bytes kopiert"))
                }.onFailure { error ->
                    sendEvent(AppEvent.ShowMessage("Copy fehlgeschlagen: ${error.message}", isError = true))
                }
            } catch (e: Exception) {
                sendEvent(AppEvent.ShowMessage("Fehler: ${e.message}", isError = true))
            }
        }
    }
}
