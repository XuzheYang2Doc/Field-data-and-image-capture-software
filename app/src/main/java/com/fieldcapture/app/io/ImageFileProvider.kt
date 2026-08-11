package com.fieldcapture.app.io

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.fieldcapture.app.BuildConfig
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

class ImageFileProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun getType(uri: Uri): String {
        val explicitMime = uri.getQueryParameter("mime").orEmpty()
        if (explicitMime.isNotBlank()) return explicitMime
        val extension = resolveFile(uri).extension.lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) ?: when (extension) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "csv" -> "text/csv"
            "zip" -> "application/zip"
            else -> "application/octet-stream"
        }
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? {
        val file = resolveFile(uri)
        val columns = projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        return MatrixCursor(columns, 1).apply {
            addRow(columns.map { column ->
                when (column) {
                    OpenableColumns.DISPLAY_NAME -> file.name
                    OpenableColumns.SIZE -> file.length()
                    else -> null
                }
            }.toTypedArray())
        }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val file = resolveFile(uri)
        file.parentFile?.mkdirs()
        val flags = if (mode.contains("w")) {
            ParcelFileDescriptor.MODE_READ_WRITE or
                ParcelFileDescriptor.MODE_CREATE or
                ParcelFileDescriptor.MODE_TRUNCATE
        } else {
            ParcelFileDescriptor.MODE_READ_ONLY
        }
        return ParcelFileDescriptor.open(file, flags)
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0

    private fun resolveFile(uri: Uri): File {
        val rawPath = uri.getQueryParameter("path").orEmpty()
        if (rawPath.isBlank()) throw FileNotFoundException("Missing image path")
        val context = context ?: throw FileNotFoundException("Missing context")
        return try {
            val target = File(rawPath).canonicalFile
            val roots = listOfNotNull(
                context.filesDir,
                context.cacheDir,
                context.getExternalFilesDir(null),
                context.externalCacheDir
            ).map { it.canonicalFile }
            if (roots.any { target.isInside(it) }) target else throw FileNotFoundException("Image path is outside app storage")
        } catch (error: IOException) {
            throw FileNotFoundException("Invalid image path")
        }
    }

    private fun File.isInside(base: File): Boolean {
        val targetPath = canonicalPath
        val basePath = base.canonicalPath
        return targetPath == basePath || targetPath.startsWith(basePath + File.separator)
    }

    companion object {
        fun uriForFile(file: File, mime: String? = null): Uri {
            return Uri.Builder()
                .scheme("content")
                .authority(BuildConfig.APPLICATION_ID + ".files")
                .appendPath("capture")
                .appendQueryParameter("path", file.absolutePath)
                .apply { if (!mime.isNullOrBlank()) appendQueryParameter("mime", mime) }
                .build()
        }
    }
}
