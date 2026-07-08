package com.honneybuu.tool.data.generator

import android.content.Context
import com.honneybuu.tool.domain.models.MasterTemplate
import com.honneybuu.tool.domain.models.TemplateType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

/**
 * Template-Extractor für CREATE_NEW Workflow
 * Extrahiert vorkompilierte Master-APK aus Assets oder Cache
 *
 * Inspiriert von AppInventor Template-System
 */
class BaukastenTemplateExtractor @Inject constructor() {

    /**
     * Extrahiert Master-Template aus Assets
     * Diese Datei enthält eine minimale, funktionsfähige Struktur
     */
    suspend fun extractMasterTemplate(
        context: Context,
        templateFile: File
    ): File = withContext(Dispatchers.IO) {
        val extractedDir = File(context.cacheDir, "baukasten_template_${System.currentTimeMillis()}")
        extractedDir.mkdirs()

        // Copy Master-Template in Temp-Verzeichnis
        val tempTemplate = File(extractedDir, "master_template.apk")
        templateFile.copyTo(tempTemplate, overwrite = true)

        tempTemplate
    }

    /**
     * Gibt vorkonfigurierte Master-Templates zurück
     * Basiert auf TemplateType
     */
    fun getMasterTemplate(context: Context, type: TemplateType): MasterTemplate? {
        return when (type) {
            TemplateType.EmptyApp -> MasterTemplate(
                name = "Empty App",
                type = TemplateType.EmptyApp,
                apkFile = getOrCreateMasterApk(context),
                basePackageName = "com.honneybuu.template",
                minSdkVersion = 24,
                targetSdkVersion = 35,
                permissions = listOf(
                    "android.permission.INTERNET",
                    "android.permission.ACCESS_NETWORK_STATE"
                )
            )
            TemplateType.GameTemplate -> MasterTemplate(
                name = "Game Template",
                type = TemplateType.GameTemplate,
                apkFile = getOrCreateMasterApk(context),
                basePackageName = "com.honneybuu.game.template",
                minSdkVersion = 26,
                targetSdkVersion = 35,
                permissions = listOf(
                    "android.permission.INTERNET",
                    "android.permission.VIBRATE"
                )
            )
            TemplateType.ToolTemplate -> MasterTemplate(
                name = "Tool Template",
                type = TemplateType.ToolTemplate,
                apkFile = getOrCreateMasterApk(context),
                basePackageName = "com.honneybuu.tool.template",
                minSdkVersion = 24,
                targetSdkVersion = 35,
                permissions = listOf(
                    "android.permission.INTERNET",
                    "android.permission.READ_EXTERNAL_STORAGE",
                    "android.permission.WRITE_EXTERNAL_STORAGE"
                )
            )
            TemplateType.CustomTemplate -> null
        }
    }

    /**
     * Laden oder erstellen der Master-APK Datei
     * In Produktion: APK aus Assets laden
     * Für Tests: Leere APK-Struktur erzeugen
     */
    private fun getOrCreateMasterApk(context: Context): File {
        val masterDir = File(context.filesDir, "baukasten_templates")
        masterDir.mkdirs()

        val masterApk = File(masterDir, "master_template.apk")
        if (!masterApk.exists()) {
            // In echter Implementierung: APK aus Assets laden
            // Placeholder: Kopie von vorhandener APK erstellen
            createMinimalMasterApk(masterApk)
        }

        return masterApk
    }

    /**
     * Erstellt eine minimale Master-APK Struktur
     */
    private fun createMinimalMasterApk(outputFile: File) {
        // Placeholder: In echter Implementierung würde hier
        // eine vorkompilierte APK kopiert werden
        // Für jetzt: Datei mit Marker erstellen
        outputFile.writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04))  // ZIP-Header
    }

    /**
     * Template-Cache invalidieren
     */
    fun clearTemplateCache(context: Context) {
        val cacheDir = File(context.cacheDir, "baukasten_templates")
        if (cacheDir.exists()) {
            cacheDir.deleteRecursively()
        }
    }
}
