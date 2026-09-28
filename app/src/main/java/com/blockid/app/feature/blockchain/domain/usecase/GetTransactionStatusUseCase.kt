package com.blockid.app.feature.blockchain.domain.usecase

import com.blockid.app.feature.blockchain.domain.model.TransactionState
import com.blockid.app.feature.blockchain.domain.repository.BlockchainRepository
import javax.inject.Inject

/**
 * Polls or reads transaction status on Sepolia.
 */
class GetTransactionStatusUseCase @Inject constructor(
    private val repository: BlockchainRepository,
) {
    suspend operator fun invoke(txHash: String, recordId: String): Result<TransactionState> {
        return repository.pollTransactionStatus(txHash, recordId)
    }

    fun reset() {
        repository.resetTransactionState()
    }
}
