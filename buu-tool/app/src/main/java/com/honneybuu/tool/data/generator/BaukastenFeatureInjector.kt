package com.honneybuu.tool.data.generator

import com.honneybuu.tool.domain.models.BaukastenFeature
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject

/**
 * Feature Injector für modulare Features
 * Schleust vordefinierte Smali-Klassen + Assets in APKs ein
 *
 * Unterstützt:
 * - In-Game Mod-Menü (Inspiriert von Android-Mod-Menu)
 * - Security Bypasses (via AEPatcher Integration)
 * - Custom UI-Overlays
 * - Network-Interceptors
 *
 * Inspiriert von:
 * - LGLTeam/Android-Mod-Menu
 * - ReVanced/revanced-patcher
 */
class BaukastenFeatureInjector @Inject constructor() {

    /**
     * Injiziert eine Feature in eine APK
     */
    suspend fun injectFeature(
        apkFile: File,
        feature: BaukastenFeature
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val injectedFile = File(
                apkFile.parent,
                "${apkFile.nameWithoutExtension}_${feature.id.take(8)}.apk"
            )

            ZipInputStream(apkFile.inputStream()).use { input ->
                ZipOutputStream(injectedFile.outputStream()).use { output ->
                    val addedEntries = mutableSetOf<String>()

                    // Kopiere alle existierenden Entries
                    var entry = input.nextEntry
                    while (entry != null) {
                        output.putNextEntry(ZipEntry(entry.name))
                        input.copyTo(output)
                        output.closeEntry()
                        addedEntries.add(entry.name)
                        entry = input.nextEntry
                    }

                    // Injiziere Smali-Dateien
                    for ((className, smaliCode) in feature.smaliFiles) {
                        val smaliPath = smaliToPath(className)
                        if (!addedEntries.contains(smaliPath)) {
                            output.putNextEntry(ZipEntry(smaliPath))
                            output.write(smaliCode.toByteArray(Charsets.UTF_8))
                            output.closeEntry()
                            addedEntries.add(smaliPath)
                        }
                    }

                    // Injiziere Ressourcen (falls vorhanden)
                    if (feature.resourcesDir != null && feature.resourcesDir.exists()) {
                        injectResources(feature.resourcesDir, output, addedEntries)
                    }

                    // Injiziere Konfiguration (falls vorhanden)
                    if (feature.configJson != null) {
                        val configPath = "assets/baukasten/${feature.id}/config.json"
                        if (!addedEntries.contains(configPath)) {
                            output.putNextEntry(ZipEntry(configPath))
                            output.write(feature.configJson.toByteArray(Charsets.UTF_8))
                            output.closeEntry()
                        }
                    }
                }
            }

            Result.success(injectedFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Injiziert mehrere Features sequenziell
     */
    suspend fun injectFeatures(
        apkFile: File,
        features: List<BaukastenFeature>
    ): Result<File> = withContext(Dispatchers.IO) {
        var currentApk = apkFile
        for (feature in features) {
            val result = injectFeature(currentApk, feature)
            if (result.isSuccess) {
                currentApk = result.getOrNull() ?: currentApk
            } else {
                return@withContext Result.failure(result.exceptionOrNull() ?: Exception("Unknown error"))
            }
        }
        Result.success(currentApk)
    }

    /**
     * Hook-Injection in Activity Lifecycle
     * Injiziert Code am Anfang von onCreate()
     */
    suspend fun injectActivityHook(
        apkFile: File,
        activityClassName: String,
        hookCode: String
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val hookedFile = File(
                apkFile.parent,
                "${apkFile.nameWithoutExtension}_hooked.apk"
            )

            ZipInputStream(apkFile.inputStream()).use { input ->
                ZipOutputStream(hookedFile.outputStream()).use { output ->
                    var entry = input.nextEntry
                    while (entry != null) {
                        if (entry.name == smaliToPath(activityClassName)) {
                            // Smali-Datei gefunden: Injiziere Hook
                            var smaliCode = String(input.readBytes(), Charsets.UTF_8)
                            smaliCode = injectSmaliHook(smaliCode, hookCode)
                            output.putNextEntry(ZipEntry(entry.name))
                            output.write(smaliCode.toByteArray(Charsets.UTF_8))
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

            Result.success(hookedFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Modul: In-Game Mod-Menü injizieren
     * Basiert auf Android-Mod-Menu Architektur
     */
    suspend fun injectGameModMenu(
        apkFile: File,
        mainActivityClassName: String
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val modMenuFeature = BaukastenFeature(
                name = "Game Mod Menu",
                description = "In-Game Mod-Menü mit Overlays",
                category = "gameplay",
                isEnabled = true,
                smaliFiles = mapOf(
                    "Lcom/honneybuu/modmenu/ModMenuManager;" to generateModMenuSmali(),
                    "Lcom/honneybuu/modmenu/OverlayService;" to generateOverlayServiceSmali()
                )
            )

            injectFeature(apkFile, modMenuFeature)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Hilfsfunktion: Konvertiere Java-Klassennamen zu Smali-Pfad
     * z.B. "com.example.MainActivity" -> "smali/com/example/MainActivity.smali"
     */
    private fun smaliToPath(className: String): String {
        val smaliFormat = className
            .replace(".", "/")
            .replace(";", "")
            .let { if (!it.startsWith("L")) "L$it" else it }
            .let { if (!it.endsWith(".smali")) "$it.smali" else it }
        return "smali/$smaliFormat"
    }

    /**
     * Injiziere Ressourcen-Dateien
     */
    private suspend fun injectResources(
        resourcesDir: File,
        zipOutput: ZipOutputStream,
        addedEntries: MutableSet<String>
    ) = withContext(Dispatchers.IO) {
        resourcesDir.walkTopDown().forEach { file ->
            if (file.isFile) {
                val relativePath = "res/${file.relativeTo(resourcesDir)}"
                if (!addedEntries.contains(relativePath)) {
                    zipOutput.putNextEntry(ZipEntry(relativePath))
                    file.inputStream().use { it.copyTo(zipOutput) }
                    zipOutput.closeEntry()
                    addedEntries.add(relativePath)
                }
            }
        }
    }

    /**
     * Injiziere Smali-Code in Methode
     * Sucht nach onCreate() und injiziert Hook am Anfang
     */
    private fun injectSmaliHook(smaliCode: String, hookCode: String): String {
        // Placeholder: Echte Smali-Manipulation würde
        // - onCreate() finden
        // - Lokale Variable reservieren
        // - Hook-Code injizieren
        // - Stack/Register-Management updaten

        // Vereinfacht: Text-Ersetzung
        val onCreatePattern = """\.method protected onCreate\(Landroid/os/Bundle;\)V""".toRegex()
        return smaliCode.replace(onCreatePattern) { matchResult ->
            matchResult.value + "\n    # Injected Hook\n    $hookCode"
        }
    }

    /**
     * Template: Smali-Code für Mod-Menu Manager
     */
    private fun generateModMenuSmali(): String {
        return """
.class Lcom/honneybuu/modmenu/ModMenuManager;
.super Ljava/lang/Object;

.field private static instance:Lcom/honneybuu/modmenu/ModMenuManager;
.field private menuVisible:Z

.method public static getInstance()Lcom/honneybuu/modmenu/ModMenuManager;
    sget-object v0, Lcom/honneybuu/modmenu/ModMenuManager;->instance:Lcom/honneybuu/modmenu/ModMenuManager;
    if-nez v0, :cond_0
    new-instance v0, Lcom/honneybuu/modmenu/ModMenuManager;
    invoke-direct {v0}, Lcom/honneybuu/modmenu/ModMenuManager;-><init>()V
    sput-object v0, Lcom/honneybuu/modmenu/ModMenuManager;->instance:Lcom/honneybuu/modmenu/ModMenuManager;
    :cond_0
    return-object v0
.end method

.method public toggleMenu()V
    iget-boolean v0, p0, Lcom/honneybuu/modmenu/ModMenuManager;->menuVisible:Z
    if-eqz v0, :show_menu
    const/4 v1, 0x0
    iput-boolean v1, p0, Lcom/honneybuu/modmenu/ModMenuManager;->menuVisible:Z
    return-void
    :show_menu
    const/4 v1, 0x1
    iput-boolean v1, p0, Lcom/honneybuu/modmenu/ModMenuManager;->menuVisible:Z
    return-void
.end method
        """.trimIndent()
    }

    /**
     * Template: Smali-Code für Overlay Service
     */
    private fun generateOverlayServiceSmali(): String {
        return """
.class Lcom/honneybuu/modmenu/OverlayService;
.super Landroid/app/Service;

.method public onBind(Landroid/content/Intent;)Landroid/os/IBinder;
    const/4 v0, 0x0
    return-object v0
.end method

.method public onStartCommand(Landroid/content/Intent;II)I
    const/4 v0, 0x2
    return v0
.end method
        """.trimIndent()
    }
}
