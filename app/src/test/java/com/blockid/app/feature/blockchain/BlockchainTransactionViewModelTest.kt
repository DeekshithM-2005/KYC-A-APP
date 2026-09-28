package com.blockid.app.feature.blockchain

import androidx.lifecycle.SavedStateHandle
import com.blockid.app.feature.blockchain.data.remote.BlockchainSupabaseService
import com.blockid.app.feature.blockchain.data.remote.EthereumRpcService
import com.blockid.app.feature.blockchain.data.repository.BlockchainRepositoryImpl
import com.blockid.app.feature.blockchain.data.wallet.WalletConnector
import com.blockid.app.feature.blockchain.domain.model.TransactionState
import com.blockid.app.feature.blockchain.domain.usecase.GetTransactionStatusUseCase
import com.blockid.app.feature.blockchain.domain.usecase.RegisterKycOnBlockchainUseCase
import com.blockid.app.feature.blockchain.presentation.BlockchainTransactionViewModel
import com.blockid.app.feature.kyc.data.remote.SupabaseKycConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BlockchainTransactionViewModelTest {

    private lateinit var viewModel: BlockchainTransactionViewModel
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
        val registerUseCase = RegisterKycOnBlockchainUseCase(repository)
        val statusUseCase = GetTransactionStatusUseCase(repository)

        val savedStateHandle = SavedStateHandle(
            mapOf(
                "recordId" to "rec-test-123",
                "documentType" to "National ID",
                "documentHash" to "0xba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                "ipfsCid" to "QmTestHash12345",
            )
        )

        viewModel = BlockchainTransactionViewModel(
            registerKycUseCase = registerUseCase,
            getTransactionStatusUseCase = statusUseCase,
            walletConnector = walletConnector,
            savedStateHandle = savedStateHandle,
        )
    }

    @Test
    fun properties_initializedFromSavedStateHandle() {
        assertEquals("rec-test-123", viewModel.recordId)
        assertEquals("National ID", viewModel.documentType)
        assertEquals("0xba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", viewModel.documentHash)
        assertEquals("QmTestHash12345", viewModel.ipfsCid)
        assertFalse(viewModel.isProcessing.value)
    }

    @Test
    fun userReject_transitionsStateToUserRejected() {
        viewModel.userReject()
        val state = viewModel.transactionState.value
        assertTrue(state is TransactionState.UserRejected)
    }

    @Test
    fun reset_resetsTransactionStateToIdle() {
        viewModel.userReject()
        viewModel.reset()
        assertEquals(TransactionState.Idle, viewModel.transactionState.value)
    }
}
