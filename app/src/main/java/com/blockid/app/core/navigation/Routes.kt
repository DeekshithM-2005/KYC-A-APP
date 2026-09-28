package com.blockid.app.core.navigation

import kotlinx.serialization.Serializable

/**
 * BlockID Navigation Routes
 *
 * Type-safe navigation routes using Kotlin Serialization
 * with Navigation Compose 2.8+ type-safe APIs.
 */

// ─── Main Tab Routes ────────────────────────────────────────────

@Serializable
object HomeRoute

@Serializable
object IdentityRoute

@Serializable
object AccessRoute

@Serializable
object ActivityRoute

// ─── Auth & Onboarding Routes ───────────────────────────────────

@Serializable
object SplashRoute

@Serializable
object OnboardingRoute

@Serializable
object PhoneLoginRoute

@Serializable
data class OtpRoute(val phone: String)

@Serializable
object BiometricSetupRoute

@Serializable
object BiometricUnlockRoute

// ─── Profile & Settings Routes ──────────────────────────────────

@Serializable
object ProfileRoute

@Serializable
object SecuritySettingsRoute

// ─── Detail Routes (Phase 3+) ───────────────────────────────────

@Serializable
data class TransactionDetailRoute(val transactionId: String)

@Serializable
data class DocumentDetailRoute(val documentId: String)

@Serializable
data class AccessDetailRoute(val requestId: String)

// ─── KYC Routes (Phase 3) ───────────────────────────────────────

@Serializable
object KycDocumentSelectRoute

@Serializable
object DocumentPreviewRoute

@Serializable
object SecureUploadRoute

@Serializable
object KycSuccessRoute

@Serializable
object KycStatusRoute

@Serializable
object KycHistoryRoute

@Serializable
data class KycDocumentDetailRoute(val submissionId: String)

// ─── Blockchain Routes (Phase 4) ────────────────────────────────

@Serializable
object WalletRoute

@Serializable
data class BlockchainTransactionRoute(
    val recordId: String,
    val documentType: String,
    val documentHash: String,
    val ipfsCid: String,
    val submissionId: String? = null,
)

@Serializable
data class IntegrityVerificationRoute(
    val recordId: String,
    val documentHash: String,
    val documentName: String = "Identity Document",
)

// ─── Verifier & Access Routes (Phase 5) ─────────────────────────

@Serializable
object VerifierDashboardRoute

@Serializable
data class CreateAccessRequestRoute(
    val targetIdentifier: String? = null,
)

@Serializable
object VerifierRequestsRoute

@Serializable
data class VerifierDocumentViewerRoute(
    val permissionId: String,
)

@Serializable
object VerifierSearchRoute

@Serializable
data class AccessRequestDetailsRoute(
    val requestId: String,
)

// ─── Company & Accounting Routes ─────────────────────────────────

@Serializable
object CompanyDashboardRoute

@Serializable
object CompanyAccountingRoute

@Serializable
object CompanyRequestsRoute

