package com.blockid.app.feature.access.domain.usecase

import com.blockid.app.feature.access.domain.repository.AccessRepository
import javax.inject.Inject

class GenerateVerificationQrUseCase @Inject constructor(
    private val repository: AccessRepository,
) {
    suspend operator fun invoke(userId: String): Result<String> {
        return repository.generateTemporaryQrToken(userId)
    }
}
