package com.blockid.app.feature.kyc.domain.model

/**
 * Document storage lifecycle status.
 *
 * Tracks the storage state of a document through the upload pipeline.
 * The client CANNOT set STORED or VERIFIED — those require server confirmation.
 */
enum class StorageStatus(val displayName: String) {
    LOCAL("Local"),
    VALIDATED("Validated"),
    ENCRYPTED("Encrypted"),
    UPLOADING("Uploading"),
    STORED("Stored"),
    FAILED("Failed"),
    REPLACED("Replaced"),
    REVOKED("Revoked");

    val isComplete: Boolean
        get() = this == STORED

    val isFailed: Boolean
        get() = this == FAILED

    companion object {
        fun fromString(value: String): StorageStatus =
            entries.find { it.name == value } ?: LOCAL
    }
}
