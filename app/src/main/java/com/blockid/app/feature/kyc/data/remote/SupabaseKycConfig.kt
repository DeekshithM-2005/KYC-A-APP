package com.blockid.app.feature.kyc.data.remote

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Supabase KYC Configuration.
 *
 * Shares the Supabase base URL and anon key from the existing auth config.
 * Edge Function URLs are derived from the base project URL.
 *
 * Server secrets (service role key, Pinata JWT) are NEVER stored here.
 * They exist only in Supabase Edge Function environment variables.
 */
@Singleton
class SupabaseKycConfig @Inject constructor() {
    /**
     * Supabase project URL.
     * Same as auth config — single source of truth.
     */
    var supabaseUrl: String = "https://jhhtschazyqrwljwgcfa.supabase.co"
        private set

    /**
     * Supabase anon key (public, safe for client).
     */
    var supabaseAnonKey: String = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImpoaHRzY2hhenlxcndsandnY2ZhIiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTA1MjIxNDAsImV4cCI6MjEwNjA5ODE0MH0.hYFpvngdgZvIBJ9xZuVU90dZfAcd8Y51vQSK5OZqUcw"
        private set

    /**
     * Whether Supabase is configured with real credentials.
     */
    val isConfigured: Boolean
        get() = supabaseUrl.isNotBlank() && !supabaseAnonKey.contains("dummy")

    /**
     * PostgREST endpoint for direct table access.
     */
    val restUrl: String
        get() = "$supabaseUrl/rest/v1"

    /**
     * Edge Function invoke endpoint.
     */
    val functionsUrl: String
        get() = "$supabaseUrl/functions/v1"

    fun updateCredentials(url: String, anonKey: String) {
        if (url.isNotBlank()) supabaseUrl = url
        if (anonKey.isNotBlank()) supabaseAnonKey = anonKey
    }
}
