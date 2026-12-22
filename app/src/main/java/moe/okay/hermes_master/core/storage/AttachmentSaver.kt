package moe.okay.hermes_master.core.storage

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import moe.okay.hermes_master.core.model.guessMimeFromFileName

/**
 * Saves downloaded agent/workspace files into Android Downloads via [MediaStore] or prepares
 * cached temporary copies for external viewing / sharing via [FileProvider].
 */
object AttachmentSaver {
    private const val SHARE_CACHE_DIR = "shared_attachments"
    private const val MAX_CACHED_FILES = 20

    suspend fun saveToDownloads(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = sanitizeFileName(fileName)
            val resolvedMime = mimeType.ifBlank {
                guessMimeFromFileName(safeName, fallback = "application/octet-stream")
            }
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                put(MediaStore.Downloads.MIME_TYPE, resolvedMime)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("Failed to create MediaStore Downloads entry for $safeName")

            try {
                resolver.openOutputStream(itemUri)?.use { out ->
                    out.write(bytes)
                    out.flush()
                } ?: throw IOException("Failed to open output stream for $safeName")

                val publishValues = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(itemUri, publishValues, null, null)
            } catch (t: Throwable) {
                try {
                    resolver.delete(itemUri, null, null)
                } catch (_: Throwable) {
                    // Preserve original write failure.
                }
                throw t
            }
            safeName
        }
    }

    suspend fun openOrShareFile(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        shareOnly: Boolean = false,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = sanitizeFileName(fileName)
            val resolvedMime = mimeType.ifBlank {
                guessMimeFromFileName(safeName, fallback = "application/octet-stream")
            }
            val dir = File(context.cacheDir, SHARE_CACHE_DIR).apply { mkdirs() }
            pruneOldCacheFiles(dir)
            val targetFile = uniqueCacheFile(dir, safeName).apply {
                writeBytes(bytes)
            }
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                targetFile,
            )

            withContext(Dispatchers.Main) {
                if (shareOnly) {
                    launchShareChooser(context, uri, resolvedMime, safeName)
                } else {
                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, resolvedMime)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(viewIntent)
                    } catch (_: ActivityNotFoundException) {
                        launchShareChooser(context, uri, resolvedMime, safeName)
                    }
                }
            }
        }
    }

    suspend fun readLocalUriBytes(context: Context, uriString: String): Result<ByteArray> =
        withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(uriString)
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IOException("Unable to read local attachment")
            }
        }

    private fun launchShareChooser(
        context: Context,
        uri: Uri,
        mimeType: String,
        title: String,
    ) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun pruneOldCacheFiles(dir: File) {
        val files = dir.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() }.orEmpty()
        if (files.size >= MAX_CACHED_FILES) {
            files.drop(MAX_CACHED_FILES - 1).forEach { file ->
                file.delete()
            }
        }
    }

    private fun uniqueCacheFile(dir: File, safeName: String): File {
        val dotIdx = safeName.lastIndexOf('.')
        val stem = if (dotIdx > 0) safeName.substring(0, dotIdx) else safeName
        val ext = if (dotIdx > 0) safeName.substring(dotIdx) else ""
        val candidate = File(dir, "${System.currentTimeMillis()}_${stem.take(40)}$ext")
        return candidate
    }

    private fun sanitizeFileName(raw: String): String {
        val cleaned = raw.trim()
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("[\\x00-\\x1F:*?\"<>|]+"), "_")
            .trim('.')
        return cleaned.ifBlank { "hermes_attachment" }
    }
}
