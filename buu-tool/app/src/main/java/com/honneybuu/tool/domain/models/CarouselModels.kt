package com.honneybuu.tool.domain.models

import java.io.File
import java.util.UUID

/**
 * Zustand einer einzelnen Dateimanager-Spalte (Pane)
 * Jede Pane verwaltet ihren eigenen Pfad, Dateiliste und Auswahlzustand
 * Kann ein normales Verzeichnis oder eine virtuelle APK sein
 */
data class FilePaneState(
    val id: String = UUID.randomUUID().toString(),
    val currentPath: File,
    val filesList: List<File> = emptyList(),
    val selectedFiles: Set<File> = emptySet(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isVirtualApk: Boolean = false, // True wenn dies eine gemountete APK ist
    val virtualApkFileSystem: VirtualApkFileSystem? = null // APK-Struktur wenn isVirtualApk
)

/**
 * Typ der Dateioperation im globalen Clipboard
 */
enum class ClipboardOperation {
    COPY, MOVE
}

/**
 * Globaler Zustand der Zwischenablage
 * Wird über alle Karten hinweg geteilt, damit Cross-Card-Operationen möglich sind
 */
data class ClipboardState(
    val sourceFiles: List<File> = emptyList(),
    val operation: ClipboardOperation? = null,
    val sourcePaneId: String? = null
)

/**
 * Der kombinierte Gesamt-State für das Karussell
 * Enthält die Liste aller aktiven Panes und den globalen Clipboard-State
 */
data class CarouselUiState(
    val panes: List<FilePaneState> = emptyList(),
    val clipboard: ClipboardState = ClipboardState()
)
