package com.blockid.app.core.designsystem.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/**
 * BlockID Motion System
 *
 * Intentional, expensive-feeling animation specs.
 * Fast and responsive — no slow cinematic transitions.
 * Designed for 60fps-class performance.
 */
object Motion {

    // ─── Easing Curves ──────────────────────────────────────────

    /** Standard easing — most transitions */
    val StandardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    /** Decelerate — elements entering the screen */
    val DecelerateEasing = CubicBezierEasing(0.0f, 0.0f, 0.0f, 1.0f)

    /** Accelerate — elements leaving the screen */
    val AccelerateEasing = CubicBezierEasing(0.3f, 0.0f, 1.0f, 1.0f)

    // ─── Duration (milliseconds) ────────────────────────────────

    /** Quick micro-interactions: button feedback, toggle */
    const val DurationFast = 150

    /** Standard transitions: card expand, sheet open */
    const val DurationMedium = 250

    /** Prominent transitions: screen change, dialog */
    const val DurationSlow = 350

    /** Extended transitions: complex animations */
    const val DurationExtended = 500

    // ─── Tween Specs ────────────────────────────────────────────

    fun <T> tweenFast() = tween<T>(
        durationMillis = DurationFast,
        easing = StandardEasing
    )

    fun <T> tweenMedium() = tween<T>(
        durationMillis = DurationMedium,
        easing = StandardEasing
    )

    fun <T> tweenSlow() = tween<T>(
        durationMillis = DurationSlow,
        easing = StandardEasing
    )

    fun <T> tweenEnter() = tween<T>(
        durationMillis = DurationMedium,
        easing = DecelerateEasing
    )

    fun <T> tweenExit() = tween<T>(
        durationMillis = DurationFast,
        easing = AccelerateEasing
    )

    // ─── Spring Specs ───────────────────────────────────────────

    /** Snappy spring for responsive interactions */
    fun <T> springSnappy() = spring<T>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    /** Gentle spring for smooth settling */
    fun <T> springGentle() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessLow
    )

    /** Quick spring for button/toggle feedback */
    fun <T> springQuick() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )
}
