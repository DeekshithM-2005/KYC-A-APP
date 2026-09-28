package com.blockid.app.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.blockid.app.core.designsystem.theme.BlockIDTheme

/**
 * Glass Effect Modifier
 *
 * Subtle, translucent surfaces for premium UI elements.
 * Used for: top navigation, floating actions, selected cards,
 * dialogs, bottom sheets, wallet panel, security confirmations.
 *
 * Glass is:
 * - subtle, translucent, soft, readable, functional, restrained
 * - NEVER reduces readability or accessibility
 * - looks premium even with blur disabled
 */

/**
 * Apply a glass-morphism effect to a composable.
 *
 * @param backgroundColor Semi-transparent background
 * @param borderColor Thin translucent border
 * @param cornerRadius Corner radius for the glass surface
 * @param borderWidth Width of the glass border
 */
@Composable
fun Modifier.glassEffect(
    backgroundColor: Color = BlockIDTheme.extendedColors.glassBg,
    borderColor: Color = BlockIDTheme.extendedColors.glassBorder,
    cornerRadius: Dp = 16.dp,
    borderWidth: Dp = 0.5.dp,
): Modifier = this
    .clip(RoundedCornerShape(cornerRadius))
    .background(backgroundColor)
    .border(
        width = borderWidth,
        color = borderColor,
        shape = RoundedCornerShape(cornerRadius),
    )

/**
 * Apply a stronger glass effect for prominent surfaces (e.g., identity card).
 */
@Composable
fun Modifier.glassEffectElevated(
    cornerRadius: Dp = 20.dp,
): Modifier {
    val colors = BlockIDTheme.extendedColors
    return this
        .clip(RoundedCornerShape(cornerRadius))
        .background(colors.glassBg.copy(alpha = 0.12f))
        .border(
            width = 1.dp,
            color = colors.glassBorder.copy(alpha = 0.18f),
            shape = RoundedCornerShape(cornerRadius),
        )
}
