package com.blockid.app.feature.kyc.domain.repository

import com.blockid.app.feature.kyc.domain.model.KycStatus
import com.blockid.app.feature.kyc.domain.model.KycSubmission

/**
 * KYC submission repository interface.
 *
 * Provides CRUD for KYC submissions. Implementation handles
 * Supabase communication and DTO ↔ domain mapping.
 */
interface KycRepository {

    /**
     * Creates a new DRAFT KYC submission.
     * @param clientSubmissionId Idempotency key to prevent duplicate submissions.
     */
    suspend fun createSubmission(clientSubmissionId: String): Result<KycSubmission>

    /**
     * Fetches a single submission by ID.
     */
    suspend fun getSubmission(submissionId: String): Result<KycSubmission>

    /**
     * Fetches all submissions for the current user.
     */
    suspend fun getSubmissions(): Result<List<KycSubmission>>

    /**
     * Gets the current KYC status for the user's latest submission.
     */
    suspend fun getLatestSubmissionStatus(): Result<KycStatus?>

    /**
     * Fetches a submission by its client-generated idempotency key.
     */
    suspend fun getSubmissionByClientId(clientSubmissionId: String): Result<KycSubmission?>
}
