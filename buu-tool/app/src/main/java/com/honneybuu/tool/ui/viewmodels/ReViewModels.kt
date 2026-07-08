package com.honneybuu.tool.ui.viewmodels

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.honneybuu.tool.data.parsers.SmaliLexer
import com.honneybuu.tool.data.parsers.DexParser
import com.honneybuu.tool.data.parsers.ArscParser
import com.honneybuu.tool.data.parsers.AXmlParser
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
 * Smali Viewer ViewModel
 */
@HiltViewModel
class SmaliViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val context: Context
) : BaseViewModel(savedStateHandle) {

    private val _smaliCode = MutableStateFlow<String>("")
    val smaliCode: StateFlow<String> = _smaliCode.asStateFlow()

    private val _highlightedTokens = MutableStateFlow<Map<Int, String>>(emptyMap())
    val highlightedTokens: StateFlow<Map<Int, String>> = _highlightedTokens.asStateFlow()

    private val _lineNumbers = MutableStateFlow<List<Int>>(emptyList())
    val lineNumbers: StateFlow<List<Int>> = _lineNumbers.asStateFlow()

    fun loadSmaliFile(filePath: String) {
        viewModelScope.launch {
            try {
                val code = withContext(Dispatchers.IO) {
                    java.io.File(filePath).readText()
                }
                _smaliCode.value = code

                // Tokenize für Highlighting
                val tokens = SmaliLexer(code).tokenize()
                val highlighting = mutableMapOf<Int, String>()
                tokens.forEachIndexed { idx, token ->
                    highlighting[idx] = token.type.name
                }
                _highlightedTokens.value = highlighting

                // Line Numbers
                val lines = code.split("\n").indices.map { it + 1 }
                _lineNumbers.value = lines
            } catch (e: Exception) {
                sendEvent(AppEvent.ShowMessage("Fehler beim Laden: ${e.message}", isError = true))
            }
        }
    }

    fun searchInCode(query: String): Int {
        val code = _smaliCode.value
        return code.indexOf(query)
    }
}

/**
 * DEX Browser ViewModel
 */
@HiltViewModel
class DexViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val context: Context
) : BaseViewModel(savedStateHandle) {

    private val _classCount = MutableStateFlow(0)
    val classCount: StateFlow<Int> = _classCount.asStateFlow()

    private val _methodCount = MutableStateFlow(0)
    val methodCount: StateFlow<Int> = _methodCount.asStateFlow()

    private val _classes = MutableStateFlow<List<String>>(emptyList())
    val classes: StateFlow<List<String>> = _classes.asStateFlow()

    private val _parseState = MutableStateFlow<AppState<Unit>>(AppState.Idle())
    val parseState: StateFlow<AppState<Unit>> = _parseState.asStateFlow()

    fun parseDex(dexPath: String) {
        viewModelScope.launch {
            _parseState.value = AppState.Loading()
            try {
                val dexData = withContext(Dispatchers.IO) {
                    java.io.File(dexPath).readBytes()
                }
                
                val analysis = DexParser(dexData).parse()
                _classCount.value = analysis.classCount
                _methodCount.value = analysis.methodCount
                _classes.value = analysis.classes.map { it.className }

                _parseState.value = AppState.Success(Unit)
            } catch (e: Exception) {
                _parseState.value = AppState.Error(e)
                sendEvent(AppEvent.ShowMessage("DEX-Parse Fehler: ${e.message}", isError = true))
            }
        }
    }
}

/**
 * ARSC Editor ViewModel
 */
@HiltViewModel
class ArscViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val context: Context
) : BaseViewModel(savedStateHandle) {

    private val _resourceCount = MutableStateFlow(0)
    val resourceCount: StateFlow<Int> = _resourceCount.asStateFlow()

    private val _resources = MutableStateFlow<List<String>>(emptyList())
    val resources: StateFlow<List<String>> = _resources.asStateFlow()

    fun parseArsc(arscPath: String) {
        viewModelScope.launch {
            try {
                val arscData = withContext(Dispatchers.IO) {
                    java.io.File(arscPath).readBytes()
                }
                
                val analysis = ArscParser(arscData).parse()
                _resourceCount.value = analysis.resourceCount
                _resources.value = analysis.entries.map { "${it.name} = ${it.value}" }
            } catch (e: Exception) {
                sendEvent(AppEvent.ShowMessage("ARSC-Parse Fehler: ${e.message}", isError = true))
            }
        }
    }
}

/**
 * Manifest Editor ViewModel
 */
@HiltViewModel
class ManifestViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val context: Context
) : BaseViewModel(savedStateHandle) {

    private val _manifestXml = MutableStateFlow<String>("")
    val manifestXml: StateFlow<String> = _manifestXml.asStateFlow()

    private val _activities = MutableStateFlow<List<String>>(emptyList())
    val activities: StateFlow<List<String>> = _activities.asStateFlow()

    fun parseManifest(axmlPath: String) {
        viewModelScope.launch {
            try {
                val axmlData = withContext(Dispatchers.IO) {
                    java.io.File(axmlPath).readBytes()
                }
                
                val parser = AXmlParser(axmlData)
                val analysis = parser.parse()
                
                _manifestXml.value = parser.toXmlString()
                _activities.value = analysis.activities
            } catch (e: Exception) {
                sendEvent(AppEvent.ShowMessage("Manifest-Parse Fehler: ${e.message}", isError = true))
            }
        }
    }
}
