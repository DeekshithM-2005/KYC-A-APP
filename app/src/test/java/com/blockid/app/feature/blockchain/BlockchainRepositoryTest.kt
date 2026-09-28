package com.blockid.app.feature.blockchain

import com.blockid.app.feature.blockchain.data.remote.BlockchainSupabaseService
import com.blockid.app.feature.blockchain.data.remote.EthereumRpcService
import com.blockid.app.feature.blockchain.data.repository.BlockchainRepositoryImpl
import com.blockid.app.feature.blockchain.data.wallet.WalletConnector
import com.blockid.app.feature.blockchain.domain.model.AccessStatus
import com.blockid.app.feature.blockchain.domain.model.BlockchainState
import com.blockid.app.feature.blockchain.domain.model.TransactionState
import com.blockid.app.feature.kyc.data.remote.SupabaseKycConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BlockchainRepositoryTest {

    private lateinit var repository: BlockchainRepositoryImpl
    private lateinit var walletConnector: WalletConnector
    private lateinit var rpcService: EthereumRpcService
    private lateinit var supabaseService: BlockchainSupabaseService

    @Before
    fun setUp() {
        val httpClient = HttpClient(OkHttp)
        rpcService = EthereumRpcService(httpClient)
        walletConnector = WalletConnector(rpcService)

        val config = SupabaseKycConfig()
        supabaseService = BlockchainSupabaseService(httpClient, config)

        repository = BlockchainRepositoryImpl(
            walletConnector = walletConnector,
            rpcService = rpcService,
            supabaseService = supabaseService,
        )
    }

    @Test
    fun connectWallet_connectsSuccessfully() = runBlocking {
        val result = repository.connectWallet()
        assertTrue(result.isSuccess)
        val state = repository.blockchainState.value
        assertTrue(state is BlockchainState.Connected)
    }

    @Test
    fun registerKycRecord_transitionsThroughLifecycleAndConfirms() = runBlocking {
        repository.connectWallet()

        val recordId = "test-doc-001"
        val docHash = "0xba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        val ipfsCid = "QmXoypizjW3WknFiJnKLwHCnL72vedxjQkDDP1mXWo6uco"

        val txResult = repository.registerKycRecord(
            recordId = recordId,
            documentType = "Passport",
            documentHash = docHash,
            ipfsCid = ipfsCid,
        )

        assertTrue(txResult.isSuccess)
        val txHash = txResult.getOrNull()
        assertNotNull(txHash)
        assertTrue(txHash!!.startsWith("0x"))

        // Verify transaction state is Confirmed
        val txState = repository.transactionState.value
        assertTrue(txState is TransactionState.Confirmed)
        assertEquals(txHash, (txState as TransactionState.Confirmed).transactionHash)

        // Verify local cached record
        val recordResult = repository.getBlockchainRecord(recordId)
        assertTrue(recordResult.isSuccess)
        val record = recordResult.getOrNull()
        assertNotNull(record)
        assertEquals(recordId, record!!.recordId)
        assertEquals(ipfsCid, record.ipfsCid)
    }

    @Test
    fun verifyDocumentIntegrity_matchingHash_returnsVerified() = runBlocking {
        repository.connectWallet()

        val recordId = "doc-match-test"
        val hash = "0xba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        val cid = "QmTest123"

        repository.registerKycRecord(recordId, "ID Card", hash, cid)

        val verifyResult = repository.verifyDocumentIntegrity(recordId, hash)
        assertTrue(verifyResult.isSuccess)
        val integrity = verifyResult.getOrNull()
        assertNotNull(integrity)
        assertTrue(integrity!!.isMatch)
        assertEquals("VERIFIED", integrity.status)
    }

    @Test
    fun verifyDocumentIntegrity_alteredHash_returnsTamperDetected() = runBlocking {
        repository.connectWallet()

        val recordId = "doc-tamper-test"
        val originalHash = "0xba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        val tamperedHash = "0x1111111111111111111111111111111111111111111111111111111111111111"

        repository.registerKycRecord(recordId, "ID Card", originalHash, "QmTest123")

        val verifyResult = repository.verifyDocumentIntegrity(recordId, tamperedHash)
        assertTrue(verifyResult.isSuccess)
        val integrity = verifyResult.getOrNull()
        assertNotNull(integrity)
        assertFalse(integrity!!.isMatch)
        assertEquals("TAMPER_DETECTED", integrity.status)
    }

    @Test
    fun accessControl_requestGrantRevokeWorkflow() = runBlocking {
        repository.connectWallet()

        val owner = "0x71C80746e5Ffa6c39247169f4460A7426A59f635"
        val recordId = "doc-access-01"

        // 1. Request access
        val reqResult = repository.requestAccess(owner, recordId, "Bank Loan Verification", 30L)
        assertTrue(reqResult.isSuccess)
        val permId = reqResult.getOrNull()!!

        // Initially granted should be false
        val initialHasAccess = repository.hasAccess(owner, recordId).getOrDefault(false)
        assertFalse(initialHasAccess)

        // 2. Grant access
        val grantResult = repository.grantAccess(permId)
        assertTrue(grantResult.isSuccess)

        val grantedHasAccess = repository.hasAccess(owner, recordId).getOrDefault(false)
        assertTrue(grantedHasAccess)

        // 3. Revoke access
        val revokeResult = repository.revokeAccess(permId, "Verification finished")
        assertTrue(revokeResult.isSuccess)

        val revokedHasAccess = repository.hasAccess(owner, recordId).getOrDefault(false)
        assertFalse(revokedHasAccess)
    }
}
