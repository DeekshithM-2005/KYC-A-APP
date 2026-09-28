package com.blockid.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blockid.app.core.designsystem.component.VerificationStatus
import com.blockid.app.core.preferences.UserPreferencesRepository
import com.blockid.app.feature.auth.domain.SessionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import com.blockid.app.feature.blockchain.data.wallet.WalletConnector
import com.blockid.app.feature.kyc.domain.model.KycStatus
import com.blockid.app.feature.kyc.domain.repository.KycRepository
import kotlinx.coroutines.launch

/**
 * Audit / Activity Event Model.
 */
data class ActivityEvent(
    val id: String,
    val title: String,
    val description: String,
    val timestampFormatted: String,
    val status: VerificationStatus,
)

/**
 * Home Screen UI State.
 */
data class HomeUiState(
    val greeting: String = "Welcome",
    val userName: String = "BlockID User",
    val blockId: String = "BID-7F89-4B2E",
    val verificationStatus: VerificationStatus = VerificationStatus.NOT_VERIFIED,
    val walletAddress: String? = null,
    val walletBalance: String? = null,
    val isWalletConnected: Boolean = false,
    val isBiometricsActive: Boolean = false,
    val recentActivities: List<ActivityEvent> = emptyList(),
    val isLoading: Boolean = false,
)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val sessionManager: SessionManager,
    private val preferencesRepository: UserPreferencesRepository,
    private val kycRepository: KycRepository,
    private val walletConnector: WalletConnector,
) : ViewModel() {

    private val _recentActivities = MutableStateFlow(getInitialMockActivities())
    private val _kycStatus = MutableStateFlow(VerificationStatus.NOT_VERIFIED)

    init {
        loadKycStatus()
    }

    fun loadKycStatus() {
        viewModelScope.launch {
            kycRepository.getLatestSubmissionStatus().fold(
                onSuccess = { status ->
                    _kycStatus.value = when (status) {
                        KycStatus.VERIFIED -> VerificationStatus.VERIFIED
                        KycStatus.PENDING_REVIEW, KycStatus.UNDER_REVIEW -> VerificationStatus.PENDING
                        KycStatus.PROCESSING -> VerificationStatus.PROCESSING
                        KycStatus.REJECTED -> VerificationStatus.REJECTED
                        KycStatus.EXPIRED -> VerificationStatus.EXPIRED
                        KycStatus.DRAFT -> VerificationStatus.DRAFT
                        null, KycStatus.REVOKED -> VerificationStatus.NOT_VERIFIED
                    }
                },
                onFailure = { /* Keep current */ }
            )
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        sessionManager.sessionState,
        preferencesRepository.isBiometricEnabled,
        _recentActivities,
        _kycStatus,
        walletConnector.blockchainState,
    ) { sessionState, isBiometricEnabled, activities, kycStatus, blockchainState ->
        val session = sessionManager.currentSession
        val userPhone = session?.user?.phone ?: ""
        val metadataName = session?.user?.userMetadata?.get("name")
        val displayName = when {
            !metadataName.isNullOrBlank() -> metadataName
            userPhone.isNotBlank() -> userPhone
            else -> "BlockID Holder"
        }

        // Generate consistent BID identifier from user ID
        val userId = session?.user?.id ?: "DEMO"
        val formattedId = "BID-${userId.takeLast(4).uppercase()}-${userId.take(4).uppercase()}"

        val connectedAddr = (blockchainState as? com.blockid.app.feature.blockchain.domain.model.BlockchainState.Connected)?.address
        val connectedBalance = (blockchainState as? com.blockid.app.feature.blockchain.domain.model.BlockchainState.Connected)?.balanceFormatted

        HomeUiState(
            greeting = resolveGreeting(),
            userName = displayName,
            blockId = formattedId,
            verificationStatus = kycStatus,
            walletAddress = connectedAddr,
            walletBalance = connectedBalance,
            isWalletConnected = connectedAddr != null,
            isBiometricsActive = isBiometricEnabled,
            recentActivities = activities,
            isLoading = false,
        )
    }
.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = HomeUiState(greeting = resolveGreeting()),
    )

    private fun resolveGreeting(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    private fun getInitialMockActivities(): List<ActivityEvent> {
        val dateFormat = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
        val now = System.currentTimeMillis()
        return listOf(
            ActivityEvent(
                id = "evt-1",
                title = "Phone Authenticated",
                description = "Supabase secure phone OTP verified successfully.",
                timestampFormatted = dateFormat.format(Date(now - 120000L)),
                status = VerificationStatus.VERIFIED,
            ),
            ActivityEvent(
                id = "evt-2",
                title = "Security Keys Initialized",
                description = "Android Keystore hardware master key provisioned.",
                timestampFormatted = dateFormat.format(Date(now - 300000L)),
                status = VerificationStatus.VERIFIED,
            ),
        )
    }
}
