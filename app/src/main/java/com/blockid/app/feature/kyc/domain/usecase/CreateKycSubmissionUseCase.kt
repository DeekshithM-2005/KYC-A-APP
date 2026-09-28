package com.blockid.app.feature.kyc.domain.usecase

import com.blockid.app.feature.kyc.domain.model.KycSubmission
import com.blockid.app.feature.kyc.domain.repository.KycRepository
import java.util.UUID
import javax.inject.Inject

/**
 * Creates a new KYC submission in DRAFT status.
 * Generates a client_submission_id for idempotency.
 */
class CreateKycSubmissionUseCase @Inject constructor(
    private val kycRepository: KycRepository,
) {
    suspend operator fun invoke(): Result<KycSubmission> {
        val clientSubmissionId = "csid-${UUID.randomUUID()}"

        // Check for existing submission with this ID (idempotency)
        val existing = kycRepository.getSubmissionByClientId(clientSubmissionId)
        existing.getOrNull()?.let { return Result.success(it) }

        return kycRepository.createSubmission(clientSubmissionId)
    }
}
