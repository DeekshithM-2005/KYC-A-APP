package com.blockid.app.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blockid.app.core.designsystem.theme.ShapeTokens
import com.blockid.app.core.designsystem.theme.Spacing
import com.blockid.app.core.designsystem.theme.StatusColors

/**
 * KYC / Verification status types.
 * Never relies on color alone — always includes text label.
 */
enum class VerificationStatus(val label: String, val color: Color) {
    VERIFIED("Verified", StatusColors.Verified),
    PENDING("Pending", StatusColors.Pending),
    PROCESSING("Processing", StatusColors.Processing),
    REJECTED("Rejected", StatusColors.Rejected),
    EXPIRED("Expired", StatusColors.Expired),
    DRAFT("Draft", StatusColors.Draft),
    NOT_VERIFIED("Not Verified", StatusColors.Draft),
}

/**
 * BlockID Status Badge
 *
 * Compact status indicator with colored dot and text label.
 * Color is NEVER the only indicator — label is always present.
 */
@Composable
fun BlockIDStatusBadge(
    status: VerificationStatus,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .background(
                color = status.color.copy(alpha = 0.1f),
                shape = ShapeTokens.Badge,
            )
            .padding(horizontal = Spacing.xs, vertical = Spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Status dot
        Spacer(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(status.color),
        )

        Spacer(modifier = Modifier.width(Spacing.xxs))

        // Status label
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = status.color,
        )
    }
}
