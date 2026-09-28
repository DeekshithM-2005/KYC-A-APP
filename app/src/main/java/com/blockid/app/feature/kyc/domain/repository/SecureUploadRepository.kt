package com.blockid.app.feature.kyc.domain.repository

import com.blockid.app.feature.kyc.domain.model.UploadProgress
import kotlinx.coroutines.flow.Flow

/**
 * Secure upload repository interface.
 *
 * Orchestrates the full upload pipeline:
 * validate → encrypt → hash → upload to Edge Function → register metadata.
 *
 * Emits [UploadProgress] steps as a Flow so the UI can display real progress.
 */
interface SecureUploadRepository {

    /**
     * Executes the full secure upload pipeline for a document.
     *
     * @param submissionId The KYC submission this document belongs to.
     * @param documentType The type of identity document.
     * @param fileName Original file name.
     * @param mimeType MIME type of the file.
     * @param fileBytes Raw document bytes (cleared from memory after encryption).
     * @return Flow of [UploadProgress] states.
     */
    fun uploadDocument(
        submissionId: String,
        documentType: String,
        fileName: String,
        mimeType: String,
        fileBytes: ByteArray,
    ): Flow<UploadProgress>
}
