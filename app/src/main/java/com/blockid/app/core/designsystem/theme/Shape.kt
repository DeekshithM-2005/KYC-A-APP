package com.blockid.app.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * BlockID Shape Language
 *
 * Consistent rounded rectangles with carefully controlled corner radii.
 * One unified shape system across the entire application.
 */
val BlockIDShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * Named shape tokens for specific use cases.
 */
object ShapeTokens {
    /** Status badges, small chips */
    val Badge = RoundedCornerShape(6.dp)

    /** Small elements, buttons, tags */
    val Small = RoundedCornerShape(10.dp)

    /** Standard cards, input fields, buttons */
    val Medium = RoundedCornerShape(16.dp)
    val Card = RoundedCornerShape(16.dp)
    val Input = RoundedCornerShape(16.dp)

    /** Large cards, identity card, elevated glass card */
    val Large = RoundedCornerShape(22.dp)
    val LargeCard = RoundedCornerShape(22.dp)

    /** Bottom sheets, dialogs, modal cards */
    val ExtraLarge = RoundedCornerShape(28.dp)
    val Sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    /** Pill buttons */
    val Pill = RoundedCornerShape(50)

    /** Full circle for avatars */
    val Circle = RoundedCornerShape(50)
}

