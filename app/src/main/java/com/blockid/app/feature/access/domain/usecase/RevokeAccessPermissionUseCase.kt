package com.blockid.app.feature.access.domain.usecase

import com.blockid.app.feature.access.domain.repository.AccessRepository
import com.blockid.app.feature.blockchain.domain.repository.BlockchainRepository
import javax.inject.Inject

import com.blockid.app.feature.blockchain.domain.model.BlockchainState

class RevokeAccessPermissionUseCase @Inject constructor(
    private val accessRepository: AccessRepository,
    private val blockchainRepository: BlockchainRepository,
) {
    suspend operator fun invoke(
        permissionId: String,
        reason: String? = null,
        onChainPermissionId: String? = null,
    ): Result<Unit> {
        var txHash: String? = null

        val isConnected = blockchainRepository.blockchainState.value is BlockchainState.Connected
        if (!onChainPermissionId.isNullOrBlank() && isConnected) {
            val bcResult = blockchainRepository.revokeAccess(onChainPermissionId, reason ?: "User revoked access")
            if (bcResult.isSuccess) {
                txHash = bcResult.getOrNull()
            }
        }

        return accessRepository.revokePermission(
            permissionId = permissionId,
            reason = reason,
            txHash = txHash,
        )
    }
}
