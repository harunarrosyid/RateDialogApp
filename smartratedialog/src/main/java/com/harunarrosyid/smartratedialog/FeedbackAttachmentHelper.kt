package com.harunarrosyid.smartratedialog

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

internal data class CachedAttachment(
    val filePath: String,
    val contentUri: Uri,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long
) {
    val isImage: Boolean
        get() = mimeType.startsWith("image/", ignoreCase = true)
}

internal sealed interface AttachmentCopyResult {
    data class Success(val attachments: List<CachedAttachment>) : AttachmentCopyResult
    data object SizeLimitExceeded : AttachmentCopyResult
    data object ReadError : AttachmentCopyResult
}

internal object FeedbackAttachmentHelper {

    private const val CACHE_DIR_NAME = "smartrate_attachments"
    private const val STALE_AGE_MS = 24L * 60L * 60L * 1000L
    private const val BUFFER_SIZE = 8192

    fun copyUrisToCache(
        context: Context,
        uris: List<Uri>,
        currentTotalBytes: Long,
        maxTotalBytes: Long
    ): AttachmentCopyResult {
        val appContext = context.applicationContext
        val cacheDir = File(appContext.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }
        cleanupStaleFiles(cacheDir)

        val authority = "${appContext.packageName}.smartratedialog.fileprovider"
        val copied = mutableListOf<CachedAttachment>()
        var runningTotal = currentTotalBytes

        for ((index, uri) in uris.withIndex()) {
            val metadata = queryMetadata(appContext, uri)
            if (metadata.sizeBytes > 0 && runningTotal + metadata.sizeBytes > maxTotalBytes) {
                deleteFiles(copied)
                return AttachmentCopyResult.SizeLimitExceeded
            }

            val sanitizedName = sanitizeFileName(metadata.displayName, metadata.mimeType, index)
            val itemDir = File(cacheDir, "${System.currentTimeMillis()}_$index").apply { mkdirs() }
            val destFile = File(itemDir, sanitizedName)

            try {
                val writtenBytes = copyWithLimit(
                    context = appContext,
                    sourceUri = uri,
                    destFile = destFile,
                    remainingBytes = (maxTotalBytes - runningTotal).coerceAtLeast(0L)
                )
                if (writtenBytes < 0L) {
                    destFile.delete()
                    itemDir.delete()
                    deleteFiles(copied)
                    return AttachmentCopyResult.SizeLimitExceeded
                }
                runningTotal += writtenBytes
                val providerUri = FileProvider.getUriForFile(appContext, authority, destFile)
                copied.add(
                    CachedAttachment(
                        filePath = destFile.absolutePath,
                        contentUri = providerUri,
                        displayName = sanitizedName,
                        mimeType = metadata.mimeType,
                        sizeBytes = writtenBytes
                    )
                )
            } catch (_: Exception) {
                destFile.delete()
                itemDir.delete()
                deleteFiles(copied)
                return AttachmentCopyResult.ReadError
            }
        }

        return AttachmentCopyResult.Success(copied)
    }

    fun deleteAttachmentFile(attachment: CachedAttachment) {
        try {
            val file = File(attachment.filePath)
            val parent = file.parentFile
            file.delete()
            if (parent != null && parent.name != CACHE_DIR_NAME && parent.list()?.isEmpty() == true) {
                parent.delete()
            }
        } catch (_: Exception) {
            // Ignore cleanup failure.
        }
    }

    private fun cleanupStaleFiles(cacheDir: File) {
        val cutoff = System.currentTimeMillis() - STALE_AGE_MS
        cacheDir.listFiles()?.forEach { entry ->
            if (entry.lastModified() < cutoff) {
                entry.deleteRecursively()
            }
        }
    }

    internal fun sanitizeFileName(
        rawName: String?,
        mimeType: String,
        fallbackIndex: Int = 0,
        extensionResolver: (String) -> String? = { mime ->
            runCatching { MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) }.getOrNull()
        }
    ): String {
        val trimmed = rawName
            ?.substringAfterLast('/')
            ?.substringAfterLast('\\')
            ?.replace(Regex("[^A-Za-z0-9._-]"), "_")
            ?.trim('.')
            .orEmpty()

        if (trimmed.isNotEmpty()) {
            return if (trimmed.contains('.')) {
                trimmed
            } else {
                val ext = extensionResolver(mimeType)
                if (!ext.isNullOrBlank()) "$trimmed.$ext" else trimmed
            }
        }

        val ext = extensionResolver(mimeType)
        val base = "attachment_${fallbackIndex + 1}"
        return if (!ext.isNullOrBlank()) "$base.$ext" else base
    }

    private fun deleteFiles(attachments: List<CachedAttachment>) {
        attachments.forEach(::deleteAttachmentFile)
    }

    private data class UriMetadata(
        val displayName: String?,
        val sizeBytes: Long,
        val mimeType: String
    )

    private fun queryMetadata(context: Context, uri: Uri): UriMetadata {
        val cr = context.contentResolver
        var displayName: String? = null
        var sizeBytes = -1L

        try {
            cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                            displayName = cursor.getString(nameIdx)
                        }
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            sizeBytes = cursor.getLong(sizeIdx)
                        }
                    }
                }
        } catch (_: Exception) {
            // Fall back to stream inspection if cursor query fails.
        }

        val detectedMime = cr.getType(uri)
            ?: displayName?.substringAfterLast('.', "")
                ?.takeIf { it.isNotBlank() }
                ?.let { MimeTypeMap.getSingleton().getMimeTypeFromExtension(it.lowercase()) }
            ?: "application/octet-stream"

        return UriMetadata(
            displayName = displayName,
            sizeBytes = sizeBytes,
            mimeType = detectedMime
        )
    }

    @Throws(IOException::class)
    private fun copyWithLimit(
        context: Context,
        sourceUri: Uri,
        destFile: File,
        remainingBytes: Long
    ): Long {
        val input = context.contentResolver.openInputStream(sourceUri)
            ?: throw IOException("Unable to open input stream for $sourceUri")

        var totalWritten = 0L
        input.use { inStream ->
            FileOutputStream(destFile).use { outStream ->
                val buffer = ByteArray(BUFFER_SIZE)
                while (true) {
                    val read = inStream.read(buffer)
                    if (read == -1) break
                    totalWritten += read
                    if (totalWritten > remainingBytes) {
                        return -1L
                    }
                    outStream.write(buffer, 0, read)
                }
                outStream.flush()
            }
        }
        return totalWritten
    }
}
