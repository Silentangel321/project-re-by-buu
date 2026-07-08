package com.honneybuu.tool.data.manager

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Repository für installierte Apps
 * Nutzt Android PackageManager, um Apps zu listen und APKs zu extrahieren
 * Inspiriert von: AppManager (MuntashirAkon/AppManager)
 */
class AppRepository(
    private val context: Context,
    private val packageManager: PackageManager
) {

    /**
     * Liste alle installierten Apps (User + System optional)
     * @param includeSystemApps true um System-Apps einzubeziehen
     * @return Flow der installierten Apps
     */
    fun getInstalledApps(includeSystemApps: Boolean = false): Flow<List<InstalledApp>> = flow {
        withContext(Dispatchers.IO) {
            try {
                val apps = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
                    .mapNotNull { appInfo ->
                        try {
                            // Filter System-Apps wenn nicht gewünscht
                            val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                            if (!includeSystemApps && isSystemApp) {
                                return@mapNotNull null
                            }

                            val packageName = appInfo.packageName
                            val label = try {
                                packageManager.getApplicationLabel(appInfo).toString()
                            } catch (e: Exception) {
                                packageName
                            }

                            val icon = try {
                                packageManager.getApplicationIcon(packageName)
                            } catch (e: Exception) {
                                null
                            }

                            val versionInfo = try {
                                packageManager.getPackageInfo(packageName, 0)
                            } catch (e: Exception) {
                                null
                            }

                            InstalledApp(
                                packageName = packageName,
                                appName = label,
                                icon = icon,
                                sourceDir = appInfo.sourceDir,
                                versionName = versionInfo?.versionName ?: "1.0",
                                versionCode = versionInfo?.versionCode ?: 1,
                                isSystemApp = isSystemApp,
                                isEnabled = appInfo.enabled
                            )
                        } catch (e: Exception) {
                            null
                        }
                    }
                    .sortedBy { it.appName }

                emit(apps)
            } catch (e: Exception) {
                throw Exception("Fehler beim Laden der Apps: ${e.message}", e)
            }
        }
    }.catch { e ->
        throw Exception("App-Liste konnte nicht geladen werden: ${e.message}")
    }

    /**
     * Suche eine bestimmte App nach Package-Namen
     * @param packageName Package-Name (z.B. "com.example.app")
     * @return InstalledApp oder null
     */
    suspend fun getAppByPackageName(packageName: String): InstalledApp? = withContext(Dispatchers.IO) {
        try {
            val appInfo = packageManager.getApplicationInfo(packageName, PackageManager.GET_META_DATA)
            val label = try {
                packageManager.getApplicationLabel(appInfo).toString()
            } catch (e: Exception) {
                packageName
            }

            val icon = try {
                packageManager.getApplicationIcon(packageName)
            } catch (e: Exception) {
                null
            }

            val versionInfo = try {
                packageManager.getPackageInfo(packageName, 0)
            } catch (e: Exception) {
                null
            }

            InstalledApp(
                packageName = packageName,
                appName = label,
                icon = icon,
                sourceDir = appInfo.sourceDir,
                versionName = versionInfo?.versionName ?: "1.0",
                versionCode = versionInfo?.versionCode ?: 1,
                isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                isEnabled = appInfo.enabled
            )
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Extrahiere die Basis-APK einer installierten App
     * Kopiert die originale APK von sourceDir zu targetDir
     *
     * @param app InstalledApp mit sourceDir (z.B. "/data/app/com.example/base.apk")
     * @param targetDir Zielverzeichnis für die extrahierte APK
     * @param newFileName Optionaler neuer Dateiname (default: original)
     * @return File der kopierten APK
     */
    suspend fun extractApk(
        app: InstalledApp,
        targetDir: File,
        newFileName: String? = null
    ): File = withContext(Dispatchers.IO) {
        try {
            // Sicherstelle, dass Zielverzeichnis existiert
            if (!targetDir.exists()) {
                targetDir.mkdirs()
            }

            val sourceFile = File(app.sourceDir)
            if (!sourceFile.exists()) {
                throw Exception("Quell-APK nicht gefunden: ${app.sourceDir}")
            }

            if (!sourceFile.canRead()) {
                throw Exception("Keine Leseberechtigung für: ${app.sourceDir}")
            }

            // Bestimme Zieldateiname
            val targetFileName = newFileName ?: sourceFile.name
            val targetFile = File(targetDir, targetFileName)

            // Kopiere die Datei
            sourceFile.inputStream().use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            }

            if (!targetFile.exists()) {
                throw Exception("Kopieren der APK fehlgeschlagen")
            }

            targetFile
        } catch (e: Exception) {
            throw Exception("APK-Extraktion fehlgeschlagen: ${e.message}", e)
        }
    }

    /**
     * Extrahiere mehrere APKs parallel
     * @param apps Liste der zu extrahierenden Apps
     * @param targetDir Zielverzeichnis
     * @return Flow der erfolgreich extrahierten APKs
     */
    fun extractMultipleApks(
        apps: List<InstalledApp>,
        targetDir: File
    ): Flow<ExtractedApk> = flow {
        withContext(Dispatchers.IO) {
            apps.forEach { app ->
                try {
                    val apkFile = extractApk(app, targetDir, "${app.packageName}.apk")
                    emit(ExtractedApk(originalApp = app, extractedFile = apkFile))
                } catch (e: Exception) {
                    // Fehler ignorieren und nächste App fortfahren
                }
            }
        }
    }

    /**
     * Finde die laufende Process-ID einer App
     * @param packageName Package-Name
     * @return PID oder null wenn nicht laufend
     */
    suspend fun getRunningProcessId(packageName: String): Int? = withContext(Dispatchers.IO) {
        try {
            val cmdOutput = Runtime.getRuntime().exec("pidof $packageName")
                .inputStream
                .bufferedReader()
                .readText()
                .trim()

            if (cmdOutput.isNotEmpty()) {
                return@withContext cmdOutput.split("\\s+".toRegex()).firstOrNull()?.toIntOrNull()
            }
            null
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Prüfe, ob eine App installiert und enabled ist
     * @param packageName Package-Name
     * @return true wenn installiert & enabled
     */
    suspend fun isAppInstalledAndEnabled(packageName: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val app = packageManager.getApplicationInfo(packageName, 0)
            app.enabled
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Lese Permissions einer App
     * @param packageName Package-Name
     * @return Liste der angeforderten Permissions
     */
    suspend fun getAppPermissions(packageName: String): List<String> = withContext(Dispatchers.IO) {
        try {
            val packageInfo = packageManager.getPackageInfo(
                packageName,
                PackageManager.GET_PERMISSIONS
            )
            packageInfo.requestedPermissions?.toList() ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Lese alle Features der App
     * @param packageName Package-Name
     * @return Liste der angeforderten Features
     */
    suspend fun getAppFeatures(packageName: String): List<String> = withContext(Dispatchers.IO) {
        try {
            val packageInfo = packageManager.getPackageInfo(
                packageName,
                PackageManager.GET_CONFIGURATIONS
            )
            // Features sind in der Manifest definiert, hier nur platzhalter
            emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Cleane Cache für extrahierte APKs
     * @param targetDir Zielverzeichnis
     */
    suspend fun cleanExtractedApks(targetDir: File) = withContext(Dispatchers.IO) {
        try {
            if (targetDir.exists() && targetDir.isDirectory) {
                targetDir.deleteRecursively()
            }
        } catch (e: Exception) {
            // Fehler ignorieren
        }
    }
}
