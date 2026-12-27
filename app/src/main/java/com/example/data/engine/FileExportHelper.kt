package com.example.data.engine

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID

/**
 * Manages safe internal file storage, Photo Picker image copying, and official Android FileProvider sharing.
 */
object FileExportHelper {

    fun imagesDir(context: Context): File =
        File(context.filesDir, "images").apply { mkdirs() }

    fun exportsDir(context: Context): File =
        File(context.filesDir, "exports").apply { mkdirs() }

    fun cacheExportsDir(context: Context): File =
        File(context.cacheDir, "exports").apply { mkdirs() }

    fun sanitizeFileName(raw: String, fallback: String = "document"): String {
        val cleaned = raw.trim()
            .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
            .replace(Regex("\\s+"), "_")
            .trim('.', '_')
            .take(80)
        return cleaned.ifBlank { fallback }
    }

    fun copyUriToInternalImage(context: Context, uri: Uri): File? {
        return try {
            val mime = context.contentResolver.getType(uri).orEmpty()
            val ext = when {
                mime.contains("png") -> "png"
                mime.contains("webp") -> "webp"
                else -> "jpg"
            }
            val dest = File(imagesDir(context), "img_${UUID.randomUUID()}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            if (dest.length() == 0L) {
                dest.delete()
                null
            } else dest
        } catch (_: Exception) {
            null
        }
    }

    fun copyUriToTempPdf(context: Context, uri: Uri): File? {
        return try {
            val dest = File(cacheExportsDir(context), "imported_${System.currentTimeMillis()}.pdf")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            if (dest.length() == 0L) {
                dest.delete()
                null
            } else dest
        } catch (_: Exception) {
            null
        }
    }

    fun getDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun openExternalUrl(context: Context, url: String): Boolean {
        return try {
            val trimmed = url.trim()
            if (!trimmed.startsWith("http://", true) && !trimmed.startsWith("https://", true)) {
                return false
            }
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
