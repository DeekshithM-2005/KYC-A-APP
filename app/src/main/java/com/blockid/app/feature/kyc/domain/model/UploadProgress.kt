package com.blockid.app.feature.kyc.domain.model

/**
 * Upload progress state emitted during the secure upload pipeline.
 *
 * Represents actual processing steps — NO fake percentage progress.
 * When a step is indeterminate, UI should show an indeterminate indicator.
 */
sealed interface UploadProgress {
    val stepIndex: Int
    val stepName: String
    val isIndeterminate: Boolean get() = true

    data object Preparing : UploadProgress {
        override val stepIndex = 0
        override val stepName = "Preparing document"
    }

    data object Validating : UploadProgress {
        override val stepIndex = 1
        override val stepName = "Validating"
    }

    data object Encrypting : UploadProgress {
        override val stepIndex = 2
        override val stepName = "Encrypting"
    }

    data object GeneratingHash : UploadProgress {
        override val stepIndex = 3
        override val stepName = "Generating integrity hash"
    }

    data object Uploading : UploadProgress {
        override val stepIndex = 4
        override val stepName = "Uploading securely"
    }

    data object RegisteringMetadata : UploadProgress {
        override val stepIndex = 5
        override val stepName = "Registering metadata"
    }

    data class Completed(
        val documentId: String,
        val ipfsCid: String,
        val sha256Hash: String,
    ) : UploadProgress {
        override val stepIndex = 6
        override val stepName = "Completed"
        override val isIndeterminate = false
    }

    data class Failed(
        val failedAtStep: Int,
        val errorMessage: String,
        val isRetryable: Boolean = true,
    ) : UploadProgress {
        override val stepIndex = failedAtStep
        override val stepName = "Failed"
        override val isIndeterminate = false
    }

    companion object {
        const val TOTAL_STEPS = 7

        val stepNames = listOf(
            "Preparing document",
            "Validating",
            "Encrypting",
            "Generating integrity hash",
            "Uploading securely",
            "Registering metadata",
            "Completed",
        )
    }
}

/**
 * Selected document from file picker or camera capture.
 * Holds the raw bytes temporarily for processing.
 * Bytes are cleared from memory after encryption.
 */
data class SelectedDocument(
    val uri: String,
    val fileName: String,
    val mimeType: String,
    val fileSize: Long,
    val bytes: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SelectedDocument) return false
        return uri == other.uri && fileName == other.fileName
    }

    override fun hashCode(): Int {
        var result = uri.hashCode()
        result = 31 * result + fileName.hashCode()
        return result
    }
}
