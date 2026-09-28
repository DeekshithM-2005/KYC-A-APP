package com.blockid.app.feature.kyc.domain.model

/**
 * Extensible document type definitions for KYC submission.
 *
 * Each type specifies its constraints: allowed MIME types,
 * maximum file size, and supported capture methods.
 * The backend validates document_type IDs against this set.
 */
const val DEFAULT_MAX_FILE_SIZE_BYTES: Long = 10L * 1024L * 1024L

enum class DocumentType(
    val id: String,
    val displayName: String,
    val description: String,
    val allowedMimeTypes: Set<String>,
    val maxFileSizeBytes: Long,
    val supportedCaptureMethods: Set<CaptureMethod>,
) {
    AADHAAR(
        id = "AADHAAR",
        displayName = "Aadhaar Card",
        description = "12-digit unique identity number issued by UIDAI",
        allowedMimeTypes = setOf("image/jpeg", "image/png", "application/pdf"),
        maxFileSizeBytes = DEFAULT_MAX_FILE_SIZE_BYTES,
        supportedCaptureMethods = setOf(CaptureMethod.FILE_PICKER, CaptureMethod.CAMERA),
    ),
    PAN(
        id = "PAN",
        displayName = "PAN Card",
        description = "Permanent Account Number issued by Income Tax Department",
        allowedMimeTypes = setOf("image/jpeg", "image/png", "application/pdf"),
        maxFileSizeBytes = DEFAULT_MAX_FILE_SIZE_BYTES,
        supportedCaptureMethods = setOf(CaptureMethod.FILE_PICKER, CaptureMethod.CAMERA),
    ),
    PASSPORT(
        id = "PASSPORT",
        displayName = "Passport",
        description = "Indian or international passport document",
        allowedMimeTypes = setOf("image/jpeg", "image/png", "application/pdf"),
        maxFileSizeBytes = DEFAULT_MAX_FILE_SIZE_BYTES,
        supportedCaptureMethods = setOf(CaptureMethod.FILE_PICKER, CaptureMethod.CAMERA),
    ),
    DRIVING_LICENCE(
        id = "DRIVING_LICENCE",
        displayName = "Driving Licence",
        description = "Valid driving licence issued by RTO",
        allowedMimeTypes = setOf("image/jpeg", "image/png", "application/pdf"),
        maxFileSizeBytes = DEFAULT_MAX_FILE_SIZE_BYTES,
        supportedCaptureMethods = setOf(CaptureMethod.FILE_PICKER, CaptureMethod.CAMERA),
    ),
    VOTER_ID(
        id = "VOTER_ID",
        displayName = "Voter ID",
        description = "Electoral Photo Identity Card (EPIC)",
        allowedMimeTypes = setOf("image/jpeg", "image/png", "application/pdf"),
        maxFileSizeBytes = DEFAULT_MAX_FILE_SIZE_BYTES,
        supportedCaptureMethods = setOf(CaptureMethod.FILE_PICKER, CaptureMethod.CAMERA),
    ),
    OTHER(
        id = "OTHER",
        displayName = "Other Identity Document",
        description = "Any other government-issued identity document",
        allowedMimeTypes = setOf("image/jpeg", "image/png", "application/pdf"),
        maxFileSizeBytes = DEFAULT_MAX_FILE_SIZE_BYTES,
        supportedCaptureMethods = setOf(CaptureMethod.FILE_PICKER, CaptureMethod.CAMERA),
    );

    companion object {
        /** Configurable maximum file size — 10 MB. Single source of truth. */
        const val MAX_FILE_SIZE_BYTES: Long = DEFAULT_MAX_FILE_SIZE_BYTES

        fun fromId(id: String): DocumentType? = entries.find { it.id == id }
    }
}

/**
 * Supported document capture methods.
 */
enum class CaptureMethod {
    FILE_PICKER,
    CAMERA,
}
