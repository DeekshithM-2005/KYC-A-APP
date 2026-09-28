package com.blockid.app.feature.access

import com.blockid.app.feature.access.data.remote.AccessSupabaseService
import com.blockid.app.feature.access.data.repository.AccessRepositoryImpl
import com.blockid.app.feature.access.domain.model.DurationOption
import com.blockid.app.feature.access.domain.model.PermissionScope
import com.blockid.app.feature.access.domain.model.PurposeOption
import com.blockid.app.feature.access.domain.usecase.CreateAccessRequestUseCase
import com.blockid.app.feature.verifier.presentation.CreateAccessRequestViewModel
import com.blockid.app.feature.auth.domain.SessionManager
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
import java.lang.reflect.Proxy

class CreateAccessRequestViewModelTest {

    private lateinit var viewModel: CreateAccessRequestViewModel
    private lateinit var repository: AccessRepositoryImpl
    private lateinit var createUseCase: CreateAccessRequestUseCase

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
        createUseCase = CreateAccessRequestUseCase(repository)

        viewModel = CreateAccessRequestViewModel(createUseCase)
    }

    @Test
    fun initialState_hasDefaultScopeAndValues() {
        val state = viewModel.uiState.value
        assertEquals("", state.targetIdentifier)
        assertTrue(state.scope.identity)
        assertTrue(state.scope.kycStatus)
        assertTrue(state.scope.documentAuthenticity)
        assertFalse(state.scope.address)
        assertFalse(state.scope.rawDocument)
        assertEquals(PurposeOption.ACCOUNT_OPENING, state.selectedPurpose)
        assertEquals(DurationOption.SEVEN_DAYS, state.selectedDuration)
        assertFalse(state.isSubmitting)
        assertNull(state.successRequest)
        assertNull(state.errorMessage)
    }

    @Test
    fun onTargetIdentifierChanged_updatesIdentifierAndClearsError() {
        viewModel.onTargetIdentifierChanged("BID-94A2B81F")
        assertEquals("BID-94A2B81F", viewModel.uiState.value.targetIdentifier)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun togglingScopeFields_updatesScopeCorrectly() {
        viewModel.onToggleAddress(true)
        assertTrue(viewModel.uiState.value.scope.address)

        viewModel.onToggleRawDocument(true)
        assertTrue(viewModel.uiState.value.scope.rawDocument)

        viewModel.onToggleIdentity(false)
        assertFalse(viewModel.uiState.value.scope.identity)
    }

    @Test
    fun submitRequest_withEmptyIdentifier_setsValidationError() {
        viewModel.onTargetIdentifierChanged("   ")
        viewModel.submitRequest()

        assertNotNull(viewModel.uiState.value.errorMessage)
        assertTrue(viewModel.uiState.value.errorMessage?.contains("BlockID") == true)
        assertNull(viewModel.uiState.value.successRequest)
    }

    @Test
    fun submitRequest_withNoScopeSelected_setsValidationError() {
        viewModel.onTargetIdentifierChanged("BID-12345678")
        viewModel.onToggleIdentity(false)
        viewModel.onToggleKycStatus(false)
        viewModel.onToggleAuthenticity(false)
        viewModel.onToggleAddress(false)
        viewModel.onToggleRawDocument(false)

        viewModel.submitRequest()

        assertNotNull(viewModel.uiState.value.errorMessage)
        assertTrue(viewModel.uiState.value.errorMessage?.contains("permission scope") == true)
    }

    @Test
    fun onSelectPurposeAndDuration_updatesStateCorrectly() {
        viewModel.onTargetIdentifierChanged("BID-94A2B81F")
        viewModel.onSelectPurpose(PurposeOption.LOAN_APPLICATION)
        viewModel.onSelectDuration(DurationOption.THIRTY_DAYS)
        viewModel.onCustomMessageChanged("Mortgage application verification")

        val state = viewModel.uiState.value
        assertEquals("BID-94A2B81F", state.targetIdentifier)
        assertEquals(PurposeOption.LOAN_APPLICATION, state.selectedPurpose)
        assertEquals(DurationOption.THIRTY_DAYS, state.selectedDuration)
        assertEquals("Mortgage application verification", state.customMessage)
        assertNull(state.errorMessage)
    }
}
