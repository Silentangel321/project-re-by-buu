package com.honneybuu.tool.data.repositories

import android.content.Context
import com.honneybuu.tool.data.parsers.*
import com.honneybuu.tool.data.builders.ApkRepacker
import com.honneybuu.tool.data.builders.ApkRepackConfig
import com.honneybuu.tool.data.builders.ApkSigningEngine
import com.honneybuu.tool.data.builders.SigningConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Repository Interface für APK-Analyse
 */
interface ApkAnalysisRepository {
    suspend fun analyzeDex(dexPath: String): Result<DexAnalysis>
    suspend fun analyzeSmali(smaliPath: String): Result<List<String>>
    suspend fun analyzeArsc(arscPath: String): Result<ArscAnalysis>
    suspend fun analyzeManifest(axmlPath: String): Result<AXmlAnalysis>
}

/**
 * Repository Implementation
 */
class ApkAnalysisRepositoryImpl(private val context: Context) : ApkAnalysisRepository {

    override suspend fun analyzeDex(dexPath: String): Result<DexAnalysis> = withContext(Dispatchers.IO) {
        runCatching {
            val dexData = File(dexPath).readBytes()
            DexParser(dexData).parse()
        }
    }

    override suspend fun analyzeSmali(smaliPath: String): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val smaliCode = File(smaliPath).readText()
            SmaliLexer(smaliCode).tokenize().map { it.text }
        }
    }

    override suspend fun analyzeArsc(arscPath: String): Result<ArscAnalysis> = withContext(Dispatchers.IO) {
        runCatching {
            val arscData = File(arscPath).readBytes()
            ArscParser(arscData).parse()
        }
    }

    override suspend fun analyzeManifest(axmlPath: String): Result<AXmlAnalysis> = withContext(Dispatchers.IO) {
        runCatching {
            val axmlData = File(axmlPath).readBytes()
            AXmlParser(axmlData).parse()
        }
    }
}

/**
 * Repository Interface für APK-Modifikation
 */
interface ApkModificationRepository {
    suspend fun repackApk(config: ApkRepackConfig): Result<String>
    suspend fun signApk(apkPath: String, outputPath: String, signingConfig: SigningConfig): Result<String>
}

/**
 * Repository Implementation
 */
class ApkModificationRepositoryImpl(private val context: Context) : ApkModificationRepository {

    private val repacker = ApkRepacker(context)
    private val signer = ApkSigningEngine()

    override suspend fun repackApk(config: ApkRepackConfig): Result<String> = withContext(Dispatchers.IO) {
        repacker.repackApk(config)
    }

    override suspend fun signApk(
        apkPath: String,
        outputPath: String,
        signingConfig: SigningConfig
    ): Result<String> = withContext(Dispatchers.IO) {
        signer.signApk(apkPath, outputPath, signingConfig)
    }
}

/**
 * Repository Interface für Hex-Analyse
 */
interface HexAnalysisRepository {
    suspend fun analyzeFile(filePath: String, bytesPerLine: Int = 16): Result<HexAnalysis>
    suspend fun searchHexPattern(filePath: String, hexPattern: String): Result<List<Int>>
}

/**
 * Repository Implementation
 */
class HexAnalysisRepositoryImpl : HexAnalysisRepository {

    override suspend fun analyzeFile(filePath: String, bytesPerLine: Int): Result<HexAnalysis> = 
        withContext(Dispatchers.IO) {
            runCatching {
                val data = File(filePath).readBytes()
                HexParser(data).parse(bytesPerLine)
            }
        }

    override suspend fun searchHexPattern(filePath: String, hexPattern: String): Result<List<Int>> = 
        withContext(Dispatchers.IO) {
            runCatching {
                val data = File(filePath).readBytes()
                HexParser(data).searchHex(hexPattern)
            }
        }
}

/**
 * Repository Interface für Bundle-Analyse (AAB)
 */
interface BundleAnalysisRepository {
    suspend fun analyzeBundle(bundlePath: String): Result<BundleAnalysis>
}

/**
 * Repository Implementation
 */
class BundleAnalysisRepositoryImpl : BundleAnalysisRepository {

    override suspend fun analyzeBundle(bundlePath: String): Result<BundleAnalysis> = 
        withContext(Dispatchers.IO) {
            runCatching {
                val bundleData = File(bundlePath).readBytes()
                BundletoolParser(bundleData).parse()
            }
        }
}

/**
 * Repository Interface für IL2CPP-Analyse (Unity)
 */
interface Il2CppAnalysisRepository {
    suspend fun analyzeIl2Cpp(metadataPath: String): Result<Il2CppAnalysis>
}

/**
 * Repository Implementation
 */
class Il2CppAnalysisRepositoryImpl : Il2CppAnalysisRepository {

    override suspend fun analyzeIl2Cpp(metadataPath: String): Result<Il2CppAnalysis> = 
        withContext(Dispatchers.IO) {
            runCatching {
                val dumpData = File(metadataPath).readBytes()
                Il2CppParser(dumpData).parse()
            }
        }
}
