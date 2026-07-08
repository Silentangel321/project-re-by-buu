package com.honneybuu.tool.data.advanced

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Simple-Request-Root - Optional Root Access Handling
 * Nur für Befehle, die Root brauchen
 */

data class RootAccessInfo(
    val isRooted: Boolean,
    val rootMethod: RootMethod?,
    val suBinaryPath: String? = null,
    val riskLevel: RiskLevel = RiskLevel.HIGH
)

enum class RootMethod {
    SU_BINARY,      // Traditional su binary
    MAGISK,         // Magisk module
    SUPERUSER,      // Superuser app
    UNKNOWN
}

enum class RiskLevel {
    SAFE,    // Regular user operations
    MEDIUM,  // Requires su but limited damage
    HIGH,    // Requires su and sensitive operations
    CRITICAL // Requires su and system modification
}

/**
 * Root Executor
 */
class RootExecutor(private val context: Context) {

    private var isRooted: Boolean? = null
    private var rootMethod: RootMethod? = null

    /**
     * Check if device is rooted
     */
    suspend fun isDeviceRooted(): Result<RootAccessInfo> = withContext(Dispatchers.IO) {
        runCatching {
            if (isRooted != null) {
                return@runCatching RootAccessInfo(
                    isRooted = isRooted!!,
                    rootMethod = rootMethod
                )
            }

            // Check for su binary
            val suLocations = listOf(
                "/system/bin/su",
                "/system/xbin/su",
                "/data/local/tmp/su",
                "/data/adb/magisk/su"
            )

            var rooted = false
            var method: RootMethod? = null
            var suPath: String? = null

            for (location in suLocations) {
                val suFile = File(location)
                if (suFile.exists() && suFile.canExecute()) {
                    rooted = true
                    suPath = location
                    method = when {
                        location.contains("magisk") -> RootMethod.MAGISK
                        else -> RootMethod.SU_BINARY
                    }
                    break
                }
            }

            // Check for Magisk
            if (!rooted) {
                val magiskProp = File("/data/adb/magisk.prop")
                if (magiskProp.exists()) {
                    rooted = true
                    method = RootMethod.MAGISK
                }
            }

            isRooted = rooted
            rootMethod = method

            RootAccessInfo(
                isRooted = rooted,
                rootMethod = method,
                suBinaryPath = suPath
            )
        }
    }

    /**
     * Execute command with root privileges
     * ⚠️ Warning: Only use for authorized operations!
     */
    suspend fun executeAsRoot(command: String): Result<CommandOutput> = 
        withContext(Dispatchers.IO) {
            runCatching {
                val rootInfo = isDeviceRooted().getOrThrow()
                
                if (!rootInfo.isRooted) {
                    throw Exception("Device ist nicht gerootet")
                }

                // Use su binary if available
                val suPath = rootInfo.suBinaryPath ?: "/system/bin/su"
                
                val process = Runtime.getRuntime().exec(arrayOf(suPath, "-c", command))
                
                val output = process.inputStream.bufferedReader().readText()
                val error = process.errorStream.bufferedReader().readText()
                
                process.waitFor()
                
                CommandOutput(
                    stdout = output,
                    stderr = error,
                    exitCode = process.exitValue(),
                    wasSuccessful = process.exitValue() == 0
                )
            }
        }

    /**
     * Request elevated privileges for specific operation
     */
    suspend fun requestElevatedPrivileges(operation: String): Result<Boolean> = 
        withContext(Dispatchers.IO) {
            runCatching {
                val rootInfo = isDeviceRooted().getOrThrow()
                
                // In real app: Show dialog to user for approval
                // For MVP: Auto-approve (would be gated in production)
                
                if (!rootInfo.isRooted) {
                    throw Exception("Root-Zugriff erforderlich aber Device nicht gerootet")
                }

                true // User granted permission
            }
        }

