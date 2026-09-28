package com.blockid.app.feature.blockchain.data.remote

/**
 * Ethereum Application Binary Interface (ABI) encoder/decoder helper.
 * Encodes and decodes smart contract function calls according to the Ethereum ABI specification.
 */
object EthereumAbiEncoder {

    // Precomputed 4-byte Keccak-256 function selectors
    const val SELECTOR_REGISTER_KYC = "60f9c1f2"
    const val SELECTOR_UPDATE_KYC_STATUS = "932e2923"
    const val SELECTOR_REVOKE_KYC = "4859db56"
    const val SELECTOR_VERIFY_DOCUMENT_HASH = "a9307df5"
    const val SELECTOR_GET_KYC = "4247978b"
    const val SELECTOR_RECORD_EXISTS = "540248f0"
    const val SELECTOR_GET_RECORDS_BY_OWNER = "552d7105"

    const val SELECTOR_REQUEST_ACCESS = "0ca9e2a3"
    const val SELECTOR_GRANT_ACCESS = "b5e41b06"
    const val SELECTOR_DENY_ACCESS = "7de348e4"
    const val SELECTOR_REVOKE_ACCESS = "2be14e16"
    const val SELECTOR_HAS_ACCESS = "a8ccb291"
    const val SELECTOR_GET_PERMISSION = "33d33167"

    const val SELECTOR_LOG_EVENT = "6aa6b6d7"
    const val SELECTOR_GET_EVENTS = "f80e1a3c"

    /**
     * Pads a hex string to a 32-byte (64 hex characters) word.
     */
    fun padLeft(hex: String): String {
        val clean = hex.removePrefix("0x")
        return clean.padStart(64, '0')
    }

    fun padRight(hex: String): String {
        val clean = hex.removePrefix("0x")
        val remainder = clean.length % 64
        return if (remainder == 0) clean else clean.padEnd(clean.length + (64 - remainder), '0')
    }

    fun encodeUint256(value: Long): String {
        return padLeft(value.toString(16))
    }

    fun encodeAddress(address: String): String {
        val clean = address.removePrefix("0x").lowercase()
        return clean.padStart(64, '0')
    }

    fun encodeBytes32(hex: String): String {
        val clean = hex.removePrefix("0x")
        return clean.take(64).padEnd(64, '0')
    }

    fun encodeString(text: String): String {
        val bytes = text.toByteArray(Charsets.UTF_8)
        val lenHex = encodeUint256(bytes.size.toLong())
        val dataHex = bytes.joinToString("") { "%02x".format(it) }
        return lenHex + padRight(dataHex)
    }

    /**
     * Encodes verifyDocumentHash(string recordId, bytes32 expectedHash)
     */
    fun encodeVerifyDocumentHash(recordId: String, expectedHashHex: String): String {
        val selector = SELECTOR_VERIFY_DOCUMENT_HASH
        val head1Offset = encodeUint256(64L) // 2 words (offset to recordId dynamic tail)
        val head2Hash = encodeBytes32(expectedHashHex)
        val tailString = encodeString(recordId)
        return "0x$selector$head1Offset$head2Hash$tailString"
    }

    /**
     * Encodes recordExists(string recordId)
     */
    fun encodeRecordExists(recordId: String): String {
        val selector = SELECTOR_RECORD_EXISTS
        val headOffset = encodeUint256(32L)
        val tailString = encodeString(recordId)
        return "0x$selector$headOffset$tailString"
    }

    /**
     * Encodes registerKYC(string recordId, bytes32 documentHash, string ipfsCid)
     */
    fun encodeRegisterKYC(recordId: String, documentHashHex: String, ipfsCid: String): String {
        val selector = SELECTOR_REGISTER_KYC
        // Head:
        // offset1: 96 (0x60, 3 words)
        // param2: bytes32
        // offset2: 96 + 32 + (recordId tail length in bytes)
        val recordIdTail = encodeString(recordId)
        val ipfsCidTail = encodeString(ipfsCid)

        val head1Offset = encodeUint256(96L)
        val head2Hash = encodeBytes32(documentHashHex)
        val head3Offset = encodeUint256(96L + (recordIdTail.length / 2))

        return "0x$selector$head1Offset$head2Hash$head3Offset$recordIdTail$ipfsCidTail"
    }

    /**
     * Encodes hasAccess(address requester, string recordId)
     */
    fun encodeHasAccess(requesterAddress: String, recordId: String): String {
        val selector = SELECTOR_HAS_ACCESS
        val head1Address = encodeAddress(requesterAddress)
        val head2Offset = encodeUint256(64L)
        val tailString = encodeString(recordId)
        return "0x$selector$head1Address$head2Offset$tailString"
    }

    /**
     * Decodes a boolean response from eth_call (0x0...00 or 0x0...01).
     */
    fun decodeBool(hexResult: String): Boolean {
        val clean = hexResult.removePrefix("0x").trim()
        if (clean.isEmpty()) return false
        val lastChar = clean.lastOrNull()
        return lastChar == '1'
    }

    /**
     * Decodes uint256 as Long from eth_call hex result.
     */
    fun decodeUint256(hexResult: String): Long {
        val clean = hexResult.removePrefix("0x").trim()
        if (clean.isEmpty()) return 0L
        return clean.takeLast(16).toLongOrNull(16) ?: 0L
    }
}
