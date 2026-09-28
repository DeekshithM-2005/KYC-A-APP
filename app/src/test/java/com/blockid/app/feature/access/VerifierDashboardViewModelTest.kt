package com.blockid.app.feature.access

import com.blockid.app.feature.access.data.remote.AccessSupabaseService
import com.blockid.app.feature.access.data.repository.AccessRepositoryImpl
import com.blockid.app.feature.access.domain.usecase.GetAccessRequestsUseCase
import com.blockid.app.feature.auth.domain.SessionManager
import com.blockid.app.feature.access.domain.model.VerifierMetrics
import com.blockid.app.feature.access.domain.model.VerifierProfile
import com.blockid.app.feature.kyc.data.remote.SupabaseKycConfig
import com.blockid.app.feature.verifier.presentation.VerifierDashboardViewModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class VerifierDashboardViewModelTest {

    private lateinit var viewModel: VerifierDashboardViewModel
    private lateinit var repository: AccessRepositoryImpl
    private lateinit var getAccessRequestsUseCase: GetAccessRequestsUseCase

    @Before
    fun setUp() {
        val httpClient = HttpClient(OkHttp)
        val config = SupabaseKycConfig()

        val dummySessionManager = SessionManager()
        dummySessionManager.setSessionForTesting(
            com.blockid.app.feature.auth.model.UserSession(
                accessToken = "test-token",
                refreshToken = "test-refresh",
                user = com.blockid.app.feature.auth.model.AuthUser(id = "vp-apex-1", phone = "+1234567890"),
                expiresAtMillis = System.currentTimeMillis() + 3600000L,
            )
        )

        val remoteService = AccessSupabaseService(httpClient, config, dummySessionManager)
        repository = AccessRepositoryImpl(remoteService, dummySessionManager)
        getAccessRequestsUseCase = GetAccessRequestsUseCase(repository)

        viewModel = VerifierDashboardViewModel(getAccessRequestsUseCase, dummySessionManager)
    }

    @Test
    fun initialState_hasDefaults() {
        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNull(state.verifierProfile)
        assertEquals(0, state.metrics.pendingRequestsCount)
        assertEquals(0, state.metrics.activePermissionsCount)
        assertNull(state.errorMessage)
    }

    @Test
    fun uiState_copy_updatesProfileAndMetrics() {
        val initialState = viewModel.uiState.value
        val testProfile = VerifierProfile(
            id = "vp-apex-1",
            userId = "verifier-user-1",
            institutionId = "inst-1",
            institutionName = "Apex Global Bank",
            role = "VERIFIER",
            status = "ACTIVE",
        )
        val testMetrics = VerifierMetrics(
            pendingRequestsCount = 5,
            activePermissionsCount = 3,
            completedVerificationsCount = 12,
            expiringSoonCount = 1,
        )

        val updated = initialState.copy(
            verifierProfile = testProfile,
            metrics = testMetrics,
            isLoading = false,
        )

        assertEquals("Apex Global Bank", updated.verifierProfile?.institutionName)
        assertEquals(5, updated.metrics.pendingRequestsCount)
        assertEquals(3, updated.metrics.activePermissionsCount)
        assertFalse(updated.isLoading)
    }
}
