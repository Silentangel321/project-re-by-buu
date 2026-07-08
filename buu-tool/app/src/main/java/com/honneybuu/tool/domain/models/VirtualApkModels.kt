package com.honneybuu.tool.domain.models

import java.io.File
import java.util.UUID

/**
 * Virtual APK File System - Modelle für die In-Memory-Montage von APKs
 * Erlaubt die Ansicht und Bearbeitung von APK-Inhalten ohne vollständiges Entpacken
 */

/**
 * Repräsentiert eine virtuelle Datei oder ein Verzeichnis innerhalb einer APK
 * Kann auf einer tatsächlichen Datei basieren oder aus dem ZIP-Stream gelesen werden
 */
data class VirtualFile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val path: String, // Pfad innerhalb der APK (z.B. "classes.dex", "assets/strings.xml")
    val isDirectory: Boolean,
    val size: Long = 0,
    val lastModified: Long = System.currentTimeMillis(),
    val mimeType: String = if (isDirectory) "application/x-directory" else "application/octet-stream",
    val isDirty: Boolean = false // Markiert modifizierte Dateien
) {
    fun getExtension(): String = name.substringAfterLast(".", "")
}

/**
 * Repräsentiert eine geöffnete APK als virtuales Dateisystem
 * Wird temporär in RAM/Cache gehalten, nicht auf SD-Karte entpackt
 */
data class VirtualApkFileSystem(
    val id: String = UUID.randomUUID().toString(),
    val apkFile: File,
    val apkName: String = apkFile.name,
    val rootPath: String = "/", // Root des virtuellen Dateisystems
    val entries: List<VirtualFile> = emptyList(),
    val isDirty: Boolean = false, // Wurde etwas inside der APK verändert?
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val cacheDirectory: File? = null, // Temp-Ordner für modifizierte Dateien
    val zipEntryCache: Map<String, ByteArray> = emptyMap() // In-Memory Cache für ZIP-Entries
)

/**
 * Editierbare Datei aus einer virtuellen APK mit Inhalt im Speicher
 */
data class VirtualFileEditor(
    val virtualFile: VirtualFile,
    val content: String,
    val encoding: String = "UTF-8",
    val isDirty: Boolean = false, // Hat der User etwas geändert?
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val canEdit: Boolean = virtualFile.name.endsWith(".smali") ||
                           virtualFile.name.endsWith(".xml") ||
                           virtualFile.name.endsWith(".txt") ||
                           virtualFile.name.endsWith(".json"),
    val syntax: String = when {
        virtualFile.name.endsWith(".smali") -> "smali"
        virtualFile.name.endsWith(".xml") -> "xml"
        virtualFile.name.endsWith(".json") -> "json"
        else -> "text"
    }
)

/**
 * Repräsentiert eine editierbare Pane mit virtueller APK
 * Erweitert FilePaneState für Virtual-APK-spezifische Features
 */
data class VirtualPaneState(
    val paneId: String = UUID.randomUUID().toString(),
    val apkFileSystem: VirtualApkFileSystem? = null,
    val currentVirtualPath: String = "/", // Aktueller "Ordner" in der APK
    val openedFile: VirtualFileEditor? = null, // Aktuell editierte Datei
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

/**
 * Repack-Konfiguration für eine modifizierte APK
 * Speichert Auto-Resign-Details
 */
data class VirtualApkRepackConfig(
    val sourceApk: File,
    val outputApk: File,
    val keystore: File? = null,
    val keystorePassword: String? = null,
    val keyAlias: String? = null,
    val keyPassword: String? = null,
    val signatureVersion: Int = 2, // V1, V2, V3, V4
    val autoSign: Boolean = true,
    val deleteSource: Boolean = false,
    val compressionLevel: Int = 6
)

/**
 * Patch-Kommando für AEPatcher Integration
 * Erlaubt direkte Patching-Operationen auf der virtuellen APK
 */
sealed class VirtualApkPatchCommand {
    data class RemoveFunctionality(
        val className: String,
        val methodName: String,
        val descriptor: String,
        val replacementCode: String? = null
    ) : VirtualApkPatchCommand()

    data class InjectCode(
        val targetClass: String,
        val targetMethod: String,
        val injectionPoint: String, // "start", "end", "before-return"
        val smaliCode: List<String>
    ) : VirtualApkPatchCommand()

    data class ReplaceManifestAttribute(
        val elementPath: String, // Xpath-ähnlich
        val attributeName: String,
        val newValue: String
    ) : VirtualApkPatchCommand()
}

/**
 * Status einer Virtual-APK-Modifikation
 */
enum class VirtualApkModificationStatus {
    CLEAN,           // Unverändert
    DIRTY_MEMORY,    // In-Memory Änderungen (nicht gespeichert)
    DIRTY_DISK,      // Modifiziert und auf Disk
    REPACK_PENDING,  // Wartet auf Repack
    REPACKING,       // Wird gerade neu gepackt
    SIGNING_PENDING, // Wartet auf Signierung
    SIGNING,         // Wird gerade signiert
    READY            // Fertig
}
