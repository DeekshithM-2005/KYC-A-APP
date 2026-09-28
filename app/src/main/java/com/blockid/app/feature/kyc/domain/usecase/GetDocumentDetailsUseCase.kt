package com.blockid.app.feature.kyc.domain.usecase

import com.blockid.app.feature.kyc.domain.model.KycDocument
import com.blockid.app.feature.kyc.domain.repository.DocumentRepository
import javax.inject.Inject

/**
 * Retrieves detailed metadata for a specific encrypted KYC document.
 */
class GetDocumentDetailsUseCase @Inject constructor(
    private val documentRepository: DocumentRepository,
) {
    suspend operator fun invoke(documentId: String): Result<KycDocument> {
        return documentRepository.getDocumentDetails(documentId)
    }
}
