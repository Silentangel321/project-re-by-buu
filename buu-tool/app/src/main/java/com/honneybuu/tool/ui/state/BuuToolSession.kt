package com.honneybuu.tool.ui.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedFolder(
    val name: String,
    val uriString: String
)

data class SavedFile(
    val name: String,
    val uriString: String
)

data class JobEntry(
    val id: Int,
    val title: String,
    val details: String,
    val createdAt: String,
    val status: String,
    val progress: Float
)

data class ThemePreset(
    val name: String,
    val baseColorHex: String,
    val accentColorHex: String,
    val darkModeEnabled: Boolean
)

object BuuToolSession {
    var lastPickedFileName by mutableStateOf<String?>(null)
    var lastPickedFileUri by mutableStateOf<String?>(null)
    var lastPickedFolderName by mutableStateOf<String?>(null)
    var lastPickedFolderUri by mutableStateOf<String?>(null)
    var lastApkName by mutableStateOf<String?>(null)
    var lastApkPackage by mutableStateOf<String?>(null)
    var lastGeneratedNickname by mutableStateOf<String?>(null)
    var recentEvents by mutableStateOf(listOf<String>())
    var recentFiles by mutableStateOf(listOf<SavedFile>())
    var recentFolders by mutableStateOf(listOf<SavedFolder>())
    var favoriteFolders by mutableStateOf(listOf<SavedFolder>())
    var queuedJobs by mutableStateOf(listOf<JobEntry>())
    var completedJobs by mutableStateOf(listOf<JobEntry>())

    var showHiddenFiles by mutableStateOf(false)
    var compactExplorerMode by mutableStateOf(false)
    var rememberHistoryEnabled by mutableStateOf(true)
    var preferFastScroll by mutableStateOf(true)

    var useGerman by mutableStateOf(false)
    var darkModeEnabled by mutableStateOf(true)
    var baseColorHex by mutableStateOf("#7C3AED")
    var accentColorHex by mutableStateOf("#22C55E")
    var themePresets by mutableStateOf(listOf<ThemePreset>())

    private var nextJobId = 1

    fun addEvent(message: String) {
        val time = nowTime()
        recentEvents = (listOf("$time · $message") + recentEvents).take(18)
    }

    fun rememberFile(name: String, uriString: String) {
        lastPickedFileName = name
        lastPickedFileUri = uriString
        if (rememberHistoryEnabled) {
            recentFiles = (listOf(SavedFile(name, uriString)) + recentFiles)
                .distinctBy { it.uriString }
                .take(12)
        }
    }

    fun rememberFolder(name: String, uriString: String) {
        lastPickedFolderName = name
        lastPickedFolderUri = uriString
        if (rememberHistoryEnabled) {
            recentFolders = (listOf(SavedFolder(name, uriString)) + recentFolders)
                .distinctBy { it.uriString }
                .take(12)
        }
    }

    fun addFavoriteFolder(name: String, uriString: String) {
        favoriteFolders = (listOf(SavedFolder(name, uriString)) + favoriteFolders)
            .distinctBy { it.uriString }
            .take(16)
        addEvent(if (useGerman) "Favorit gespeichert: $name" else "Favorite saved: $name")
    }

    fun enqueueJob(title: String, details: String, progress: Float = 0.12f): Int {
        val entry = JobEntry(
            id = nextJobId++,
            title = title,
            details = details,
            createdAt = nowTime(),
            status = if (useGerman) "Wartend" else "Queued",
            progress = progress.coerceIn(0f, 1f)
        )
        queuedJobs = listOf(entry) + queuedJobs
        addEvent(if (useGerman) "Job erstellt: $title" else "Job created: $title")
        return entry.id
    }

    fun updateJobProgress(id: Int, progress: Float) {
        queuedJobs = queuedJobs.map { job ->
            if (job.id == id) job.copy(progress = progress.coerceIn(0f, 1f)) else job
        }
    }

    fun completeJob(id: Int) {
        val job = queuedJobs.firstOrNull { it.id == id } ?: return
        queuedJobs = queuedJobs.filterNot { it.id == id }
        completedJobs = (listOf(job.copy(status = if (useGerman) "Abgeschlossen" else "Completed", progress = 1f)) + completedJobs).take(24)
        addEvent(if (useGerman) "Job abgeschlossen: ${job.title}" else "Job finished: ${job.title}")
    }

    private fun nowTime(): String {
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }
}
