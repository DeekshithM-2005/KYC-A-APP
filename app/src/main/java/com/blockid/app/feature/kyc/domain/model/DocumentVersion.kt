package com.blockid.app.feature.kyc.domain.model

/**
 * Document version for audit history.
 *
 * Supports document replacement without destroying previous records.
 */
data class DocumentVersion(
    val id: String,
    val documentId: String,
    val versionNumber: Int,
    val sha256Hash: String,
    val ipfsCid: String,
    val fileSize: Long,
    val encryptedSize: Long? = null,
    val storageStatus: StorageStatus = StorageStatus.STORED,
    val createdAt: Long = System.currentTimeMillis(),
)
