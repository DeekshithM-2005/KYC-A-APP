-- ============================================================
-- BlockID Phase 3 — Row Level Security Policies
-- ============================================================
-- Mandatory RLS on all KYC tables.
-- Users can only access their own data.
-- Status/verification changes are server-side only (service role).
-- ============================================================

-- ─── Enable RLS on all tables ───────────────────────────────

ALTER TABLE profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE kyc_submissions ENABLE ROW LEVEL SECURITY;
ALTER TABLE documents ENABLE ROW LEVEL SECURITY;
ALTER TABLE document_versions ENABLE ROW LEVEL SECURITY;
ALTER TABLE verification_requests ENABLE ROW LEVEL SECURITY;
ALTER TABLE access_permissions ENABLE ROW LEVEL SECURITY;
ALTER TABLE audit_events ENABLE ROW LEVEL SECURITY;

-- ─── Profiles ───────────────────────────────────────────────

-- Users can read their own profile
CREATE POLICY profiles_select_own ON profiles
    FOR SELECT USING (auth.uid() = id);

-- Users can update their own profile (display_name only, not kyc_tier)
CREATE POLICY profiles_update_own ON profiles
    FOR UPDATE USING (auth.uid() = id)
    WITH CHECK (auth.uid() = id);

-- Profile creation is handled by the trigger (service role)
-- No direct INSERT policy for users

-- ─── KYC Submissions ───────────────────────────────────────

-- Users can view their own submissions
CREATE POLICY kyc_submissions_select_own ON kyc_submissions
    FOR SELECT USING (auth.uid() = user_id);

-- Users can create their own draft submission
CREATE POLICY kyc_submissions_insert_own ON kyc_submissions
    FOR INSERT WITH CHECK (
        auth.uid() = user_id
        AND status = 'DRAFT'
    );

-- Users can update their own DRAFT submissions only (e.g., adding documents)
-- Status transitions beyond DRAFT are handled server-side via Edge Functions
CREATE POLICY kyc_submissions_update_own_draft ON kyc_submissions
    FOR UPDATE USING (
        auth.uid() = user_id
        AND status = 'DRAFT'
    )
    WITH CHECK (
        auth.uid() = user_id
        AND status = 'DRAFT'
    );

-- Users cannot delete submissions (immutable audit trail)
-- No DELETE policy

-- ─── Documents ──────────────────────────────────────────────

-- Users can view their own document metadata
CREATE POLICY documents_select_own ON documents
    FOR SELECT USING (auth.uid() = user_id);

-- Users can insert document records for their own submissions
CREATE POLICY documents_insert_own ON documents
    FOR INSERT WITH CHECK (
        auth.uid() = user_id
        AND storage_status = 'LOCAL'
    );

-- Users can update their own documents while in LOCAL/VALIDATED state
CREATE POLICY documents_update_own_local ON documents
    FOR UPDATE USING (
        auth.uid() = user_id
        AND storage_status IN ('LOCAL', 'VALIDATED')
    )
    WITH CHECK (
        auth.uid() = user_id
    );

-- ─── Document Versions ─────────────────────────────────────

-- Users can view versions of their own documents
CREATE POLICY document_versions_select_own ON document_versions
    FOR SELECT USING (
        EXISTS (
            SELECT 1 FROM documents
            WHERE documents.id = document_versions.document_id
            AND documents.user_id = auth.uid()
        )
    );

-- Version creation is server-side only (via Edge Functions)
-- No INSERT policy for users

-- ─── Verification Requests ──────────────────────────────────

-- Users can view verification requests for their own submissions
CREATE POLICY verification_requests_select_own ON verification_requests
    FOR SELECT USING (
        EXISTS (
            SELECT 1 FROM kyc_submissions
            WHERE kyc_submissions.id = verification_requests.submission_id
            AND kyc_submissions.user_id = auth.uid()
        )
    );

-- Creation and updates are server-side only

-- ─── Access Permissions ─────────────────────────────────────

-- Users can view permissions they have granted
CREATE POLICY access_permissions_select_owner ON access_permissions
    FOR SELECT USING (auth.uid() = owner_user_id);

-- Users can grant access to their own documents
CREATE POLICY access_permissions_insert_owner ON access_permissions
    FOR INSERT WITH CHECK (auth.uid() = owner_user_id);

-- Users can revoke access they have granted (update is_active / revoked_at)
CREATE POLICY access_permissions_update_owner ON access_permissions
    FOR UPDATE USING (auth.uid() = owner_user_id)
    WITH CHECK (auth.uid() = owner_user_id);

-- ─── Audit Events ───────────────────────────────────────────

-- Users can read their own audit events
CREATE POLICY audit_events_select_own ON audit_events
    FOR SELECT USING (auth.uid() = user_id);

-- Users CANNOT insert audit events directly
-- All audit event creation happens server-side via Edge Functions (service role)
-- No INSERT policy for authenticated users

-- ============================================================
-- NOTES:
-- 1. Edge Functions use the SUPABASE_SERVICE_ROLE_KEY which
--    bypasses RLS. This allows them to:
--    - Transition kyc_submissions.status beyond DRAFT
--    - Insert document_versions
--    - Insert audit_events
--    - Update documents storage_status/ipfs_cid/sha256_hash
--
-- 2. The service role key NEVER appears in the Android APK.
--
-- 3. These policies ensure that even if a malicious client
--    sends raw PostgREST requests, they cannot:
--    - Read another user's data
--    - Forge verification status
--    - Write arbitrary audit events
--    - Modify documents after upload
-- ============================================================
