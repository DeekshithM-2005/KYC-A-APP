package com.blockid.app.feature.access.domain.usecase

import com.blockid.app.feature.access.domain.model.AccessPermission
import com.blockid.app.feature.access.domain.model.AccessRequest
import com.blockid.app.feature.access.domain.model.VerifierMetrics
import com.blockid.app.feature.access.domain.model.VerifierProfile
import com.blockid.app.feature.access.domain.repository.AccessRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetAccessRequestsUseCase @Inject constructor(
    private val repository: AccessRepository,
) {
    fun getIncomingRequestsForUser(userId: String): Flow<List<AccessRequest>> {
        return repository.getIncomingRequestsForUser(userId)
    }

    fun getPermissionsForUser(userId: String): Flow<List<AccessPermission>> {
        return repository.getPermissionsForUser(userId)
    }

    fun getVerifierRequests(): Flow<List<AccessRequest>> {
        return repository.getVerifierRequests()
    }

    fun getVerifierPermissions(): Flow<List<AccessPermission>> {
        return repository.getVerifierPermissions()
    }

    suspend fun getVerifierMetrics(): Result<VerifierMetrics> {
        return repository.getVerifierMetrics()
    }

    suspend fun getVerifierProfile(userId: String): Result<VerifierProfile?> {
        return repository.getVerifierProfile(userId)
    }
}
