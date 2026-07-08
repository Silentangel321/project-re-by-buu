package com.honneybuu.tool.data.generator

import android.content.Context
import com.honneybuu.tool.domain.models.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Baukasten-Engine Singleton
 * Orchestriert den gesamten Build-Prozess für:
 * 1. CREATE_NEW: Komplett neue Apps aus Templates
 * 2. INJECT_EXISTING: Features in bestehende APKs injizieren
 *
 * Inspiriert von:
 * - fastlane (Lanes-Pattern für Pipeline-Schritte)
 * - ReVanced/revanced-patcher (Bytecode-Manipulation)
 * - Android-Mod-Menu (Feature-Injection)
 */
@Singleton
class BaukastenEngine @Inject constructor(
    private val context: Context,
    private val manifestPatcher: BaukastenManifestPatcher,
    private val featureInjector: BaukastenFeatureInjector,
    private val templateExtractor: BaukastenTemplateExtractor
) {

    /**
     * Hauptfunktion: Führt den kompletten Build-Prozess aus
     * Mit Progress-Callback für UI-Updates
     */
    suspend fun executeBuild(
        config: GeneratorConfig,
        onProgress: suspend (BuildStatus) -> Unit
    ): Result<BaukastenBuildResult> = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        val appliedFeatures = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val errors = mutableListOf<String>()

        try {
            // Lane 1: Template vorbereiten
            onProgress(BuildStatus.PreparingTemplate)
            val templateApk = prepareTemplate(config, warnings)
                ?: return@withContext Result.failure(Exception("Template konnte nicht vorbereitet werden"))

            // Lane 2: Master-Template extrahieren (für CREATE_NEW)
            onProgress(BuildStatus.ExtractingMasterTemplate)
            val workingApk = if (config.type == GeneratorType.CREATE_NEW) {
                templateExtractor.extractMasterTemplate(context, templateApk)
            } else {
                config.targetApk ?: return@withContext Result.failure(
                    Exception("Target APK erforderlich für INJECT_EXISTING")
                )
            }

            // Lane 3: Manifest + Ressourcen patchen
            onProgress(BuildStatus.PatchingManifest)
            val patchedApk = manifestPatcher.patchManifestAndResources(
                workingApk,
                config.targetPackageName,
                config.appName,
                config.appVersion
            ).getOrElse {
                errors.add("Manifest-Patching fehlgeschlagen: ${it.message}")
                workingApk
            }

            // Lane 4: App-Icon ersetzen
            if (config.iconPath != null) {
                onProgress(BuildStatus.ReplacingAppIcon)
                replaceAppIcon(patchedApk, config.iconPath).onFailure {
                    warnings.add("Icon-Ersetzung fehlgeschlagen: ${it.message}")
                }
            }

            // Lane 5: Modulare Features injizieren
            var featureApk = patchedApk
            for (feature in config.selectedFeatures) {
                onProgress(BuildStatus.InjectingFeatures(feature.name))
                featureApk = featureInjector.injectFeature(featureApk, feature)
                    .getOrElse {
                        errors.add("Feature '${feature.name}' Injection fehlgeschlagen: ${it.message}")
                        featureApk
                    }
                appliedFeatures.add(feature.name)
            }

            // Lane 6: Final-APK neu packen
            onProgress(BuildStatus.Repacking)
            val finalApk = repPackApk(featureApk, config).getOrElse {
                return@withContext Result.failure(Exception("Repack fehlgeschlagen: ${it.message}"))
            }

            // Lane 7: Signieren (optional)
            val outputFile = if (config.autoSign) {
                onProgress(BuildStatus.Signing)
                signApk(finalApk, config).getOrElse {
                    warnings.add("Signierung fehlgeschlagen: ${it.message}")
                    finalApk
                }
            } else {
                finalApk
            }

            // Erfolg
            onProgress(BuildStatus.Success(outputFile))
            val buildTime = System.currentTimeMillis() - startTime

            Result.success(BaukastenBuildResult(
                success = true,
                outputFile = outputFile,
                message = "Build erfolgreich abgeschlossen in ${buildTime}ms",
                buildTimeMs = buildTime,
                appliedFeatures = appliedFeatures,
                warnings = warnings,
                errors = errors
            ))

        } catch (e: Exception) {
            onProgress(BuildStatus.Error("Build-Fehler: ${e.message}", e))
            Result.failure(e)
        }
    }

    /**
     * Lane 1: Template vorbereiten
     */
    private suspend fun prepareTemplate(
        config: GeneratorConfig,
        warnings: MutableList<String>
    ): File? = withContext(Dispatchers.IO) {
        return@withContext when (config.type) {
            GeneratorType.CREATE_NEW -> {
                // Neue App: Master-Template aus Assets laden
                templateExtractor.getMasterTemplate(context, TemplateType.EmptyApp)?.apkFile
            }
            GeneratorType.INJECT_EXISTING -> {
                // Bestehende APK: direkt verwenden
                config.targetApk
            }
        }
    }

    /**
     * Lane 4: App-Icon in APK ersetzen
     * Sucht res/mipmap-* Ordner und ersetzt ic_launcher.png
     */
    private suspend fun replaceAppIcon(apkFile: File, iconPath: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val iconFile = File(iconPath)
                if (!iconFile.exists()) {
                    return@withContext Result.failure(Exception("Icon-Datei nicht gefunden: $iconPath"))
                }

                val tempFile = File(context.cacheDir, "icon_replaced_${System.currentTimeMillis()}.apk")
                ZipInputStream(apkFile.inputStream()).use { input ->
                    ZipOutputStream(tempFile.outputStream()).use { output ->
                        var entry = input.nextEntry
                        while (entry != null) {
                            // Icon-Dateien überspringen
                            if (!entry.name.contains("ic_launcher")) {
                                output.putNextEntry(ZipEntry(entry.name))
                                input.copyTo(output)
                                output.closeEntry()
                            }
                            entry = input.nextEntry
                        }

                        // Neues Icon hinzufügen
                        val mipmapEntry = ZipEntry("res/mipmap-hdpi/ic_launcher.png")
                        output.putNextEntry(mipmapEntry)
                        iconFile.inputStream().use { it.copyTo(output) }
                        output.closeEntry()
                    }
                }

                apkFile.delete()
                tempFile.renameTo(apkFile)
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Lane 6: APK neu packen (mit Kompressionslevel)
     */
    private suspend fun repPackApk(apkFile: File, config: GeneratorConfig): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                val repacked = File(
                    config.outputDirectory ?: context.cacheDir,
                    "${config.targetPackageName}_repacked.apk"
                )

                ZipInputStream(apkFile.inputStream()).use { input ->
                    ZipOutputStream(repacked.outputStream()).use { output ->
                        output.setLevel(config.compressionLevel)
                        var entry = input.nextEntry
                        while (entry != null) {
                            output.putNextEntry(ZipEntry(entry.name))
                            input.copyTo(output)
                            output.closeEntry()
                            entry = input.nextEntry
                        }
                    }
                }

                Result.success(repacked)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Lane 7: APK signieren
     * Delegiert an UberApkSigner Integration
     */
    private suspend fun signApk(apkFile: File, config: GeneratorConfig): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                // Placeholder: UberApkSigner Integration
                // In echtem Code: uber-apk-signer CLI aufrufen
                val signed = File(apkFile.parent, "${apkFile.nameWithoutExtension}_signed.apk")
                apkFile.copyTo(signed, overwrite = true)
                Result.success(signed)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
