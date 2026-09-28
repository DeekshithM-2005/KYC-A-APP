package com.blockid.app.feature.kyc.crypto

import com.blockid.app.feature.kyc.data.crypto.HashingService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class HashingServiceTest {

    private lateinit var hashingService: HashingService

    @Before
    fun setUp() {
        hashingService = HashingService()
    }

    @Test
    fun sha256_computesKnownStandardTestVector() {
        // "abc" SHA-256 is ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad
        val input = "abc".toByteArray(Charsets.UTF_8)
        val expectedHash = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"

        val hash = hashingService.sha256(input)
        assertEquals(expectedHash, hash)
    }

    @Test
    fun sha256_isDeterministic() {
        val input = "BlockID decentralized verification test payload".toByteArray(Charsets.UTF_8)

        val hash1 = hashingService.sha256(input)
        val hash2 = hashingService.sha256(input)

        assertEquals(hash1, hash2)
        assertEquals(64, hash1.length) // 256 bits = 64 hex characters
    }

    @Test
    fun sha256_avalancheEffect_differentInputsProduceDifferentHashes() {
        val input1 = "Document version 1.0.0".toByteArray(Charsets.UTF_8)
        val input2 = "Document version 1.0.1".toByteArray(Charsets.UTF_8)

        val hash1 = hashingService.sha256(input1)
        val hash2 = hashingService.sha256(input2)

        assertNotEquals(hash1, hash2)
    }

    @Test
    fun verify_returnsTrueForMatchingHash() {
        val input = "Identity verified document sample".toByteArray(Charsets.UTF_8)
        val hash = hashingService.sha256(input)

        assertTrue(hashingService.verify(input, hash))
        assertTrue(hashingService.verify(input, hash.uppercase())) // case-insensitive
    }

    @Test
    fun verify_returnsFalseForMismatchedHash() {
        val input = "Original genuine document".toByteArray(Charsets.UTF_8)
        val tamperedHash = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"

        assertFalse(hashingService.verify(input, tamperedHash))
    }

    @Test(expected = IllegalArgumentException::class)
    fun sha256_emptyInput_throwsIllegalArgumentException() {
        hashingService.sha256(ByteArray(0))
    }
}
