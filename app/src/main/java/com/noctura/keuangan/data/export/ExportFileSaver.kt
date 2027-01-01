package com.noctura.keuangan.data.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File

data class SavedExportResult(
    val fileName: String,
    val displayLocation: String,
    val shareUri: Uri
)

object ExportFileSaver {

    fun saveAndPrepareShare(
        context: Context,
        fileName: String,
        jsonContent: String
    ): SavedExportResult {
        val bytes = jsonContent.toByteArray(Charsets.UTF_8)

        // 1. Always write a copy in cache/exports for reliable FileProvider share intent on API 26+
        val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val shareFile = File(cacheDir, fileName)
        shareFile.writeBytes(bytes)
        val shareUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            shareFile
        )

        // 2. Save a persistent copy to Downloads (API 29+ via MediaStore, API 26-28 via app external Downloads)
        val displayLocation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/json")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                    out.flush()
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Download/$fileName"
            } else {
                shareFile.absolutePath
            }
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: cacheDir
            if (!dir.exists()) dir.mkdirs()
            val target = File(dir, fileName)
            target.writeBytes(bytes)
            target.absolutePath
        }

        return SavedExportResult(
            fileName = fileName,
            displayLocation = displayLocation,
            shareUri = shareUri
        )
    }

    fun createShareIntent(uri: Uri, fileName: String): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
