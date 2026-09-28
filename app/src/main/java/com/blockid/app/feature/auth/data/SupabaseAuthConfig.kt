package com.blockid.app.feature.auth.data

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Supabase Client Configuration.
 *
 * Holds the Supabase Project URL and Anon API Key.
 *
 * To connect to your Supabase project:
 * Provide these in local.properties or gradle build parameters:
 *   SUPABASE_URL=https://your-project.supabase.co
 *   SUPABASE_ANON_KEY=eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImpoaHRzY2hhenlxcndsandnY2ZhIiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTA1MjIxNDAsImV4cCI6MjEwNjA5ODE0MH0.hYFpvngdgZvIBJ9xZuVU90dZfAcd8Y51vQSK5OZqUcw
 */
@Singleton
class SupabaseAuthConfig @Inject constructor() {
    // Configurable endpoint parameters. Defaults can be overridden dynamically or via environment.
    var supabaseUrl: String = "https://jhhtschazyqrwljwgcfa.supabase.co"
        private set

    var supabaseAnonKey: String = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImpoaHRzY2hhenlxcndsandnY2ZhIiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTA1MjIxNDAsImV4cCI6MjEwNjA5ODE0MH0.hYFpvngdgZvIBJ9xZuVU90dZfAcd8Y51vQSK5OZqUcw"
        private set

    /**
     * Check if project is configured with custom credentials.
     */
    val isConfigured: Boolean
        get() = supabaseUrl.isNotBlank() && !supabaseAnonKey.contains("dummy")

    fun updateCredentials(url: String, anonKey: String) {
        if (url.isNotBlank()) supabaseUrl = url
        if (anonKey.isNotBlank()) supabaseAnonKey = anonKey
    }
}
