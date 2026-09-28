package com.blockid.app.feature.blockchain.domain.usecase

import com.blockid.app.feature.blockchain.domain.repository.BlockchainRepository
import javax.inject.Inject

/**
 * Revokes institutional access permission on-chain.
 */
class RevokeAccessUseCase @Inject constructor(
    private val repository: BlockchainRepository,
) {
    suspend operator fun invoke(permissionId: String, reason: String = "Revoked by owner"): Result<String> {
        return repository.revokeAccess(permissionId, reason)
    }
}
