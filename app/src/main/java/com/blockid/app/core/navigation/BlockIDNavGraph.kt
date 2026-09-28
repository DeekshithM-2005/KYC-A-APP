package com.blockid.app.core.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.blockid.app.core.designsystem.theme.Motion
import com.blockid.app.core.preferences.UserPreferencesRepository
import com.blockid.app.core.security.BiometricHelper
import com.blockid.app.feature.access.AccessScreen
import com.blockid.app.feature.activity.ActivityScreen
import com.blockid.app.feature.auth.domain.SessionManager
import com.blockid.app.feature.auth.presentation.AuthViewModel
import com.blockid.app.feature.auth.presentation.BiometricSetupScreen
import com.blockid.app.feature.auth.presentation.BiometricUnlockScreen
import com.blockid.app.feature.auth.presentation.EmailLoginScreen
import com.blockid.app.feature.home.HomeScreen
import com.blockid.app.feature.home.HomeViewModel
import com.blockid.app.feature.identity.IdentityScreen
import com.blockid.app.feature.onboarding.OnboardingScreen
import com.blockid.app.feature.profile.ProfileScreen
import com.blockid.app.feature.profile.ProfileViewModel
import com.blockid.app.feature.security.SecurityScreen
import com.blockid.app.feature.security.SecurityViewModel
import com.blockid.app.feature.splash.SplashScreen
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation.NavBackStackEntry
import com.blockid.app.feature.access.domain.model.UserRole
import com.blockid.app.feature.access.presentation.AccessRequestDetailsScreen
import com.blockid.app.feature.verifier.presentation.CreateAccessRequestScreen
import com.blockid.app.feature.verifier.presentation.CreateAccessRequestViewModel
import com.blockid.app.feature.verifier.presentation.VerifierDashboardScreen
import com.blockid.app.feature.verifier.presentation.VerifierDocumentViewerScreen
import com.blockid.app.feature.verifier.presentation.VerifierRequestsScreen
import com.blockid.app.feature.verifier.presentation.VerifierSearchScreen
import com.blockid.app.feature.accounting.presentation.CompanyAccountingScreen
import com.blockid.app.feature.accounting.presentation.CompanyDashboardScreen
import com.blockid.app.feature.kyc.presentation.DocumentDetailsScreen
import com.blockid.app.feature.kyc.presentation.DocumentPreviewScreen
import com.blockid.app.feature.kyc.presentation.KycDocumentSelectScreen
import com.blockid.app.feature.kyc.presentation.KycHistoryScreen
import com.blockid.app.feature.kyc.presentation.KycStatusScreen
import com.blockid.app.feature.kyc.presentation.KycSuccessScreen
import com.blockid.app.feature.kyc.presentation.KycViewModel
import com.blockid.app.feature.kyc.presentation.SecureDocumentUploadScreen
import com.blockid.app.feature.blockchain.presentation.BlockchainTransactionScreen
import com.blockid.app.feature.blockchain.presentation.BlockchainTransactionViewModel
import com.blockid.app.feature.blockchain.presentation.IntegrityVerificationScreen
import com.blockid.app.feature.blockchain.presentation.IntegrityVerificationViewModel
import com.blockid.app.feature.blockchain.presentation.TransactionDetailsScreen
import com.blockid.app.feature.blockchain.presentation.WalletScreen
import com.blockid.app.feature.blockchain.presentation.WalletViewModel

/**
 * BlockID Navigation Graph
 *
 * Central navigation host managing both unauthenticated and authenticated graphs.
 * Uses shared-axis transitions for premium feel.
 */
