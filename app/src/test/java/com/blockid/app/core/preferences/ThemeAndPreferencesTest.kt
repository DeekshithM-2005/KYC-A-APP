package com.blockid.app.core.preferences

import com.blockid.app.core.security.BiometricAuthResult
import com.blockid.app.core.security.BiometricStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeAndPreferencesTest {

    @Test
    fun themeMode_fromStringParsesCorrectly() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromString("system"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromString("SYSTEM"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromString("light"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromString("LIGHT"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromString("dark"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromString("DARK"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromString(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromString("unknown_mode"))
    }

    @Test
    fun biometricStatus_coversAllHardwareStates() {
        val available: BiometricStatus = BiometricStatus.Available
        val noHardware: BiometricStatus = BiometricStatus.NoHardware
        val hwUnavailable: BiometricStatus = BiometricStatus.HardwareUnavailable
        val noneEnrolled: BiometricStatus = BiometricStatus.NoneEnrolled
        val securityUpdate: BiometricStatus = BiometricStatus.SecurityUpdateRequired
        val unsupported: BiometricStatus = BiometricStatus.Unsupported

        assertTrue(available is BiometricStatus.Available)
        assertTrue(noHardware is BiometricStatus.NoHardware)
        assertTrue(hwUnavailable is BiometricStatus.HardwareUnavailable)
        assertTrue(noneEnrolled is BiometricStatus.NoneEnrolled)
        assertTrue(securityUpdate is BiometricStatus.SecurityUpdateRequired)
        assertTrue(unsupported is BiometricStatus.Unsupported)
    }

    @Test
    fun biometricAuthResult_distinguishesOutcomes() {
        val success: BiometricAuthResult = BiometricAuthResult.Success
        val failed: BiometricAuthResult = BiometricAuthResult.Failed
        val cancelled: BiometricAuthResult = BiometricAuthResult.Cancelled
        val error: BiometricAuthResult = BiometricAuthResult.Error(101, "Hardware error")

        assertTrue(success is BiometricAuthResult.Success)
        assertTrue(failed is BiometricAuthResult.Failed)
        assertTrue(cancelled is BiometricAuthResult.Cancelled)
        assertTrue(error is BiometricAuthResult.Error)
        assertEquals(101, (error as BiometricAuthResult.Error).errorCode)
        assertEquals("Hardware error", error.errString)
    }
}
