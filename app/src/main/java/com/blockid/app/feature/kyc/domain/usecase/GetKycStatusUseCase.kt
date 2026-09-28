package com.blockid.app.feature.kyc.domain.usecase

import com.blockid.app.feature.kyc.domain.model.KycStatus
import com.blockid.app.feature.kyc.domain.repository.KycRepository
import javax.inject.Inject

/**
 * Retrieves the current KYC verification status of a submission or user.
 */
class GetKycStatusUseCase @Inject constructor(
    private val kycRepository: KycRepository,
) {
    suspend operator fun invoke(submissionId: String): Result<KycStatus?> {
        return kycRepository.getSubmission(submissionId).map { it.status }
    }

    suspend fun getLatest(): Result<KycStatus?> {
        return kycRepository.getLatestSubmissionStatus()
    }
}
