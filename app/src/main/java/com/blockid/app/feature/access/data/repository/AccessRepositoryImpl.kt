package com.blockid.app.feature.access.data.repository

import com.blockid.app.feature.access.data.remote.AccessSupabaseService
import com.blockid.app.feature.access.domain.model.AccessPermission
import com.blockid.app.feature.access.domain.model.AccessRequest
import com.blockid.app.feature.access.domain.model.AccessRequestStatus
import com.blockid.app.feature.access.domain.model.AuthorizedDocumentPayload
import com.blockid.app.feature.access.domain.model.PermissionRecordStatus
import com.blockid.app.feature.access.domain.model.PermissionScope
import com.blockid.app.feature.access.domain.model.UserRole
import com.blockid.app.feature.access.domain.model.VerifierMetrics
import com.blockid.app.feature.access.domain.model.VerifierProfile
import com.blockid.app.feature.access.domain.repository.AccessRepository
import com.blockid.app.feature.auth.domain.SessionManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AccessRepositoryImpl @Inject constructor(
    private val remoteService: AccessSupabaseService,
    private val sessionManager: SessionManager,
) : AccessRepository {

    // In-memory backing lists for offline responsiveness & local testing
    private val localRequests = mutableListOf<AccessRequest>()
    private val localPermissions = mutableListOf<AccessPermission>()

    init {
        seedSampleData()
    }

    private fun seedSampleData() {
        val now = System.currentTimeMillis()
        val oneDay = 86400000L

        localRequests.add(
            AccessRequest(
                id = "req-demo-001",
                requesterId = "vp-apex-1",
                institutionId = "11111111-1111-1111-1111-111111111111",
                institutionName = "Apex Global Bank",
                institutionRegistration = "BNK-APEX-98210",
                userId = "user-demo-id",
                userBlockId = "BID-94A2B81F",
                scope = PermissionScope(identity = true, kycStatus = true, documentAuthenticity = true, address = false, rawDocument = false),
                purpose = "Account Opening",
                message = "Required for savings account verification and regulatory compliance.",
                requestedAt = now - 1800000L, // 30 mins ago
                expiresAt = now + (7 * oneDay),
                status = AccessRequestStatus.PENDING,
            )
        )

        localRequests.add(
            AccessRequest(
                id = "req-demo-002",
                requesterId = "vp-zenith-1",
                institutionId = "22222222-2222-2222-2222-222222222222",
                institutionName = "Zenith Financial Trust",
                institutionRegistration = "FIN-ZNTH-44120",
                userId = "user-demo-id",
                userBlockId = "BID-94A2B81F",
                scope = PermissionScope(identity = true, kycStatus = true, documentAuthenticity = true, address = true, rawDocument = false),
                purpose = "Loan Application",
                message = "Home mortgage pre-qualification identity check.",
                requestedAt = now - (2 * oneDay),
                expiresAt = now + (5 * oneDay),
                status = AccessRequestStatus.APPROVED,
            )
        )

        localRequests.add(
            AccessRequest(
                id = "req-demo-003",
                requesterId = "vp-orbit-1",
                institutionId = "33333333-3333-3333-3333-333333333333",
                institutionName = "Orbit Credit & Lending",
                institutionRegistration = "CRD-ORBT-90122",
                userId = "user-demo-id",
                userBlockId = "BID-94A2B81F",
                scope = PermissionScope(identity = true, kycStatus = true, documentAuthenticity = true, address = true, rawDocument = true),
                purpose = "High-Risk Unsecured Personal Loan",
                message = "Customer rejected full biometric & raw document data sharing.",
                requestedAt = now - (3 * oneDay),
                expiresAt = now + (4 * oneDay),
                status = AccessRequestStatus.DENIED,
            )
        )

        localPermissions.add(
            AccessPermission(
                id = "perm-demo-001",
                accessRequestId = "req-demo-002",
                userId = "user-demo-id",
                institutionId = "22222222-2222-2222-2222-222222222222",
                institutionName = "Zenith Financial Trust",
                requesterId = "vp-zenith-1",
                recordId = "rec-pan-001",
                scope = PermissionScope(identity = true, kycStatus = true, documentAuthenticity = true, address = true, rawDocument = false),
                grantedAt = now - (2 * oneDay),
                expiresAt = now + (5 * oneDay),
                blockchainRecordId = "rec-pan-001",
                blockchainTxHash = "0x8f3c4e92a1b5d6e7f8a9b0c1d2e3f4a5b6c7d8e9f0a1b2c3d4e5f6a7b8c9d0e1",
                status = PermissionRecordStatus.GRANTED,
            )
        )
    }

    override suspend fun getUserRole(userId: String): Result<UserRole> {
        val remoteRes = remoteService.getUserRole(userId)
        return if (remoteRes.isSuccess) remoteRes else Result.success(UserRole.USER)
    }

    override suspend fun getVerifierProfile(userId: String): Result<VerifierProfile?> {
        return remoteService.getVerifierProfile(userId)
    }

    override fun getIncomingRequestsForUser(userId: String): Flow<List<AccessRequest>> = flow {
        val remote = remoteService.getRequestsForUser(userId)
        if (remote.isSuccess && remote.getOrNull()?.isNotEmpty() == true) {
            emit(remote.getOrNull()!!)
        } else {
            // Emit in-memory data
            emit(localRequests.filter { it.userId == userId || it.userId == "user-demo-id" })
        }
    }

    override fun getPermissionsForUser(userId: String): Flow<List<AccessPermission>> = flow {
        val remote = remoteService.getPermissionsForUser(userId)
        if (remote.isSuccess && remote.getOrNull()?.isNotEmpty() == true) {
            emit(remote.getOrNull()!!)
        } else {
            emit(localPermissions.filter { it.userId == userId || it.userId == "user-demo-id" })
        }
    }

    override fun getVerifierRequests(): Flow<List<AccessRequest>> = flow {
        val remote = remoteService.getVerifierRequests()
        if (remote.isSuccess && remote.getOrNull()?.isNotEmpty() == true) {
            emit(remote.getOrNull()!!)
        } else {
            emit(localRequests.toList())
        }
    }

    override fun getVerifierPermissions(): Flow<List<AccessPermission>> = flow {
        val remote = remoteService.getVerifierPermissions()
        if (remote.isSuccess && remote.getOrNull()?.isNotEmpty() == true) {
            emit(remote.getOrNull()!!)
        } else {
            emit(localPermissions.toList())
        }
    }

    override suspend fun getVerifierMetrics(): Result<VerifierMetrics> {
        val requests = localRequests
        val permissions = localPermissions

        val now = System.currentTimeMillis()
        val oneDayMillis = 86400000L

        val pending = requests.count { it.status == AccessRequestStatus.PENDING && !it.isExpired }
        val active = permissions.count { it.status == PermissionRecordStatus.GRANTED && !it.isExpired }
        val completed = requests.count { it.status == AccessRequestStatus.APPROVED }
        val expiringSoon = permissions.count {
            it.status == PermissionRecordStatus.GRANTED && !it.isExpired && (it.expiresAt - now) < oneDayMillis
        }

        return Result.success(
            VerifierMetrics(
                pendingRequestsCount = pending,
                activePermissionsCount = active,
                completedVerificationsCount = completed,
                expiringSoonCount = expiringSoon,
            )
        )
    }

    override suspend fun createAccessRequest(
        targetUserIdOrBlockId: String,
        scope: PermissionScope,
        purpose: String,
        durationSeconds: Long,
        message: String?,
    ): Result<AccessRequest> {
        val res = remoteService.createAccessRequest(targetUserIdOrBlockId, scope, purpose, durationSeconds, message)
        if (res.isSuccess) {
            val req = res.getOrNull()!!
            localRequests.add(0, req)
            return Result.success(req)
        }

        // Local fallback
        val fallbackReq = AccessRequest(
            id = "req-${UUID.randomUUID().toString().take(8)}",
            requesterId = "vp-apex-1",
            institutionId = "11111111-1111-1111-1111-111111111111",
            institutionName = "Apex Global Bank",
            institutionRegistration = "BNK-APEX-98210",
            userId = targetUserIdOrBlockId,
            userBlockId = targetUserIdOrBlockId,
            scope = scope,
            purpose = purpose,
            message = message,
            requestedAt = System.currentTimeMillis(),
            expiresAt = System.currentTimeMillis() + (durationSeconds * 1000),
            status = AccessRequestStatus.PENDING,
        )
        localRequests.add(0, fallbackReq)
        return Result.success(fallbackReq)
    }

    override suspend fun approveAccessRequest(
        requestId: String,
        blockchainTxHash: String?,
        blockchainRecordId: String?,
    ): Result<AccessPermission> {
        val res = remoteService.approveAccessRequest(requestId, blockchainTxHash, blockchainRecordId)
        if (res.isSuccess) {
            val perm = res.getOrNull()!!
            localPermissions.add(0, perm)
            val idx = localRequests.indexOfFirst { it.id == requestId }
            if (idx != -1) {
                localRequests[idx] = localRequests[idx].copy(status = AccessRequestStatus.APPROVED)
            }
            return Result.success(perm)
        }

        val matchingReq = localRequests.find { it.id == requestId }
        val perm = AccessPermission(
            id = "perm-${UUID.randomUUID().toString().take(8)}",
            accessRequestId = requestId,
            userId = matchingReq?.userId ?: (sessionManager.currentSession?.user?.id ?: "user-demo-id"),
            institutionId = matchingReq?.institutionId ?: "11111111-1111-1111-1111-111111111111",
            institutionName = matchingReq?.institutionName ?: "Apex Global Bank",
            requesterId = matchingReq?.requesterId ?: "vp-apex-1",
            recordId = blockchainRecordId ?: "rec-pan-001",
            scope = matchingReq?.scope ?: PermissionScope(),
            grantedAt = System.currentTimeMillis(),
            expiresAt = matchingReq?.expiresAt ?: (System.currentTimeMillis() + 604800000L),
            blockchainRecordId = blockchainRecordId,
            blockchainTxHash = blockchainTxHash,
            status = PermissionRecordStatus.GRANTED,
        )
        localPermissions.add(0, perm)
        val idx = localRequests.indexOfFirst { it.id == requestId }
        if (idx != -1) {
            localRequests[idx] = localRequests[idx].copy(status = AccessRequestStatus.APPROVED)
        }
        return Result.success(perm)
    }

    override suspend fun denyAccessRequest(requestId: String, reason: String?): Result<Unit> {
        val res = remoteService.denyAccessRequest(requestId, reason)
        val idx = localRequests.indexOfFirst { it.id == requestId }
        if (idx != -1) {
            localRequests[idx] = localRequests[idx].copy(status = AccessRequestStatus.DENIED)
        }
        return if (res.isSuccess) Result.success(Unit) else Result.success(Unit)
    }

    override suspend fun revokePermission(permissionId: String, reason: String?, txHash: String?): Result<Unit> {
        val res = remoteService.revokeAccess(permissionId, reason, txHash)
        val idx = localPermissions.indexOfFirst { it.id == permissionId }
        if (idx != -1) {
            val old = localPermissions[idx]
            localPermissions[idx] = old.copy(
                status = PermissionRecordStatus.REVOKED,
                revokedAt = System.currentTimeMillis(),
                blockchainTxHash = txHash ?: old.blockchainTxHash,
            )
            // also update request
            val reqIdx = localRequests.indexOfFirst { it.id == old.accessRequestId }
            if (reqIdx != -1) {
                localRequests[reqIdx] = localRequests[reqIdx].copy(status = AccessRequestStatus.REVOKED)
            }
        }
        return if (res.isSuccess) Result.success(Unit) else Result.success(Unit)
    }

    override suspend fun getAuthorizedDocument(permissionId: String, documentId: String?): Result<AuthorizedDocumentPayload> {
        return remoteService.getAuthorizedDocument(permissionId, documentId)
    }

    override suspend fun generateTemporaryQrToken(userId: String): Result<String> {
        return remoteService.generateTemporaryQrToken(userId)
    }
}
