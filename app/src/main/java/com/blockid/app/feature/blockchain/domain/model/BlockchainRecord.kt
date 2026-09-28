package com.blockid.app.feature.blockchain.domain.model

/**
 * On-chain KYC verification record domain model.
 * Contains only non-PII cryptographic metadata.
 */
data class BlockchainRecord(
    val recordId: String,
    val ownerAddress: String,
    val documentHash: String,
    val ipfsCid: String,
    val timestamp: Long,
    val status: String,
    val version: Long = 1L,
    val transactionHash: String? = null,
) {
    val shortenedHash: String
        get() = if (documentHash.length > 12) "${documentHash.take(6)}...${documentHash.takeLast(4)}" else documentHash

    val shortenedAddress: String
        get() = if (ownerAddress.length > 10) "${ownerAddress.take(6)}...${ownerAddress.takeLast(4)}" else ownerAddress
}
