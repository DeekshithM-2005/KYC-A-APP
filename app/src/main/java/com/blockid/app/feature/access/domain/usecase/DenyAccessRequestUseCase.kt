package com.blockid.app.feature.access.domain.usecase

import com.blockid.app.feature.access.domain.repository.AccessRepository
import javax.inject.Inject

class DenyAccessRequestUseCase @Inject constructor(
    private val accessRepository: AccessRepository,
) {
    suspend operator fun invoke(requestId: String, reason: String? = null): Result<Unit> {
        return accessRepository.denyAccessRequest(requestId, reason)
    }
}
