package com.blockid.app.feature.kyc.domain.usecase

import com.blockid.app.feature.kyc.domain.model.KycSubmission
import com.blockid.app.feature.kyc.domain.repository.KycRepository
import javax.inject.Inject

/**
 * Retrieves the history of all KYC submissions created by the authenticated user.
 */
class GetKycHistoryUseCase @Inject constructor(
    private val kycRepository: KycRepository,
) {
    suspend operator fun invoke(): Result<List<KycSubmission>> {
        return kycRepository.getSubmissions()
    }
}
