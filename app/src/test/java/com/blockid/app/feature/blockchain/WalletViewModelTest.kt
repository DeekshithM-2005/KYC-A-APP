package com.blockid.app.feature.blockchain

import com.blockid.app.feature.blockchain.data.remote.BlockchainSupabaseService
import com.blockid.app.feature.blockchain.data.remote.EthereumRpcService
import com.blockid.app.feature.blockchain.data.repository.BlockchainRepositoryImpl
import com.blockid.app.feature.blockchain.data.wallet.WalletConnector
import com.blockid.app.feature.blockchain.domain.model.BlockchainState
import com.blockid.app.feature.blockchain.domain.usecase.ConnectWalletUseCase
import com.blockid.app.feature.blockchain.presentation.WalletViewModel
import com.blockid.app.feature.kyc.data.remote.SupabaseKycConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class WalletViewModelTest {

    private lateinit var viewModel: WalletViewModel
    private lateinit var walletConnector: WalletConnector
    private lateinit var repository: BlockchainRepositoryImpl

    @Before
    fun setUp() {
        val httpClient = HttpClient(OkHttp)
        val rpcService = EthereumRpcService(httpClient)
        walletConnector = WalletConnector(rpcService)

        val config = SupabaseKycConfig()
        val supabaseService = BlockchainSupabaseService(httpClient, config)

        repository = BlockchainRepositoryImpl(walletConnector, rpcService, supabaseService)
        val connectWalletUseCase = ConnectWalletUseCase(repository)

        viewModel = WalletViewModel(
            connectWalletUseCase = connectWalletUseCase,
            walletConnector = walletConnector,
        )
    }

    @Test
    fun initialState_isDisconnected() {
        assertEquals(BlockchainState.Disconnected, viewModel.blockchainState.value)
        assertEquals("", viewModel.customAddressInput.value)
        assertNull(viewModel.errorMessage.value)
    }

    @Test
    fun updateCustomAddress_updatesState() {
        val testAddr = "0x71C80746e5Ffa6c39247169f4460A7426A59f635"
        viewModel.updateCustomAddress(testAddr)
        assertEquals(testAddr, viewModel.customAddressInput.value)
    }

    @Test
    fun disconnectWallet_resetsStateToDisconnected() {
        walletConnector.setTransactionState(com.blockid.app.feature.blockchain.domain.model.TransactionState.Preparing)
        viewModel.disconnectWallet()
        assertEquals(BlockchainState.Disconnected, viewModel.blockchainState.value)
    }

    @Test
    fun clearError_clearsErrorMessage() {
        viewModel.clearError()
        assertNull(viewModel.errorMessage.value)
    }
}
