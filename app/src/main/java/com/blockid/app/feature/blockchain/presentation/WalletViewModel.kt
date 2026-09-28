package com.blockid.app.feature.blockchain.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.blockid.app.feature.blockchain.data.wallet.WalletConnector
import com.blockid.app.feature.blockchain.domain.model.BlockchainState
import com.blockid.app.feature.blockchain.domain.usecase.ConnectWalletUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WalletViewModel @Inject constructor(
    private val connectWalletUseCase: ConnectWalletUseCase,
    private val walletConnector: WalletConnector,
) : ViewModel() {

    val blockchainState: StateFlow<BlockchainState> = walletConnector.blockchainState

    private val _customAddressInput = MutableStateFlow("")
    val customAddressInput: StateFlow<String> = _customAddressInput.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun updateCustomAddress(address: String) {
        _customAddressInput.value = address
    }

    fun connectWallet(customAddress: String? = null) {
        viewModelScope.launch {
            _errorMessage.value = null
            val addr = customAddress ?: _customAddressInput.value.takeIf { it.isNotBlank() }
            val result = connectWalletUseCase(addr)
            result.onFailure { error ->
                _errorMessage.value = error.message ?: "Failed to connect wallet"
            }
        }
    }

    fun connectDemoWallet() {
        connectWallet(walletConnector.defaultDemoAddress)
    }

    fun disconnectWallet() {
        walletConnector.disconnect()
    }

    fun clearError() {
        _errorMessage.value = null
    }
}
