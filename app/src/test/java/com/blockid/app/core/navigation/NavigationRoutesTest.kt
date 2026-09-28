package com.blockid.app.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class NavigationRoutesTest {

    @Test
    fun unauthenticatedRoutes_areDefinedCorrectly() {
        assertNotNull(SplashRoute)
        assertNotNull(OnboardingRoute)
        assertNotNull(PhoneLoginRoute)
        assertNotNull(BiometricSetupRoute)
        assertNotNull(BiometricUnlockRoute)

        val otpRoute = OtpRoute(phone = "+919876543210")
        assertEquals("+919876543210", otpRoute.phone)
    }

    @Test
    fun authenticatedRoutes_areDefinedCorrectly() {
        assertNotNull(HomeRoute)
        assertNotNull(IdentityRoute)
        assertNotNull(AccessRoute)
        assertNotNull(ActivityRoute)
        assertNotNull(ProfileRoute)
        assertNotNull(SecuritySettingsRoute)
    }

    @Test
    fun parameterizedDetailRoutes_holdParametersCorrectly() {
        val tx = TransactionDetailRoute("tx-001")
        assertEquals("tx-001", tx.transactionId)

        val doc = DocumentDetailRoute("doc-123")
        assertEquals("doc-123", doc.documentId)

        val access = AccessDetailRoute("req-789")
        assertEquals("req-789", access.requestId)
    }
}
