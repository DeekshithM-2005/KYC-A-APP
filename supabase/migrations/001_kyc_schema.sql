-- ============================================================
-- BlockID Phase 3 — KYC Document Management Schema
-- ============================================================
-- Normalized PostgreSQL schema for secure KYC submission,
-- document storage metadata, versioning, and audit trail.
-- ============================================================

-- ─── Custom Types ───────────────────────────────────────────

CREATE TYPE kyc_status AS ENUM (
    'DRAFT',
    'PROCESSING',
    'PENDING_REVIEW',
    'UNDER_REVIEW',
    'VERIFIED',
    'REJECTED',
    'EXPIRED',
    'REVOKED'
);

CREATE TYPE storage_status AS ENUM (
    'LOCAL',
    'VALIDATED',
    'ENCRYPTED',
    'UPLOADING',
    'STORED',
    'FAILED',
    'REPLACED',
    'REVOKED'
);

CREATE TYPE document_type AS ENUM (
    'AADHAAR',
    'PAN',
    'PASSPORT',
    'DRIVING_LICENCE',
    'VOTER_ID',
    'OTHER'
);

CREATE TYPE audit_event_type AS ENUM (
    'KYC_CREATED',
    'DOCUMENT_SELECTED',
    'DOCUMENT_VALIDATION_PASSED',
    'DOCUMENT_VALIDATION_FAILED',
    'DOCUMENT_ENCRYPTION_STARTED',
    'DOCUMENT_ENCRYPTED',
    'DOCUMENT_HASH_GENERATED',
    'IPFS_UPLOAD_STARTED',
    'IPFS_UPLOAD_COMPLETED',
    'IPFS_UPLOAD_FAILED',
    'KYC_SUBMITTED',
    'KYC_RESUBMITTED',
    'KYC_APPROVED',
    'KYC_REJECTED',
    'KYC_EXPIRED',
    'KYC_REVOKED',
    'DOCUMENT_REPLACED',
    'DOCUMENT_DELETED',
    'DOCUMENT_ACCESS_GRANTED',
    'DOCUMENT_ACCESS_REVOKED',
    'DOCUMENT_RETRIEVED'
);

-- ─── Profiles ───────────────────────────────────────────────
-- Linked to auth.users via id. Stores non-sensitive user metadata.

CREATE TABLE IF NOT EXISTS profiles (
    id              UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    phone           TEXT,
    display_name    TEXT,
    block_id        TEXT UNIQUE,
    kyc_tier        INTEGER DEFAULT 0 CHECK (kyc_tier >= 0 AND kyc_tier <= 3),
    created_at      TIMESTAMPTZ DEFAULT now() NOT NULL,
    updated_at      TIMESTAMPTZ DEFAULT now() NOT NULL
);

-- ─── KYC Submissions ───────────────────────────────────────

CREATE TABLE IF NOT EXISTS kyc_submissions (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    status              kyc_status NOT NULL DEFAULT 'DRAFT',
    client_submission_id TEXT UNIQUE,  -- idempotency key from client
    submitted_at        TIMESTAMPTZ,
    reviewed_at         TIMESTAMPTZ,
    verified_at         TIMESTAMPTZ,
    rejected_at         TIMESTAMPTZ,
    rejection_reason    TEXT,
    created_at          TIMESTAMPTZ DEFAULT now() NOT NULL,
    updated_at          TIMESTAMPTZ DEFAULT now() NOT NULL
);

CREATE INDEX idx_kyc_submissions_user_id ON kyc_submissions(user_id);
CREATE INDEX idx_kyc_submissions_status ON kyc_submissions(status);

-- ─── Documents ──────────────────────────────────────────────

CREATE TABLE IF NOT EXISTS documents (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    submission_id       UUID NOT NULL REFERENCES kyc_submissions(id) ON DELETE CASCADE,
    user_id             UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    document_type       document_type NOT NULL,
    original_file_name  TEXT NOT NULL,
    mime_type           TEXT NOT NULL,
    file_size           BIGINT NOT NULL CHECK (file_size > 0),
    encrypted_size      BIGINT,
    sha256_hash         TEXT,
    ipfs_cid            TEXT,
    encryption_version  TEXT DEFAULT 'v1',
    wrapped_dek         TEXT,  -- wrapped document encryption key (Base64)
    storage_status      storage_status NOT NULL DEFAULT 'LOCAL',
    created_at          TIMESTAMPTZ DEFAULT now() NOT NULL,
    updated_at          TIMESTAMPTZ DEFAULT now() NOT NULL
);

