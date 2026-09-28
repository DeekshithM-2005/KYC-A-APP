package com.blockid.app.core.common

/**
 * Sealed wrapper for UI state representation.
 *
 * Every screen should have intentional states:
 * Loading, Success, Error, Empty.
 *
 * Additional states (Unauthorized, Offline, Pending)
 * will be added as needed in later phases.
 */
sealed interface Resource<out T> {

    /** Initial loading state */
    data object Loading : Resource<Nothing>

    /** Successful data retrieval */
    data class Success<T>(val data: T) : Resource<T>

    /** Error state with user-facing message */
    data class Error(
        val message: String,
        val throwable: Throwable? = null,
    ) : Resource<Nothing>

    /** Empty state — data loaded but nothing to show */
    data object Empty : Resource<Nothing>
}
