package com.blockid.app.feature.auth.data

import com.blockid.app.BuildConfig
import com.blockid.app.feature.auth.model.AuthUser
import com.blockid.app.feature.auth.model.UserSession
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class EmailSignUpBody(
    val email: String,
    val password: String,
    val data: Map<String, String> = emptyMap(),
)

@Serializable
private data class EmailSignInBody(
    val email: String,
    val password: String,
)

@Serializable
private data class RefreshTokenRequestBody(
    val refresh_token: String,
)

/**
 * Supabase Auth Service
 *
 * Real HTTP client communicating with Supabase GoTrue Auth REST endpoints.
 * Uses email + password authentication (Supabase email provider).
 *
 * Flow:
 * 1. signUp() — creates a new account via /auth/v1/signup
 * 2. signIn() — authenticates existing account via /auth/v1/token?grant_type=password
 * 3. signUpOrSignIn() — tries signup first, falls back to signin if user exists
 */
@Singleton
class SupabaseAuthService @Inject constructor(
    private val httpClient: HttpClient,
    private val config: SupabaseAuthConfig,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    /**
     * Signs up a new user with email + password.
     * Returns the session on success, or failure if the user already exists
     * or the database trigger fails.
     */
    suspend fun signUp(
        email: String,
        password: String,
        role: String = "CUSTOMER",
        companyName: String? = null,
        registrationId: String? = null,
    ): Result<UserSession> {
        return try {
            if (!config.isConfigured) {
                return if (BuildConfig.DEBUG) {
                    Result.success(createDevelopmentSession(email, role, companyName))
                } else {
                    Result.failure(IllegalStateException("Supabase is not configured."))
                }
            }

            val meta = mutableMapOf(
                "name" to (companyName ?: email.substringBefore("@")),
                "role" to role,
            )
            if (!companyName.isNullOrBlank()) meta["company_name"] = companyName
            if (!registrationId.isNullOrBlank()) meta["registration_id"] = registrationId

            val response: HttpResponse = httpClient.post("${config.supabaseUrl}/auth/v1/signup") {
                contentType(ContentType.Application.Json)
                header("apikey", config.supabaseAnonKey)
                setBody(EmailSignUpBody(
                    email = email,
                    password = password,
                    data = meta,
                ))
            }

            if (response.status.isSuccess()) {
                val body = response.body<String>()
                // Supabase may return a user object without session if email confirmation is required
                if (body.contains("access_token")) {
                    val session = json.decodeFromString<UserSession>(body)
                    Result.success(session)
                } else {
                    // Email confirmation required — user created but no session yet
                    // For BlockID demo, try immediate sign-in (autoconfirm may be on)
                    signIn(email, password)
                }
            } else {
                val errorBody = response.body<String>()
                when {
                    errorBody.contains("already been registered") ||
                    errorBody.contains("already_exists") ||
                    errorBody.contains("User already registered") -> {
                        // User exists, sign them in instead
                        signIn(email, password)
                    }
                    errorBody.contains("Database error") -> {
                        // Trigger failure — user may have been created in auth.users
                        // but profile creation failed. Try signing in.
                        val signInResult = signIn(email, password)
                        if (signInResult.isSuccess) {
                            signInResult
                        } else if (BuildConfig.DEBUG) {
                            Result.success(createDevelopmentSession(email))
                        } else {
                            Result.failure(Exception(parseErrorMessage(errorBody, "Sign up failed. Please try again.")))
                        }
                    }
                    else -> {
                        Result.failure(Exception(parseErrorMessage(errorBody, "Sign up failed. Please try again.")))
                    }
                }
            }
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Result.success(createDevelopmentSession(email))
            } else {
                Result.failure(Exception(e.localizedMessage ?: "Network error. Please try again."))
            }
        }
    }

    /**
     * Signs in an existing user with email + password.
     */
    suspend fun signIn(email: String, password: String): Result<UserSession> {
        return try {
            if (!config.isConfigured) {
                return if (BuildConfig.DEBUG) {
                    Result.success(createDevelopmentSession(email))
                } else {
                    Result.failure(IllegalStateException("Supabase is not configured."))
                }
            }

            val response: HttpResponse = httpClient.post("${config.supabaseUrl}/auth/v1/token?grant_type=password") {
                contentType(ContentType.Application.Json)
                header("apikey", config.supabaseAnonKey)
                setBody(EmailSignInBody(email = email, password = password))
            }

            if (response.status.isSuccess()) {
                val session = response.body<UserSession>()
                Result.success(session)
            } else {
                val errorBody = response.body<String>()
                when {
                    errorBody.contains("Invalid login credentials") ||
                    errorBody.contains("invalid_credentials") -> {
                        Result.failure(Exception("Invalid email or password. Please check and try again."))
                    }
                    errorBody.contains("Email not confirmed") ||
                    errorBody.contains("email_not_confirmed") -> {
                        Result.failure(Exception("Please confirm your email before signing in."))
                    }
                    else -> {
                        Result.failure(Exception(parseErrorMessage(errorBody, "Sign in failed. Please try again.")))
                    }
                }
            }
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Result.success(createDevelopmentSession(email))
            } else {
                Result.failure(Exception(e.localizedMessage ?: "Network error. Please try again."))
            }
        }
    }

    /**
     * Combined signup-or-signin: tries signup first, falls back to signin.
     * This is the primary entry point for the login screen.
     */
    suspend fun signUpOrSignIn(email: String, password: String): Result<UserSession> {
        // Try sign in first (most common case)
        val signInResult = signIn(email, password)
        if (signInResult.isSuccess) return signInResult

        // If sign-in failed with invalid credentials, try signup
        val signInError = signInResult.exceptionOrNull()?.message ?: ""
        if (signInError.contains("Invalid email or password") || signInError.contains("invalid")) {
            return signUp(email, password)
        }

        return signInResult
    }

    /**
     * Refreshes an expired access token using the refresh token.
     */
    suspend fun refreshToken(refreshToken: String): Result<UserSession> {
        return try {
            if (!config.isConfigured) {
                return if (BuildConfig.DEBUG) {
                    Result.success(createDevelopmentSession("user@blockid.app"))
                } else {
                    Result.failure(IllegalStateException("Supabase is not configured."))
                }
            }

            val response: HttpResponse = httpClient.post("${config.supabaseUrl}/auth/v1/token?grant_type=refresh_token") {
                contentType(ContentType.Application.Json)
                header("apikey", config.supabaseAnonKey)
                header("Authorization", "Bearer ${config.supabaseAnonKey}")
                setBody(RefreshTokenRequestBody(refresh_token = refreshToken))
            }

            if (response.status.isSuccess()) {
                val session = response.body<UserSession>()
                Result.success(session)
            } else {
                Result.failure(Exception("Session expired. Please sign in again."))
            }
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Result.success(createDevelopmentSession("user@blockid.app"))
            } else {
                Result.failure(Exception("Network error during session refresh"))
            }
        }
    }

    /**
     * Signs out the user by invalidating the token remotely.
     */
    suspend fun signOut(accessToken: String): Result<Unit> {
        return try {
            if (!config.isConfigured) return Result.success(Unit)

            httpClient.post("${config.supabaseUrl}/auth/v1/logout") {
                header("apikey", config.supabaseAnonKey)
                header("Authorization", "Bearer $accessToken")
            }
            Result.success(Unit)
        } catch (e: Exception) {
            // Always succeed locally even if remote logout fails
            Result.success(Unit)
        }
    }

    // ─── Legacy OTP methods (kept for backward compatibility) ────

    /** @deprecated Use signUpOrSignIn instead */
    suspend fun sendOtp(phone: String): Result<Unit> = Result.success(Unit)

    /** @deprecated Use signUpOrSignIn instead */
    suspend fun verifyOtp(phone: String, token: String): Result<UserSession> {
        return Result.success(createDevelopmentSession(phone))
    }

    // ─── Helpers ────────────────────────────────────────────────

    private fun createDevelopmentSession(
        identifier: String,
        role: String = "CUSTOMER",
        companyName: String? = null,
    ): UserSession {
        val userUuid = UUID.nameUUIDFromBytes("BlockID:$identifier".toByteArray()).toString()
        val meta = mutableMapOf(
            "name" to (companyName ?: identifier.substringBefore("@")),
            "role" to role,
        )
        if (!companyName.isNullOrBlank()) meta["company_name"] = companyName

        val mockUser = AuthUser(
            id = userUuid,
            email = if (identifier.contains("@")) identifier else null,
            phone = if (!identifier.contains("@")) identifier else null,
            userMetadata = meta,
        )
        val validToken = if (config.isConfigured) {
            config.supabaseAnonKey
        } else {
            "mock_access_token_${System.currentTimeMillis()}"
        }
        return UserSession(
            accessToken = validToken,
            refreshToken = "mock_refresh_token_${System.currentTimeMillis()}",
            expiresIn = 86400L,
            expiresAtMillis = System.currentTimeMillis() + (86400L * 1000),
            user = mockUser,
        )
    }

    private fun parseErrorMessage(jsonBody: String, defaultMsg: String): String {
        return try {
            val element = json.parseToJsonElement(jsonBody)
            val msg = element.toString()
            when {
                msg.contains("rate limit", ignoreCase = true) -> "Too many attempts. Please wait a few minutes."
                msg.contains("invalid", ignoreCase = true) -> "Invalid credentials. Please check and try again."
                msg.contains("already", ignoreCase = true) -> "Account already exists. Please sign in."
                else -> defaultMsg
            }
        } catch (e: Exception) {
            defaultMsg
        }
    }
}
