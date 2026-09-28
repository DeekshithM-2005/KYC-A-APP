package com.blockid.app.feature.kyc.data.picker

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.blockid.app.feature.kyc.domain.model.DocumentType
import com.blockid.app.feature.kyc.domain.model.SelectedDocument
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Document Picker Helper.
 *
 * Reads file metadata and bytes from a content URI returned by
 * ActivityResultContracts.OpenDocument() or TakePicture().
 *
 * Uses modern Android scoped-storage APIs — no broad filesystem permissions.
 * Validates MIME type, file size, and readable content.
 */
@Singleton
class DocumentPickerHelper @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    companion object {
        /** Supported MIME types for document selection. */
        val SUPPORTED_MIME_TYPES = arrayOf(
            "application/pdf",
            "image/jpeg",
            "image/png",
        )

        /** MIME filter for ActivityResultContracts.OpenDocument */
        val DOCUMENT_MIME_FILTER = SUPPORTED_MIME_TYPES
    }

    /**
     * Reads and validates a document from a content URI.
     *
     * @param uri Content URI from file picker or camera.
     * @return Result containing [SelectedDocument] or validation error.
     */
    fun readDocument(uri: Uri): Result<SelectedDocument> {
        return try {
            val contentResolver = context.contentResolver

            // 1. Resolve MIME type (don't trust file extension alone)
            val mimeType = resolveMimeType(contentResolver, uri)
                ?: return Result.failure(Exception("Unable to determine file type."))

            if (mimeType !in SUPPORTED_MIME_TYPES) {
                return Result.failure(
                    Exception("That document type isn't supported. Please use PDF, JPEG, or PNG."),
                )
            }

            // 2. Get file metadata
            val (fileName, fileSize) = getFileMetadata(contentResolver, uri)
                ?: return Result.failure(Exception("Unable to read this file."))

            // 3. Validate file size
            if (fileSize <= 0) {
                return Result.failure(Exception("The selected file is empty."))
            }

            if (fileSize > DocumentType.MAX_FILE_SIZE_BYTES) {
                val maxMb = DocumentType.MAX_FILE_SIZE_BYTES / (1024 * 1024)
                return Result.failure(
                    Exception("Maximum file size is $maxMb MB. This file is too large."),
                )
            }

            // 4. Read file bytes
            val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return Result.failure(Exception("Unable to read this file."))

            // 5. Validate readable content (basic magic byte check)
            if (bytes.isEmpty()) {
                return Result.failure(Exception("The selected file is empty."))
            }

            if (!isValidFileContent(bytes, mimeType)) {
                return Result.failure(
                    Exception("The file content doesn't match the expected format."),
                )
            }

            Result.success(
                SelectedDocument(
                    uri = uri.toString(),
                    fileName = fileName,
                    mimeType = mimeType,
                    fileSize = fileSize,
                    bytes = bytes,
                ),
            )
        } catch (e: SecurityException) {
            Result.failure(Exception("Permission denied. Unable to access this file."))
        } catch (e: OutOfMemoryError) {
            Result.failure(Exception("This file is too large to process on this device."))
        } catch (e: Exception) {
            Result.failure(Exception("Unable to read this file."))
        }
    }

    /**
     * Resolves MIME type from content resolver, not from file extension.
     */
    private fun resolveMimeType(contentResolver: ContentResolver, uri: Uri): String? {
        // Primary: content resolver MIME type
        val resolvedMime = contentResolver.getType(uri)
        if (resolvedMime != null) return resolvedMime

        // Fallback: extension-based (less reliable, but better than nothing)
        val extension = MimeTypeMap.getFileExtensionFromUrl(uri.toString())
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
    }

    /**
     * Extracts file name and size from the content URI cursor.
     */
    private fun getFileMetadata(contentResolver: ContentResolver, uri: Uri): Pair<String, Long>? {
        return try {
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)

                    val name = if (nameIndex >= 0) cursor.getString(nameIndex) else "document"
                    val size = if (sizeIndex >= 0) cursor.getLong(sizeIndex) else 0L

                    Pair(name, size)
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Basic magic-byte validation to ensure file content matches claimed MIME type.
     */
    private fun isValidFileContent(bytes: ByteArray, mimeType: String): Boolean {
        if (bytes.size < 4) return false

        return when (mimeType) {
            "application/pdf" -> {
                // PDF magic bytes: %PDF
                bytes[0] == 0x25.toByte() &&
                    bytes[1] == 0x50.toByte() &&
                    bytes[2] == 0x44.toByte() &&
                    bytes[3] == 0x46.toByte()
            }

            "image/jpeg" -> {
                // JPEG magic bytes: FF D8 FF
                bytes[0] == 0xFF.toByte() &&
                    bytes[1] == 0xD8.toByte() &&
                    bytes[2] == 0xFF.toByte()
            }

            "image/png" -> {
                // PNG magic bytes: 89 50 4E 47
                bytes[0] == 0x89.toByte() &&
                    bytes[1] == 0x50.toByte() &&
                    bytes[2] == 0x4E.toByte() &&
                    bytes[3] == 0x47.toByte()
            }

            else -> true // Allow other types through (they passed MIME check)
        }
    }
}
