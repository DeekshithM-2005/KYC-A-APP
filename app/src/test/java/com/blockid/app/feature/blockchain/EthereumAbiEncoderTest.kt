package com.blockid.app.feature.blockchain

import com.blockid.app.feature.blockchain.data.remote.EthereumAbiEncoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EthereumAbiEncoderTest {

    @Test
    fun padLeft_padsTo64Characters() {
        val padded = EthereumAbiEncoder.padLeft("1")
        assertEquals(64, padded.length)
        assertEquals("0000000000000000000000000000000000000000000000000000000000000001", padded)
    }

    @Test
    fun encodeUint256_formatsHexProperly() {
        val encoded = EthereumAbiEncoder.encodeUint256(64L)
        assertEquals("0000000000000000000000000000000000000000000000000000000000000040", encoded)
    }

    @Test
    fun encodeAddress_pads20ByteAddressTo32Bytes() {
        val address = "0x71C80746e5Ffa6c39247169f4460A7426A59f635"
        val encoded = EthereumAbiEncoder.encodeAddress(address)
        assertEquals(64, encoded.length)
        assertTrue(encoded.startsWith("000000000000000000000000"))
        assertTrue(encoded.endsWith("71c80746e5ffa6c39247169f4460a7426a59f635"))
    }

    @Test
    fun encodeVerifyDocumentHash_matchesExpectedSignature() {
        val calldata = EthereumAbiEncoder.encodeVerifyDocumentHash(
            recordId = "doc-123",
            expectedHashHex = "0x1234567890123456789012345678901234567890123456789012345678901234"
        )
        // Check selector
        assertTrue(calldata.startsWith("0x${EthereumAbiEncoder.SELECTOR_VERIFY_DOCUMENT_HASH}"))
        // Check contains encoded recordId length
        assertTrue(calldata.contains("0000000000000000000000000000000000000000000000000000000000000007"))
    }

    @Test
    fun encodeRegisterKYC_hasCorrectSelector() {
        val calldata = EthereumAbiEncoder.encodeRegisterKYC(
            recordId = "rec-001",
            documentHashHex = "0x1111111111111111111111111111111111111111111111111111111111111111",
            ipfsCid = "QmTestCid"
        )
        assertTrue(calldata.startsWith("0x${EthereumAbiEncoder.SELECTOR_REGISTER_KYC}"))
    }

    @Test
    fun decodeBool_decodesCorrectly() {
        assertTrue(EthereumAbiEncoder.decodeBool("0x0000000000000000000000000000000000000000000000000000000000000001"))
        assertFalse(EthereumAbiEncoder.decodeBool("0x0000000000000000000000000000000000000000000000000000000000000000"))
        assertFalse(EthereumAbiEncoder.decodeBool("0x"))
    }

    @Test
    fun decodeUint256_decodesCorrectly() {
        assertEquals(42L, EthereumAbiEncoder.decodeUint256("0x000000000000000000000000000000000000000000000000000000000000002a"))
        assertEquals(0L, EthereumAbiEncoder.decodeUint256("0x0000000000000000000000000000000000000000000000000000000000000000"))
    }
}
