package com.blockid.app.feature.blockchain.domain.usecase

import com.blockid.app.feature.blockchain.domain.model.IntegrityVerificationResult
import com.blockid.app.feature.blockchain.domain.repository.BlockchainRepository
import javax.inject.Inject

/**
 * Validates document integrity by cryptographically matching the local document SHA-256 hash
 * against the immutable record anchored on the Ethereum Sepolia KYCRegistry contract.
 */
class VerifyDocumentIntegrityUseCase @Inject constructor(
    private val repository: BlockchainRepository,
) {
    suspend operator fun invoke(
        recordId: String,
        localDocumentHash: String,
    ): Result<IntegrityVerificationResult> {
        require(recordId.isNotBlank()) { "Record ID cannot be blank" }
        require(localDocumentHash.isNotBlank()) { "Local document hash cannot be blank" }

        return repository.verifyDocumentIntegrity(
            recordId = recordId,
            localDocumentHash = localDocumentHash,
        )
    }
}
