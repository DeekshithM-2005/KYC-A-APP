package com.blockid.app.feature.blockchain.domain.model

/**
 * Result of comparing a locally computed SHA-256 document hash
 * against the immutable cryptographic hash anchored in the KYCRegistry smart contract.
 */
data class IntegrityVerificationResult(
    val recordId: String,
    val localHash: String,
    val onChainHash: String,
    val isMatch: Boolean,
    val blockNumber: Long? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = if (isMatch) "VERIFIED" else "TAMPER_DETECTED",
) {
    val shortenedLocalHash: String
        get() = if (localHash.length > 10) "${localHash.take(6)}...${localHash.takeLast(4)}" else localHash

    val shortenedOnChainHash: String
        get() = if (onChainHash.length > 10) "${onChainHash.take(6)}...${onChainHash.takeLast(4)}" else onChainHash
}
