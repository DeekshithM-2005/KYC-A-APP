package com.blockid.app.feature.access

import com.blockid.app.feature.access.domain.model.PermissionScope
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PermissionScopeTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun defaultScope_rawDocumentIsStrictlyFalse() {
        val defaultScope = PermissionScope()
        assertTrue("Identity should be enabled by default", defaultScope.identity)
        assertTrue("KYC Status should be enabled by default", defaultScope.kycStatus)
        assertTrue("Document Authenticity should be enabled by default", defaultScope.documentAuthenticity)
        assertFalse("Address should be disabled by default", defaultScope.address)
        assertFalse("Raw document access must strictly default to false", defaultScope.rawDocument)
        assertTrue(defaultScope.hasAnyScope)
        assertEquals(3, defaultScope.requestedCount)
    }

    @Test
    fun emptyScope_hasAnyScopeIsFalse() {
        val emptyScope = PermissionScope(
            identity = false,
            kycStatus = false,
            documentAuthenticity = false,
            address = false,
            rawDocument = false,
        )
        assertFalse(emptyScope.hasAnyScope)
        assertEquals(0, emptyScope.requestedCount)
        assertEquals("None", emptyScope.summaryText)
    }

    @Test
    fun summaryText_formatsCorrectly() {
        val scope = PermissionScope(
            identity = true,
            kycStatus = true,
            documentAuthenticity = false,
            address = true,
            rawDocument = false,
        )
        assertEquals("Identity + KYC Status + Address", scope.summaryText)
    }

    @Test
    fun jsonSerialization_roundTripMaintainsIntegrity() {
        val original = PermissionScope(
            identity = true,
            kycStatus = false,
            documentAuthenticity = true,
            address = false,
            rawDocument = true,
        )
        val encoded = json.encodeToString(PermissionScope.serializer(), original)
        val decoded = json.decodeFromString(PermissionScope.serializer(), encoded)
        assertEquals(original, decoded)
    }
}
