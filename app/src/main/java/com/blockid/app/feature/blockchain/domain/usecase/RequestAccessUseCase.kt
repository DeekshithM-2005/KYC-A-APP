package com.blockid.app.feature.blockchain.domain.usecase

import com.blockid.app.feature.blockchain.domain.repository.BlockchainRepository
import javax.inject.Inject

/**
 * Requests institutional access to verify an identity record.
 */
class RequestAccessUseCase @Inject constructor(
    private val repository: BlockchainRepository,
) {
    suspend operator fun invoke(
        ownerAddress: String,
        recordId: String,
        purpose: String,
        durationDays: Long = 30L,
    ): Result<String> {
        return repository.requestAccess(
            ownerAddress = ownerAddress,
            recordId = recordId,
            purpose = purpose,
            durationDays = durationDays,
        )
    }
}
