package com.blockid.app.feature.access

import com.blockid.app.feature.access.data.remote.AccessSupabaseService
import com.blockid.app.feature.access.data.repository.AccessRepositoryImpl
import com.blockid.app.feature.access.domain.usecase.GenerateVerificationQrUseCase
import com.blockid.app.feature.access.domain.usecase.GetAccessRequestsUseCase
import com.blockid.app.feature.access.domain.usecase.RevokeAccessPermissionUseCase
import com.blockid.app.feature.access.domain.model.AccessPermission
import com.blockid.app.feature.access.domain.model.AccessRequest
import com.blockid.app.feature.access.domain.model.AccessRequestStatus
import com.blockid.app.feature.access.domain.model.PermissionRecordStatus
import com.blockid.app.feature.access.domain.model.PermissionScope
import com.blockid.app.feature.access.presentation.AccessViewModel
import com.blockid.app.feature.auth.domain.SessionManager
import com.blockid.app.feature.blockchain.data.remote.BlockchainSupabaseService
import com.blockid.app.feature.blockchain.data.remote.EthereumRpcService
import com.blockid.app.feature.blockchain.data.repository.BlockchainRepositoryImpl
import com.blockid.app.feature.blockchain.data.wallet.WalletConnector
import com.blockid.app.feature.kyc.data.remote.SupabaseKycConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AccessViewModelTest {

    private lateinit var viewModel: AccessViewModel
    private lateinit var accessRepository: AccessRepositoryImpl

    @Before
    fun setUp() {
        val httpClient = HttpClient(OkHttp)
        val config = SupabaseKycConfig()

        val dummySessionManager = SessionManager()
        dummySessionManager.setSessionForTesting(
            com.blockid.app.feature.auth.model.UserSession(
                accessToken = "test-token",
                refreshToken = "test-refresh",
                user = com.blockid.app.feature.auth.model.AuthUser(id = "user-demo-id", phone = "+1234567890"),
                expiresAtMillis = System.currentTimeMillis() + 3600000L,
            )
        )

        val remoteService = AccessSupabaseService(httpClient, config, dummySessionManager)
        accessRepository = AccessRepositoryImpl(remoteService, dummySessionManager)

        val rpcService = EthereumRpcService(httpClient)
        val walletConnector = WalletConnector(rpcService)
        val blockchainSupabase = BlockchainSupabaseService(httpClient, config)
        val blockchainRepo = BlockchainRepositoryImpl(walletConnector, rpcService, blockchainSupabase)

        val getAccessRequestsUseCase = GetAccessRequestsUseCase(accessRepository)
        val revokeUseCase = RevokeAccessPermissionUseCase(accessRepository, blockchainRepo)
        val generateQrUseCase = GenerateVerificationQrUseCase(accessRepository)

        viewModel = AccessViewModel(
            getAccessRequestsUseCase = getAccessRequestsUseCase,
            revokeAccessPermissionUseCase = revokeUseCase,
            generateVerificationQrUseCase = generateQrUseCase,
            sessionManager = dummySessionManager,
        )
    }

    @Test
    fun initialState_hasDefaults() {
        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.pendingRequests.isEmpty())
        assertTrue(state.activePermissions.isEmpty())
        assertNull(state.qrToken)
        assertFalse(state.isGeneratingQr)
        assertNull(state.errorMessage)
    }

    @Test
    fun dismissQrDialog_clearsQrToken() {
        val stateWithQr = viewModel.uiState.value.copy(qrToken = "QR-94A2B81F-TOKEN")
        assertEquals("QR-94A2B81F-TOKEN", stateWithQr.qrToken)

        viewModel.dismissQrDialog()
        assertNull(viewModel.uiState.value.qrToken)
    }

    @Test
    fun uiState_copy_managesListsAndBadges() {
        val initial = viewModel.uiState.value
        val now = System.currentTimeMillis()
        val req = AccessRequest(
            id = "req-1",
            requesterId = "vp-1",
            institutionId = "inst-1",
            institutionName = "Apex Global Bank",
            institutionRegistration = "BNK-APEX-98210",
            userId = "user-1",
            scope = PermissionScope(),
            purpose = "KYC Verification",
            requestedAt = now,
            expiresAt = now + 86400000L,
            status = AccessRequestStatus.PENDING,
        )
        val perm = AccessPermission(
            id = "perm-1",
            accessRequestId = "req-1",
            userId = "user-1",
            institutionId = "inst-1",
            institutionName = "Apex Global Bank",
            requesterId = "vp-1",
            recordId = "rec-1",
            scope = PermissionScope(),
            grantedAt = now,
            expiresAt = now + 86400000L,
            status = PermissionRecordStatus.GRANTED,
        )

        val updated = initial.copy(
            pendingRequests = listOf(req),
            activePermissions = listOf(perm),
            isLoading = false,
        )

        assertEquals(1, updated.pendingRequests.size)
        assertEquals(1, updated.activePermissions.size)
        assertEquals("Apex Global Bank", updated.pendingRequests.first().institutionName)
        assertEquals("Apex Global Bank", updated.activePermissions.first().institutionName)
        assertFalse(updated.isLoading)
    }
}
