package com.blockid.app.feature.kyc.domain.usecase

import com.blockid.app.feature.kyc.domain.model.DocumentType
import com.blockid.app.feature.kyc.domain.model.SelectedDocument
import javax.inject.Inject

/**
 * Validates a selected document before upload.
 *
 * Checks: non-empty, within size limit, supported MIME type.
 * Returns user-friendly error messages — never stack traces.
 */
class ValidateDocumentUseCase @Inject constructor() {

    operator fun invoke(
        document: SelectedDocument,
        documentType: DocumentType,
    ): ValidationResult {
        // 1. Empty file check
        if (document.bytes.isEmpty()) {
            return ValidationResult.Invalid("The selected file is empty.")
        }

        // 2. File size check
        if (document.fileSize > documentType.maxFileSizeBytes) {
            val maxMb = documentType.maxFileSizeBytes / (1024 * 1024)
            return ValidationResult.Invalid("Maximum file size is $maxMb MB.")
        }

        // 3. MIME type check
        if (document.mimeType !in documentType.allowedMimeTypes) {
            val allowed = documentType.allowedMimeTypes.joinToString(", ") { it.substringAfter("/").uppercase() }
            return ValidationResult.Invalid(
                "This document type only accepts: $allowed",
            )
        }

        // 4. File size sanity (at least some bytes)
        if (document.fileSize < 100) {
            return ValidationResult.Invalid("This file appears to be invalid or corrupted.")
        }

        return ValidationResult.Valid
    }
}

/**
 * Result of document validation.
 */
sealed interface ValidationResult {
    data object Valid : ValidationResult
    data class Invalid(val reason: String) : ValidationResult
}
