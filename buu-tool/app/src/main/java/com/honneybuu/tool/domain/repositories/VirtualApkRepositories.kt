package com.honneybuu.tool.domain.repositories

import com.honneybuu.tool.domain.models.VirtualApkFileSystem
import com.honneybuu.tool.domain.models.VirtualFile
import com.honneybuu.tool.domain.models.VirtualFileEditor
import com.honneybuu.tool.domain.models.VirtualApkPatchCommand
import java.io.File

/**
 * Repository Interface für Virtual APK File System Operations
 * Definiert Kontrakte für In-Memory APK-Navigation und Bearbeitung
 */
interface VirtualApkRepository {
    
    /**
     * Montiert eine APK als virtuelles Dateisystem
     * Liest die Struktur, indexiert aber nicht alle Dateien gleich
     */
    suspend fun mountApk(apkFile: File): Result<VirtualApkFileSystem>
    
    /**
     * Listet die Dateien in einem virtuellen Verzeichnis auf
     */
    suspend fun listVirtualDirectory(
        apkFileSystem: VirtualApkFileSystem,
        path: String
    ): Result<List<VirtualFile>>
    
    /**
     * Öffnet eine Datei zur Bearbeitung
     * Lädt den kompletten Inhalt in den RAM
     */
    suspend fun openVirtualFile(
        apkFileSystem: VirtualApkFileSystem,
        filePath: String
    ): Result<VirtualFileEditor>
    
    /**
     * Speichert Änderungen an einer Datei (im RAM/Temp)
     * Markiert die APK als "dirty"
     */
    suspend fun saveVirtualFile(
        apkFileSystem: VirtualApkFileSystem,
        fileEditor: VirtualFileEditor
    ): Result<VirtualApkFileSystem>
    
    /**
     * Extrahiert eine einzelne Datei aus der APK
     */
    suspend fun extractVirtualFile(
        apkFileSystem: VirtualApkFileSystem,
        filePath: String,
        outputFile: File
    ): Result<File>
    
    /**
     * Demountet die APK und bereinigt Temp-Dateien
     */
    suspend fun unmountApk(apkFileSystem: VirtualApkFileSystem): Result<Unit>
}

/**
 * Repository Interface für Auto-Repack & Signing Pipeline
 */
interface VirtualApkRepackRepository {
    
    /**
     * Repackt eine modifizierte APK
     * Schreibt alle in-memory Änderungen zurück in eine neue APK
     */
    suspend fun repackModifiedApk(
        apkFileSystem: VirtualApkFileSystem,
        outputFile: File,
        compressionLevel: Int = 6
    ): Result<File>
    
    /**
     * Signiert eine APK mit auto-generiertem oder provided Keystore
     */
    suspend fun signApk(
        apkFile: File,
        outputFile: File,
        keystoreFile: File? = null,
        keystorePassword: String? = null,
        keyAlias: String? = null,
        keyPassword: String? = null,
        signatureVersion: Int = 2
    ): Result<File>
    
    /**
     * One-Shot: Repack + Sign für eine modifizierte APK
     */
    suspend fun repackAndSign(
        apkFileSystem: VirtualApkFileSystem,
        outputFile: File,
        autoGenerateKeystore: Boolean = true
    ): Result<File>
}

/**
 * Repository Interface für AEPatcher Integration
 */
interface VirtualApkPatchRepository {
    
    /**
     * Appliziert einen Patch auf das virtuelle Dateisystem
     * Modifiziert die entsprechenden DEX/XML Dateien im RAM
     */
    suspend fun applyPatch(
        apkFileSystem: VirtualApkFileSystem,
        patch: VirtualApkPatchCommand
    ): Result<VirtualApkFileSystem>
    
    /**
     * Appliziert mehrere Patches hintereinander
     */
    suspend fun applyPatches(
        apkFileSystem: VirtualApkFileSystem,
        patches: List<VirtualApkPatchCommand>
    ): Result<VirtualApkFileSystem>
    
    /**
     * Standardpatch: Entfernt Standard-Sicherheitschecks (Root-Check, Anti-Debug)
     */
    suspend fun applyQuickSecurityBypass(
        apkFileSystem: VirtualApkFileSystem
    ): Result<VirtualApkFileSystem>
}
