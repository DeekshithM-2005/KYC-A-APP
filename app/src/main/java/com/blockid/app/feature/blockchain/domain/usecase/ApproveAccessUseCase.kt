package com.blockid.app.feature.blockchain.domain.usecase

import com.blockid.app.feature.blockchain.domain.repository.BlockchainRepository
import javax.inject.Inject

/**
 * Grants access to an institution after user approval.
 */
class ApproveAccessUseCase @Inject constructor(
    private val repository: BlockchainRepository,
) {
    suspend operator fun invoke(permissionId: String): Result<String> {
        return repository.grantAccess(permissionId)
    }
}
