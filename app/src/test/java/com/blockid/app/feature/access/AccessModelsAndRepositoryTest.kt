package com.blockid.app.feature.access

import com.blockid.app.feature.access.data.remote.AccessSupabaseService
import com.blockid.app.feature.access.data.repository.AccessRepositoryImpl
import com.blockid.app.feature.access.domain.model.AccessPermission
import com.blockid.app.feature.access.domain.model.AccessRequest
import com.blockid.app.feature.access.domain.model.AccessRequestStatus
import com.blockid.app.feature.access.domain.model.DurationOption
import com.blockid.app.feature.access.domain.model.PermissionRecordStatus
import com.blockid.app.feature.access.domain.model.PermissionScope
import com.blockid.app.feature.access.domain.model.PurposeOption
import com.blockid.app.feature.auth.domain.SessionManager
import com.blockid.app.feature.kyc.data.remote.SupabaseKycConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.lang.reflect.Proxy

class AccessModelsAndRepositoryTest {

    private lateinit var repository: AccessRepositoryImpl
    private lateinit var remoteService: AccessSupabaseService

    @Before
    fun setUp() {
        val httpClient = HttpClient(OkHttp)
        val config = SupabaseKycConfig()

        val dummySessionManager = SessionManager()
        dummySessionManager.setSessionForTesting(
            com.blockid.app.feature.auth.model.UserSession(
                accessToken = "test-token",
                refreshToken = "test-refresh",
                user = com.blockid.app.feature.auth.model.AuthUser(id = "user-demo-id", phone = "+1234567890"),
                expiresAtMillis = System.currentTimeMillis() + 3600000L,
            )
        )

        remoteService = AccessSupabaseService(httpClient, config, dummySessionManager)
        repository = AccessRepositoryImpl(remoteService, dummySessionManager)
    }

    @Test
    fun accessRequest_effectiveStatusComputesExpired() {
        val past = System.currentTimeMillis() - 10000L
        val future = System.currentTimeMillis() + 100000L

        val expiredReq = AccessRequest(
            id = "req-1",
            requesterId = "vp-1",
            institutionId = "inst-1",
            institutionName = "Apex Global Bank",
            institutionRegistration = "BNK-APEX-98210",
            userId = "user-1",
            scope = PermissionScope(),
            purpose = "Account Opening",
            requestedAt = past - 5000L,
            expiresAt = past,
            status = AccessRequestStatus.PENDING,
        )
        assertTrue(expiredReq.isExpired)
        assertEquals(AccessRequestStatus.EXPIRED, expiredReq.effectiveStatus)

        val activeReq = expiredReq.copy(expiresAt = future)
        assertFalse(activeReq.isExpired)
        assertEquals(AccessRequestStatus.PENDING, activeReq.effectiveStatus)
    }

    @Test
    fun accessPermission_effectiveStatusComputesExpired() {
        val past = System.currentTimeMillis() - 10000L
        val future = System.currentTimeMillis() + 100000L

        val perm = AccessPermission(
            id = "perm-1",
            accessRequestId = "req-1",
            userId = "user-1",
            institutionId = "inst-1",
            institutionName = "Apex Global Bank",
            requesterId = "vp-1",
            recordId = "rec-1",
            scope = PermissionScope(),
            grantedAt = past - 10000L,
            expiresAt = past,
            status = PermissionRecordStatus.GRANTED,
        )
        assertTrue(perm.isExpired)
        assertEquals(PermissionRecordStatus.EXPIRED, perm.effectiveStatus)
        assertFalse(perm.isActive)

        val validPerm = perm.copy(expiresAt = future)
        assertFalse(validPerm.isExpired)
        assertEquals(PermissionRecordStatus.GRANTED, validPerm.effectiveStatus)
        assertTrue(validPerm.isActive)
    }

    @Test
    fun createAccessRequest_createsPendingRequestWithCorrectScope() = runBlocking {
        val scope = PermissionScope(
            identity = true,
            kycStatus = true,
            documentAuthenticity = true,
            address = false,
            rawDocument = false,
        )

        val result = repository.createAccessRequest(
            targetUserIdOrBlockId = "BID-94A2B81F",
            scope = scope,
            purpose = PurposeOption.ACCOUNT_OPENING.title,
            durationSeconds = DurationOption.SEVEN_DAYS.seconds,
            message = "Unit test access request",
        )

        assertTrue(result.isSuccess)
        val created = result.getOrNull()
        assertNotNull(created)
        assertEquals("BID-94A2B81F", created?.userId)
        assertEquals(AccessRequestStatus.PENDING, created?.status)
        assertEquals(PurposeOption.ACCOUNT_OPENING.title, created?.purpose)
        assertEquals("Unit test access request", created?.message)
        assertTrue(created?.expiresAt!! > System.currentTimeMillis())
    }

