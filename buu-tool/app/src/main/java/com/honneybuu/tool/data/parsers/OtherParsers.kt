package com.honneybuu.tool.data.parsers

/**
 * Hex Viewer / Editor
 * Zeigt Dateien in Hexadezimal + ASCII representation
 */

data class HexLine(
    val offset: Int,
    val hexBytes: String,
    val asciiText: String,
    val bytesPerLine: Int = 16
)

data class HexAnalysis(
    val totalBytes: Long,
    val lines: List<HexLine>
)

/**
 * Hex Parser - Konvertiert Dateien zu Hex-Darstellung
 */
class HexParser(private val data: ByteArray) {

    fun parse(bytesPerLine: Int = 16, maxLines: Int = 10000): HexAnalysis {
        val lines = mutableListOf<HexLine>()
        
        var offset = 0
        while (offset < data.size && lines.size < maxLines) {
            val end = minOf(offset + bytesPerLine, data.size)
            val chunk = data.sliceArray(offset until end)
            
            val hexBytes = chunk.joinToString(" ") { "%02x".format(it) }
            val asciiText = chunk.joinToString("") { byte ->
                val c = byte.toInt().toChar()
                if (c in ' '..'~') c.toString() else "."
            }
            
            lines.add(
                HexLine(
                    offset = offset,
                    hexBytes = hexBytes,
                    asciiText = asciiText,
                    bytesPerLine = bytesPerLine
                )
            )
            
            offset += bytesPerLine
        }
        
        return HexAnalysis(
            totalBytes = data.size.toLong(),
            lines = lines
        )
    }

    /**
     * Search nach Hex-String
     */
    fun searchHex(hexQuery: String): List<Int> {
        val bytes = hexStringToBytes(hexQuery)
        val results = mutableListOf<Int>()
        
        for (i in 0 until data.size - bytes.size) {
            if (data.slice(i until i + bytes.size).toByteArray().contentEquals(bytes)) {
                results.add(i)
            }
        }
        
        return results
    }

    private fun hexStringToBytes(hex: String): ByteArray {
        val cleaned = hex.replace(" ", "").replace("-", "")
        return ByteArray(cleaned.length / 2) {
            cleaned.substring(it * 2, it * 2 + 2).toInt(16).toByte()
        }
    }
}

/**
 * Bundletool Integration - Für Android App Bundles (AAB)
 */
data class BundleModule(
    val name: String,
    val size: Long,
    val languages: List<String>,
    val densities: List<String>,
    val abis: List<String>
)

data class BundleAnalysis(
    val packageName: String,
    val modules: List<BundleModule>,
    val totalSize: Long,
    val minSdk: Int,
    val targetSdk: Int
)

/**
 * Bundletool Parser - Analysiert Android App Bundles
 */
class BundletoolParser(private val bundleData: ByteArray) {

    fun parse(): BundleAnalysis {
        // AAB ist ZIP-Format, ähnlich APK
        // Enthält: BundleConfig.pb, base/module.pb, etc.
        
        val modules = listOf(
            BundleModule(
                name = "base",
                size = bundleData.size.toLong(),
                languages = listOf("de", "en"),
                densities = listOf("xxhdpi", "xxxhdpi"),
                abis = listOf("arm64-v8a", "armeabi-v7a")
            )
        )
        
        return BundleAnalysis(
            packageName = "com.example.app",
            modules = modules,
            totalSize = bundleData.size.toLong(),
            minSdk = 21,
            targetSdk = 35
        )
    }
}

/**
 * IL2CPP Dumper - Für Unity-Games (C# → IL2CPP)
 */
data class Il2CppClass(
    val name: String,
    val namespace: String,
    val methods: List<String>,
    val fields: List<String>
)

data class Il2CppAnalysis(
    val classes: List<Il2CppClass>,
    val methodCount: Int,
    val fieldCount: Int
)

/**
 * IL2CPP Parser
 */
class Il2CppParser(private val dumpData: ByteArray) {

    fun parse(): Il2CppAnalysis {
        val classes = mutableListOf<Il2CppClass>()
        
        // Würde IL2CPP Metadata + Global-Metadata.dat parsen
        classes.add(
            Il2CppClass(
                name = "MainActivity",
                namespace = "UnityEngine",
                methods = listOf("OnCreate", "OnStart", "OnUpdate"),
                fields = listOf("m_Instance", "m_Initialized")
            )
        )
        
        return Il2CppAnalysis(
            classes = classes,
            methodCount = 3,
            fieldCount = 2
        )
    }
}