CREATE INDEX idx_documents_submission_id ON documents(submission_id);
CREATE INDEX idx_documents_user_id ON documents(user_id);

-- ─── Document Versions ──────────────────────────────────────
-- Supports document replacement without destroying audit history.

CREATE TABLE IF NOT EXISTS document_versions (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    document_id     UUID NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
    version_number  INTEGER NOT NULL DEFAULT 1 CHECK (version_number > 0),
    sha256_hash     TEXT NOT NULL,
    ipfs_cid        TEXT NOT NULL,
    file_size       BIGINT NOT NULL CHECK (file_size > 0),
    encrypted_size  BIGINT,
    storage_status  storage_status NOT NULL DEFAULT 'STORED',
    created_at      TIMESTAMPTZ DEFAULT now() NOT NULL,

    UNIQUE(document_id, version_number)
);

CREATE INDEX idx_document_versions_document_id ON document_versions(document_id);

-- ─── Verification Requests ──────────────────────────────────
-- Links a submission to a verifier (future institutional verification).

CREATE TABLE IF NOT EXISTS verification_requests (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    submission_id   UUID NOT NULL REFERENCES kyc_submissions(id) ON DELETE CASCADE,
    verifier_id     UUID,  -- future: institution/verifier user
    status          TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'IN_PROGRESS', 'COMPLETED', 'REJECTED')),
    notes           TEXT,
    requested_at    TIMESTAMPTZ DEFAULT now() NOT NULL,
    completed_at    TIMESTAMPTZ
);

-- ─── Access Permissions ─────────────────────────────────────
-- Future: explicit user-granted document access to institutions.

CREATE TABLE IF NOT EXISTS access_permissions (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    document_id     UUID NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
    owner_user_id   UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    granted_to      UUID,  -- institution or verifier
    permission_type TEXT NOT NULL DEFAULT 'VIEW' CHECK (permission_type IN ('VIEW', 'VERIFY', 'DOWNLOAD')),
    granted_at      TIMESTAMPTZ DEFAULT now() NOT NULL,
    expires_at      TIMESTAMPTZ,
    revoked_at      TIMESTAMPTZ,
    is_active       BOOLEAN NOT NULL DEFAULT true
);

-- ─── Audit Events ───────────────────────────────────────────
-- Immutable security log. Server-side insertion only.

CREATE TABLE IF NOT EXISTS audit_events (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    event_type          audit_event_type NOT NULL,
    related_resource_id UUID,
    metadata            JSONB DEFAULT '{}',
    ip_address          INET,
    user_agent          TEXT,
    created_at          TIMESTAMPTZ DEFAULT now() NOT NULL
);

CREATE INDEX idx_audit_events_user_id ON audit_events(user_id);
CREATE INDEX idx_audit_events_event_type ON audit_events(event_type);
CREATE INDEX idx_audit_events_created_at ON audit_events(created_at DESC);

-- ─── Updated At Triggers ────────────────────────────────────

CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = now();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_profiles_updated_at
    BEFORE UPDATE ON profiles
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER trg_kyc_submissions_updated_at
    BEFORE UPDATE ON kyc_submissions
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER trg_documents_updated_at
    BEFORE UPDATE ON documents
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

-- ─── Auto-create profile on user signup ─────────────────────

CREATE OR REPLACE FUNCTION handle_new_user()
RETURNS TRIGGER AS $$
BEGIN
    INSERT INTO profiles (id, phone, display_name, block_id)
    VALUES (
        NEW.id,
        NEW.phone,
        COALESCE(NEW.raw_user_meta_data->>'name', 'BlockID User'),
        'BID-' || UPPER(SUBSTRING(NEW.id::text FROM 1 FOR 4)) || '-' || UPPER(SUBSTRING(NEW.id::text FROM 33 FOR 4))
    );
    RETURN NEW;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

CREATE TRIGGER on_auth_user_created
    AFTER INSERT ON auth.users
    FOR EACH ROW EXECUTE FUNCTION handle_new_user();
