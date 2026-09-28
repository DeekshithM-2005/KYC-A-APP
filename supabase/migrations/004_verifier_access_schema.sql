-- ============================================================================
-- BlockID Phase 5: Verifier / Institution Portal & Access Control Schema Migration
-- Tables: institutions, verifier_profiles, access_requests, access_permissions,
--         temporary_qr_tokens
-- ============================================================================

-- 1. Role Enum and Profile Role Column
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'user_role') THEN
        CREATE TYPE user_role AS ENUM ('USER', 'VERIFIER', 'ADMIN');
    END IF;
END $$;

ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS role user_role NOT NULL DEFAULT 'USER';

-- 2. Institutions Table
CREATE TABLE IF NOT EXISTS public.institutions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name TEXT NOT NULL,
    registration_id TEXT NOT NULL UNIQUE,
    logo TEXT,
    status TEXT NOT NULL DEFAULT 'VERIFIED' CHECK (status IN ('PENDING', 'VERIFIED', 'SUSPENDED', 'REVOKED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_institutions_reg_id ON public.institutions(registration_id);
CREATE INDEX IF NOT EXISTS idx_institutions_status ON public.institutions(status);

-- 3. Verifier Profiles Table
CREATE TABLE IF NOT EXISTS public.verifier_profiles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE UNIQUE,
    institution_id UUID NOT NULL REFERENCES public.institutions(id) ON DELETE CASCADE,
    role TEXT NOT NULL DEFAULT 'VERIFIER' CHECK (role IN ('VERIFIER', 'INSTITUTION_ADMIN')),
    status TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('PENDING', 'ACTIVE', 'SUSPENDED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_vp_user_id ON public.verifier_profiles(user_id);
CREATE INDEX IF NOT EXISTS idx_vp_institution_id ON public.verifier_profiles(institution_id);

-- 4. Access Requests Table
CREATE TABLE IF NOT EXISTS public.access_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    requester_id UUID NOT NULL REFERENCES public.verifier_profiles(id) ON DELETE CASCADE,
    institution_id UUID NOT NULL REFERENCES public.institutions(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    requested_scope JSONB NOT NULL DEFAULT '{"identity": true, "kycStatus": true, "documentAuthenticity": true, "address": false, "rawDocument": false}'::jsonb,
    purpose TEXT NOT NULL,
    message TEXT,
    requested_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at TIMESTAMPTZ NOT NULL,
    status TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'DENIED', 'EXPIRED', 'REVOKED', 'CANCELLED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_ar_user_id ON public.access_requests(user_id);
CREATE INDEX IF NOT EXISTS idx_ar_requester_id ON public.access_requests(requester_id);
CREATE INDEX IF NOT EXISTS idx_ar_institution_id ON public.access_requests(institution_id);
CREATE INDEX IF NOT EXISTS idx_ar_status ON public.access_requests(status);
CREATE INDEX IF NOT EXISTS idx_ar_expires_at ON public.access_requests(expires_at);

-- 5. Access Permissions Table (Phase 5 Canonical Schema)
DROP TABLE IF EXISTS public.access_permissions CASCADE;

CREATE TABLE public.access_permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    access_request_id UUID NOT NULL REFERENCES public.access_requests(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    institution_id UUID NOT NULL REFERENCES public.institutions(id) ON DELETE CASCADE,
    requester_id UUID NOT NULL REFERENCES public.verifier_profiles(id) ON DELETE CASCADE,
    record_id TEXT NOT NULL,
    scope JSONB NOT NULL DEFAULT '{"identity": true, "kycStatus": true, "documentAuthenticity": true, "address": false, "rawDocument": false}'::jsonb,
    granted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    blockchain_record_id TEXT,
    blockchain_tx_hash TEXT,
    status TEXT NOT NULL DEFAULT 'GRANTED' CHECK (status IN ('GRANTED', 'EXPIRED', 'REVOKED'))
);

CREATE INDEX IF NOT EXISTS idx_ap_user_id ON public.access_permissions(user_id);
CREATE INDEX IF NOT EXISTS idx_ap_institution_id ON public.access_permissions(institution_id);
CREATE INDEX IF NOT EXISTS idx_ap_requester_id ON public.access_permissions(requester_id);
CREATE INDEX IF NOT EXISTS idx_ap_status ON public.access_permissions(status);
CREATE INDEX IF NOT EXISTS idx_ap_expires_at ON public.access_permissions(expires_at);

-- 6. Temporary QR Tokens Table
CREATE TABLE IF NOT EXISTS public.temporary_qr_tokens (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    token TEXT NOT NULL UNIQUE,
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at TIMESTAMPTZ NOT NULL DEFAULT (now() + interval '5 minutes'),
    used BOOLEAN NOT NULL DEFAULT false
);

CREATE INDEX IF NOT EXISTS idx_tqt_token ON public.temporary_qr_tokens(token);
CREATE INDEX IF NOT EXISTS idx_tqt_user_id ON public.temporary_qr_tokens(user_id);

-- 7. Updated At Triggers
CREATE TRIGGER trg_institutions_updated_at
    BEFORE UPDATE ON public.institutions
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER trg_access_requests_updated_at
    BEFORE UPDATE ON public.access_requests
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

-- 8. Row Level Security (RLS) Policies
ALTER TABLE public.institutions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.verifier_profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.access_requests ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.access_permissions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.temporary_qr_tokens ENABLE ROW LEVEL SECURITY;

-- 8.1 Institutions Policies
CREATE POLICY "Anyone authenticated can view verified institutions"
    ON public.institutions
    FOR SELECT
    TO authenticated
    USING (status = 'VERIFIED');

CREATE POLICY "Service role manages institutions"
    ON public.institutions
    FOR ALL
    TO service_role
    USING (true)
    WITH CHECK (true);

-- 8.2 Verifier Profiles Policies
CREATE POLICY "Verifiers can read own profile"
    ON public.verifier_profiles
    FOR SELECT
    TO authenticated
    USING (user_id = auth.uid());

CREATE POLICY "Verifiers can read peers in same institution"
    ON public.verifier_profiles
    FOR SELECT
    TO authenticated
    USING (
        institution_id IN (
            SELECT vp.institution_id FROM public.verifier_profiles vp WHERE vp.user_id = auth.uid()
        )
    );

CREATE POLICY "Service role manages verifier profiles"
    ON public.verifier_profiles
    FOR ALL
    TO service_role
    USING (true)
    WITH CHECK (true);

-- 8.3 Access Requests Policies
-- Users can view requests addressed to them
CREATE POLICY "Users can view own incoming access requests"
    ON public.access_requests
    FOR SELECT
    TO authenticated
    USING (user_id = auth.uid());

-- Users can update status of requests addressed to them (APPROVE / DENY)
CREATE POLICY "Users can update own incoming access requests"
    ON public.access_requests
    FOR UPDATE
    TO authenticated
    USING (user_id = auth.uid())
    WITH CHECK (
        user_id = auth.uid() AND
        status IN ('APPROVED', 'DENIED')
    );

-- Verifiers can view requests created by their institution
CREATE POLICY "Verifiers can view institution access requests"
    ON public.access_requests
    FOR SELECT
    TO authenticated
    USING (
        institution_id IN (
            SELECT vp.institution_id FROM public.verifier_profiles vp WHERE vp.user_id = auth.uid()
        )
    );

-- Verifiers can insert requests from their own verifier profile
CREATE POLICY "Verifiers can create access requests"
    ON public.access_requests
    FOR INSERT
    TO authenticated
    WITH CHECK (
        requester_id IN (
            SELECT vp.id FROM public.verifier_profiles vp WHERE vp.user_id = auth.uid() AND vp.status = 'ACTIVE'
        )
    );

CREATE POLICY "Service role manages access requests"
    ON public.access_requests
    FOR ALL
    TO service_role
    USING (true)
    WITH CHECK (true);

-- 8.4 Access Permissions Policies
-- Users can view permissions granted by them
CREATE POLICY "Users can view own granted permissions"
    ON public.access_permissions
    FOR SELECT
    TO authenticated
    USING (user_id = auth.uid());

-- Users can revoke their own active permissions
CREATE POLICY "Users can revoke own permissions"
    ON public.access_permissions
    FOR UPDATE
    TO authenticated
    USING (user_id = auth.uid())
    WITH CHECK (
        user_id = auth.uid() AND
        status = 'REVOKED'
    );

-- Verifiers can view active permissions granted to their institution
CREATE POLICY "Verifiers can view active institution permissions"
    ON public.access_permissions
    FOR SELECT
    TO authenticated
    USING (
        institution_id IN (
            SELECT vp.institution_id FROM public.verifier_profiles vp WHERE vp.user_id = auth.uid()
        )
    );

CREATE POLICY "Service role manages access permissions"
    ON public.access_permissions
    FOR ALL
    TO service_role
    USING (true)
    WITH CHECK (true);

-- 8.5 Temporary QR Tokens Policies
CREATE POLICY "Users manage own temporary QR tokens"
    ON public.temporary_qr_tokens
    FOR ALL
    TO authenticated
    USING (user_id = auth.uid())
    WITH CHECK (user_id = auth.uid());

CREATE POLICY "Service role manages QR tokens"
    ON public.temporary_qr_tokens
    FOR ALL
    TO service_role
    USING (true)
    WITH CHECK (true);

-- 9. Development Seed Data
INSERT INTO public.institutions (id, name, registration_id, status)
VALUES ('11111111-1111-1111-1111-111111111111', 'Apex Global Bank', 'BNK-APEX-98210', 'VERIFIED')
ON CONFLICT (registration_id) DO NOTHING;

INSERT INTO public.institutions (id, name, registration_id, status)
VALUES ('22222222-2222-2222-2222-222222222222', 'Zenith Financial Trust', 'FIN-ZNTH-44120', 'VERIFIED')
ON CONFLICT (registration_id) DO NOTHING;
