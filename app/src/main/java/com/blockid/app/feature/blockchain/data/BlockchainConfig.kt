package com.blockid.app.feature.blockchain.data

/**
 * Ethereum Sepolia testnet configuration and smart contract references.
 *
 * All transactions target Sepolia testnet (Chain ID 11155111).
 * Never uses or implies production mainnet.
 */
object BlockchainConfig {
    const val SEPOLIA_CHAIN_ID: Long = 11155111L
    const val SEPOLIA_NETWORK_NAME: String = "Sepolia Testnet"
    const val SEPOLIA_CURRENCY_SYMBOL: String = "SEP"
    const val SEPOLIA_EXPLORER_BASE_URL: String = "https://sepolia.etherscan.io"

    // Primary RPC endpoint with automatic fallbacks for high availability
    val RPC_ENDPOINTS = listOf(
        "https://eth-sepolia.g.alchemy.com/v2/demo",
        "https://ethereum-sepolia-rpc.publicnode.com",
        "https://rpc.sepolia.org",
        "https://sepolia.gateway.tenderly.co"
    )

    // Deployed Smart Contract addresses (configurable / overrideable)
    var kycRegistryAddress: String = "0x5FbDB2315678afecb367f032d93F642f64180aa3"
    var kycAccessControlAddress: String = "0xe7f1725E7734CE288F8367e1Bb143E90bb3F0512"
    var auditTrailAddress: String = "0x9fE46736679d2D9a65F0992F2272dE9f3c7fa6e0"

    fun getTransactionUrl(txHash: String): String = "$SEPOLIA_EXPLORER_BASE_URL/tx/$txHash"
    fun getAddressUrl(address: String): String = "$SEPOLIA_EXPLORER_BASE_URL/address/$address"
    fun getBlockUrl(blockNumber: Long): String = "$SEPOLIA_EXPLORER_BASE_URL/block/$blockNumber"
    fun getContractUrl(contractAddress: String): String = "$SEPOLIA_EXPLORER_BASE_URL/address/$contractAddress"
}
