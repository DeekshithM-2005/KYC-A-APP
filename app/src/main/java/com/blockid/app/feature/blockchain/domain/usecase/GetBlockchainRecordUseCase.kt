package com.blockid.app.feature.blockchain.domain.usecase

import com.blockid.app.feature.blockchain.domain.model.BlockchainRecord
import com.blockid.app.feature.blockchain.domain.repository.BlockchainRepository
import javax.inject.Inject

/**
 * Retrieves the cryptographic KYC verification record from the blockchain registry.
 */
class GetBlockchainRecordUseCase @Inject constructor(
    private val repository: BlockchainRepository,
) {
    suspend operator fun invoke(recordId: String): Result<BlockchainRecord?> {
        return repository.getBlockchainRecord(recordId)
    }

    suspend fun getAllForUser(): Result<List<BlockchainRecord>> {
        return repository.getRecordsForUser()
    }
}
