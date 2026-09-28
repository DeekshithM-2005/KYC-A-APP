package com.blockid.app.feature.kyc.domain.usecase

import com.blockid.app.feature.kyc.domain.model.UploadProgress
import com.blockid.app.feature.kyc.domain.repository.SecureUploadRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Orchestrates the full secure document upload pipeline.
 * Delegates to [SecureUploadRepository] which emits real progress.
 */
class UploadDocumentUseCase @Inject constructor(
    private val secureUploadRepository: SecureUploadRepository,
) {
    operator fun invoke(
        submissionId: String,
        documentType: String,
        fileName: String,
        mimeType: String,
        fileBytes: ByteArray,
    ): Flow<UploadProgress> {
        return secureUploadRepository.uploadDocument(
            submissionId = submissionId,
            documentType = documentType,
            fileName = fileName,
            mimeType = mimeType,
            fileBytes = fileBytes,
        )
    }
}
