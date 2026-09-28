package com.blockid.app.feature.blockchain.domain.model

/**
 * Controlled state machine representing wallet and network connectivity.
 * Avoids unrelated, conflicting boolean flags.
 */
sealed interface BlockchainState {
    data object Disconnected : BlockchainState
    data object Connecting : BlockchainState
    data class Connected(
        val address: String,
        val network: BlockchainNetwork,
        val balanceFormatted: String? = null,
    ) : BlockchainState {
        val shortenedAddress: String
            get() = if (address.length > 10) "${address.take(6)}...${address.takeLast(4)}" else address
    }
    data class WrongNetwork(
        val currentChainId: Long,
        val expectedNetwork: BlockchainNetwork,
    ) : BlockchainState
    data class Unavailable(val reason: String) : BlockchainState
}
