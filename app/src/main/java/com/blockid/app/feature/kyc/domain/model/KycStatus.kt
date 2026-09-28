package com.blockid.app.feature.kyc.domain.model

/**
 * KYC submission status — controlled state machine.
 *
 * Status transitions are enforced server-side via Edge Functions.
 * The client CANNOT set status to VERIFIED or modify verification state.
 */
enum class KycStatus(val displayName: String) {
    DRAFT("Draft"),
    PROCESSING("Processing"),
    PENDING_REVIEW("Pending Review"),
    UNDER_REVIEW("Under Review"),
    VERIFIED("Verified"),
    REJECTED("Rejected"),
    EXPIRED("Expired"),
    REVOKED("Revoked");

    val isTerminal: Boolean
        get() = this in setOf(VERIFIED, REJECTED, EXPIRED, REVOKED)

    val isActive: Boolean
        get() = this in setOf(PROCESSING, PENDING_REVIEW, UNDER_REVIEW)

    val requiresAction: Boolean
        get() = this in setOf(DRAFT, REJECTED)

    companion object {
        fun fromString(value: String): KycStatus =
            entries.find { it.name == value } ?: DRAFT
    }
}
