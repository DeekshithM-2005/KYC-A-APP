package com.blockid.app.feature.blockchain

import com.blockid.app.feature.blockchain.data.remote.EthereumRpcService
import com.blockid.app.feature.blockchain.data.wallet.WalletConnector
import com.blockid.app.feature.blockchain.domain.model.BlockchainState
import com.blockid.app.feature.blockchain.domain.model.TransactionState
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class WalletConnectorTest {

    private lateinit var walletConnector: WalletConnector
    private lateinit var rpcService: EthereumRpcService

    @Before
    fun setUp() {
        val httpClient = HttpClient(OkHttp)
        rpcService = EthereumRpcService(httpClient)
        walletConnector = WalletConnector(rpcService)
    }

    @Test
    fun isValidAddress_validatesEthereumHexAddressesCorrectly() {
        assertTrue(walletConnector.isValidAddress("0x71C80746e5Ffa6c39247169f4460A7426A59f635"))
        assertTrue(walletConnector.isValidAddress("0x0000000000000000000000000000000000000000"))
        assertTrue(walletConnector.isValidAddress("0xabcdef1234567890abcdef1234567890abcdef12"))

        // Invalid: too short
        assertFalse(walletConnector.isValidAddress("0x1234"))
        // Invalid: missing 0x prefix
        assertFalse(walletConnector.isValidAddress("71C80746e5Ffa6c39247169f4460A7426A59f635"))
        // Invalid: non-hex characters
        assertFalse(walletConnector.isValidAddress("0xZZC80746e5Ffa6c39247169f4460A7426A59f635"))
        // Invalid: blank
        assertFalse(walletConnector.isValidAddress(""))
    }

    @Test
    fun initialState_isDisconnected() {
        assertEquals(BlockchainState.Disconnected, walletConnector.blockchainState.value)
        assertEquals(TransactionState.Idle, walletConnector.transactionState.value)
    }

    @Test
    fun connectWallet_withValidDemoAddress_transitionsToConnected() = runBlocking {
        val result = walletConnector.connectWallet(walletConnector.defaultDemoAddress)
        assertTrue(result.isSuccess)
        val state = walletConnector.blockchainState.value
        assertTrue(state is BlockchainState.Connected)
        assertEquals(walletConnector.defaultDemoAddress, (state as BlockchainState.Connected).address)
        assertEquals(11155111L, state.network.chainId)
        assertTrue(state.network.isTestnet)
    }

    @Test
    fun connectWallet_withInvalidAddress_failsAndTransitionsToUnavailable() = runBlocking {
        val result = walletConnector.connectWallet("0xinvalidAddress")
        assertTrue(result.isFailure)
        val state = walletConnector.blockchainState.value
        assertTrue(state is BlockchainState.Unavailable)
    }

    @Test
    fun disconnect_resetsStateToDisconnectedAndIdle() = runBlocking {
        walletConnector.connectWallet()
        walletConnector.setTransactionState(TransactionState.Preparing)

        walletConnector.disconnect()
        assertEquals(BlockchainState.Disconnected, walletConnector.blockchainState.value)
        assertEquals(TransactionState.Idle, walletConnector.transactionState.value)
    }

    @Test
    fun resetTransactionState_setsStateToIdle() {
        walletConnector.setTransactionState(TransactionState.Failed("Some error"))
        walletConnector.resetTransactionState()
        assertEquals(TransactionState.Idle, walletConnector.transactionState.value)
    }
}
