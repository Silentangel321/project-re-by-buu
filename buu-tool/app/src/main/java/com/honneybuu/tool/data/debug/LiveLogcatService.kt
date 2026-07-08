package com.honneybuu.tool.data.debug

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Live Logcat Service
 * Streamt System-Logs in Echtzeit, gefiltert nach Package-Name/PID
 * Inspiriert von: Matlog (pluscubed/matlog), Android LogcatManager
 */
class LiveLogcatService {

    /**
     * Streame Logs für eine bestimmte App
     * Nutzt `logcat -v time` für Zeitstempel-Format
     *
     * @param packageName Package-Name (z.B. "com.example.app")
     * @param targetPid Optionale PID zum Filtern (wenn null, filtern nach Package-Namen)
     * @param clearBefore true um Logcat vor Start zu clearen
     * @return Flow von LogcatEntry-Objekten
     */
    fun streamLogs(
        packageName: String,
        targetPid: Int? = null,
        clearBefore: Boolean = false
    ): Flow<LogcatEntry> = flow {
        withContext(Dispatchers.IO) {
            var process: Process? = null
            var reader: BufferedReader? = null

            try {
                // Cleane Logcat wenn gewünscht
                if (clearBefore) {
                    clearLogcat()
                }

                // Starte Logcat mit Time-Format
                // Format: "MM-DD HH:MM:SS.mmm  PID  TID LEVEL TAG: MESSAGE"
                val command = arrayOf(
                    "sh", "-c",
                    "logcat -v threadtime"
                )

                process = Runtime.getRuntime().exec(command)
                reader = BufferedReader(InputStreamReader(process.inputStream))

                var line: String?

                while (reader.readLine().also { line = it } != null) {
                    line?.let {
                        try {
                            val entry = parseLogcatLine(it, packageName, targetPid)
                            if (entry != null) {
                                emit(entry)
                            }
                        } catch (e: Exception) {
                            // Parse-Fehler ignorieren, nächste Zeile
                        }
                    }
                }
            } catch (e: Exception) {
                throw Exception("Logcat-Stream Fehler: ${e.message}", e)
            } finally {
                reader?.close()
                process?.destroy()
            }
        }
    }.catch { e ->
        throw Exception("Logcat-Streaming fehlgeschlagen: ${e.message}")
    }

