package com.blockid.app.feature.access.data.remote

import com.blockid.app.feature.access.domain.model.AccessPermission
import com.blockid.app.feature.access.domain.model.AccessRequest
import com.blockid.app.feature.access.domain.model.AccessRequestStatus
import com.blockid.app.feature.access.domain.model.AuthorizedDocumentPayload
import com.blockid.app.feature.access.domain.model.PermissionRecordStatus
import com.blockid.app.feature.access.domain.model.PermissionScope
import com.blockid.app.feature.access.domain.model.UserRole
import com.blockid.app.feature.access.domain.model.VerifierProfile
import com.blockid.app.feature.auth.domain.SessionManager
import com.blockid.app.feature.kyc.data.remote.SupabaseKycConfig
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
internal data class CreateRequestPayload(
    @SerialName("target_user_id") val targetUserId: String? = null,
    @SerialName("block_id") val blockId: String? = null,
    @SerialName("qr_token") val qrToken: String? = null,
    @SerialName("requested_scope") val requestedScope: PermissionScope,
    val purpose: String,
    @SerialName("duration_seconds") val durationSeconds: Long,
    val message: String? = null,
)

@Serializable
internal data class ApprovePayload(
    @SerialName("request_id") val requestId: String,
    @SerialName("blockchain_tx_hash") val blockchainTxHash: String? = null,
    @SerialName("blockchain_record_id") val blockchainRecordId: String? = null,
)

@Serializable
internal data class DenyPayload(
    @SerialName("request_id") val requestId: String,
    val reason: String? = null,
)

@Serializable
internal data class RevokePayload(
    @SerialName("permission_id") val permissionId: String,
    val reason: String? = null,
    @SerialName("blockchain_tx_hash") val blockchainTxHash: String? = null,
)

@Serializable
internal data class SecureDocPayload(
    @SerialName("permission_id") val permissionId: String,
    @SerialName("document_id") val documentId: String? = null,
)

@Serializable
internal data class AccessRequestDto(
    val id: String,
    val requester_id: String,
    val institution_id: String,
    val user_id: String,
    val requested_scope: PermissionScope = PermissionScope(),
    val purpose: String,
    val message: String? = null,
    val requested_at: String? = null,
    val expires_at: String,
    val status: String,
    val institutions: InstitutionDto? = null,
)

@Serializable
internal data class AccessPermissionDto(
    val id: String,
    val access_request_id: String,
    val user_id: String,
    val institution_id: String,
    val requester_id: String,
    val record_id: String,
    val scope: PermissionScope = PermissionScope(),
    val granted_at: String? = null,
    val expires_at: String,
    val revoked_at: String? = null,
    val blockchain_record_id: String? = null,
    val blockchain_tx_hash: String? = null,
    val status: String,
    val institutions: InstitutionDto? = null,
)

@Serializable
internal data class InstitutionDto(
    val name: String = "Apex Global Bank",
    val registration_id: String = "BNK-APEX-98210",
)

@Serializable
internal data class ProfileRoleDto(
    val role: String = "USER",
)

@Serializable
internal data class VerifierProfileDto(
    val id: String,
    val user_id: String,
    val institution_id: String,
    val role: String = "VERIFIER",
    val status: String = "ACTIVE",
    val institutions: InstitutionDto? = null,
)

@Serializable
internal data class EdgeFunctionGenericResponse(
    val success: Boolean = true,
    val error: String? = null,
)

@Serializable
internal data class EdgeFunctionDocResponse(
    val success: Boolean = true,
    val data: AuthorizedDocumentPayload? = null,
    val error: String? = null,
)

