package com.blockid.app.feature.blockchain

import com.blockid.app.feature.blockchain.data.remote.BlockchainSupabaseService
import com.blockid.app.feature.blockchain.data.remote.EthereumRpcService
import com.blockid.app.feature.blockchain.data.repository.BlockchainRepositoryImpl
import com.blockid.app.feature.blockchain.data.wallet.WalletConnector
import com.blockid.app.feature.blockchain.domain.usecase.VerifyDocumentIntegrityUseCase
import com.blockid.app.feature.kyc.data.remote.SupabaseKycConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class VerifyDocumentIntegrityUseCaseTest {

    private lateinit var useCase: VerifyDocumentIntegrityUseCase
    private lateinit var repository: BlockchainRepositoryImpl

    @Before
    fun setUp() {
        val httpClient = HttpClient(OkHttp)
        val rpcService = EthereumRpcService(httpClient)
        val walletConnector = WalletConnector(rpcService)
        val config = SupabaseKycConfig()
        val supabaseService = BlockchainSupabaseService(httpClient, config)

        repository = BlockchainRepositoryImpl(walletConnector, rpcService, supabaseService)
        useCase = VerifyDocumentIntegrityUseCase(repository)
    }

    @Test
    fun invoke_matchingHash_returnsVerifiedResult() = runBlocking {
        repository.connectWallet()

        val recordId = "doc-integrity-1"
        val hash = "0xba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        val cid = "QmIntegrityTest"

        repository.registerKycRecord(recordId, "Passport", hash, cid)

        val result = useCase(recordId, hash)
        assertTrue(result.isSuccess)
        val verification = result.getOrNull()!!
        assertTrue(verification.isMatch)
        assertEquals("VERIFIED", verification.status)
        assertEquals(recordId, verification.recordId)
    }

    @Test
    fun invoke_tamperedHash_returnsTamperDetected() = runBlocking {
        repository.connectWallet()

        val recordId = "doc-integrity-tamper"
        val genuineHash = "0xba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        val tamperedHash = "0x9999999999999999999999999999999999999999999999999999999999999999"

        repository.registerKycRecord(recordId, "Passport", genuineHash, "QmCid")

        val result = useCase(recordId, tamperedHash)
        assertTrue(result.isSuccess)
        val verification = result.getOrNull()!!
        assertFalse(verification.isMatch)
        assertEquals("TAMPER_DETECTED", verification.status)
    }

    @Test(expected = IllegalArgumentException::class)
    fun invoke_blankRecordId_throwsIllegalArgumentException() = runBlocking {
        useCase("", "0x123")
        Unit
    }

    @Test(expected = IllegalArgumentException::class)
    fun invoke_blankHash_throwsIllegalArgumentException() = runBlocking {
        useCase("rec-1", "")
        Unit
    }
}
