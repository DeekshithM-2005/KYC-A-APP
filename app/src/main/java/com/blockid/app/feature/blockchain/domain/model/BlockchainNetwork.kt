package com.blockid.app.feature.blockchain.domain.model

/**
 * Supported blockchain network configuration.
 */
data class BlockchainNetwork(
    val chainId: Long = 11155111L,
    val name: String = "Sepolia Testnet",
    val symbol: String = "SEP",
    val rpcUrl: String,
    val blockExplorerUrl: String = "https://sepolia.etherscan.io",
    val isTestnet: Boolean = true,
) {
    companion object {
        val Sepolia = BlockchainNetwork(
            chainId = 11155111L,
            name = "Sepolia Testnet",
            symbol = "SEP",
            rpcUrl = "https://ethereum-sepolia-rpc.publicnode.com",
            blockExplorerUrl = "https://sepolia.etherscan.io",
            isTestnet = true,
        )
    }
}
