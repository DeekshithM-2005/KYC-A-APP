package com.blockid.app.core.preferences

/**
 * Supported Theme Modes for BlockID.
 *
 * Persisted in DataStore preferences.
 * - SYSTEM: Follows Android system dark/light mode
 * - LIGHT: Force Light mode
 * - DARK: Force Dark mode
 */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromString(value: String?): ThemeMode {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SYSTEM
        }
    }
}
