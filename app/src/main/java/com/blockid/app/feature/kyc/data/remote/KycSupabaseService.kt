package com.blockid.app.feature.kyc.data.remote

import com.blockid.app.feature.auth.domain.SessionManager
import com.blockid.app.feature.kyc.data.dto.CreateDocumentRequest
import com.blockid.app.feature.kyc.data.dto.CreateSubmissionRequest
import com.blockid.app.feature.kyc.data.dto.DocumentDto
import com.blockid.app.feature.kyc.data.dto.KycSubmissionDto
import com.blockid.app.feature.kyc.data.dto.SecureUploadRequest
import com.blockid.app.feature.kyc.data.dto.SecureUploadResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Supabase KYC Service.
 *
 * Handles HTTP communication with Supabase PostgREST (for metadata)
 * and Supabase Edge Functions (for secure operations).
 *
 * All requests include the user's JWT for authentication.
 * RLS policies enforce data isolation server-side.
 */
@Singleton
class KycSupabaseService @Inject constructor(
    private val httpClient: HttpClient,
    private val config: SupabaseKycConfig,
    private val sessionManager: SessionManager,
) {
    private val accessToken: String?
        get() = sessionManager.currentSession?.accessToken

    private val userId: String?
        get() = sessionManager.currentSession?.user?.id

    // ─── KYC Submissions ────────────────────────────────────

    suspend fun createSubmission(clientSubmissionId: String): Result<KycSubmissionDto> {
        val uid = userId ?: return Result.failure(Exception("Not authenticated"))
        val token = accessToken ?: return Result.failure(Exception("No access token"))

        return try {
            val response = httpClient.post("${config.restUrl}/kyc_submissions") {
                contentType(ContentType.Application.Json)
                header("apikey", config.supabaseAnonKey)
                header("Authorization", "Bearer $token")
                header("Prefer", "return=representation")
                setBody(
                    CreateSubmissionRequest(
                        userId = uid,
                        clientSubmissionId = clientSubmissionId,
                    ),
                )
            }

            if (response.status.isSuccess()) {
                val submissions = response.body<List<KycSubmissionDto>>()
                val submission = submissions.firstOrNull()
                    ?: return Result.failure(Exception("Empty response from server"))
                Result.success(submission)
            } else {
                Result.failure(Exception("Failed to create submission"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Network error creating submission"))
        }
    }

    suspend fun getSubmission(submissionId: String): Result<KycSubmissionDto> {
        val token = accessToken ?: return Result.failure(Exception("Not authenticated"))

        return try {
            val response = httpClient.get("${config.restUrl}/kyc_submissions") {
                header("apikey", config.supabaseAnonKey)
                header("Authorization", "Bearer $token")
                parameter("id", "eq.$submissionId")
                parameter("select", "*")
            }

            if (response.status.isSuccess()) {
                val submissions = response.body<List<KycSubmissionDto>>()
                val submission = submissions.firstOrNull()
                    ?: return Result.failure(Exception("Submission not found"))
                Result.success(submission)
            } else {
                Result.failure(Exception("Failed to fetch submission"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Network error fetching submission"))
        }
    }

    suspend fun getSubmissions(): Result<List<KycSubmissionDto>> {
        val token = accessToken ?: return Result.failure(Exception("Not authenticated"))

        return try {
            val response = httpClient.get("${config.restUrl}/kyc_submissions") {
                header("apikey", config.supabaseAnonKey)
                header("Authorization", "Bearer $token")
                parameter("select", "*")
                parameter("order", "created_at.desc")
            }

            if (response.status.isSuccess()) {
                Result.success(response.body<List<KycSubmissionDto>>())
            } else {
                Result.failure(Exception("Failed to fetch submissions"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Network error fetching submissions"))
        }
    }

    suspend fun getSubmissionByClientId(clientSubmissionId: String): Result<KycSubmissionDto?> {
        val token = accessToken ?: return Result.failure(Exception("Not authenticated"))

        return try {
            val response = httpClient.get("${config.restUrl}/kyc_submissions") {
                header("apikey", config.supabaseAnonKey)
                header("Authorization", "Bearer $token")
                parameter("client_submission_id", "eq.$clientSubmissionId")
                parameter("select", "*")
            }

            if (response.status.isSuccess()) {
                val submissions = response.body<List<KycSubmissionDto>>()
                Result.success(submissions.firstOrNull())
            } else {
                Result.failure(Exception("Failed to check existing submission"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Network error"))
        }
    }

    // ─── Documents ──────────────────────────────────────────

    suspend fun createDocument(request: CreateDocumentRequest): Result<DocumentDto> {
        val token = accessToken ?: return Result.failure(Exception("Not authenticated"))

        return try {
            val response = httpClient.post("${config.restUrl}/documents") {
                contentType(ContentType.Application.Json)
                header("apikey", config.supabaseAnonKey)
                header("Authorization", "Bearer $token")
                header("Prefer", "return=representation")
                setBody(request)
            }

            if (response.status.isSuccess()) {
                val documents = response.body<List<DocumentDto>>()
                val document = documents.firstOrNull()
                    ?: return Result.failure(Exception("Empty response"))
                Result.success(document)
            } else {
                Result.failure(Exception("Failed to create document record"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Network error creating document"))
        }
    }

    suspend fun getDocuments(submissionId: String): Result<List<DocumentDto>> {
        val token = accessToken ?: return Result.failure(Exception("Not authenticated"))

        return try {
            val response = httpClient.get("${config.restUrl}/documents") {
                header("apikey", config.supabaseAnonKey)
                header("Authorization", "Bearer $token")
                parameter("submission_id", "eq.$submissionId")
                parameter("select", "*")
                parameter("order", "created_at.desc")
            }

            if (response.status.isSuccess()) {
                Result.success(response.body<List<DocumentDto>>())
            } else {
                Result.failure(Exception("Failed to fetch documents"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Network error"))
        }
    }

    suspend fun getDocument(documentId: String): Result<DocumentDto> {
        val token = accessToken ?: return Result.failure(Exception("Not authenticated"))

        return try {
            val response = httpClient.get("${config.restUrl}/documents") {
                header("apikey", config.supabaseAnonKey)
                header("Authorization", "Bearer $token")
                parameter("id", "eq.$documentId")
                parameter("select", "*")
            }

            if (response.status.isSuccess()) {
                val documents = response.body<List<DocumentDto>>()
                val document = documents.firstOrNull()
                    ?: return Result.failure(Exception("Document not found"))
                Result.success(document)
            } else {
                Result.failure(Exception("Failed to fetch document"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Network error"))
        }
    }

    suspend fun deleteDocument(documentId: String): Result<Unit> {
        val token = accessToken ?: return Result.failure(Exception("Not authenticated"))

        return try {
            // Soft-delete: update storage_status to REVOKED
            val response = httpClient.patch("${config.restUrl}/documents?id=eq.$documentId") {
                contentType(ContentType.Application.Json)
                header("apikey", config.supabaseAnonKey)
                header("Authorization", "Bearer $token")
                setBody(mapOf("storage_status" to "REVOKED"))
            }

            if (response.status.isSuccess()) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to delete document"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Network error"))
        }
    }

    // ─── Edge Function: Secure Upload ───────────────────────

    suspend fun invokeSecureUpload(request: SecureUploadRequest): Result<SecureUploadResponse> {
        val token = accessToken ?: return Result.failure(Exception("Not authenticated"))

        return try {
            val response = httpClient.post("${config.functionsUrl}/submit-kyc") {
                contentType(ContentType.Application.Json)
                header("Authorization", "Bearer $token")
                setBody(request)
            }

            if (response.status.isSuccess()) {
                val body = response.body<SecureUploadResponse>()
                if (body.success) {
                    Result.success(body)
                } else {
                    Result.failure(Exception(body.error ?: "Upload failed"))
                }
            } else {
                Result.failure(Exception("Edge Function error"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Network error during secure upload"))
        }
    }
}
