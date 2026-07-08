package com.honneybuu.tool.ui.viewmodels

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.honneybuu.tool.domain.models.AppEvent
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * BaseViewModel für alle Screen ViewModels
 * Stellt SavedStateHandle + Event-Channel zur Verfügung
 * Sorgt für Rotation-Safety via SavedStateHandle
 */
abstract class BaseViewModel(protected val savedStateHandle: SavedStateHandle) : ViewModel() {

    private val eventChannel = Channel<AppEvent>(Channel.BUFFERED)
    val events: Flow<AppEvent> = eventChannel.receiveAsFlow()

    protected suspend fun sendEvent(event: AppEvent) {
        eventChannel.send(event)
    }

    // Utility für SavedState mit Default-Wert
    protected fun <T> savedState(key: String, defaultValue: T): T {
        return savedStateHandle.get<T>(key) ?: defaultValue
    }

    protected fun <T> saveSavedState(key: String, value: T) {
        savedStateHandle[key] = value
    }
}
