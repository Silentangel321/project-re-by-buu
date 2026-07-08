package com.honneybuu.tool.ui.utils

import org.json.JSONArray
import org.json.JSONObject

fun buildApkReportMarkdown(apk: ApkAnalysis): String {
    return buildString {
        appendLine("# BUU TOOL APK Report")
        appendLine()
        appendLine("## Datei")
        appendLine("- Name: ${apk.fileName}")
        appendLine("- URI: ${apk.sourceUri}")
        appendLine("- Größe: ${formatBytes(apk.fileSizeBytes)}")
        appendLine("- SHA-256: ${apk.sha256}")
        appendLine()
        appendLine("## Paketinformationen")
        appendLine("- App: ${apk.appLabel ?: "—"}")
        appendLine("- Package: ${apk.packageName ?: "—"}")
        appendLine("- Version: ${apk.versionName ?: "—"}")
        appendLine("- VersionCode: ${apk.versionCode?.toString() ?: "—"}")
        appendLine("- minSdk: ${apk.minSdk?.toString() ?: "—"}")
        appendLine("- targetSdk: ${apk.targetSdk?.toString() ?: "—"}")
        appendLine("- Debuggable: ${if (apk.isDebuggable) "ja" else "nein"}")
        appendLine("- TestOnly: ${if (apk.isTestOnly) "ja" else "nein"}")
        appendLine()
        appendLine("## Manifest / Komponenten")
        appendLine("- Manifest vorhanden: ${if (apk.hasManifest) "ja" else "nein"}")
        appendLine("- Manifest-Größe: ${formatBytes(apk.manifestSizeBytes)}")
        appendLine("- Activities: ${apk.activityCount}")
        appendLine("- Services: ${apk.serviceCount}")
        appendLine("- Receiver: ${apk.receiverCount}")
        appendLine("- Provider: ${apk.providerCount}")
        appendLine()
        appendLine("### Beispiel Activities")
        if (apk.activityNames.isEmpty()) appendLine("- Keine") else apk.activityNames.forEach { appendLine("- $it") }
        appendLine()
        appendLine("### Beispiel Services")
        if (apk.serviceNames.isEmpty()) appendLine("- Keine") else apk.serviceNames.forEach { appendLine("- $it") }
        appendLine()
        appendLine("## Archiv / Ressourcen")
        appendLine("- ZIP-Einträge: ${apk.entryCount}")
        appendLine("- DEX-Dateien: ${apk.dexCount}")
        appendLine("- XML-Einträge: ${apk.xmlEntryCount}")
        appendLine("- Assets-Einträge: ${apk.assetEntryCount}")
        appendLine("- resources.arsc: ${if (apk.hasResourcesArsc) "ja" else "nein"}")
        appendLine("- Native ABIs: ${if (apk.nativeLibAbis.isEmpty()) "—" else apk.nativeLibAbis.joinToString()} ")
        appendLine()
        appendLine("### Resource-Gruppen")
        if (apk.resourceFolderSummary.isEmpty()) {
            appendLine("- Keine Ressourcenübersicht verfügbar")
        } else {
            apk.resourceFolderSummary.forEach { appendLine("- $it") }
        }
        appendLine()
        appendLine("### Beispiel-Ressourcen")
        if (apk.sampleResourceEntries.isEmpty()) {
            appendLine("- Keine Beispiel-Ressourcen verfügbar")
        } else {
            apk.sampleResourceEntries.forEach { appendLine("- $it") }
        }
        appendLine()
        appendLine("## Berechtigungen")
        if (apk.requestedPermissions.isEmpty()) {
            appendLine("- Keine Berechtigungen verfügbar")
        } else {
            apk.requestedPermissions.forEach { appendLine("- $it") }
        }
        appendLine()
        appendLine("## Signer SHA-256")
        if (apk.signerSha256.isEmpty()) {
            appendLine("- Keine Signaturdaten verfügbar")
        } else {
            apk.signerSha256.forEach { appendLine("- $it") }
        }
    }
}

fun buildApkReportText(apk: ApkAnalysis): String {
    return buildString {
        appendLine("BUU TOOL APK REPORT")
        appendLine("===================")
        appendLine("Datei: ${apk.fileName}")
        appendLine("URI: ${apk.sourceUri}")
        appendLine("Größe: ${formatBytes(apk.fileSizeBytes)}")
        appendLine("SHA-256: ${apk.sha256}")
        appendLine()
        appendLine("App: ${apk.appLabel ?: "—"}")
        appendLine("Package: ${apk.packageName ?: "—"}")
        appendLine("Version: ${apk.versionName ?: "—"}")
        appendLine("VersionCode: ${apk.versionCode?.toString() ?: "—"}")
        appendLine("minSdk/targetSdk: ${apk.minSdk ?: "—"} / ${apk.targetSdk ?: "—"}")
        appendLine("Debuggable: ${apk.isDebuggable}")
        appendLine("TestOnly: ${apk.isTestOnly}")
        appendLine()
        appendLine("Activities: ${apk.activityCount}")
        appendLine("Services: ${apk.serviceCount}")
        appendLine("Receivers: ${apk.receiverCount}")
        appendLine("Providers: ${apk.providerCount}")
        appendLine("ZIP entries: ${apk.entryCount}")
        appendLine("DEX count: ${apk.dexCount}")
        appendLine("XML entries: ${apk.xmlEntryCount}")
        appendLine("Assets: ${apk.assetEntryCount}")
        appendLine("resources.arsc: ${apk.hasResourcesArsc}")
        appendLine("ABIs: ${apk.nativeLibAbis.joinToString().ifBlank { "—" }}")
    }
}

