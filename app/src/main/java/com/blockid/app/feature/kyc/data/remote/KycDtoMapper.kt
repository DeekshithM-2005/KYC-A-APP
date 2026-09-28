package com.blockid.app.feature.kyc.data.remote

import com.blockid.app.feature.kyc.data.dto.DocumentDto
import com.blockid.app.feature.kyc.data.dto.KycSubmissionDto
import com.blockid.app.feature.kyc.domain.model.DocumentType
import com.blockid.app.feature.kyc.domain.model.KycDocument
import com.blockid.app.feature.kyc.domain.model.KycStatus
import com.blockid.app.feature.kyc.domain.model.KycSubmission
import com.blockid.app.feature.kyc.domain.model.StorageStatus
import java.time.Instant

/**
 * Mapper functions: Supabase DTO ↔ Domain Model.
 *
 * These mappers ensure the UI layer never sees database DTOs directly.
 */
object KycDtoMapper {

    fun KycSubmissionDto.toDomain(): KycSubmission {
        return KycSubmission(
            id = id,
            userId = userId,
            status = KycStatus.fromString(status),
            clientSubmissionId = clientSubmissionId,
            submittedAt = submittedAt?.toEpochMillis(),
            reviewedAt = reviewedAt?.toEpochMillis(),
            verifiedAt = verifiedAt?.toEpochMillis(),
            rejectedAt = rejectedAt?.toEpochMillis(),
            rejectionReason = rejectionReason,
            createdAt = createdAt?.toEpochMillis() ?: System.currentTimeMillis(),
            updatedAt = updatedAt?.toEpochMillis() ?: System.currentTimeMillis(),
        )
    }

    fun DocumentDto.toDomain(): KycDocument {
        return KycDocument(
            id = id,
            submissionId = submissionId,
            userId = userId,
            documentType = DocumentType.fromId(documentType) ?: DocumentType.OTHER,
            originalFileName = originalFileName,
            mimeType = mimeType,
            fileSize = fileSize,
            encryptedSize = encryptedSize,
            sha256Hash = sha256Hash,
            ipfsCid = ipfsCid,
            encryptionVersion = encryptionVersion ?: "v1",
            storageStatus = StorageStatus.fromString(storageStatus),
            createdAt = createdAt?.toEpochMillis() ?: System.currentTimeMillis(),
            updatedAt = updatedAt?.toEpochMillis() ?: System.currentTimeMillis(),
        )
    }

    /**
     * Parses ISO-8601 timestamp string to epoch millis.
     */
    private fun String.toEpochMillis(): Long? {
        return try {
            Instant.parse(this).toEpochMilli()
        } catch (e: Exception) {
            null
        }
    }
}
