package com.blockid.app.feature.blockchain.domain.usecase

import com.blockid.app.feature.blockchain.domain.model.BlockchainState
import com.blockid.app.feature.blockchain.domain.repository.BlockchainRepository
import javax.inject.Inject

/**
 * Connects an Ethereum wallet to the Sepolia testnet.
 */
class ConnectWalletUseCase @Inject constructor(
    private val repository: BlockchainRepository,
) {
    suspend operator fun invoke(customAddress: String? = null): Result<BlockchainState.Connected> {
        return repository.connectWallet(customAddress)
    }
}
