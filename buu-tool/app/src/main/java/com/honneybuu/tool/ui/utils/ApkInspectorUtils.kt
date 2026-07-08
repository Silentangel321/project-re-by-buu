package com.honneybuu.tool.ui.utils

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipFile

data class ApkAnalysis(
    val fileName: String,
    val sourceUri: String,
    val fileSizeBytes: Long?,
    val sha256: String,
    val packageName: String?,
    val appLabel: String?,
    val versionName: String?,
    val versionCode: Long?,
    val minSdk: Int?,
    val targetSdk: Int?,
    val isDebuggable: Boolean,
    val isTestOnly: Boolean,
    val dexCount: Int,
    val entryCount: Int,
    val hasManifest: Boolean,
    val manifestSizeBytes: Long?,
    val hasResourcesArsc: Boolean,
    val xmlEntryCount: Int,
    val assetEntryCount: Int,
    val requestedPermissions: List<String>,
    val signerSha256: List<String>,
    val activityCount: Int,
    val serviceCount: Int,
    val receiverCount: Int,
    val providerCount: Int,
    val activityNames: List<String>,
    val serviceNames: List<String>,
    val receiverNames: List<String>,
    val providerNames: List<String>,
    val nativeLibAbis: List<String>,
    val resourceFolderSummary: List<String>,
    val sampleResourceEntries: List<String>
)

fun analyzeApk(context: Context, uriString: String): ApkAnalysis {
    val uri = android.net.Uri.parse(uriString)
    val info = queryDocumentInfo(context, uri)
    val tempFile = File.createTempFile("buu_inspector_", ".apk", context.cacheDir)

    context.contentResolver.openInputStream(uri)?.use { input ->
        tempFile.outputStream().use { output ->
            input.copyTo(output)
        }
    } ?: error("APK-Datei konnte nicht geöffnet werden")

    val zipMeta = inspectZipMeta(tempFile)
    val sha256 = digestFile(tempFile, "SHA-256")
    val packageInfo = readArchivePackageInfo(context.packageManager, tempFile)

    val applicationInfo = packageInfo?.applicationInfo?.apply {
        sourceDir = tempFile.absolutePath
        publicSourceDir = tempFile.absolutePath
    }

    val appLabel = applicationInfo?.loadLabel(context.packageManager)?.toString()
    val packageName = packageInfo?.packageName
    val versionName = packageInfo?.versionName
    val versionCode = packageInfo?.let {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) it.longVersionCode else it.versionCode.toLong()
    }
    val minSdk = applicationInfo?.minSdkVersion
    val targetSdk = applicationInfo?.targetSdkVersion
    val requestedPermissions = packageInfo?.requestedPermissions?.toList().orEmpty().sorted()
    val signerSha256 = extractSignerDigests(packageInfo)

    val activityNames = packageInfo?.activities?.map { it.name }.orEmpty().sorted().take(30)
    val serviceNames = packageInfo?.services?.map { it.name }.orEmpty().sorted().take(30)
    val receiverNames = packageInfo?.receivers?.map { it.name }.orEmpty().sorted().take(30)
    val providerNames = packageInfo?.providers?.map { it.name }.orEmpty().sorted().take(30)

    val activityCount = packageInfo?.activities?.size ?: 0
    val serviceCount = packageInfo?.services?.size ?: 0
    val receiverCount = packageInfo?.receivers?.size ?: 0
    val providerCount = packageInfo?.providers?.size ?: 0

    val isDebuggable = applicationInfo?.flags?.and(android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
    val isTestOnly = applicationInfo?.flags?.and(android.content.pm.ApplicationInfo.FLAG_TEST_ONLY) != 0

    tempFile.delete()

    return ApkAnalysis(
        fileName = info.name,
        sourceUri = info.uriString,
        fileSizeBytes = info.sizeBytes,
        sha256 = sha256,
        packageName = packageName,
        appLabel = appLabel,
        versionName = versionName,
        versionCode = versionCode,
        minSdk = minSdk,
        targetSdk = targetSdk,
        isDebuggable = isDebuggable,
        isTestOnly = isTestOnly,
        dexCount = zipMeta.dexCount,
        entryCount = zipMeta.entryCount,
        hasManifest = zipMeta.hasManifest,
        manifestSizeBytes = zipMeta.manifestSizeBytes,
        hasResourcesArsc = zipMeta.hasResourcesArsc,
        xmlEntryCount = zipMeta.xmlEntryCount,
        assetEntryCount = zipMeta.assetEntryCount,
        requestedPermissions = requestedPermissions,
        signerSha256 = signerSha256,
        activityCount = activityCount,
        serviceCount = serviceCount,
        receiverCount = receiverCount,
        providerCount = providerCount,
        activityNames = activityNames,
        serviceNames = serviceNames,
        receiverNames = receiverNames,
        providerNames = providerNames,
        nativeLibAbis = zipMeta.nativeLibAbis,
        resourceFolderSummary = zipMeta.resourceFolderSummary,
        sampleResourceEntries = zipMeta.sampleResourceEntries
    )
}

