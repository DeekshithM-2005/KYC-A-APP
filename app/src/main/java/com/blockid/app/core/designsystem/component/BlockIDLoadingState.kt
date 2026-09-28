package com.blockid.app.core.designsystem.component

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.blockid.app.core.designsystem.theme.ShapeTokens
import com.blockid.app.core.designsystem.theme.Spacing

/**
 * BlockID Loading State
 *
 * Skeleton loading with subtle shimmer effect.
 * Never uses blank white screens or giant spinning circles.
 * Shimmer used sparingly — clean, not generic.
 */
@Composable
fun BlockIDLoading(
    modifier: Modifier = Modifier,
) {
    BlockIDLoadingState(modifier = modifier)
}

@Composable
fun BlockIDLoadingState(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(Spacing.screenHorizontal),
        verticalArrangement = Arrangement.spacedBy(Spacing.cardGap),
    ) {
        // Header skeleton
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth(0.5f)
                .height(24.dp),
        )

        Spacer(modifier = Modifier.height(Spacing.xs))

        // Card skeleton
        ShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            cornerRadius = 16.dp,
        )

        // Row skeletons
        repeat(3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                ShimmerBox(
                    modifier = Modifier
                        .width(40.dp)
                        .height(40.dp),
                    cornerRadius = 20.dp,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
                ) {
                    ShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .height(14.dp),
                    )
                    ShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth(0.4f)
                            .height(12.dp),
                    )
                }
            }
        }
    }
}

/**
 * Individual shimmer skeleton element.
 */
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp,
) {
    val shimmerColors = listOf(
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
    )

    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnimation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_translate",
    )

    val brush = Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(translateAnimation - 200f, 0f),
        end = Offset(translateAnimation, 0f),
    )

    Box(
        modifier = modifier
            .background(
                brush = brush,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(cornerRadius),
            ),
    )
}
