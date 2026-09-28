package com.blockid.app.feature.kyc.domain.repository

import com.blockid.app.feature.kyc.domain.model.KycDocument

/**
 * Document repository interface.
 *
 * Manages document metadata records in Supabase.
 * Does NOT handle the actual file bytes — that is SecureUploadRepository's job.
 */
interface DocumentRepository {

    /**
     * Adds a document metadata record for a submission.
     */
    suspend fun addDocument(
        submissionId: String,
        documentType: String,
        originalFileName: String,
        mimeType: String,
        fileSize: Long,
    ): Result<KycDocument>

    /**
     * Gets all documents for a submission.
     */
    suspend fun getDocuments(submissionId: String): Result<List<KycDocument>>

    /**
     * Gets full details for a single document.
     */
    suspend fun getDocumentDetails(documentId: String): Result<KycDocument>

    /**
     * Soft-deletes a document (marks as REVOKED).
     */
    suspend fun deleteDocument(documentId: String): Result<Unit>
}
