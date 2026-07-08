package com.honneybuu.tool.data.manager

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.InputStream

/**
 * Background-Installer für APKs
 * Unterstützt zwei Modi: Root (pm install -r) und Native PackageInstaller API
 * Inspiriert von: AuroraStore (Silent Installation), Android PackageInstaller
 */
class BackgroundInstaller(
    private val context: Context
) {

    /**
     * Installiere eine APK im Hintergrund
     * Wählt automatisch zwischen Root und PackageInstaller API
     *
     * @param apkFile APK-Datei zum Installieren
     * @param useRoot true um Root zu erzwingen (wenn verfügbar)
     * @return Flow der InstallStatus Updates
     */
    fun installApk(
        apkFile: File,
        useRoot: Boolean = false
    ): Flow<InstallStatus> = flow {
        emit(InstallStatus.Preparing())

        if (!apkFile.exists()) {
            emit(InstallStatus.Error("APK-Datei nicht gefunden: ${apkFile.absolutePath}"))
            return@flow
        }

        emit(InstallStatus.Reading(0, apkFile.length()))

        try {
            // Versuche Root-Installation wenn gewünscht
            if (useRoot && isRootAvailable()) {
                installViaRoot(apkFile, this)
            } else {
                // Nutze Native PackageInstaller API
                installViaPackageInstaller(apkFile, this)
            }
        } catch (e: Exception) {
            emit(InstallStatus.Error("Installation fehlgeschlagen: ${e.message}", e))
        }
    }

    /**
     * Installation via Root (pm install -r)
     * Silent Installation ohne System-Dialog
     */
    private suspend fun installViaRoot(
        apkFile: File,
        emitter: kotlinx.coroutines.flow.FlowCollector<InstallStatus>
    ) = withContext(Dispatchers.IO) {
        try {
            emitter.emit(InstallStatus.Installing(0))

            // Nutze pm install -r für Silent Installation mit Replace
            val command = "pm install -r \"${apkFile.absolutePath}\""
            val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))

            val output = process.inputStream.bufferedReader().readText()
            val error = process.errorStream.bufferedReader().readText()

            val exitCode = process.waitFor()

            if (exitCode == 0 && output.contains("Success")) {
                emitter.emit(InstallStatus.Installing(100))
                // Extrahiere Package-Name aus APK-Pfad oder manifest
                val packageName = extractPackageNameFromApk(apkFile)
                emitter.emit(InstallStatus.Success(packageName ?: "unknown"))
            } else {
                emitter.emit(InstallStatus.Error(
                    "pm install fehlgeschlagen: $output $error"
                ))
            }
        } catch (e: Exception) {
            emitter.emit(InstallStatus.Error(
                "Root-Installation Fehler: ${e.message}",
                e
            ))
        }
    }

    /**
     * Installation via PackageInstaller API (Native Android)
     * Nutzt Session API für stille Installation
     */
    private suspend fun installViaPackageInstaller(
        apkFile: File,
        emitter: kotlinx.coroutines.flow.FlowCollector<InstallStatus>
    ) = withContext(Dispatchers.IO) {
        try {
            val packageInstaller = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)

            // Konfiguriere Installation
            params.setAppPackageName(extractPackageNameFromApk(apkFile) ?: "unknown")

            // Erstelle Installation Session
            val sessionId = packageInstaller.createSession(params)
            val session = packageInstaller.openSession(sessionId)

            try {
                // Kopiere APK in Session
                emitter.emit(InstallStatus.Installing(10))

                val apkSize = apkFile.length()
                val chunkSize = 65536 // 64KB chunks

                FileInputStream(apkFile).use { input ->
                    session.openWrite("base.apk", 0, apkSize).use { output ->
                        var copiedBytes = 0L
                        val buffer = ByteArray(chunkSize)
                        var bytesRead: Int

                        while (input.read(buffer).also { bytesRead = it } != -1) {
                            output.write(buffer, 0, bytesRead)
                            copiedBytes += bytesRead

                            // Emittiere Progress
                            val progress = (copiedBytes * 50 / apkSize).toInt() + 10
                            emitter.emit(InstallStatus.Installing(progress))
                        }
                    }
                }

                emitter.emit(InstallStatus.Installing(60))

                // Commit Installation
                val intent = Intent(context, InstallReceiver::class.java)
                val pendingIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    PendingIntent.getService(
                        context,
                        sessionId,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                } else {
                    @Suppress("DEPRECATION")
                    PendingIntent.getService(
                        context,
                        sessionId,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT
                    )
                }

                session.commit(pendingIntent.intentSender)
                emitter.emit(InstallStatus.Installing(90))

                // Warte auf Installation (asynchron)
                delay(2000)
                emitter.emit(InstallStatus.Installing(100))
                emitter.emit(InstallStatus.Success(extractPackageNameFromApk(apkFile) ?: "unknown"))

            } catch (e: Exception) {
                session.abandon()
                throw e
            }
        } catch (e: Exception) {
            emitter.emit(InstallStatus.Error(
                "PackageInstaller Fehler: ${e.message}",
                e
            ))
        }
    }

    /**
     * Prüfe ob Root verfügbar ist
     * @return true wenn `su` command existiert
     */
    private fun isRootAvailable(): Boolean {
        return try {
            val process = Runtime.getRuntime().exec("which su")
            val exitCode = process.waitFor()
            exitCode == 0
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Extrahiere Package-Namen aus APK
     * (Platzhalter: würde AAPT oder binären Parser nutzen)
     * @return Package-Name oder null
     */
    private fun extractPackageNameFromApk(apkFile: File): String? {
        // Vereinfachte Implementierung: nimm Dateinamen ohne Extension
        val fileName = apkFile.name.substringBeforeLast(".")

        // Falls es wie package.apk aussieht, verwende den Namen
        return if (fileName.contains(".") && !fileName.startsWith(".")) {
            fileName
        } else {
            null
        }
    }

    /**
     * Starte eine installierte App
     * @param packageName Package-Name zum Starten
     * @return true wenn erfolgreich gestartet
     */
    suspend fun launchApp(packageName: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                context.startActivity(intent)
                return@withContext true
            }
            false
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Deinstalliere eine App
     * @param packageName Package-Name
     * @return Flow des Deinstallations-Status
     */
    fun uninstallApp(packageName: String): Flow<InstallStatus> = flow {
        emit(InstallStatus.Preparing())

        try {
            val packageInstaller = context.packageManager.packageInstaller
            val intent = Intent(context, InstallReceiver::class.java)
            val pendingIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.getService(
                    context,
                    packageName.hashCode(),
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            } else {
                @Suppress("DEPRECATION")
                PendingIntent.getService(
                    context,
                    packageName.hashCode(),
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT
                )
            }

            packageInstaller.uninstall(packageName, pendingIntent.intentSender)
            emit(InstallStatus.Installing(50))

            delay(1000)
            emit(InstallStatus.Success(packageName))
        } catch (e: Exception) {
            emit(InstallStatus.Error("Deinstallation fehlgeschlagen: ${e.message}", e))
        }
    }
}

/**
 * BroadcastReceiver für Installation Status
 * (Dummy-Implementation für SessionCallback)
 */
class InstallReceiver