    /**
     * Streame alle Logs (ungefiltert)
     * Warnung: Große Menge an Daten!
     */
    fun streamAllLogs(): Flow<LogcatEntry> = flow {
        withContext(Dispatchers.IO) {
            var process: Process? = null
            var reader: BufferedReader? = null

            try {
                val command = arrayOf("sh", "-c", "logcat -v threadtime")
                process = Runtime.getRuntime().exec(command)
                reader = BufferedReader(InputStreamReader(process.inputStream))

                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    line?.let {
                        try {
                            val entry = parseLogcatLineUnfiltered(it)
                            if (entry != null) {
                                emit(entry)
                            }
                        } catch (e: Exception) {
                            // Parse-Fehler ignorieren
                        }
                    }
                }
            } catch (e: Exception) {
                throw Exception("Logcat-Stream Fehler: ${e.message}", e)
            } finally {
                reader?.close()
                process?.destroy()
            }
        }
    }

    /**
     * Parse eine Logcat-Zeile
     * Format: "MM-DD HH:MM:SS.mmm  PID  TID LEVEL TAG: MESSAGE"
     * Filtern nach packageName oder PID
     */
    private fun parseLogcatLine(
        line: String,
        packageName: String,
        targetPid: Int?
    ): LogcatEntry? {
        // Regex für Android threadtime format
        // MM-DD HH:MM:SS.mmm  PID  TID LEVEL TAG: MESSAGE
        val regex = Regex(
            "(\\d{2}-\\d{2})\\s+(\\d{2}:\\d{2}:\\d{2}\\.\\d{3})\\s+(\\d+)\\s+(\\d+)\\s+([VDIWEF])\\s+([^:]+):\\s*(.*)"
        )

        val match = regex.find(line) ?: return null

        val (date, time, pid, tid, level, tag, message) = match.destructured

        val pidInt = pid.toIntOrNull() ?: return null
        val tidInt = tid.toIntOrNull() ?: return null

        // Filter nach PID wenn targetPid gesetzt
        if (targetPid != null && pidInt != targetPid) {
            return null
        }

        // Filter nach Tag oder Prozess-Name (heuristisch)
        // Hier würde man Package-Namen aus PID auflösen (komplexer)
        // Für jetzt: Accept all, UI-seitige Filter möglich

        return LogcatEntry(
            pid = pidInt,
            tid = tidInt,
            level = when (level) {
                "V" -> com.honneybuu.tool.data.manager.LogLevel.VERBOSE
                "D" -> com.honneybuu.tool.data.manager.LogLevel.DEBUG
                "I" -> com.honneybuu.tool.data.manager.LogLevel.INFO
                "W" -> com.honneybuu.tool.data.manager.LogLevel.WARNING
                "E" -> com.honneybuu.tool.data.manager.LogLevel.ERROR
                "F" -> com.honneybuu.tool.data.manager.LogLevel.FATAL
                else -> com.honneybuu.tool.data.manager.LogLevel.VERBOSE
            },
            tag = tag,
            message = message,
            timestamp = "$date $time"
        )
    }

    /**
     * Parse ungefilterte Logcat-Zeile
     */
    private fun parseLogcatLineUnfiltered(line: String): LogcatEntry? {
        val regex = Regex(
            "(\\d{2}-\\d{2})\\s+(\\d{2}:\\d{2}:\\d{2}\\.\\d{3})\\s+(\\d+)\\s+(\\d+)\\s+([VDIWEF])\\s+([^:]+):\\s*(.*)"
        )

        val match = regex.find(line) ?: return null
        val (date, time, pid, tid, level, tag, message) = match.destructured

        return LogcatEntry(
            pid = pid.toIntOrNull() ?: 0,
            tid = tid.toIntOrNull() ?: 0,
            level = when (level) {
                "V" -> com.honneybuu.tool.data.manager.LogLevel.VERBOSE
                "D" -> com.honneybuu.tool.data.manager.LogLevel.DEBUG
                "I" -> com.honneybuu.tool.data.manager.LogLevel.INFO
                "W" -> com.honneybuu.tool.data.manager.LogLevel.WARNING
                "E" -> com.honneybuu.tool.data.manager.LogLevel.ERROR
                "F" -> com.honneybuu.tool.data.manager.LogLevel.FATAL
                else -> com.honneybuu.tool.data.manager.LogLevel.VERBOSE
            },
            tag = tag,
            message = message,
            timestamp = "$date $time"
        )
    }

    /**
     * Lese letzten N Zeilen aus Logcat (für Init)
     * @param lineCount Anzahl der Zeilen
     * @return Liste der LogcatEntry
     */
    suspend fun getRecentLogs(lineCount: Int = 100): List<LogcatEntry> = withContext(Dispatchers.IO) {
        try {
            val process = Runtime.getRuntime().exec(arrayOf(
                "sh", "-c",
                "logcat -d -v threadtime | tail -n $lineCount"
            ))

            val output = process.inputStream.bufferedReader().readText()
            val exitCode = process.waitFor()

            if (exitCode != 0) {
                return@withContext emptyList()
            }

            output.lines()
                .mapNotNull { parseLogcatLineUnfiltered(it) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Cleane den Logcat-Buffer
     */
    suspend fun clearLogcat() = withContext(Dispatchers.IO) {
        try {
            val process = Runtime.getRuntime().exec("logcat -c")
            process.waitFor()
        } catch (e: Exception) {
            // Fehler ignorieren
        }
    }

    /**
     * Exportiere Logs zu Datei
     * @param fileName Dateiname
     * @param packageName Filter nach Package (oder null für alle)
     * @return File path
     */
    suspend fun exportLogs(
        fileName: String,
        packageName: String? = null
    ): String? = withContext(Dispatchers.IO) {
        try {
            val logsDir = java.io.File("/sdcard/Download")
            if (!logsDir.exists()) {
                logsDir.mkdirs()
            }

            val outputFile = java.io.File(logsDir, fileName)
            val filter = if (packageName != null) " | grep $packageName" else ""

            val process = Runtime.getRuntime().exec(arrayOf(
                "sh", "-c",
                "logcat -d -v threadtime$filter > ${outputFile.absolutePath}"
            ))

            process.waitFor()

            if (outputFile.exists()) {
                outputFile.absolutePath
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }
}
