package com.blockid.app.feature.kyc.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Supabase KYC Submission DTO.
 * Maps directly to the kyc_submissions table.
 * NEVER exposed to UI — mapped to domain model via repository.
 */
@Serializable
data class KycSubmissionDto(
    @SerialName("id") val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("status") val status: String,
    @SerialName("client_submission_id") val clientSubmissionId: String? = null,
    @SerialName("submitted_at") val submittedAt: String? = null,
    @SerialName("reviewed_at") val reviewedAt: String? = null,
    @SerialName("verified_at") val verifiedAt: String? = null,
    @SerialName("rejected_at") val rejectedAt: String? = null,
    @SerialName("rejection_reason") val rejectionReason: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

/**
 * Supabase Document DTO.
 * Maps directly to the documents table.
 */
@Serializable
data class DocumentDto(
    @SerialName("id") val id: String,
    @SerialName("submission_id") val submissionId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("document_type") val documentType: String,
    @SerialName("original_file_name") val originalFileName: String,
    @SerialName("mime_type") val mimeType: String,
    @SerialName("file_size") val fileSize: Long,
    @SerialName("encrypted_size") val encryptedSize: Long? = null,
    @SerialName("sha256_hash") val sha256Hash: String? = null,
    @SerialName("ipfs_cid") val ipfsCid: String? = null,
    @SerialName("encryption_version") val encryptionVersion: String? = "v1",
    @SerialName("wrapped_dek") val wrappedDek: String? = null,
    @SerialName("storage_status") val storageStatus: String = "LOCAL",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

/**
 * Supabase Document Version DTO.
 */
@Serializable
data class DocumentVersionDto(
    @SerialName("id") val id: String,
    @SerialName("document_id") val documentId: String,
    @SerialName("version_number") val versionNumber: Int,
    @SerialName("sha256_hash") val sha256Hash: String,
    @SerialName("ipfs_cid") val ipfsCid: String,
    @SerialName("file_size") val fileSize: Long,
    @SerialName("encrypted_size") val encryptedSize: Long? = null,
    @SerialName("storage_status") val storageStatus: String = "STORED",
    @SerialName("created_at") val createdAt: String? = null,
)

/**
 * Request body for creating a new KYC submission.
 */
@Serializable
data class CreateSubmissionRequest(
    @SerialName("user_id") val userId: String,
    @SerialName("status") val status: String = "DRAFT",
    @SerialName("client_submission_id") val clientSubmissionId: String,
)

/**
 * Request body for creating a document record.
 */
@Serializable
data class CreateDocumentRequest(
    @SerialName("submission_id") val submissionId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("document_type") val documentType: String,
    @SerialName("original_file_name") val originalFileName: String,
    @SerialName("mime_type") val mimeType: String,
    @SerialName("file_size") val fileSize: Long,
    @SerialName("storage_status") val storageStatus: String = "LOCAL",
)

/**
 * Request body sent to the submit-kyc Edge Function.
 */
@Serializable
data class SecureUploadRequest(
    @SerialName("submission_id") val submissionId: String,
    @SerialName("document_id") val documentId: String,
    @SerialName("document_type") val documentType: String,
    @SerialName("original_file_name") val originalFileName: String,
    @SerialName("mime_type") val mimeType: String,
    @SerialName("file_size") val fileSize: Long,
    @SerialName("encrypted_payload") val encryptedPayload: String, // Base64
    @SerialName("encrypted_size") val encryptedSize: Long,
    @SerialName("sha256_hash") val sha256Hash: String,
    @SerialName("encryption_version") val encryptionVersion: String = "v1",
    @SerialName("wrapped_dek") val wrappedDek: String, // Base64 wrapped key
    @SerialName("client_submission_id") val clientSubmissionId: String? = null,
)

/**
 * Response from the submit-kyc Edge Function.
 */
@Serializable
data class SecureUploadResponse(
    @SerialName("success") val success: Boolean,
    @SerialName("document_id") val documentId: String? = null,
    @SerialName("ipfs_cid") val ipfsCid: String? = null,
    @SerialName("sha256_hash") val sha256Hash: String? = null,
    @SerialName("storage_status") val storageStatus: String? = null,
    @SerialName("submission_status") val submissionStatus: String? = null,
    @SerialName("error") val error: String? = null,
)
