package com.blockid.app.feature.kyc.domain.model

/**
 * KYC submission domain model.
 *
 * Separated from Supabase DTO — never expose database models directly to UI.
 */
data class KycSubmission(
    val id: String,
    val userId: String,
    val status: KycStatus,
    val clientSubmissionId: String? = null,
    val submittedAt: Long? = null,
    val reviewedAt: Long? = null,
    val verifiedAt: Long? = null,
    val rejectedAt: Long? = null,
    val rejectionReason: String? = null,
    val documents: List<KycDocument> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    /**
     * Formatted status for display.
     */
    val statusDisplayText: String
        get() = when (status) {
            KycStatus.DRAFT -> "Draft — Add documents to continue"
            KycStatus.PROCESSING -> "Processing your submission securely"
            KycStatus.PENDING_REVIEW -> "Pending review by verification authority"
            KycStatus.UNDER_REVIEW -> "Currently under review"
            KycStatus.VERIFIED -> "Identity verified successfully"
            KycStatus.REJECTED -> "Rejected — ${rejectionReason ?: "Please resubmit"}"
            KycStatus.EXPIRED -> "Submission has expired"
            KycStatus.REVOKED -> "Submission has been revoked"
        }
}
