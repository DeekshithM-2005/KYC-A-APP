package com.blockid.app.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blockid.app.core.designsystem.theme.Spacing
import com.blockid.app.core.designsystem.theme.StatusColors

/**
 * State of a single step in the processing timeline.
 */
enum class TimelineStepState {
    PENDING,
    IN_PROGRESS,
    COMPLETED,
    FAILED,
}

data class ProcessingStep(
    val title: String,
    val description: String,
    val state: TimelineStepState,
    val metadata: String? = null,
)

/**
 * Premium animated secure processing timeline component.
 * Visualizes encryption, hashing, IPFS upload, and metadata persistence.
 */
@Composable
fun SecureProcessingTimeline(
    steps: List<ProcessingStep>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        steps.forEachIndexed { index, step ->
            TimelineStepItem(
                step = step,
                isLast = index == steps.lastIndex,
            )
        }
    }
}

@Composable
private fun TimelineStepItem(
    step: ProcessingStep,
    isLast: Boolean,
    modifier: Modifier = Modifier,
) {
    val stepColor by animateColorAsState(
        targetValue = when (step.state) {
            TimelineStepState.PENDING -> MaterialTheme.colorScheme.outlineVariant
            TimelineStepState.IN_PROGRESS -> MaterialTheme.colorScheme.primary
            TimelineStepState.COMPLETED -> StatusColors.Verified
            TimelineStepState.FAILED -> StatusColors.Rejected
        },
        label = "stepColorAnim",
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        // Timeline indicator column (node + connecting line)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(28.dp),
        ) {
            StepNodeIcon(step = step, stepColor = stepColor)

            if (!isLast) {
                val lineColor = if (step.state == TimelineStepState.COMPLETED) {
                    StatusColors.Verified
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                }

                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(36.dp)
                        .background(lineColor),
                )
            }
        }

        Spacer(modifier = Modifier.width(Spacing.sm))

        // Step text content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = if (isLast) 0.dp else Spacing.sm),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = step.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (step.state == TimelineStepState.IN_PROGRESS) FontWeight.Bold else FontWeight.Medium,
                    color = when (step.state) {
                        TimelineStepState.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        TimelineStepState.IN_PROGRESS -> MaterialTheme.colorScheme.primary
                        TimelineStepState.COMPLETED -> MaterialTheme.colorScheme.onSurface
                        TimelineStepState.FAILED -> StatusColors.Rejected
                    },
                    modifier = Modifier.weight(1f),
                )

                if (step.state == TimelineStepState.IN_PROGRESS) {
                    Text(
                        text = "Active",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Text(
                text = step.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (!step.metadata.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = step.metadata,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun StepNodeIcon(
    step: ProcessingStep,
    stepColor: Color,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "rotation",
    )

    when (step.state) {
        TimelineStepState.PENDING -> {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .border(2.dp, stepColor, CircleShape),
            )
        }
        TimelineStepState.IN_PROGRESS -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(24.dp)
                    .rotate(rotation)
                    .clip(CircleShape)
                    .border(
                        2.5.dp,
                        Brush.sweepGradient(
                            listOf(
                                stepColor.copy(alpha = 0.1f),
                                stepColor,
                            )
                        ),
                        CircleShape,
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(stepColor),
                )
            }
        }
        TimelineStepState.COMPLETED -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(stepColor),
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Step Completed",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        TimelineStepState.FAILED -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(stepColor),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Step Failed",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
