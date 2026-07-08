package com.honneybuu.tool.domain.models

/**
 * Sealed class für UI-State Management in ViewModels
 * Ermöglicht type-safe state handling mit Coroutines
 */
sealed class AppState<T> {
    class Idle<T> : AppState<T>()
    class Loading<T> : AppState<T>()
    data class Success<T>(val data: T) : AppState<T>()
    data class Error<T>(val exception: Exception, val message: String = exception.message ?: "Unknown error") : AppState<T>()
}

/**
 * UI Event sealed class für einmalige Events (Toasts, Navigations, etc.)
 */
sealed class AppEvent {
    data class ShowMessage(val message: String, val isError: Boolean = false) : AppEvent()
    data class NavigateTo(val route: String, val args: Map<String, Any>? = null) : AppEvent()
    object GoBack : AppEvent()
}