fun buildApkReportHtml(apk: ApkAnalysis): String {
    fun esc(value: String?) = value?.replace("&", "&amp;")?.replace("<", "&lt;")?.replace(">", "&gt;") ?: "—"
    return buildString {
        appendLine("<!DOCTYPE html>")
        appendLine("<html><head><meta charset=\"utf-8\"><title>BUU TOOL APK Report</title>")
        appendLine("<style>body{font-family:Arial,sans-serif;background:#111118;color:#f3f1f8;padding:24px}h1,h2{color:#ffffff}.card{background:#1a1a22;border-radius:14px;padding:16px;margin:12px 0}code{word-break:break-all}</style>")
        appendLine("</head><body>")
        appendLine("<h1>BUU TOOL APK Report</h1>")
        appendLine("<div class='card'><h2>Datei</h2><p><b>Name:</b> ${esc(apk.fileName)}<br><b>URI:</b> ${esc(apk.sourceUri)}<br><b>Größe:</b> ${esc(formatBytes(apk.fileSizeBytes))}<br><b>SHA-256:</b> <code>${esc(apk.sha256)}</code></p></div>")
        appendLine("<div class='card'><h2>Paket</h2><p><b>App:</b> ${esc(apk.appLabel)}<br><b>Package:</b> ${esc(apk.packageName)}<br><b>Version:</b> ${esc(apk.versionName)}<br><b>VersionCode:</b> ${esc(apk.versionCode?.toString())}</p></div>")
        appendLine("<div class='card'><h2>Komponenten</h2><p><b>Activities:</b> ${apk.activityCount}<br><b>Services:</b> ${apk.serviceCount}<br><b>Receivers:</b> ${apk.receiverCount}<br><b>Providers:</b> ${apk.providerCount}</p></div>")
        appendLine("<div class='card'><h2>Security</h2><p><b>Permissions:</b> ${apk.requestedPermissions.size}<br><b>Signer:</b> ${apk.signerSha256.size}<br><b>Debuggable:</b> ${apk.isDebuggable}<br><b>TestOnly:</b> ${apk.isTestOnly}</p></div>")
        appendLine("</body></html>")
    }
}

fun buildApkReportJson(apk: ApkAnalysis): String {
    val json = JSONObject().apply {
        put("fileName", apk.fileName)
        put("sourceUri", apk.sourceUri)
        put("fileSizeBytes", apk.fileSizeBytes)
        put("sha256", apk.sha256)
        put("packageName", apk.packageName)
        put("appLabel", apk.appLabel)
        put("versionName", apk.versionName)
        put("versionCode", apk.versionCode)
        put("minSdk", apk.minSdk)
        put("targetSdk", apk.targetSdk)
        put("isDebuggable", apk.isDebuggable)
        put("isTestOnly", apk.isTestOnly)
        put("dexCount", apk.dexCount)
        put("entryCount", apk.entryCount)
        put("hasManifest", apk.hasManifest)
        put("manifestSizeBytes", apk.manifestSizeBytes)
        put("hasResourcesArsc", apk.hasResourcesArsc)
        put("xmlEntryCount", apk.xmlEntryCount)
        put("assetEntryCount", apk.assetEntryCount)
        put("activityCount", apk.activityCount)
        put("serviceCount", apk.serviceCount)
        put("receiverCount", apk.receiverCount)
        put("providerCount", apk.providerCount)
        put("requestedPermissions", JSONArray(apk.requestedPermissions))
        put("signerSha256", JSONArray(apk.signerSha256))
        put("activityNames", JSONArray(apk.activityNames))
        put("serviceNames", JSONArray(apk.serviceNames))
        put("receiverNames", JSONArray(apk.receiverNames))
        put("providerNames", JSONArray(apk.providerNames))
        put("nativeLibAbis", JSONArray(apk.nativeLibAbis))
        put("resourceFolderSummary", JSONArray(apk.resourceFolderSummary))
        put("sampleResourceEntries", JSONArray(apk.sampleResourceEntries))
    }
    return json.toString(2)
}
