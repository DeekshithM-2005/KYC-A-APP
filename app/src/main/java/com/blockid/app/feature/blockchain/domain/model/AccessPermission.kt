package com.blockid.app.feature.blockchain.domain.model

enum class AccessStatus {
    PENDING,
    GRANTED,
    DENIED,
    REVOKED,
    EXPIRED,
}

/**
 * Access permission domain model for institutional access control.
 */
data class AccessPermission(
    val permissionId: String,
    val ownerAddress: String,
    val requesterAddress: String,
    val recordId: String,
    val purpose: String,
    val createdAt: Long,
    val expiresAt: Long,
    val status: AccessStatus,
) {
    val shortenedRequester: String
        get() = if (requesterAddress.length > 10) "${requesterAddress.take(6)}...${requesterAddress.takeLast(4)}" else requesterAddress

    val isExpired: Boolean
        get() = System.currentTimeMillis() / 1000 > expiresAt
}