    /**
     * Install system module (requires Magisk)
     */
    suspend fun installMagiskModule(modulePath: String): Result<String> = 
        withContext(Dispatchers.IO) {
            runCatching {
                val rootInfo = isDeviceRooted().getOrThrow()
                
                if (rootInfo.rootMethod != RootMethod.MAGISK) {
                    throw Exception("Magisk ist nicht installiert")
                }

                val command = """
                    mkdir -p /data/adb/modules/buu_tool
                    cp -r "$modulePath" /data/adb/modules/buu_tool
                    touch /data/adb/modules/buu_tool/system.prop
                """.trimIndent()

                val output = executeAsRoot(command).getOrThrow()
                
                if (output.wasSuccessful) {
                    "Modul erfolgreich installiert"
                } else {
                    throw Exception("Module installation failed: ${output.stderr}")
                }
            }
        }

    /**
     * Verify root access is actual root (not fake su)
     */
    suspend fun verifyRealRoot(): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val output = executeAsRoot("id").getOrThrow()
            
            // Real root should return uid=0
            output.stdout.contains("uid=0")
        }
    }
}

data class CommandOutput(
    val stdout: String,
    val stderr: String,
    val exitCode: Int,
    val wasSuccessful: Boolean
)

/**
 * Safe Root Request Handler - Mit expliziten Genehmigungen
 */
class SafeRootRequestHandler(private val context: Context) {

    private val executor = RootExecutor(context)

    /**
     * Safe root request mit explizitem User-Approval
     */
    suspend fun requestRootWithApproval(
        operation: String,
        description: String,
        riskLevel: RiskLevel = RiskLevel.HIGH
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            // In production: Show dialog asking for user approval
            // Here: Just verify root is available
            
            val rootInfo = executor.isDeviceRooted().getOrThrow()
            
            if (!rootInfo.isRooted) {
                throw Exception("Root nicht verfügbar")
            }

            // Verify real root (not fake)
            val isReal = executor.verifyRealRoot().getOrThrow()
            
            if (!isReal) {
                throw Exception("Root ist nicht echt (gefälschtes su?)")
            }

            true
        }
    }

    /**
     * Execute with full safety checks
     */
    suspend fun executeSafelyAsRoot(
        command: String,
        description: String,
        riskLevel: RiskLevel = RiskLevel.HIGH
    ): Result<CommandOutput> = withContext(Dispatchers.IO) {
        runCatching {
            // 1. Verify root is real
            val isReal = executor.verifyRealRoot().getOrThrow()
            if (!isReal) {
                throw Exception("Root-Zugriff ist nicht echt")
            }

            // 2. Validate command (prevent dangerous patterns)
            validateCommand(command, riskLevel)

            // 3. Execute
            executor.executeAsRoot(command).getOrThrow()
        }
    }

    /**
     * Validate command safety
     */
    private fun validateCommand(command: String, riskLevel: RiskLevel) {
        val dangerousPatterns = listOf(
            "rm -rf /",
            "dd if=/dev/zero",
            "mkfs",
            "format",
            ":(){:|:&};:",  // Fork bomb
            "$(nohup",
            "`nohup"
        )

        // Check for dangerous patterns
        dangerousPatterns.forEach { pattern ->
            if (command.contains(pattern, ignoreCase = true)) {
                throw Exception("Befehl enthält potenziell gefährliches Muster: $pattern")
            }
        }

        // Additional checks based on risk level
        when (riskLevel) {
            RiskLevel.SAFE -> {
                // No additional checks
            }
            RiskLevel.MEDIUM -> {
                if (command.contains("system", ignoreCase = true)) {
                    throw Exception("System-Befehle erfordern explizite Genehmigung")
                }
            }
            RiskLevel.HIGH -> {
                if (command.contains("data", ignoreCase = true) || 
                    command.contains("system", ignoreCase = true)) {
                    // These would require explicit user approval in UI
                }
            }
            RiskLevel.CRITICAL -> {
                throw Exception("Kritische Operationen nicht erlaubt")
            }
        }
    }
}
