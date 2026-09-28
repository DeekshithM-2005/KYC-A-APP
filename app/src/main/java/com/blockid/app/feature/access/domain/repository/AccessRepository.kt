package com.blockid.app.feature.access.domain.repository

import com.blockid.app.feature.access.domain.model.AccessPermission
import com.blockid.app.feature.access.domain.model.AccessRequest
import com.blockid.app.feature.access.domain.model.AuthorizedDocumentPayload
import com.blockid.app.feature.access.domain.model.PermissionScope
import com.blockid.app.feature.access.domain.model.UserRole
import com.blockid.app.feature.access.domain.model.VerifierMetrics
import com.blockid.app.feature.access.domain.model.VerifierProfile
import kotlinx.coroutines.flow.Flow

/**
 * Access Control & Verifier Repository interface.
 */
interface AccessRepository {

    suspend fun getUserRole(userId: String): Result<UserRole>

    suspend fun getVerifierProfile(userId: String): Result<VerifierProfile?>

    fun getIncomingRequestsForUser(userId: String): Flow<List<AccessRequest>>

    fun getPermissionsForUser(userId: String): Flow<List<AccessPermission>>

    fun getVerifierRequests(): Flow<List<AccessRequest>>

    fun getVerifierPermissions(): Flow<List<AccessPermission>>

    suspend fun getVerifierMetrics(): Result<VerifierMetrics>

    suspend fun createAccessRequest(
        targetUserIdOrBlockId: String,
        scope: PermissionScope,
        purpose: String,
        durationSeconds: Long,
        message: String? = null,
    ): Result<AccessRequest>

    suspend fun approveAccessRequest(
        requestId: String,
        blockchainTxHash: String? = null,
        blockchainRecordId: String? = null,
    ): Result<AccessPermission>

    suspend fun denyAccessRequest(
        requestId: String,
        reason: String? = null,
    ): Result<Unit>

    suspend fun revokePermission(
        permissionId: String,
        reason: String? = null,
        txHash: String? = null,
    ): Result<Unit>

    suspend fun getAuthorizedDocument(
        permissionId: String,
        documentId: String? = null,
    ): Result<AuthorizedDocumentPayload>

    suspend fun generateTemporaryQrToken(userId: String): Result<String>
}
