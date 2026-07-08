package com.honneybuu.tool.ui.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SimpleDocumentInfo(
    val name: String,
    val mimeType: String,
    val sizeBytes: Long?,
    val uriString: String
)

data class FolderChildEntry(
    val name: String,
    val isDirectory: Boolean,
    val isHidden: Boolean,
    val sizeBytes: Long?,
    val uriString: String,
    val mimeType: String?,
    val lastModified: Long?
)

data class SimpleFolderInfo(
    val displayName: String,
    val uriString: String,
    val childNames: List<String>,
    val childCount: Int,
    val childEntries: List<FolderChildEntry>
)

fun persistUriPermission(context: Context, uri: Uri) {
    runCatching {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )
    }
}

fun queryDocumentInfo(context: Context, uri: Uri): SimpleDocumentInfo {
    var name = "Unbekannte Datei"
    var size: Long? = null

    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0) name = cursor.getString(nameIndex) ?: name
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
            }
        }

    val mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream"
    return SimpleDocumentInfo(
        name = name,
        mimeType = mimeType,
        sizeBytes = size,
        uriString = uri.toString()
    )
}

fun queryFolderInfo(context: Context, uri: Uri): SimpleFolderInfo {
    val tree = DocumentFile.fromTreeUri(context, uri) ?: DocumentFile.fromSingleUri(context, uri)
    val displayName = tree?.name ?: "Ausgewählter Ordner"
    val children = tree?.listFiles().orEmpty()
    val entries = children.mapNotNull { file ->
        val name = file.name ?: return@mapNotNull null
        FolderChildEntry(
            name = name,
            isDirectory = file.isDirectory,
            isHidden = name.startsWith('.'),
            sizeBytes = if (file.isFile) file.length().takeIf { it >= 0 } else null,
            uriString = file.uri.toString(),
            mimeType = file.type,
            lastModified = file.lastModified().takeIf { it > 0 }
        )
    }

    val sortedEntries = entries.sortedWith(
        compareByDescending<FolderChildEntry> { it.isDirectory }.thenBy { it.name.lowercase(Locale.getDefault()) }
    )

    return SimpleFolderInfo(
        displayName = displayName,
        uriString = uri.toString(),
        childNames = sortedEntries.map { it.name }.take(30),
        childCount = children.size,
        childEntries = sortedEntries
    )
}

fun formatBytes(sizeBytes: Long?): String {
    val bytes = sizeBytes ?: return "—"
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.2f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}

fun formatTimestamp(timestamp: Long?): String {
    val value = timestamp ?: return "—"
    return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(value))
}
