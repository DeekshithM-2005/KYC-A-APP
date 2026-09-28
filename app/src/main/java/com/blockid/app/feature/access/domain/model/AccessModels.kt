package com.blockid.app.feature.access.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * User Roles in the BlockID ecosystem.
 * Determined strictly server-side from database records.
 */
enum class UserRole {
    CUSTOMER,
    VERIFIER,
    COMPANY,
    ADMIN,
    USER;

    val isCompany: Boolean get() = this == COMPANY
    val isVerifier: Boolean get() = this == VERIFIER
    val isCustomer: Boolean get() = this == CUSTOMER || this == USER

    companion object {
        fun fromString(value: String?): UserRole {
            return when (value?.uppercase()?.trim()) {
                "COMPANY", "INSTITUTION", "CORPORATE" -> COMPANY
                "VERIFIER" -> VERIFIER
                "ADMIN" -> ADMIN
                "CUSTOMER", "USER" -> CUSTOMER
                else -> CUSTOMER
            }
        }
    }
}

/**
 * Verified Financial Institution or Organization.
 */
@Serializable
data class Institution(
    val id: String,
    val name: String,
    @SerialName("registration_id") val registrationId: String,
    val logo: String? = null,
    val status: String = "VERIFIED",
)

/**
 * Verifier profile linking an authenticated user to an institution.
 */
@Serializable
data class VerifierProfile(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("institution_id") val institutionId: String,
    val institutionName: String = "Apex Global Bank",
    val role: String = "VERIFIER",
    val status: String = "ACTIVE",
)

/**
 * Granular Permission Scope.
 * Explicit permissions for KYC access. Default rawDocument is strictly false.
 */
@Serializable
data class PermissionScope(
    val identity: Boolean = true,
    val kycStatus: Boolean = true,
    val documentAuthenticity: Boolean = true,
    val address: Boolean = false,
    val rawDocument: Boolean = false,
) {
    val hasAnyScope: Boolean get() = identity || kycStatus || documentAuthenticity || address || rawDocument

    val requestedCount: Int
        get() = listOf(identity, kycStatus, documentAuthenticity, address, rawDocument).count { it }

    val summaryText: String
        get() {
            val list = mutableListOf<String>()
            if (identity) list.add("Identity")
            if (kycStatus) list.add("KYC Status")
            if (documentAuthenticity) list.add("Authenticity")
            if (address) list.add("Address")
            if (rawDocument) list.add("Raw Document")
            return if (list.isEmpty()) "None" else list.joinToString(" + ")
        }
}

/**
 * Status of an access request.
 */
enum class AccessRequestStatus {
    PENDING,
    APPROVED,
    DENIED,
    EXPIRED,
    REVOKED,
    CANCELLED,
}

/**
 * Domain entity for an access request submitted by a verifier to a user.
 */
@Serializable
data class AccessRequest(
    val id: String,
    val requesterId: String,
    val institutionId: String,
    val institutionName: String,
    val institutionRegistration: String,
    val userId: String,
    val userBlockId: String? = null,
    val scope: PermissionScope,
    val purpose: String,
    val message: String? = null,
    val requestedAt: Long,
    val expiresAt: Long,
    val status: AccessRequestStatus,
) {
    val isExpired: Boolean get() = System.currentTimeMillis() > expiresAt

    val effectiveStatus: AccessRequestStatus
        get() = if (status == AccessRequestStatus.PENDING && isExpired) AccessRequestStatus.EXPIRED else status

    val formattedRequestedAt: String
        get() = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(requestedAt))

    val formattedExpiresAt: String
        get() = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(expiresAt))
}

/**
 * Status of a granted permission.
 */
enum class PermissionRecordStatus {
    GRANTED,
    EXPIRED,
    REVOKED,
}

/**
 * Domain entity for an active, expired, or revoked access permission.
 */
@Serializable
data class AccessPermission(
    val id: String,
    val accessRequestId: String,
    val userId: String,
    val institutionId: String,
    val institutionName: String,
    val requesterId: String,
    val recordId: String,
    val scope: PermissionScope,
    val grantedAt: Long,
    val expiresAt: Long,
    val revokedAt: Long? = null,
    val blockchainRecordId: String? = null,
    val blockchainTxHash: String? = null,
    val status: PermissionRecordStatus,
) {
    val isExpired: Boolean get() = System.currentTimeMillis() > expiresAt

    val effectiveStatus: PermissionRecordStatus
        get() = if (status == PermissionRecordStatus.GRANTED && isExpired) PermissionRecordStatus.EXPIRED else status

    val isActive: Boolean get() = effectiveStatus == PermissionRecordStatus.GRANTED

    val formattedGrantedAt: String
        get() = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(grantedAt))

    val formattedExpiresAt: String
        get() = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(expiresAt))
}

/**
 * Predefined duration options for access requests.
 */
enum class DurationOption(val seconds: Long, val label: String) {
    ONE_HOUR(3600L, "1 Hour"),
    ONE_DAY(86400L, "1 Day"),
    SEVEN_DAYS(604800L, "7 Days"),
    THIRTY_DAYS(2592000L, "30 Days"),
}

/**
 * Predefined business purpose options for access requests.
 */
enum class PurposeOption(val title: String) {
    ACCOUNT_OPENING("Account Opening"),
    KYC_VERIFICATION("KYC Verification"),
    LOAN_APPLICATION("Loan Application"),
    REGULATORY_COMPLIANCE("Regulatory Compliance"),
    IDENTITY_CONFIRMATION("Identity Confirmation"),
    OTHER("Other"),
}

/**
 * Summary metrics for the Verifier Dashboard.
 */
data class VerifierMetrics(
    val pendingRequestsCount: Int = 0,
    val activePermissionsCount: Int = 0,
    val completedVerificationsCount: Int = 0,
    val expiringSoonCount: Int = 0,
)

// ─── Scoped Data Payloads for Controlled Document Viewer ────────────

@Serializable
data class ScopedIdentity(
    @SerialName("block_id") val blockId: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("kyc_tier") val kycTier: Int = 1,
)

@Serializable
data class ScopedKycStatus(
    val status: String,
    @SerialName("verified_at") val verifiedAt: String,
)

@Serializable
data class ScopedDocumentAuthenticity(
    @SerialName("document_type") val documentType: String,
    @SerialName("sha256_hash") val sha256Hash: String? = null,
    @SerialName("on_chain_record_id") val onChainRecordId: String? = null,
    @SerialName("on_chain_contract") val onChainContract: String? = null,
    @SerialName("is_integrity_verified") val isIntegrityVerified: Boolean = true,
)

@Serializable
data class ScopedRawDocumentAccess(
    @SerialName("document_id") val documentId: String,
    @SerialName("document_type") val documentType: String,
    @SerialName("mime_type") val mimeType: String,
    @SerialName("file_size") val fileSize: Long,
    @SerialName("ipfs_cid_reference") val ipfsCidReference: String? = null,
    @SerialName("viewing_mode") val viewingMode: String = "CONTROLLED_DECRYPTION_VIEW",
)

@Serializable
data class AuthorizedDocumentPayload(
    @SerialName("permission_id") val permissionId: String,
    @SerialName("expires_at") val expiresAt: String,
    val status: String,
    @SerialName("scope_granted") val scopeGranted: PermissionScope,
    val identity: ScopedIdentity? = null,
    @SerialName("kyc_status") val kycStatus: ScopedKycStatus? = null,
    @SerialName("document_authenticity") val documentAuthenticity: ScopedDocumentAuthenticity? = null,
    @SerialName("raw_document_access") val rawDocumentAccess: ScopedRawDocumentAccess? = null,
)