private data class ZipMeta(
    val dexCount: Int,
    val entryCount: Int,
    val hasManifest: Boolean,
    val manifestSizeBytes: Long?,
    val hasResourcesArsc: Boolean,
    val xmlEntryCount: Int,
    val assetEntryCount: Int,
    val nativeLibAbis: List<String>,
    val resourceFolderSummary: List<String>,
    val sampleResourceEntries: List<String>
)

private fun inspectZipMeta(file: File): ZipMeta {
    var dexCount = 0
    var entryCount = 0
    var hasManifest = false
    var manifestSizeBytes: Long? = null
    var hasResourcesArsc = false
    var xmlEntryCount = 0
    var assetEntryCount = 0
    val nativeLibAbis = linkedSetOf<String>()
    val resFolders = linkedMapOf<String, Int>()
    val sampleResEntries = mutableListOf<String>()

    ZipFile(file).use { zipFile ->
        val entries = zipFile.entries()
        while (entries.hasMoreElements()) {
            val entry = entries.nextElement()
            entryCount++
            val name = entry.name
            when {
                name == "AndroidManifest.xml" -> {
                    hasManifest = true
                    manifestSizeBytes = entry.size.takeIf { it >= 0 }
                    xmlEntryCount++
                }
                name == "resources.arsc" -> hasResourcesArsc = true
                name.endsWith(".dex") -> dexCount++
                name.endsWith(".xml") -> xmlEntryCount++
                name.startsWith("assets/") && !entry.isDirectory -> assetEntryCount++
                name.startsWith("lib/") -> {
                    val parts = name.split('/')
                    if (parts.size >= 3) nativeLibAbis += parts[1]
                }
                name.startsWith("res/") -> {
                    val parts = name.split('/')
                    if (parts.size >= 2) {
                        resFolders[parts[1]] = (resFolders[parts[1]] ?: 0) + 1
                    }
                    if (!entry.isDirectory && sampleResEntries.size < 16) {
                        sampleResEntries += name
                    }
                }
            }
        }
    }

    val resourceFolderSummary = resFolders.entries
        .sortedByDescending { it.value }
        .take(12)
        .map { "${it.key} (${it.value})" }

    return ZipMeta(
        dexCount = dexCount,
        entryCount = entryCount,
        hasManifest = hasManifest,
        manifestSizeBytes = manifestSizeBytes,
        hasResourcesArsc = hasResourcesArsc,
        xmlEntryCount = xmlEntryCount,
        assetEntryCount = assetEntryCount,
        nativeLibAbis = nativeLibAbis.toList(),
        resourceFolderSummary = resourceFolderSummary,
        sampleResourceEntries = sampleResEntries
    )
}

private fun readArchivePackageInfo(packageManager: PackageManager, apkFile: File): PackageInfo? {
    val flagsLong = (PackageManager.GET_PERMISSIONS.toLong()) or
        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES.toLong() else PackageManager.GET_SIGNATURES.toLong()) or
        PackageManager.GET_ACTIVITIES.toLong() or
        PackageManager.GET_SERVICES.toLong() or
        PackageManager.GET_RECEIVERS.toLong() or
        PackageManager.GET_PROVIDERS.toLong()

    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        packageManager.getPackageArchiveInfo(
            apkFile.absolutePath,
            PackageManager.PackageInfoFlags.of(flagsLong)
        )
    } else {
        @Suppress("DEPRECATION")
        packageManager.getPackageArchiveInfo(apkFile.absolutePath, flagsLong.toInt())
    }
}

private fun extractSignerDigests(packageInfo: PackageInfo?): List<String> {
    if (packageInfo == null) return emptyList()

    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        packageInfo.signingInfo?.apkContentsSigners?.map { signature ->
            digestBytes(signature.toByteArray(), "SHA-256")
        }.orEmpty()
    } else {
        @Suppress("DEPRECATION")
        packageInfo.signatures?.map { signature ->
            digestBytes(signature.toByteArray(), "SHA-256")
        }.orEmpty()
    }
}

private fun digestFile(file: File, algorithm: String): String {
    val digest = MessageDigest.getInstance(algorithm)
    file.inputStream().buffered().use { input ->
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            digest.update(buffer, 0, read)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

private fun digestBytes(bytes: ByteArray, algorithm: String): String {
    val digest = MessageDigest.getInstance(algorithm)
    digest.update(bytes)
    return digest.digest().joinToString("") { "%02x".format(it) }
}
