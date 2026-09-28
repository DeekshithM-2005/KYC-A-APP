package com.blockid.app.feature.access.domain.usecase

import com.blockid.app.feature.access.domain.model.AccessPermission
import com.blockid.app.feature.access.domain.repository.AccessRepository
import com.blockid.app.feature.blockchain.domain.repository.BlockchainRepository
import javax.inject.Inject

import com.blockid.app.feature.blockchain.domain.model.BlockchainState

class ApproveAccessRequestUseCase @Inject constructor(
    private val accessRepository: AccessRepository,
    private val blockchainRepository: BlockchainRepository,
) {
    suspend operator fun invoke(
        requestId: String,
        onChainPermissionId: String? = null,
        recordId: String? = null,
    ): Result<AccessPermission> {
        var txHash: String? = null

        // If on-chain permission ID is supplied and user has wallet connected, execute on Sepolia
        val isConnected = blockchainRepository.blockchainState.value is BlockchainState.Connected
        if (!onChainPermissionId.isNullOrBlank() && isConnected) {
            val bcResult = blockchainRepository.grantAccess(onChainPermissionId)
            if (bcResult.isSuccess) {
                txHash = bcResult.getOrNull()
            }
        }

        return accessRepository.approveAccessRequest(
            requestId = requestId,
            blockchainTxHash = txHash,
            blockchainRecordId = recordId,
        )
    }
}
