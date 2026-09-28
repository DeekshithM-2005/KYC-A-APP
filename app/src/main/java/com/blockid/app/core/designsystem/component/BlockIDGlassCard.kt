package com.blockid.app.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.blockid.app.core.designsystem.theme.ShapeTokens
import com.blockid.app.core.designsystem.theme.Spacing

/**
 * BlockID Glass Card
 *
 * Subtle translucent card surface for premium content display.
 * Used for: identity cards, status displays, action areas.
 *
 * Glass is subtle, readable, functional — never reduces accessibility.
 */
@Composable
fun BlockIDGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .glassEffect(cornerRadius = cornerRadius),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
        shape = ShapeTokens.Card,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(Spacing.cardPadding),
            content = content,
        )
    }
}

/**
 * BlockID Elevated Glass Card — more prominent glass effect.
 * Used for: identity card, wallet card, main dashboard cards.
 */
@Composable
fun BlockIDElevatedGlassCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .glassEffectElevated(),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        shape = ShapeTokens.LargeCard,
        tonalElevation = 1.dp,
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg),
            content = content,
        )
    }
}

/**
 * BlockID Standard Card — solid surface card without glass effect.
 * Used for: list items, settings rows, secondary content.
 */
@Composable
fun BlockIDCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = ShapeTokens.Card,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        onClick = onClick ?: {},
        enabled = onClick != null,
    ) {
        Column(
            modifier = Modifier.padding(Spacing.cardPadding),
            content = content,
        )
    }
}
