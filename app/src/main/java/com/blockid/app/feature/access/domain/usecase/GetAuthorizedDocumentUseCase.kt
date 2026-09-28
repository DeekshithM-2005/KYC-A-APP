package com.blockid.app.feature.access.domain.usecase

import com.blockid.app.feature.access.domain.model.AuthorizedDocumentPayload
import com.blockid.app.feature.access.domain.repository.AccessRepository
import javax.inject.Inject

class GetAuthorizedDocumentUseCase @Inject constructor(
    private val repository: AccessRepository,
) {
    suspend operator fun invoke(
        permissionId: String,
        documentId: String? = null,
    ): Result<AuthorizedDocumentPayload> {
        return repository.getAuthorizedDocument(permissionId, documentId)
    }
}
