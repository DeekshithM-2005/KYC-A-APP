package com.blockid.app.core.designsystem.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * BlockID Spacing System
 *
 * Consistent spacing tokens for padding, margins, and gaps.
 * Based on a 4dp grid for precise alignment.
 */
object Spacing {
    /** 4dp — minimal spacing, icon gaps */
    val xxs: Dp = 4.dp

    /** 8dp — tight spacing, inline elements */
    val xs: Dp = 8.dp

    /** 12dp — compact spacing */
    val sm: Dp = 12.dp

    /** 16dp — standard spacing, card padding */
    val md: Dp = 16.dp

    /** 20dp — comfortable spacing */
    val lg: Dp = 20.dp

    /** 24dp — section spacing */
    val xl: Dp = 24.dp

    /** 32dp — generous spacing, screen padding */
    val xxl: Dp = 32.dp

    /** 40dp — large section separation */
    val xxxl: Dp = 40.dp

    /** 48dp — major section breaks */
    val huge: Dp = 48.dp

    /** Standard horizontal screen padding */
    val screenHorizontal: Dp = 20.dp
    val screenPaddingHorizontal: Dp = 20.dp

    /** Standard vertical screen padding */
    val screenVertical: Dp = 24.dp
    val screenPaddingVertical: Dp = 24.dp

    /** Standard card internal padding */
    val cardPadding: Dp = 16.dp

    /** Standard gap between cards */
    val cardGap: Dp = 12.dp

    /** Standard bottom navigation height */
    val bottomNavHeight: Dp = 80.dp
}
