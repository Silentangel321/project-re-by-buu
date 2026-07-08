package com.honneybuu.tool.data.parsers

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/**
 * Virtual APK File System Parser
 * Liest eine APK/JAR/APKS in-memory, ohne sie komplett zu entpacken
 * Erlaubt Navigation durch die Struktur und Zugriff auf einzelne Dateien
 */
class VirtualApkParser(private val apkFile: File) {

    private val zipFile: ZipFile = ZipFile(apkFile)
    private val entries: MutableMap<String, ZipEntry> = mutableMapOf()

    init {
        // Indexiere alle ZIP-Einträge beim Erstellen
        zipFile.entries().asSequence().forEach { entry ->
            entries[entry.name] = entry
        }
    }

    /**
     * Listet alle Einträge in einem virtuellen "Verzeichnis" auf
     * z.B. listDirectory("smali/") gibt alle Smali-Klassen zurück
     */
    fun listDirectory(path: String): List<String> {
        val normalized = if (path.endsWith("/")) path else "$path/"
        return entries.keys
            .filter { it.startsWith(normalized) && it != normalized }
            .map { it.removePrefix(normalized).takeWhile { c -> c != '/' } }
            .distinct()
    }

    /**
     * Liest den kompletten Inhalt einer Datei aus dem ZIP
     * Hält den Content im RAM für Editing
     */
    fun readFileContent(path: String): ByteArray? {
        val entry = entries[path] ?: return null
        return zipFile.getInputStream(entry).use { it.readBytes() }
    }

    /**
     * Liest Datei-Inhalt als String (für Text-Dateien)
     */
    fun readFileAsString(path: String, encoding: String = "UTF-8"): String? {
        return readFileContent(path)?.toString(Charsets.UTF_8)
    }

    /**
     * Holt die Größe einer Datei
     */
    fun getFileSize(path: String): Long {
        return entries[path]?.size ?: 0L
    }

    /**
     * Prüft, ob ein Pfad existiert
     */
    fun fileExists(path: String): Boolean {
        return entries.containsKey(path)
    }

    /**
     * Prüft, ob ein Pfad ein Verzeichnis ist
     */
    fun isDirectory(path: String): Boolean {
        val normalized = if (path.endsWith("/")) path else "$path/"
        return entries.keys.any { it.startsWith(normalized) && it != normalized }
    }

    /**
     * Gibt alle unmittelbaren Einträge im Verzeichnis zurück (nicht rekursiv)
     */
    fun getDirectoryEntries(path: String): List<String> {
        val normalized = if (path.endsWith("/")) path else "$path/"
        return entries.keys
            .filter { it.startsWith(normalized) && it != normalized }
            .map { it.removePrefix(normalized) }
            .filter { it.contains("/") == false || it.endsWith("/") }
            .distinct()
    }

    /**
     * Schließt die ZIP-Datei
     */
    fun close() {
        zipFile.close()
    }

    /**
     * Gibt die Struktur einer APK als hierarchische Tree aus
     * Für die Anzeige im Dateimanager
     */
    fun getApkStructure(): Map<String, Any> {
        val tree = mutableMapOf<String, Any>()

        entries.keys.forEach { path ->
            val parts = path.split("/").filter { it.isNotEmpty() }
            var current = tree

            parts.forEachIndexed { index, part ->
                if (index == parts.lastIndex) {
                    // Letzer Teil = Datei
                    current[part] = mapOf(
                        "type" to "file",
                        "size" to (entries[path]?.size ?: 0),
                        "path" to path
                    )
                } else {
                    // Zwischen-Verzeichnis
                    @Suppress("UNCHECKED_CAST")
                    current = (current.getOrPut(part) {
                        mutableMapOf<String, Any>("type" to "dir", "children" to mutableMapOf<String, Any>())
                    } as? Map<String, Any>)?.let {
                        (it["children"] as? MutableMap<String, Any>)
                    } ?: mutableMapOf()
                }
            }
        }

        return tree
    }
}

/**
 * Virtual APK Writer - Schreibt Änderungen zurück in eine neue APK
 */
class VirtualApkWriter(
    private val sourceApk: File,
    private val outputApk: File,
    private val modifications: Map<String, ByteArray> // Path -> neuer Content
) {

    /**
     * Erstellt eine neue APK mit den Modifikationen
     * Liest Originalentries aus sourceApk, überschreibt mit modifications
     */
    fun writeModifiedApk(): Result<File> = runCatching {
        val sourceZip = ZipFile(sourceApk)
        
        ZipOutputStream(outputApk.outputStream()).use { output ->
            // Schreibe alle Entries aus der Original-APK
            sourceZip.entries().asSequence().forEach { entry ->
                val key = entry.name
                val content = if (key in modifications) {
                    // Nutze modifizierten Content
                    modifications[key]!!
                } else {
                    // Nutze Original-Content
                    sourceZip.getInputStream(entry).use { it.readBytes() }
                }

                val newEntry = ZipEntry(key)
                newEntry.time = entry.time
                newEntry.method = entry.method
                output.putNextEntry(newEntry)
                output.write(content)
                output.closeEntry()
            }

            // Schreibe neue Entries, die nicht in Original vorhanden sind
            modifications.forEach { (path, content) ->
                if (!sourceZip.entries().asSequence().any { it.name == path }) {
                    val newEntry = ZipEntry(path)
                    newEntry.time = System.currentTimeMillis()
                    output.putNextEntry(newEntry)
                    output.write(content)
                    output.closeEntry()
                }
            }
        }

        sourceZip.close()
        outputApk
    }
}
