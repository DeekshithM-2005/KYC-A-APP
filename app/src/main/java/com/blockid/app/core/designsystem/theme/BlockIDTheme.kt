package com.blockid.app.core.designsystem.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.blockid.app.core.preferences.ThemeMode

/**
 * BlockID Theme
 *
 * Premium Material 3 theme with restrained, professional color palette.
 * Supports both light and dark mode, following system settings.
 */

// ─── Material 3 Color Schemes ───────────────────────────────────

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerHighest = LightSurfaceContainer,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerHighest = DarkSurfaceContainer,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
)

// ─── Extended Theme Properties ──────────────────────────────────

/**
 * Extended color properties not covered by Material 3 ColorScheme.
 */
data class BlockIDExtendedColors(
    val glassBg: androidx.compose.ui.graphics.Color,
    val glassBorder: androidx.compose.ui.graphics.Color,
    val verified: androidx.compose.ui.graphics.Color,
    val pending: androidx.compose.ui.graphics.Color,
    val processing: androidx.compose.ui.graphics.Color,
    val rejected: androidx.compose.ui.graphics.Color,
    val expired: androidx.compose.ui.graphics.Color,
)

val LocalBlockIDColors = staticCompositionLocalOf {
    BlockIDExtendedColors(
        glassBg = GlassColors.LightGlassBg,
        glassBorder = GlassColors.LightGlassBorder,
        verified = StatusColors.Verified,
        pending = StatusColors.Pending,
        processing = StatusColors.Processing,
        rejected = StatusColors.Rejected,
        expired = StatusColors.Expired,
    )
}

// ─── Theme Composable ───────────────────────────────────────────

@Composable
fun BlockIDTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    BlockIDTheme(darkTheme = darkTheme, content = content)
}

@Composable
fun BlockIDTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val extendedColors = if (darkTheme) {
        BlockIDExtendedColors(
            glassBg = GlassColors.DarkGlassBg,
            glassBorder = GlassColors.DarkGlassBorder,
            verified = StatusColors.Verified,
            pending = StatusColors.Pending,
            processing = StatusColors.Processing,
            rejected = StatusColors.Rejected,
            expired = StatusColors.Expired,
        )
    } else {
        BlockIDExtendedColors(
            glassBg = GlassColors.LightGlassBg,
            glassBorder = GlassColors.LightGlassBorder,
            verified = StatusColors.Verified,
            pending = StatusColors.Pending,
            processing = StatusColors.Processing,
            rejected = StatusColors.Rejected,
            expired = StatusColors.Expired,
        )
    }

    // Update system bar appearance
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalBlockIDColors provides extendedColors,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BlockIDTypography,
            shapes = BlockIDShapes,
            content = content,
        )
    }
}

/**
 * Convenience accessor for extended BlockID colors.
 */
object BlockIDTheme {
    val extendedColors: BlockIDExtendedColors
        @Composable
        get() = LocalBlockIDColors.current
}