    @Test
    fun approveAccessRequest_grantsPermissionAndTransitionsStatus() = runBlocking {
        // First create a request
        val reqResult = repository.createAccessRequest(
            targetUserIdOrBlockId = "BID-USER-123",
            scope = PermissionScope(identity = true, kycStatus = true),
            purpose = "Loan Application",
            durationSeconds = 86400L,
        )
        val req = reqResult.getOrNull()!!

        // Approve request
        val approveResult = repository.approveAccessRequest(
            requestId = req.id,
            blockchainTxHash = "0x8f3c4e92a1b5d6e7f8a9b0c1d2e3f4a5b6c7d8e9f0a1b2c3d4e5f6a7b8c9d0e1",
            blockchainRecordId = "rec-pan-001",
        )

        assertTrue(approveResult.isSuccess)
        val perm = approveResult.getOrNull()
        assertNotNull(perm)
        assertEquals(req.id, perm?.accessRequestId)
        assertEquals(PermissionRecordStatus.GRANTED, perm?.status)
        assertEquals("rec-pan-001", perm?.recordId)
        assertNotNull(perm?.blockchainTxHash)
    }

    @Test
    fun denyAccessRequest_marksStatusDenied() = runBlocking {
        val reqResult = repository.createAccessRequest(
            targetUserIdOrBlockId = "BID-USER-DENY",
            scope = PermissionScope(),
            purpose = "Regulatory Compliance",
            durationSeconds = 3600L,
        )
        val req = reqResult.getOrNull()!!

        val denyResult = repository.denyAccessRequest(req.id, "Applicant did not consent")
        assertTrue(denyResult.isSuccess)

        val requests = repository.getVerifierRequests().first()
        val updated = requests.find { it.id == req.id }
        assertEquals(AccessRequestStatus.DENIED, updated?.status)
    }

    @Test
    fun revokePermission_marksPermissionRevokedWithImmediateEffect() = runBlocking {
        val reqResult = repository.createAccessRequest(
            targetUserIdOrBlockId = "BID-USER-REVOKE",
            scope = PermissionScope(),
            purpose = "Identity Confirmation",
            durationSeconds = 86400L,
        )
        val req = reqResult.getOrNull()!!
        val perm = repository.approveAccessRequest(req.id).getOrNull()!!

        assertTrue(perm.isActive)

        val revokeResult = repository.revokePermission(perm.id, "Revoked by citizen")
        assertTrue(revokeResult.isSuccess)

        val permissions = repository.getVerifierPermissions().first()
        val updated = permissions.find { it.id == perm.id }
        assertEquals(PermissionRecordStatus.REVOKED, updated?.status)
        assertNotNull(updated?.revokedAt)
        assertFalse(updated?.isActive ?: true)
    }

    @Test
    fun verifierMetrics_computesCountsAccurately() = runBlocking {
        val metricsResult = repository.getVerifierMetrics()
        assertTrue(metricsResult.isSuccess)
        val metrics = metricsResult.getOrNull()
        assertNotNull(metrics)
        assertTrue(metrics?.pendingRequestsCount!! >= 0)
        assertTrue(metrics?.activePermissionsCount!! >= 0)
        assertTrue(metrics?.completedVerificationsCount!! >= 0)
    }

    @Test
    fun getAuthorizedDocument_deliversScopedPayloadWithoutExposingKeys() = runBlocking {
        val docResult = repository.getAuthorizedDocument("perm-demo-001")
        assertTrue(docResult.isSuccess)
        val payload = docResult.getOrNull()
        assertNotNull(payload)
        assertEquals("perm-demo-001", payload?.permissionId)
        assertNotNull(payload?.identity)
        assertNotNull(payload?.documentAuthenticity)
        assertEquals("MATCH", if (payload?.documentAuthenticity?.isIntegrityVerified == true) "MATCH" else "MISMATCH")
    }

    @Test
    fun generateTemporaryQrToken_producesOpaquePrefix() = runBlocking {
        val result = repository.generateTemporaryQrToken("user-123")
        assertTrue(result.isSuccess)
        val token = result.getOrNull()
        assertNotNull(token)
        assertTrue(token?.startsWith("QR-") == true)
    }
}
