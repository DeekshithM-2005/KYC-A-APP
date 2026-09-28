package com.blockid.app.feature.access.domain.usecase

import com.blockid.app.feature.access.domain.model.UserRole
import com.blockid.app.feature.access.domain.repository.AccessRepository
import javax.inject.Inject

class GetUserRoleUseCase @Inject constructor(
    private val repository: AccessRepository,
) {
    suspend operator fun invoke(userId: String): Result<UserRole> {
        return repository.getUserRole(userId)
    }
}
