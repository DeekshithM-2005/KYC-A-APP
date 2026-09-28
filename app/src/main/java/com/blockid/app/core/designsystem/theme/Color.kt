package com.blockid.app.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * BlockID Color Palette
 *
 * Restrained professional palette designed for a premium fintech/security application.
 * Colors chosen to communicate: security, trust, premium quality, financial seriousness.
 *
 * Primary palette: deep graphite, warm white, soft gray, muted green (trust accent).
 * Secondary accent: muted gold for identity/verification highlights.
 */

// ─── Light Theme Colors ─────────────────────────────────────────

val LightBackground = Color(0xFFFAFAF8)        // Warm white
val LightSurface = Color(0xFFFFFFFF)             // Pure white for cards
val LightSurfaceVariant = Color(0xFFF5F5F3)      // Slightly warm off-white
val LightSurfaceContainer = Color(0xFFF0F0EE)    // Container surfaces
val LightPrimary = Color(0xFF3D8B5F)             // Muted green — trust accent
val LightPrimaryContainer = Color(0xFFD4EDDA)    // Light green container
val LightOnPrimary = Color(0xFFFFFFFF)           // White on green
val LightOnPrimaryContainer = Color(0xFF1B5E30)  // Dark green on container
val LightSecondary = Color(0xFFB5945A)           // Muted gold — identity accent
val LightSecondaryContainer = Color(0xFFF5ECD8)  // Light gold container
val LightOnSecondary = Color(0xFFFFFFFF)         // White on gold
val LightOnSecondaryContainer = Color(0xFF6D5A35)// Dark gold on container
val LightOnBackground = Color(0xFF1A1A1A)        // Deep graphite
val LightOnSurface = Color(0xFF1A1A1A)           // Deep graphite
val LightOnSurfaceVariant = Color(0xFF6B6B6B)    // Muted gray for secondary text
val LightOutline = Color(0xFFE5E5E3)             // Subtle border
val LightOutlineVariant = Color(0xFFD5D5D3)      // Stronger border
val LightError = Color(0xFFC44242)               // Restrained red
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFCE4E4)
val LightOnErrorContainer = Color(0xFF8B1A1A)

// ─── Dark Theme Colors ──────────────────────────────────────────

val DarkBackground = Color(0xFF121212)           // Near-black
val DarkSurface = Color(0xFF1E1E1E)              // Dark surface
val DarkSurfaceVariant = Color(0xFF2A2A2A)       // Slightly lighter surface
val DarkSurfaceContainer = Color(0xFF252525)      // Container surfaces
val DarkPrimary = Color(0xFF4DA375)              // Brighter muted green for dark
val DarkPrimaryContainer = Color(0xFF1B4D30)     // Deep green container
val DarkOnPrimary = Color(0xFF003314)            // Dark on green
val DarkOnPrimaryContainer = Color(0xFFB8E6C8)   // Light green text on container
val DarkSecondary = Color(0xFFC9A96E)            // Brighter gold for dark
val DarkSecondaryContainer = Color(0xFF4D3D20)   // Deep gold container
val DarkOnSecondary = Color(0xFF3D2E10)          // Dark on gold
val DarkOnSecondaryContainer = Color(0xFFE8D5B0) // Light gold on container
val DarkOnBackground = Color(0xFFE8E8E6)         // Warm off-white
val DarkOnSurface = Color(0xFFE8E8E6)            // Warm off-white
val DarkOnSurfaceVariant = Color(0xFF8A8A8A)     // Muted gray
val DarkOutline = Color(0xFF333333)              // Subtle dark border
val DarkOutlineVariant = Color(0xFF444444)       // Stronger dark border
val DarkError = Color(0xFFE06060)                // Softer red for dark
val DarkOnError = Color(0xFF4A0E0E)
val DarkErrorContainer = Color(0xFF5C1A1A)
val DarkOnErrorContainer = Color(0xFFFBCECE)

// ─── Status Colors (shared) ─────────────────────────────────────

object StatusColors {
    val Verified = Color(0xFF3D8B5F)
    val Pending = Color(0xFFB5945A)
    val Processing = Color(0xFF5B8AB5)
    val Rejected = Color(0xFFC44242)
    val Expired = Color(0xFF8A8A8A)
    val Draft = Color(0xFF6B6B6B)
}

object SemanticColors {
    val success: Color = StatusColors.Verified
    val warning: Color = StatusColors.Pending
    val error: Color = StatusColors.Rejected
    val info: Color = StatusColors.Processing
}

// ─── Glass Effect Colors ────────────────────────────────────────

object GlassColors {
    val LightGlassBg = Color(0x14FFFFFF)         // ~8% white
    val LightGlassBorder = Color(0x1FFFFFFF)     // ~12% white
    val DarkGlassBg = Color(0x14FFFFFF)          // ~8% white on dark
    val DarkGlassBorder = Color(0x1AFFFFFF)      // ~10% white on dark
}
