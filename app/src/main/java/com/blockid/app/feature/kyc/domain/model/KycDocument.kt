package com.blockid.app.feature.kyc.domain.model

/**
 * KYC document domain model.
 *
 * Contains metadata about an encrypted document stored on IPFS.
 * Plaintext document content is NEVER stored in this model.
 */
data class KycDocument(
    val id: String,
    val submissionId: String,
    val userId: String,
    val documentType: DocumentType,
    val originalFileName: String,
    val mimeType: String,
    val fileSize: Long,
    val encryptedSize: Long? = null,
    val sha256Hash: String? = null,
    val ipfsCid: String? = null,
    val encryptionVersion: String = "v1",
    val storageStatus: StorageStatus = StorageStatus.LOCAL,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    /** Shortened SHA-256 hash for display: first4...last4 */
    val shortenedHash: String?
        get() = sha256Hash?.let { hash ->
            if (hash.length > 8) "${hash.take(4)}...${hash.takeLast(4)}"
            else hash
        }

    /** Shortened IPFS CID for display: first4...last4 */
    val shortenedCid: String?
        get() = ipfsCid?.let { cid ->
            if (cid.length > 8) "${cid.take(4)}...${cid.takeLast(4)}"
            else cid
        }

    /** Human-readable file size */
    val formattedFileSize: String
        get() = when {
            fileSize < 1024 -> "$fileSize B"
            fileSize < 1024 * 1024 -> "${fileSize / 1024} KB"
            else -> String.format("%.1f MB", fileSize / (1024.0 * 1024.0))
        }
}