@Composable
fun BlockIDNavGraph(
    navController: NavHostController,
    sessionManager: SessionManager,
    preferencesRepository: UserPreferencesRepository,
    biometricHelper: BiometricHelper,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = SplashRoute,
        modifier = modifier,
        enterTransition = {
            fadeIn(animationSpec = tween(Motion.DurationMedium)) +
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(Motion.DurationMedium, easing = Motion.StandardEasing),
                    initialOffset = { it / 5 },
                )
        },
        exitTransition = {
            fadeOut(animationSpec = tween(Motion.DurationFast))
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(Motion.DurationMedium)) +
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(Motion.DurationMedium, easing = Motion.StandardEasing),
                    initialOffset = { it / 5 },
                )
        },
        popExitTransition = {
            fadeOut(animationSpec = tween(Motion.DurationFast))
        },
    ) {
        // ─── Splash Destination ─────────────────────────────────
        composable<SplashRoute> {
            SplashScreen(
                sessionManager = sessionManager,
                preferencesRepository = preferencesRepository,
                onNavigateToHome = {
                    val dest = when (sessionManager.userRole.value) {
                        UserRole.COMPANY -> CompanyDashboardRoute
                        UserRole.VERIFIER -> VerifierDashboardRoute
                        else -> HomeRoute
                    }
                    navController.navigate(dest) {
                        popUpTo(SplashRoute) { inclusive = true }
                    }
                },
                onNavigateToBiometricUnlock = {
                    navController.navigate(BiometricUnlockRoute) {
                        popUpTo(SplashRoute) { inclusive = true }
                    }
                },
                onNavigateToOnboarding = {
                    navController.navigate(OnboardingRoute) {
                        popUpTo(SplashRoute) { inclusive = true }
                    }
                },
                onNavigateToLogin = {
                    navController.navigate(PhoneLoginRoute) {
                        popUpTo(SplashRoute) { inclusive = true }
                    }
                },
            )
        }

        // ─── Onboarding Destination ─────────────────────────────
        composable<OnboardingRoute> {
            OnboardingScreen(
                preferencesRepository = preferencesRepository,
                onComplete = {
                    navController.navigate(PhoneLoginRoute) {
                        popUpTo(OnboardingRoute) { inclusive = true }
                    }
                },
            )
        }

        // ─── Email Login Destination ────────────────────────────
        composable<PhoneLoginRoute> {
            val authViewModel: AuthViewModel = hiltViewModel()
            EmailLoginScreen(
                viewModel = authViewModel,
                onAuthSuccess = {
                    navController.navigate(BiometricSetupRoute) {
                        popUpTo(PhoneLoginRoute) { inclusive = true }
                    }
                },
            )
        }

        // ─── Biometric Setup Destination ────────────────────────
        composable<BiometricSetupRoute> {
            BiometricSetupScreen(
                preferencesRepository = preferencesRepository,
                onComplete = {
                    val dest = when (sessionManager.userRole.value) {
                        UserRole.COMPANY -> CompanyDashboardRoute
                        UserRole.VERIFIER -> VerifierDashboardRoute
                        else -> HomeRoute
                    }
                    navController.navigate(dest) {
                        popUpTo(BiometricSetupRoute) { inclusive = true }
                    }
                },
            )
        }

        // ─── Biometric Unlock Destination ───────────────────────
        composable<BiometricUnlockRoute> {
            BiometricUnlockScreen(
                biometricHelper = biometricHelper,
                sessionManager = sessionManager,
                onUnlockSuccess = {
                    val dest = when (sessionManager.userRole.value) {
                        UserRole.COMPANY -> CompanyDashboardRoute
                        UserRole.VERIFIER -> VerifierDashboardRoute
                        else -> HomeRoute
                    }
                    navController.navigate(dest) {
                        popUpTo(BiometricUnlockRoute) { inclusive = true }
                    }
                },
                onSignOut = {
                    sessionManager.signOut()
                    navController.navigate(PhoneLoginRoute) {
                        popUpTo(0) { inclusive = true }
                    }
                },
            )
        }

        // ─── Main Tabs ──────────────────────────────────────────
        composable<HomeRoute> {
            val homeViewModel: HomeViewModel = hiltViewModel()
            HomeScreen(
                viewModel = homeViewModel,
                onNavigateToProfile = { navController.navigate(ProfileRoute) },
                onNavigateToIdentity = { navController.navigate(IdentityRoute) },
                onNavigateToAccess = { navController.navigate(AccessRoute) },
                onNavigateToActivity = { navController.navigate(ActivityRoute) },
                onNavigateToSecurity = { navController.navigate(SecuritySettingsRoute) },
                onNavigateToWallet = { navController.navigate(WalletRoute) },
            )
        }

        composable<IdentityRoute> {
            IdentityScreen(
                onStartKyc = { navController.navigate(KycDocumentSelectRoute) },
                onNavigateToWallet = { navController.navigate(WalletRoute) },
            )
        }

        composable<AccessRoute> {
            AccessScreen(
                onNavigateToRequestDetails = { requestId ->
                    navController.navigate(AccessRequestDetailsRoute(requestId = requestId))
                },
                biometricHelper = biometricHelper,
            )
        }

        composable<ActivityRoute> {
            ActivityScreen(
                onNavigateToTransaction = { txHash ->
                    navController.navigate(TransactionDetailRoute(transactionId = txHash))
                },
            )
        }

        // ─── Profile & Settings ─────────────────────────────────
        composable<ProfileRoute> {
            val profileViewModel: ProfileViewModel = hiltViewModel()
            ProfileScreen(
                viewModel = profileViewModel,
                onNavigateToSecurity = { navController.navigate(SecuritySettingsRoute) },
                onLogoutSuccess = {
                    navController.navigate(PhoneLoginRoute) {
                        popUpTo(0) { inclusive = true }
                    }
                },
            )
        }

        composable<SecuritySettingsRoute> {
            val securityViewModel: SecurityViewModel = hiltViewModel()
            SecurityScreen(
                viewModel = securityViewModel,
                onNavigateBack = { navController.popBackStack() },
                onLogoutAllSuccess = {
                    navController.navigate(PhoneLoginRoute) {
                        popUpTo(0) { inclusive = true }
                    }
                },
            )
        }

        // ─── KYC Flow (Phase 3) ─────────────────────────────────
        composable<KycDocumentSelectRoute> { backStackEntry ->
            val kycViewModel: KycViewModel = hiltViewModel(backStackEntry)
            KycDocumentSelectScreen(
                viewModel = kycViewModel,
                onNavigateBack = { navController.popBackStack() },
                onDocumentSelected = { navController.navigate(DocumentPreviewRoute) },
                onViewHistory = { navController.navigate(KycHistoryRoute) },
            )
        }

        composable<DocumentPreviewRoute> { backStackEntry ->
            val parentEntry = remember(backStackEntry) {
                try {
                    navController.getBackStackEntry(KycDocumentSelectRoute)
                } catch (e: Exception) {
                    backStackEntry
                }
            }
            val kycViewModel: KycViewModel = hiltViewModel(parentEntry)
            DocumentPreviewScreen(
                viewModel = kycViewModel,
                onNavigateBack = { navController.popBackStack() },
                onProceedToUpload = { navController.navigate(SecureUploadRoute) },
            )
        }

        composable<SecureUploadRoute> { backStackEntry ->
            val parentEntry = remember(backStackEntry) {
                try {
                    navController.getBackStackEntry(KycDocumentSelectRoute)
                } catch (e: Exception) {
                    backStackEntry
                }
            }
            val kycViewModel: KycViewModel = hiltViewModel(parentEntry)
            SecureDocumentUploadScreen(
                viewModel = kycViewModel,
                onNavigateBack = { navController.popBackStack() },
                onUploadSuccess = {
                    navController.navigate(KycSuccessRoute) {
                        popUpTo(KycDocumentSelectRoute) { inclusive = true }
                    }
                },
            )
        }

        composable<KycSuccessRoute> { backStackEntry ->
            val kycViewModel: KycViewModel = hiltViewModel(backStackEntry)
            KycSuccessScreen(
                viewModel = kycViewModel,
                onTrackStatus = {
                    navController.navigate(KycStatusRoute) {
                        popUpTo(KycSuccessRoute) { inclusive = true }
                    }
                },
                onReturnHome = {
                    navController.navigate(HomeRoute) {
                        popUpTo(HomeRoute) { inclusive = false }
                    }
                },
            )
        }

        composable<KycStatusRoute> { backStackEntry ->
            val kycViewModel: KycViewModel = hiltViewModel(backStackEntry)
            KycStatusScreen(
                viewModel = kycViewModel,
                onNavigateBack = { navController.popBackStack() },
                onViewHistory = { navController.navigate(KycHistoryRoute) },
                onResubmit = { navController.navigate(KycDocumentSelectRoute) },
            )
        }

        composable<KycHistoryRoute> { backStackEntry ->
            val kycViewModel: KycViewModel = hiltViewModel(backStackEntry)
            KycHistoryScreen(
                viewModel = kycViewModel,
                onNavigateBack = { navController.popBackStack() },
                onSelectSubmission = { subId ->
                    navController.navigate(KycDocumentDetailRoute(submissionId = subId))
                },
                onAddNewDocument = { navController.navigate(KycDocumentSelectRoute) },
            )
        }

        composable<KycDocumentDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<KycDocumentDetailRoute>()
            val kycViewModel: KycViewModel = hiltViewModel(backStackEntry)
            DocumentDetailsScreen(
                submissionId = route.submissionId,
                viewModel = kycViewModel,
                onNavigateBack = { navController.popBackStack() },
                onVerifyOnChain = { recordId, hash ->
                    navController.navigate(IntegrityVerificationRoute(recordId = recordId, documentHash = hash))
                },
                onAnchorOnChain = { recordId, docType, hash, cid ->
                    navController.navigate(
                        BlockchainTransactionRoute(
                            recordId = recordId,
                            documentType = docType,
                            documentHash = hash,
                            ipfsCid = cid,
                            submissionId = route.submissionId,
                        )
                    )
                },
            )
        }

        // ─── Blockchain Flow (Phase 4) ──────────────────────────
        composable<WalletRoute> {
            val walletViewModel: WalletViewModel = hiltViewModel()
            WalletScreen(
                viewModel = walletViewModel,
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable<BlockchainTransactionRoute> { backStackEntry ->
            val txViewModel: BlockchainTransactionViewModel = hiltViewModel(backStackEntry)
            BlockchainTransactionScreen(
                viewModel = txViewModel,
                onNavigateBack = { navController.popBackStack() },
                onSuccessDone = { navController.popBackStack() },
            )
        }

        composable<IntegrityVerificationRoute> { backStackEntry ->
            val integrityViewModel: IntegrityVerificationViewModel = hiltViewModel(backStackEntry)
            IntegrityVerificationScreen(
                viewModel = integrityViewModel,
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable<TransactionDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<TransactionDetailRoute>()
            TransactionDetailsScreen(
                transactionHash = route.transactionId,
                onNavigateBack = { navController.popBackStack() },
            )
        }

        // ─── Verifier & Access Flows (Phase 5) ──────────────────
        composable<AccessRequestDetailsRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<AccessRequestDetailsRoute>()
            AccessRequestDetailsScreen(
                requestId = route.requestId,
                onNavigateBack = { navController.popBackStack() },
                biometricHelper = biometricHelper,
            )
        }

        composable<VerifierDashboardRoute> {
            VerifierDashboardScreen(
                onNavigateToCreateRequest = { navController.navigate(CreateAccessRequestRoute()) },
                onNavigateToScanQr = { navController.navigate(VerifierSearchRoute) },
                onNavigateToAllRequests = { navController.navigate(VerifierRequestsRoute) },
                onNavigateToDocumentViewer = { permId -> navController.navigate(VerifierDocumentViewerRoute(permissionId = permId)) },
            )
        }

        composable<CreateAccessRequestRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<CreateAccessRequestRoute>()
            val vm: CreateAccessRequestViewModel = hiltViewModel()
            LaunchedEffect(route.targetIdentifier) {
                route.targetIdentifier?.let { vm.onTargetIdentifierChanged(it) }
            }
            CreateAccessRequestScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToScanQr = { navController.navigate(VerifierSearchRoute) },
                viewModel = vm,
            )
        }

        composable<VerifierRequestsRoute> {
            VerifierRequestsScreen(
                onNavigateToDocumentViewer = { permId -> navController.navigate(VerifierDocumentViewerRoute(permissionId = permId)) },
            )
        }

        composable<VerifierDocumentViewerRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<VerifierDocumentViewerRoute>()
            VerifierDocumentViewerScreen(
                permissionId = route.permissionId,
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable<VerifierSearchRoute> {
            VerifierSearchScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToCreateRequest = { target ->
                    navController.navigate(CreateAccessRequestRoute(targetIdentifier = target))
                },
            )
        }

        // ─── Company & Accounting Destinations ───────────────────
        composable<CompanyDashboardRoute> {
            CompanyDashboardScreen(
                onNavigateToCreateRequest = { navController.navigate(CreateAccessRequestRoute()) },
                onNavigateToScanQr = { navController.navigate(VerifierSearchRoute) },
                onNavigateToAccounting = { navController.navigate(CompanyAccountingRoute) },
                onNavigateToAllRequests = { navController.navigate(VerifierRequestsRoute) },
                onNavigateToDocumentViewer = { permId -> navController.navigate(VerifierDocumentViewerRoute(permissionId = permId)) },
            )
        }

        composable<CompanyAccountingRoute> {
            CompanyAccountingScreen()
        }
    }
}

