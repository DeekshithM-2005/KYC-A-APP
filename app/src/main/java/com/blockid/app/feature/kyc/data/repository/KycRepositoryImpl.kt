package com.blockid.app.feature.kyc.data.repository

import com.blockid.app.feature.kyc.data.remote.KycDtoMapper.toDomain
import com.blockid.app.feature.kyc.data.remote.KycSupabaseService
import com.blockid.app.feature.kyc.domain.model.KycStatus
import com.blockid.app.feature.kyc.domain.model.KycSubmission
import com.blockid.app.feature.kyc.domain.repository.KycRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * KYC Repository Implementation.
 *
 * Maps Supabase DTOs to domain models.
 * All Supabase communication happens via [KycSupabaseService].
 */
@Singleton
class KycRepositoryImpl @Inject constructor(
    private val supabaseService: KycSupabaseService,
) : KycRepository {

    override suspend fun createSubmission(clientSubmissionId: String): Result<KycSubmission> {
        return supabaseService.createSubmission(clientSubmissionId).map { it.toDomain() }
    }

    override suspend fun getSubmission(submissionId: String): Result<KycSubmission> {
        return supabaseService.getSubmission(submissionId).map { it.toDomain() }
    }

    override suspend fun getSubmissions(): Result<List<KycSubmission>> {
        return supabaseService.getSubmissions().map { dtos ->
            dtos.map { it.toDomain() }
        }
    }

    override suspend fun getLatestSubmissionStatus(): Result<KycStatus?> {
        return supabaseService.getSubmissions().map { dtos ->
            dtos.firstOrNull()?.let { KycStatus.fromString(it.status) }
        }
    }

    override suspend fun getSubmissionByClientId(clientSubmissionId: String): Result<KycSubmission?> {
        return supabaseService.getSubmissionByClientId(clientSubmissionId).map { dto ->
            dto?.toDomain()
        }
    }
}
