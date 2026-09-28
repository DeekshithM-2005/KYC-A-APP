package com.blockid.app.feature.blockchain.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blockid.app.feature.blockchain.domain.model.IntegrityVerificationResult
import com.blockid.app.feature.blockchain.domain.usecase.VerifyDocumentIntegrityUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface IntegrityVerificationState {
    data object Loading : IntegrityVerificationState
    data class Success(val result: IntegrityVerificationResult) : IntegrityVerificationState
    data class Error(val message: String) : IntegrityVerificationState
}

@HiltViewModel
class IntegrityVerificationViewModel @Inject constructor(
    private val verifyDocumentIntegrityUseCase: VerifyDocumentIntegrityUseCase,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val recordId: String = savedStateHandle["recordId"] ?: "doc-default"
    val localHash: String = savedStateHandle["documentHash"] ?: "0x0000000000000000000000000000000000000000000000000000000000000000"
    val documentName: String = savedStateHandle["documentName"] ?: "Identity Document"

    private val _verificationState = MutableStateFlow<IntegrityVerificationState>(IntegrityVerificationState.Loading)
    val verificationState: StateFlow<IntegrityVerificationState> = _verificationState.asStateFlow()

    init {
        performVerification()
    }

    fun performVerification() {
        viewModelScope.launch {
            _verificationState.value = IntegrityVerificationState.Loading
            val result = verifyDocumentIntegrityUseCase(
                recordId = recordId,
                localDocumentHash = localHash,
            )

            result.fold(
                onSuccess = { res ->
                    _verificationState.value = IntegrityVerificationState.Success(res)
                },
                onFailure = { err ->
                    _verificationState.value = IntegrityVerificationState.Error(err.message ?: "Verification failed")
                }
            )
        }
    }
}
