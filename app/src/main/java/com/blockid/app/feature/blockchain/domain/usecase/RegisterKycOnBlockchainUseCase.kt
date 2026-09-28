package com.blockid.app.feature.blockchain.domain.usecase

import com.blockid.app.feature.blockchain.domain.repository.BlockchainRepository
import javax.inject.Inject

/**
 * Registers an encrypted KYC document's cryptographic proof on Ethereum Sepolia KYCRegistry.
 * Only stores SHA-256 hash and IPFS CID. Never stores personal identifiable information.
 */
class RegisterKycOnBlockchainUseCase @Inject constructor(
    private val repository: BlockchainRepository,
) {
    suspend operator fun invoke(
        recordId: String,
        documentType: String,
        documentHash: String,
        ipfsCid: String,
        kycSubmissionId: String? = null,
    ): Result<String> {
        require(recordId.isNotBlank()) { "Record ID cannot be blank" }
        require(documentHash.isNotBlank()) { "Document hash cannot be blank" }
        require(ipfsCid.isNotBlank()) { "IPFS CID cannot be blank" }

        return repository.registerKycRecord(
            recordId = recordId,
            documentType = documentType,
            documentHash = documentHash,
            ipfsCid = ipfsCid,
            kycSubmissionId = kycSubmissionId,
        )
    }
}
