package com.blockid.app.feature.blockchain.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blockid.app.feature.blockchain.data.wallet.WalletConnector
import com.blockid.app.feature.blockchain.domain.model.BlockchainState
import com.blockid.app.feature.blockchain.domain.model.TransactionState
import com.blockid.app.feature.blockchain.domain.usecase.GetTransactionStatusUseCase
import com.blockid.app.feature.blockchain.domain.usecase.RegisterKycOnBlockchainUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BlockchainTransactionViewModel @Inject constructor(
    private val registerKycUseCase: RegisterKycOnBlockchainUseCase,
    private val getTransactionStatusUseCase: GetTransactionStatusUseCase,
    private val walletConnector: WalletConnector,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val transactionState: StateFlow<TransactionState> = walletConnector.transactionState
    val blockchainState: StateFlow<BlockchainState> = walletConnector.blockchainState

    val recordId: String = savedStateHandle["recordId"] ?: "rec-${System.currentTimeMillis()}"
    val documentType: String = savedStateHandle["documentType"] ?: "Passport"
    val documentHash: String = savedStateHandle["documentHash"] ?: "0x0000000000000000000000000000000000000000000000000000000000000000"
    val ipfsCid: String = savedStateHandle["ipfsCid"] ?: ""
    val kycSubmissionId: String? = savedStateHandle["submissionId"]

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    fun submitTransaction() {
        if (_isProcessing.value) return
        if (ipfsCid.isBlank()) {
            walletConnector.setTransactionState(
                TransactionState.Failed(errorMessage = "Missing valid IPFS Content Identifier (CID). Cannot register KYC record without cryptographic storage reference.", isRetryable = false)
            )
            return
        }
        _isProcessing.value = true

        viewModelScope.launch {
            if (walletConnector.blockchainState.value !is BlockchainState.Connected) {
                walletConnector.connectWallet()
            }
            val result = registerKycUseCase(
                recordId = recordId,
                documentType = documentType,
                documentHash = documentHash,
                ipfsCid = ipfsCid,
                kycSubmissionId = kycSubmissionId,
            )

            result.onFailure { error ->
                walletConnector.setTransactionState(
                    TransactionState.Failed(errorMessage = error.message ?: "Transaction failed to broadcast", isRetryable = true)
                )
            }
            _isProcessing.value = false
        }
    }

    fun userReject() {
        walletConnector.setTransactionState(TransactionState.UserRejected())
    }

    fun reset() {
        walletConnector.resetTransactionState()
    }
}