@Singleton
class AccessSupabaseService @Inject constructor(
    private val httpClient: HttpClient,
    private val config: SupabaseKycConfig,
    private val sessionManager: SessionManager,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private fun authHeaders(): Map<String, String> {
        val token = sessionManager.currentSession?.accessToken ?: config.supabaseAnonKey
        return mapOf(
            "apikey" to config.supabaseAnonKey,
            "Authorization" to "Bearer $token",
        )
    }

    private fun parseTimestamp(isoString: String?): Long {
        if (isoString.isNullOrBlank()) return System.currentTimeMillis()
        return try {
            val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
            format.parse(isoString.take(19))?.time ?: System.currentTimeMillis()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }

    /**
     * Resolves the authenticated user's role server-side from PostgreSQL.
     */
    suspend fun getUserRole(userId: String): Result<UserRole> {
        return try {
            if (!config.isConfigured) {
                return Result.success(UserRole.USER)
            }
            // Check verifier_profiles first
            val vpResponse = httpClient.get("${config.restUrl}/verifier_profiles?user_id=eq.$userId&select=role,status") {
                authHeaders().forEach { (k, v) -> header(k, v) }
            }
            if (vpResponse.status.isSuccess()) {
                val text = vpResponse.bodyAsText()
                if (text.contains("VERIFIER") || text.contains("INSTITUTION_ADMIN")) {
                    return Result.success(UserRole.VERIFIER)
                }
            }

            val profResponse = httpClient.get("${config.restUrl}/profiles?id=eq.$userId&select=role") {
                authHeaders().forEach { (k, v) -> header(k, v) }
            }
            if (profResponse.status.isSuccess()) {
                val list = json.decodeFromString<List<ProfileRoleDto>>(profResponse.bodyAsText())
                val role = list.firstOrNull()?.role?.uppercase()
                when (role) {
                    "VERIFIER" -> Result.success(UserRole.VERIFIER)
                    "ADMIN" -> Result.success(UserRole.ADMIN)
                    else -> Result.success(UserRole.USER)
                }
            } else {
                Result.success(UserRole.USER)
            }
        } catch (e: Exception) {
            Result.success(UserRole.USER)
        }
    }

    suspend fun getVerifierProfile(userId: String): Result<VerifierProfile?> {
        return try {
            if (!config.isConfigured) {
                return Result.success(
                    VerifierProfile(
                        id = "vp-demo-1",
                        userId = userId,
                        institutionId = "11111111-1111-1111-1111-111111111111",
                        institutionName = "Apex Global Bank",
                        role = "VERIFIER",
                        status = "ACTIVE",
                    )
                )
            }

            val response = httpClient.get("${config.restUrl}/verifier_profiles?user_id=eq.$userId&select=*,institutions(name,registration_id)") {
                authHeaders().forEach { (k, v) -> header(k, v) }
            }
            if (response.status.isSuccess()) {
                val list = json.decodeFromString<List<VerifierProfileDto>>(response.bodyAsText())
                val item = list.firstOrNull()
                if (item != null) {
                    Result.success(
                        VerifierProfile(
                            id = item.id,
                            userId = item.user_id,
                            institutionId = item.institution_id,
                            institutionName = item.institutions?.name ?: "Apex Global Bank",
                            role = item.role,
                            status = item.status,
                        )
                    )
                } else {
                    Result.success(null)
                }
            } else {
                Result.failure(Exception("Failed to fetch verifier profile: ${response.status}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getRequestsForUser(userId: String): Result<List<AccessRequest>> {
        return try {
            if (!config.isConfigured) {
                return Result.success(emptyList())
            }

            val response = httpClient.get("${config.restUrl}/access_requests?user_id=eq.$userId&select=*,institutions(name,registration_id)&order=created_at.desc") {
                authHeaders().forEach { (k, v) -> header(k, v) }
            }
            if (response.status.isSuccess()) {
                val dtos = json.decodeFromString<List<AccessRequestDto>>(response.bodyAsText())
                val domainList = dtos.map { dto ->
                    AccessRequest(
                        id = dto.id,
                        requesterId = dto.requester_id,
                        institutionId = dto.institution_id,
                        institutionName = dto.institutions?.name ?: "Apex Global Bank",
                        institutionRegistration = dto.institutions?.registration_id ?: "BNK-APEX-98210",
                        userId = dto.user_id,
                        scope = dto.requested_scope,
                        purpose = dto.purpose,
                        message = dto.message,
                        requestedAt = parseTimestamp(dto.requested_at),
                        expiresAt = parseTimestamp(dto.expires_at),
                        status = try { AccessRequestStatus.valueOf(dto.status.uppercase()) } catch (_: Exception) { AccessRequestStatus.PENDING },
                    )
                }
                Result.success(domainList)
            } else {
                Result.failure(Exception("Failed to fetch access requests: ${response.status}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getPermissionsForUser(userId: String): Result<List<AccessPermission>> {
        return try {
            if (!config.isConfigured) {
                return Result.success(emptyList())
            }

            val response = httpClient.get("${config.restUrl}/access_permissions?user_id=eq.$userId&select=*,institutions(name,registration_id)&order=granted_at.desc") {
                authHeaders().forEach { (k, v) -> header(k, v) }
            }
            if (response.status.isSuccess()) {
                val dtos = json.decodeFromString<List<AccessPermissionDto>>(response.bodyAsText())
                val domainList = dtos.map { dto ->
                    AccessPermission(
                        id = dto.id,
                        accessRequestId = dto.access_request_id,
                        userId = dto.user_id,
                        institutionId = dto.institution_id,
                        institutionName = dto.institutions?.name ?: "Apex Global Bank",
                        requesterId = dto.requester_id,
                        recordId = dto.record_id,
                        scope = dto.scope,
                        grantedAt = parseTimestamp(dto.granted_at),
                        expiresAt = parseTimestamp(dto.expires_at),
                        revokedAt = dto.revoked_at?.let { parseTimestamp(it) },
                        blockchainRecordId = dto.blockchain_record_id,
                        blockchainTxHash = dto.blockchain_tx_hash,
                        status = try { PermissionRecordStatus.valueOf(dto.status.uppercase()) } catch (_: Exception) { PermissionRecordStatus.GRANTED },
                    )
                }
                Result.success(domainList)
            } else {
                Result.failure(Exception("Failed to fetch permissions: ${response.status}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getVerifierRequests(): Result<List<AccessRequest>> {
        return try {
            if (!config.isConfigured) {
                return Result.success(emptyList())
            }

            val response = httpClient.get("${config.restUrl}/access_requests?select=*,institutions(name,registration_id)&order=created_at.desc") {
                authHeaders().forEach { (k, v) -> header(k, v) }
            }
            if (response.status.isSuccess()) {
                val dtos = json.decodeFromString<List<AccessRequestDto>>(response.bodyAsText())
                val domainList = dtos.map { dto ->
                    AccessRequest(
                        id = dto.id,
                        requesterId = dto.requester_id,
                        institutionId = dto.institution_id,
                        institutionName = dto.institutions?.name ?: "Apex Global Bank",
                        institutionRegistration = dto.institutions?.registration_id ?: "BNK-APEX-98210",
                        userId = dto.user_id,
                        userBlockId = "BID-${dto.user_id.take(8).uppercase()}",
                        scope = dto.requested_scope,
                        purpose = dto.purpose,
                        message = dto.message,
                        requestedAt = parseTimestamp(dto.requested_at),
                        expiresAt = parseTimestamp(dto.expires_at),
                        status = try { AccessRequestStatus.valueOf(dto.status.uppercase()) } catch (_: Exception) { AccessRequestStatus.PENDING },
                    )
                }
                Result.success(domainList)
            } else {
                Result.failure(Exception("Failed to fetch verifier requests: ${response.status}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getVerifierPermissions(): Result<List<AccessPermission>> {
        return try {
            if (!config.isConfigured) {
                return Result.success(emptyList())
            }

            val response = httpClient.get("${config.restUrl}/access_permissions?select=*,institutions(name,registration_id)&order=granted_at.desc") {
                authHeaders().forEach { (k, v) -> header(k, v) }
            }
            if (response.status.isSuccess()) {
                val dtos = json.decodeFromString<List<AccessPermissionDto>>(response.bodyAsText())
                val domainList = dtos.map { dto ->
                    AccessPermission(
                        id = dto.id,
                        accessRequestId = dto.access_request_id,
                        userId = dto.user_id,
                        institutionId = dto.institution_id,
                        institutionName = dto.institutions?.name ?: "Apex Global Bank",
                        requesterId = dto.requester_id,
                        recordId = dto.record_id,
                        scope = dto.scope,
                        grantedAt = parseTimestamp(dto.granted_at),
                        expiresAt = parseTimestamp(dto.expires_at),
                        revokedAt = dto.revoked_at?.let { parseTimestamp(it) },
                        blockchainRecordId = dto.blockchain_record_id,
                        blockchainTxHash = dto.blockchain_tx_hash,
                        status = try { PermissionRecordStatus.valueOf(dto.status.uppercase()) } catch (_: Exception) { PermissionRecordStatus.GRANTED },
                    )
                }
                Result.success(domainList)
            } else {
                Result.failure(Exception("Failed to fetch verifier permissions: ${response.status}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createAccessRequest(
        targetUserIdOrBlockId: String,
        scope: PermissionScope,
        purpose: String,
        durationSeconds: Long,
        message: String? = null,
    ): Result<AccessRequest> {
        return try {
            val payload = CreateRequestPayload(
                blockId = if (targetUserIdOrBlockId.startsWith("BID-", ignoreCase = true)) targetUserIdOrBlockId else null,
                targetUserId = if (!targetUserIdOrBlockId.startsWith("BID-", ignoreCase = true) && !targetUserIdOrBlockId.startsWith("QR-", ignoreCase = true)) targetUserIdOrBlockId else null,
                qrToken = if (targetUserIdOrBlockId.startsWith("QR-", ignoreCase = true)) targetUserIdOrBlockId else null,
                requestedScope = scope,
                purpose = purpose,
                durationSeconds = durationSeconds,
                message = message,
            )

            if (!config.isConfigured) {
                // Return synthetic request for mock / test environment
                return Result.success(
                    AccessRequest(
                        id = UUID.randomUUID().toString(),
                        requesterId = "vp-demo-1",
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
                )
            }

            val response = httpClient.post("${config.functionsUrl}/create-access-request") {
                contentType(ContentType.Application.Json)
                authHeaders().forEach { (k, v) -> header(k, v) }
                setBody(json.encodeToString(CreateRequestPayload.serializer(), payload))
            }

            if (response.status.isSuccess()) {
                val text = response.bodyAsText()
                val reqDto = json.decodeFromString<AccessRequestDto>(text)
                Result.success(
                    AccessRequest(
                        id = reqDto.id,
                        requesterId = reqDto.requester_id,
                        institutionId = reqDto.institution_id,
                        institutionName = reqDto.institutions?.name ?: "Apex Global Bank",
                        institutionRegistration = reqDto.institutions?.registration_id ?: "BNK-APEX-98210",
                        userId = reqDto.user_id,
                        userBlockId = "BID-${reqDto.user_id.take(8).uppercase()}",
                        scope = reqDto.requested_scope,
                        purpose = reqDto.purpose,
                        message = reqDto.message,
                        requestedAt = parseTimestamp(reqDto.requested_at),
                        expiresAt = parseTimestamp(reqDto.expires_at),
                        status = AccessRequestStatus.PENDING,
                    )
                )
            } else {
                Result.failure(Exception("Create request failed: ${response.bodyAsText()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun approveAccessRequest(
        requestId: String,
        blockchainTxHash: String? = null,
        blockchainRecordId: String? = null,
    ): Result<AccessPermission> {
        return try {
            val payload = ApprovePayload(
                requestId = requestId,
                blockchainTxHash = blockchainTxHash,
                blockchainRecordId = blockchainRecordId,
            )

            if (!config.isConfigured) {
                return Result.success(
                    AccessPermission(
                        id = UUID.randomUUID().toString(),
                        accessRequestId = requestId,
                        userId = sessionManager.currentSession?.user?.id ?: "demo-user",
                        institutionId = "11111111-1111-1111-1111-111111111111",
                        institutionName = "Apex Global Bank",
                        requesterId = "vp-demo-1",
                        recordId = blockchainRecordId ?: "kyc-record-1",
                        scope = PermissionScope(),
                        grantedAt = System.currentTimeMillis(),
                        expiresAt = System.currentTimeMillis() + 604800000L,
                        blockchainTxHash = blockchainTxHash,
                        status = PermissionRecordStatus.GRANTED,
                    )
                )
            }

            val response = httpClient.post("${config.functionsUrl}/approve-access-request") {
                contentType(ContentType.Application.Json)
                authHeaders().forEach { (k, v) -> header(k, v) }
                setBody(json.encodeToString(ApprovePayload.serializer(), payload))
            }

            if (response.status.isSuccess()) {
                val text = response.bodyAsText()
                val permDto = json.decodeFromString<AccessPermissionDto>(text)
                Result.success(
                    AccessPermission(
                        id = permDto.id,
                        accessRequestId = permDto.access_request_id,
                        userId = permDto.user_id,
                        institutionId = permDto.institution_id,
                        institutionName = permDto.institutions?.name ?: "Apex Global Bank",
                        requesterId = permDto.requester_id,
                        recordId = permDto.record_id,
                        scope = permDto.scope,
                        grantedAt = parseTimestamp(permDto.granted_at),
                        expiresAt = parseTimestamp(permDto.expires_at),
                        blockchainRecordId = permDto.blockchain_record_id,
                        blockchainTxHash = permDto.blockchain_tx_hash,
                        status = PermissionRecordStatus.GRANTED,
                    )
                )
            } else {
                Result.failure(Exception("Approve request failed: ${response.bodyAsText()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun denyAccessRequest(requestId: String, reason: String? = null): Result<Unit> {
        return try {
            val payload = DenyPayload(requestId = requestId, reason = reason)
            if (!config.isConfigured) {
                return Result.success(Unit)
            }
            val response = httpClient.post("${config.functionsUrl}/deny-access-request") {
                contentType(ContentType.Application.Json)
                authHeaders().forEach { (k, v) -> header(k, v) }
                setBody(json.encodeToString(DenyPayload.serializer(), payload))
            }
            if (response.status.isSuccess()) Result.success(Unit)
            else Result.failure(Exception("Deny request failed: ${response.bodyAsText()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun revokeAccess(permissionId: String, reason: String? = null, txHash: String? = null): Result<Unit> {
        return try {
            val payload = RevokePayload(permissionId = permissionId, reason = reason, blockchainTxHash = txHash)
            if (!config.isConfigured) {
                return Result.success(Unit)
            }
            val response = httpClient.post("${config.functionsUrl}/revoke-access") {
                contentType(ContentType.Application.Json)
                authHeaders().forEach { (k, v) -> header(k, v) }
                setBody(json.encodeToString(RevokePayload.serializer(), payload))
            }
            if (response.status.isSuccess()) Result.success(Unit)
            else Result.failure(Exception("Revoke permission failed: ${response.bodyAsText()}"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAuthorizedDocument(permissionId: String, documentId: String? = null): Result<AuthorizedDocumentPayload> {
        return try {
            val payload = SecureDocPayload(permissionId = permissionId, documentId = documentId)
            if (!config.isConfigured || permissionId.startsWith("perm-demo-")) {
                return Result.success(
                    AuthorizedDocumentPayload(
                        permissionId = permissionId,
                        expiresAt = "2026-10-01T12:00:00Z",
                        status = "GRANTED",
                        scopeGranted = PermissionScope(rawDocument = true),
                        identity = com.blockid.app.feature.access.domain.model.ScopedIdentity(
                            blockId = "BID-94A2B81F",
                            displayName = "Verified Citizen",
                            kycTier = 2,
                        ),
                        kycStatus = com.blockid.app.feature.access.domain.model.ScopedKycStatus(
                            status = "VERIFIED",
                            verifiedAt = "2026-09-18T10:30:00Z",
                        ),
                        documentAuthenticity = com.blockid.app.feature.access.domain.model.ScopedDocumentAuthenticity(
                            documentType = "PAN",
                            sha256Hash = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                            onChainRecordId = "rec-pan-001",
                            onChainContract = "0x5FbDB2315678afecb367f032d93F642f64180aa3",
                            isIntegrityVerified = true,
                        ),
                        rawDocumentAccess = com.blockid.app.feature.access.domain.model.ScopedRawDocumentAccess(
                            documentId = "doc-001",
                            documentType = "PAN",
                            mimeType = "image/jpeg",
                            fileSize = 245120L,
                            ipfsCidReference = "QmXoypizjW3WknFiJnKLwHCnL72vedxjQkDDP1mXWo6uco",
                            viewingMode = "CONTROLLED_DECRYPTION_VIEW",
                        ),
                    )
                )
            }

            val response = httpClient.post("${config.functionsUrl}/secure-document-access") {
                contentType(ContentType.Application.Json)
                authHeaders().forEach { (k, v) -> header(k, v) }
                setBody(json.encodeToString(SecureDocPayload.serializer(), payload))
            }

            if (response.status.isSuccess()) {
                val res = json.decodeFromString<EdgeFunctionDocResponse>(response.bodyAsText())
                if (res.data != null) {
                    Result.success(res.data)
                } else {
                    Result.failure(Exception(res.error ?: "Document payload missing"))
                }
            } else {
                Result.failure(Exception("Access denied: ${response.bodyAsText()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateTemporaryQrToken(userId: String): Result<String> {
        val token = "QR-${UUID.randomUUID().toString().take(12).uppercase()}"
        return Result.success(token)
    }
}
