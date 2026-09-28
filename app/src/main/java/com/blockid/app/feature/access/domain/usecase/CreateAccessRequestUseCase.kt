package com.blockid.app.feature.access.domain.usecase

import com.blockid.app.feature.access.domain.model.AccessRequest
import com.blockid.app.feature.access.domain.model.PermissionScope
import com.blockid.app.feature.access.domain.repository.AccessRepository
import javax.inject.Inject

class CreateAccessRequestUseCase @Inject constructor(
    private val repository: AccessRepository,
) {
    suspend operator fun invoke(
        targetUserIdOrBlockId: String,
        scope: PermissionScope,
        purpose: String,
        durationSeconds: Long,
        message: String? = null,
    ): Result<AccessRequest> {
        val trimmedTarget = targetUserIdOrBlockId.trim()
        val trimmedPurpose = purpose.trim()

        if (trimmedTarget.isEmpty()) {
            return Result.failure(IllegalArgumentException("Target user BlockID or identifier cannot be empty."))
        }
        if (!scope.hasAnyScope) {
            return Result.failure(IllegalArgumentException("At least one permission scope field must be selected."))
        }
        if (trimmedPurpose.isEmpty()) {
            return Result.failure(IllegalArgumentException("Purpose for KYC access is required."))
        }
        if (durationSeconds <= 0) {
            return Result.failure(IllegalArgumentException("A valid access duration must be specified."))
        }

        return repository.createAccessRequest(
            targetUserIdOrBlockId = trimmedTarget,
            scope = scope,
            purpose = trimmedPurpose,
            durationSeconds = durationSeconds,
            message = message?.trim(),
        )
    }
}
