package com.honneybuu.tool.ui.viewmodels

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.honneybuu.tool.domain.models.AppState
import com.honneybuu.tool.ui.utils.ApkAnalysis
import com.honneybuu.tool.ui.utils.analyzeApk
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * ViewModel für APK Inspector Screen
 * Managed APK-Analyse mit stabilem State bei Rotation
 */
@HiltViewModel
class ApkInspectorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val context: Context
) : BaseViewModel(savedStateHandle) {

    private val _analysisState = MutableStateFlow<AppState<ApkAnalysis>>(AppState.Idle())
    val analysisState: StateFlow<AppState<ApkAnalysis>> = _analysisState.asStateFlow()

    private val _selectedApkUri = MutableStateFlow<String?>(null)
    val selectedApkUri: StateFlow<String?> = _selectedApkUri.asStateFlow()

    fun analyzeApkFromUri(uriString: String) {
        _selectedApkUri.value = uriString
        viewModelScope.launch {
            _analysisState.value = AppState.Loading()
            try {
                val analysis = withContext(Dispatchers.Default) {
                    analyzeApk(context, uriString)
                }
                _analysisState.value = AppState.Success(analysis)
            } catch (e: Exception) {
                _analysisState.value = AppState.Error(e)
                sendEvent(
                    com.honneybuu.tool.domain.models.AppEvent.ShowMessage(
                        "APK-Analyse fehlgeschlagen: ${e.message}",
                        isError = true
                    )
                )
            }
        }
    }

    fun resetAnalysis() {
        _analysisState.value = AppState.Idle()
        _selectedApkUri.value = null
    }
}
