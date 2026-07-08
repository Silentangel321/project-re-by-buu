package com.honneybuu.tool.ui.utils

import android.content.Context
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset

enum class PreviewEncoding(val label: String) {
    AUTO("Auto Detect"),
    UTF8("UTF-8"),
    UTF8_BOM("UTF-8-BOM"),
    UTF16LE("UTF-16LE"),
    UTF16BE("UTF-16BE"),
    ISO_8859_1("ISO-8859-1"),
    WINDOWS_1252("Windows-1252")
}

data class TextPreviewResult(
    val content: String,
    val encodingLabel: String,
    val truncated: Boolean
)

fun readTextPreview(context: Context, uriString: String, encoding: PreviewEncoding): TextPreviewResult {
    val uri = Uri.parse(uriString)
    val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
        val buffer = ByteArray(4096)
        val out = ByteArrayOutputStream()
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            val remaining = (PREVIEW_LIMIT_BYTES + 1) - total
            if (remaining <= 0) break
            val copy = minOf(read, remaining)
            out.write(buffer, 0, copy)
            total += copy
            if (total >= PREVIEW_LIMIT_BYTES + 1) break
        }
        out.toByteArray()
    } ?: error("Datei konnte nicht gelesen werden")

    val truncated = bytes.size > PREVIEW_LIMIT_BYTES
    val data = if (truncated) bytes.copyOf(PREVIEW_LIMIT_BYTES) else bytes

    val (decoded, label) = decodeBytes(data, encoding)
    return TextPreviewResult(
        content = decoded,
        encodingLabel = label,
        truncated = truncated
    )
}

private fun decodeBytes(bytes: ByteArray, encoding: PreviewEncoding): Pair<String, String> {
    return when (encoding) {
        PreviewEncoding.AUTO -> {
            val detected = detectEncoding(bytes)
            decodeBytes(bytes, detected).let { it.first to "${encoding.label} → ${it.second}" }
        }
        PreviewEncoding.UTF8 -> bytes.toString(Charsets.UTF_8) to encoding.label
        PreviewEncoding.UTF8_BOM -> stripBom(bytes, byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())).toString(Charsets.UTF_8) to encoding.label
        PreviewEncoding.UTF16LE -> bytes.toString(Charset.forName("UTF-16LE")) to encoding.label
        PreviewEncoding.UTF16BE -> bytes.toString(Charset.forName("UTF-16BE")) to encoding.label
        PreviewEncoding.ISO_8859_1 -> bytes.toString(Charset.forName("ISO-8859-1")) to encoding.label
        PreviewEncoding.WINDOWS_1252 -> bytes.toString(Charset.forName("windows-1252")) to encoding.label
    }
}

private fun detectEncoding(bytes: ByteArray): PreviewEncoding {
    return when {
        startsWith(bytes, byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())) -> PreviewEncoding.UTF8_BOM
        startsWith(bytes, byteArrayOf(0xFE.toByte(), 0xFF.toByte())) -> PreviewEncoding.UTF16BE
        startsWith(bytes, byteArrayOf(0xFF.toByte(), 0xFE.toByte())) -> PreviewEncoding.UTF16LE
        else -> PreviewEncoding.UTF8
    }
}

private fun startsWith(data: ByteArray, prefix: ByteArray): Boolean {
    if (data.size < prefix.size) return false
    return prefix.indices.all { data[it] == prefix[it] }
}

private fun stripBom(data: ByteArray, bom: ByteArray): ByteArray {
    return if (startsWith(data, bom)) data.copyOfRange(bom.size, data.size) else data
}

private const val PREVIEW_LIMIT_BYTES = 48 * 1024
