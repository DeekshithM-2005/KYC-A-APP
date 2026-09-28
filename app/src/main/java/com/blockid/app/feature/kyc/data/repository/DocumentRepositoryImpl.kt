package com.blockid.app.feature.kyc.data.repository

import com.blockid.app.feature.auth.domain.SessionManager
import com.blockid.app.feature.kyc.data.dto.CreateDocumentRequest
import com.blockid.app.feature.kyc.data.remote.KycDtoMapper.toDomain
import com.blockid.app.feature.kyc.data.remote.KycSupabaseService
import com.blockid.app.feature.kyc.domain.model.KycDocument
import com.blockid.app.feature.kyc.domain.repository.DocumentRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Document Repository Implementation.
 *
 * Manages document metadata records in Supabase.
 * File bytes are handled separately by [SecureUploadRepository].
 */
@Singleton
class DocumentRepositoryImpl @Inject constructor(
    private val supabaseService: KycSupabaseService,
    private val sessionManager: SessionManager,
) : DocumentRepository {

    override suspend fun addDocument(
        submissionId: String,
        documentType: String,
        originalFileName: String,
        mimeType: String,
        fileSize: Long,
    ): Result<KycDocument> {
        val userId = sessionManager.currentSession?.user?.id
            ?: return Result.failure(Exception("Not authenticated"))

        val request = CreateDocumentRequest(
            submissionId = submissionId,
            userId = userId,
            documentType = documentType,
            originalFileName = originalFileName,
            mimeType = mimeType,
            fileSize = fileSize,
        )

        return supabaseService.createDocument(request).map { it.toDomain() }
    }

    override suspend fun getDocuments(submissionId: String): Result<List<KycDocument>> {
        return supabaseService.getDocuments(submissionId).map { dtos ->
            dtos.map { it.toDomain() }
        }
    }

    override suspend fun getDocumentDetails(documentId: String): Result<KycDocument> {
        return supabaseService.getDocument(documentId).map { it.toDomain() }
    }

    override suspend fun deleteDocument(documentId: String): Result<Unit> {
        return supabaseService.deleteDocument(documentId)
    }
}
