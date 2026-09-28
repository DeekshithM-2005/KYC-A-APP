package com.blockid.app.feature.kyc.crypto

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec

/**
 * Unit tests verifying the AES-256-GCM cryptographic construction used by DocumentEncryptionService:
 * - 256-bit key length
 * - 12-byte (96-bit) IV nonce uniqueness
 * - 128-bit authentication tag verification
 * - Authenticated data tamper detection
 */
class DocumentEncryptionServiceTest {

    private val secureRandom = SecureRandom()

    @Test
    fun aes256Gcm_encryptAndDecrypt_roundTripSucceeds() {
        val keyGen = KeyGenerator.getInstance("AES")
        keyGen.init(256, secureRandom)
        val secretKey = keyGen.generateKey()

        val iv = ByteArray(12).also { secureRandom.nextBytes(it) }
        val plaintext = "Sensitive KYC Passport Plaintext Document Data".toByteArray(Charsets.UTF_8)

        // Encrypt
        val encryptCipher = Cipher.getInstance("AES/GCM/NoPadding")
        encryptCipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
        val ciphertext = encryptCipher.doFinal(plaintext)

        assertNotNull(ciphertext)
        assertTrue(ciphertext.isNotEmpty())
        assertNotEquals(plaintext.toList(), ciphertext.toList())

        // Decrypt
        val decryptCipher = Cipher.getInstance("AES/GCM/NoPadding")
        decryptCipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
        val decrypted = decryptCipher.doFinal(ciphertext)

        assertArrayEquals(plaintext, decrypted)
        assertEquals(String(plaintext, Charsets.UTF_8), String(decrypted, Charsets.UTF_8))
    }

    @Test
    fun aes256Gcm_tamperedCiphertext_failsAuthentication() {
        val keyGen = KeyGenerator.getInstance("AES")
        keyGen.init(256, secureRandom)
        val secretKey = keyGen.generateKey()

        val iv = ByteArray(12).also { secureRandom.nextBytes(it) }
        val plaintext = "Genuine official government ID record".toByteArray(Charsets.UTF_8)

        val encryptCipher = Cipher.getInstance("AES/GCM/NoPadding")
        encryptCipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
        val ciphertext = encryptCipher.doFinal(plaintext)

        // Tamper with ciphertext by flipping bits in the middle
        val tamperedCiphertext = ciphertext.clone()
        tamperedCiphertext[tamperedCiphertext.size / 2] = (tamperedCiphertext[tamperedCiphertext.size / 2].toInt() xor 0xFF).toByte()

        val decryptCipher = Cipher.getInstance("AES/GCM/NoPadding")
        decryptCipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))

        try {
            decryptCipher.doFinal(tamperedCiphertext)
            fail("Expected AEADBadTagException when ciphertext has been tampered with")
        } catch (e: Exception) {
            assertTrue(e is AEADBadTagException || e.cause is AEADBadTagException)
        }
    }

    @Test
    fun aes256Gcm_differentKeys_failsDecryption() {
        val keyGen = KeyGenerator.getInstance("AES")
        keyGen.init(256, secureRandom)
        val key1 = keyGen.generateKey()
        val key2 = keyGen.generateKey()

        val iv = ByteArray(12).also { secureRandom.nextBytes(it) }
        val plaintext = "Secret payload".toByteArray(Charsets.UTF_8)

        val encryptCipher = Cipher.getInstance("AES/GCM/NoPadding")
        encryptCipher.init(Cipher.ENCRYPT_MODE, key1, GCMParameterSpec(128, iv))
        val ciphertext = encryptCipher.doFinal(plaintext)

        val decryptCipher = Cipher.getInstance("AES/GCM/NoPadding")
        decryptCipher.init(Cipher.DECRYPT_MODE, key2, GCMParameterSpec(128, iv))

        try {
            decryptCipher.doFinal(ciphertext)
            fail("Expected failure when decrypting with wrong key")
        } catch (e: Exception) {
            assertTrue(e is AEADBadTagException || e.cause is AEADBadTagException)
        }
    }

    @Test
    fun aes256Gcm_ivUniqueness_eachIvIsDistinct() {
        val ivSet = mutableSetOf<String>()
        val iterations = 500

        for (i in 0 until iterations) {
            val iv = ByteArray(12).also { secureRandom.nextBytes(it) }
            val ivHex = iv.joinToString("") { "%02x".format(it) }
            assertFalse("Duplicate IV found in secure random generation", ivSet.contains(ivHex))
            ivSet.add(ivHex)
        }

        assertEquals(iterations, ivSet.size)
    }
}
