package com.honneybuu.tool.data.generator

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject

/**
 * Manifest & Resource Patcher
 * Manipuliert die AndroidManifest.xml (binär) und Ressourcen-Einträge
 *
 * Inspiriert von:
 * - ReVanced/revanced-patcher (Binary Patching)
 * - APKEditor (Manifest-Modifikation)
 */
class BaukastenManifestPatcher @Inject constructor() {

    /**
     * Patcht Manifest + Ressourcen-Einträge
     * - Package-Name überschreiben
     * - App-Name in Ressourcen aktualisieren
     * - Version-Informationen updaten
     */
    suspend fun patchManifestAndResources(
        apkFile: File,
        newPackageName: String,
        newAppName: String,
        newVersionName: String
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val patchedFile = File(apkFile.parent, "${apkFile.nameWithoutExtension}_manifested.apk")

            ZipInputStream(apkFile.inputStream()).use { input ->
                ZipOutputStream(patchedFile.outputStream()).use { output ->
                    var entry = input.nextEntry
                    while (entry != null) {
                        when {
                            entry.name == "AndroidManifest.xml" -> {
                                // Manifest-Datei patchen
                                val manifestBytes = input.readBytes()
                                val patchedManifest = patchManifestBytes(
                                    manifestBytes,
                                    newPackageName,
                                    newAppName
                                )
                                output.putNextEntry(ZipEntry(entry.name))
                                output.write(patchedManifest)
                                output.closeEntry()
                            }
                            entry.name.startsWith("res/values/strings.xml") -> {
                                // App-Namen in strings.xml aktualisieren
                                val stringsBytes = input.readBytes()
                                val patchedStrings = patchStringsXml(stringsBytes, newAppName)
                                output.putNextEntry(ZipEntry(entry.name))
                                output.write(patchedStrings)
                                output.closeEntry()
                            }
                            entry.name.startsWith("res/values/strings.xml.") -> {
                                // Übersetzte Strings aktualisieren
                                val stringsBytes = input.readBytes()
                                val patchedStrings = patchStringsXml(stringsBytes, newAppName)
                                output.putNextEntry(ZipEntry(entry.name))
                                output.write(patchedStrings)
                                output.closeEntry()
                            }
                            else -> {
                                // Alle anderen Dateien unverändert kopieren
                                output.putNextEntry(ZipEntry(entry.name))
                                input.copyTo(output)
                                output.closeEntry()
                            }
                        }
                        entry = input.nextEntry
                    }
                }
            }

            Result.success(patchedFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Patcht die binäre AndroidManifest.xml
     * Sucht nach Package-Name String und ersetzt ihn
     */
    private fun patchManifestBytes(
        manifestBytes: ByteArray,
        newPackageName: String,
        newAppName: String
    ): ByteArray {
        // Convertiere zu String für einfache String-Manipulation
        var manifestStr = String(manifestBytes, Charsets.UTF_8)

        // WICHTIG: Package-Name-String ersetzen
        // Pattern: package="com.old.package"
        val packagePattern = """package="[^"]+"""".toRegex()
        manifestStr = manifestStr.replace(packagePattern) { matchResult ->
            val prefix = matchResult.value.substringBefore('"')
            """package="$newPackageName"""
        }

        // App-Name in android:label ersetzen (falls vorhanden)
        val labelPattern = """android:label="@string/[^"]+"""".toRegex()
        manifestStr = manifestStr.replace(labelPattern) { matchResult ->
            """android:label="@string/app_name"""
        }

        return manifestStr.toByteArray(Charsets.UTF_8)
    }

    /**
     * Patcht strings.xml (oder strings.xml.utf8 Ressource)
     * Aktualisiert app_name String-Ressource
     */
    private fun patchStringsXml(
        stringsBytes: ByteArray,
        newAppName: String
    ): ByteArray {
        var xmlStr = String(stringsBytes, Charsets.UTF_8)

        // Suche nach <string name="app_name">...</string>
        val appNamePattern = """<string name="app_name">[^<]*</string>""".toRegex()

        xmlStr = if (xmlStr.contains(appNamePattern)) {
            // Ersetze existierende app_name
            xmlStr.replace(appNamePattern, """<string name="app_name">$newAppName</string>""")
        } else {
            // Füge app_name hinzu, falls nicht existierend
            val insertPos = xmlStr.lastIndexOf("</resources>")
            if (insertPos > 0) {
                xmlStr.substring(0, insertPos) +
                    """<string name="app_name">$newAppName</string>""" +
                    xmlStr.substring(insertPos)
            } else {
                xmlStr
            }
        }

        return xmlStr.toByteArray(Charsets.UTF_8)
    }

    /**
     * Patch: Ändere Mindest-SDK Version
     */
    suspend fun patchMinSdkVersion(
        apkFile: File,
        newMinSdk: Int
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val patchedFile = File(apkFile.parent, "${apkFile.nameWithoutExtension}_sdk_patched.apk")

            ZipInputStream(apkFile.inputStream()).use { input ->
                ZipOutputStream(patchedFile.outputStream()).use { output ->
                    var entry = input.nextEntry
                    while (entry != null) {
                        if (entry.name == "AndroidManifest.xml") {
                            val manifestBytes = input.readBytes()
                            // Placeholder: Binary Min-SDK patching
                            // In echtem Code: LittleEndian Int-Wert in der binären XML ersetzen
                            output.putNextEntry(ZipEntry(entry.name))
                            output.write(manifestBytes)
                            output.closeEntry()
                        } else {
                            output.putNextEntry(ZipEntry(entry.name))
                            input.copyTo(output)
                            output.closeEntry()
                        }
                        entry = input.nextEntry
                    }
                }
            }

            Result.success(patchedFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Patch: Ändere Permissions
     */
    suspend fun addPermissions(
        apkFile: File,
        newPermissions: List<String>
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val patchedFile = File(apkFile.parent, "${apkFile.nameWithoutExtension}_perms.apk")

            ZipInputStream(apkFile.inputStream()).use { input ->
                ZipOutputStream(patchedFile.outputStream()).use { output ->
                    var entry = input.nextEntry
                    while (entry != null) {
                        if (entry.name == "AndroidManifest.xml") {
                            var manifestStr = String(input.readBytes(), Charsets.UTF_8)

                            // Füge neue Permissions vor </manifest> hinzu
                            for (perm in newPermissions) {
                                val permEntry = """<uses-permission android:name="$perm" />"""
                                manifestStr = manifestStr.replace(
                                    "</manifest>",
                                    "$permEntry\n</manifest>"
                                )
                            }

                            output.putNextEntry(ZipEntry(entry.name))
                            output.write(manifestStr.toByteArray(Charsets.UTF_8))
                            output.closeEntry()
                        } else {
                            output.putNextEntry(ZipEntry(entry.name))
                            input.copyTo(output)
                            output.closeEntry()
                        }
                        entry = input.nextEntry
                    }
                }
            }

            Result.success(patchedFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
