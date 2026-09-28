package com.blockid.app.feature.kyc.data.audit

import android.util.Log
import com.blockid.app.feature.auth.domain.SessionManager
import com.blockid.app.feature.kyc.data.remote.SupabaseKycConfig
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

enum class AuditEventType {
    KYC_CREATED,
    DOCUMENT_SELECTED,
    DOCUMENT_ENCRYPTION_STARTED,
    DOCUMENT_ENCRYPTED,
    IPFS_UPLOAD_COMPLETED,
    KYC_SUBMITTED,
    KYC_RESUBMITTED,
    SUBMISSION_VIEWED,
}

@Serializable
data class AuditRecordRequest(
    val user_id: String,
    val event_type: String,
    val resource_id: String? = null,
    val details: Map<String, String> = emptyMap(),
)

/**
 * Service for logging verifiable security audit events to the Supabase ledger.
 * Plaintext PII and raw cryptographic keys are NEVER logged.
 */
@Singleton
class AuditEventService @Inject constructor(
    private val httpClient: HttpClient,
    private val config: SupabaseKycConfig,
    private val sessionManager: SessionManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    companion object {
        private const val TAG = "AuditEventService"
    }

    suspend fun recordEvent(
        eventType: AuditEventType,
        resourceId: String? = null,
        safeMetadata: Map<String, String> = emptyMap(),
    ): Result<Unit> = withContext(ioDispatcher) {
        val user = sessionManager.currentSession?.user
        val token = sessionManager.currentSession?.accessToken

        if (user == null || token == null) {
            Log.d(TAG, "Skipping remote audit event for ${eventType.name}: unauthenticated")
            return@withContext Result.success(Unit)
        }

        try {
            val request = AuditRecordRequest(
                user_id = user.id,
                event_type = eventType.name,
                resource_id = resourceId,
                details = safeMetadata,
            )

            val response = httpClient.post("${config.restUrl}/audit_events") {
                contentType(ContentType.Application.Json)
                header("apikey", config.supabaseAnonKey)
                header("Authorization", "Bearer $token")
                setBody(request)
            }

            if (response.status.isSuccess()) {
                Log.d(TAG, "Recorded audit event: ${eventType.name} for resource: $resourceId")
                Result.success(Unit)
            } else {
                Log.w(TAG, "Failed to record audit event: HTTP ${response.status}")
                Result.failure(Exception("Audit recording failed with status ${response.status}"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error recording audit event", e)
            Result.failure(e)
        }
    }
}
