-- ============================================================================
-- BlockID Migration 006: 3 Roles (Customer, Verifier, Company), Accounting
-- Ledger, Secret Supabase Document Storage & Realtime Publication
-- ============================================================================

-- 1. Extend user_role ENUM to support all 3 roles: CUSTOMER, VERIFIER, COMPANY
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'user_role') THEN
        CREATE TYPE user_role AS ENUM ('CUSTOMER', 'VERIFIER', 'COMPANY', 'ADMIN');
    ELSE
        -- Safely add enum values if they don't already exist
        BEGIN
            ALTER TYPE user_role ADD VALUE IF NOT EXISTS 'CUSTOMER';
        EXCEPTION WHEN duplicate_object THEN NULL;
        END;
        BEGIN
            ALTER TYPE user_role ADD VALUE IF NOT EXISTS 'COMPANY';
        EXCEPTION WHEN duplicate_object THEN NULL;
        END;
    END IF;
END $$;

-- Ensure profiles.role column exists
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS role user_role NOT NULL DEFAULT 'CUSTOMER';

-- 2. Add encrypted_payload column to documents table for confidential Supabase storage
-- (Bypasses public blockchain to keep user identity secret inside Supabase)
ALTER TABLE public.documents ADD COLUMN IF NOT EXISTS encrypted_payload TEXT;
ALTER TABLE public.documents ADD COLUMN IF NOT EXISTS is_confidential_storage BOOLEAN NOT NULL DEFAULT true;

-- 3. Company Accounts Table (Enterprise Balance & Credits for KYC Checks)
CREATE TABLE IF NOT EXISTS public.company_accounts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    institution_id UUID REFERENCES public.institutions(id) ON DELETE SET NULL,
    account_number TEXT NOT NULL UNIQUE,
    company_name TEXT NOT NULL DEFAULT 'Enterprise Partner',
    registration_id TEXT NOT NULL DEFAULT 'REG-ENT-001',
    balance_cents BIGINT NOT NULL DEFAULT 50000, -- Default $500.00 trial balance
    credit_balance INTEGER NOT NULL DEFAULT 500,  -- 500 verification credits ($1.00/check)
    currency TEXT NOT NULL DEFAULT 'USD',
    billing_plan TEXT NOT NULL DEFAULT 'ENTERPRISE_PAYG',
    total_spent_cents BIGINT NOT NULL DEFAULT 0,
    total_verifications_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_ca_user_id ON public.company_accounts(user_id);
CREATE INDEX IF NOT EXISTS idx_ca_institution_id ON public.company_accounts(institution_id);
CREATE INDEX IF NOT EXISTS idx_ca_account_number ON public.company_accounts(account_number);

-- 4. Accounting Transactions Table (Double-entry / Audit Ledger)
CREATE TABLE IF NOT EXISTS public.accounting_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_account_id UUID NOT NULL REFERENCES public.company_accounts(id) ON DELETE CASCADE,
    user_id UUID REFERENCES public.profiles(id),
    type TEXT NOT NULL CHECK (type IN ('DEPOSIT', 'VERIFICATION_FEE', 'REFUND', 'SUBSCRIPTION', 'PAYOUT')),
    amount_cents BIGINT NOT NULL, -- Positive for deposits/credits, negative for fees
    credits_change INTEGER NOT NULL DEFAULT 0,
    balance_after_cents BIGINT NOT NULL,
    description TEXT NOT NULL,
    reference_id TEXT, -- e.g., Request ID or Payment Reference
    status TEXT NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('PENDING', 'COMPLETED', 'FAILED', 'REVERSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_at_account_id ON public.accounting_transactions(company_account_id);
CREATE INDEX IF NOT EXISTS idx_at_created_at ON public.accounting_transactions(created_at);
CREATE INDEX IF NOT EXISTS idx_at_type ON public.accounting_transactions(type);

-- 5. Invoices & Receipts Table
CREATE TABLE IF NOT EXISTS public.invoices (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_account_id UUID NOT NULL REFERENCES public.company_accounts(id) ON DELETE CASCADE,
    invoice_number TEXT NOT NULL UNIQUE,
    amount_cents BIGINT NOT NULL,
    items_count INTEGER NOT NULL DEFAULT 1,
    status TEXT NOT NULL DEFAULT 'PAID' CHECK (status IN ('DRAFT', 'PAID', 'PENDING', 'VOID')),
    period_start TIMESTAMPTZ NOT NULL DEFAULT now(),
    period_end TIMESTAMPTZ NOT NULL DEFAULT (now() + interval '30 days'),
    pdf_url TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_inv_account_id ON public.invoices(company_account_id);
CREATE INDEX IF NOT EXISTS idx_inv_invoice_number ON public.invoices(invoice_number);

-- 6. Trigger to automatically update updated_at on company_accounts
CREATE TRIGGER trg_company_accounts_updated_at
    BEFORE UPDATE ON public.company_accounts
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

-- 7. Improved handle_new_user() Trigger supporting 3 Roles (CUSTOMER, VERIFIER, COMPANY)
CREATE OR REPLACE FUNCTION handle_new_user()
RETURNS TRIGGER AS $$
DECLARE
    v_raw_role TEXT;
    v_role user_role;
    v_company_name TEXT;
    v_reg_id TEXT;
    v_inst_id UUID;
    v_acc_num TEXT;
BEGIN
    -- Extract role from metadata (default CUSTOMER)
    v_raw_role := UPPER(COALESCE(NEW.raw_user_meta_data->>'role', 'CUSTOMER'));
    IF v_raw_role IN ('COMPANY', 'INSTITUTION', 'CORPORATE') THEN
        v_role := 'COMPANY'::user_role;
    ELSIF v_raw_role = 'VERIFIER' THEN
        v_role := 'VERIFIER'::user_role;
    ELSIF v_raw_role = 'ADMIN' THEN
        v_role := 'ADMIN'::user_role;
    ELSE
        v_role := 'CUSTOMER'::user_role;
    END IF;

    -- 1. Create Profile
    INSERT INTO public.profiles (id, phone, display_name, block_id, role)
    VALUES (
        NEW.id,
        COALESCE(NEW.phone, NULL),
        COALESCE(
            NEW.raw_user_meta_data->>'name',
            NEW.raw_user_meta_data->>'company_name',
            SPLIT_PART(COALESCE(NEW.email, ''), '@', 1),
            'BlockID User'
        ),
        'BID-' || UPPER(SUBSTRING(NEW.id::text FROM 1 FOR 4)) || '-' || UPPER(SUBSTRING(NEW.id::text FROM 33 FOR 4)),
        v_role
    )
    ON CONFLICT (id) DO UPDATE SET role = EXCLUDED.role;

    -- 2. If COMPANY, create Institution & Company Account & Verifier Profile
    IF v_role = 'COMPANY' THEN
        v_company_name := COALESCE(NEW.raw_user_meta_data->>'company_name', SPLIT_PART(COALESCE(NEW.email, ''), '@', 1) || ' Corp');
        v_reg_id := COALESCE(NEW.raw_user_meta_data->>'registration_id', 'REG-' || UPPER(SUBSTRING(NEW.id::text FROM 1 FOR 6)));
        v_inst_id := gen_random_uuid();
        v_acc_num := 'ACC-BID-' || UPPER(SUBSTRING(NEW.id::text FROM 1 FOR 6));

        -- Create Institution
        INSERT INTO public.institutions (id, name, registration_id, status)
        VALUES (v_inst_id, v_company_name, v_reg_id, 'VERIFIED')
        ON CONFLICT (registration_id) DO NOTHING;

        -- Create Verifier Profile (Institution Admin)
        INSERT INTO public.verifier_profiles (user_id, institution_id, role, status)
        VALUES (NEW.id, v_inst_id, 'INSTITUTION_ADMIN', 'ACTIVE')
        ON CONFLICT (user_id) DO NOTHING;

        -- Create Company Account with $500 Trial Balance
        INSERT INTO public.company_accounts (
            user_id, institution_id, account_number, company_name, registration_id,
            balance_cents, credit_balance, currency, billing_plan
        )
        VALUES (
            NEW.id, v_inst_id, v_acc_num, v_company_name, v_reg_id,
            50000, 500, 'USD', 'ENTERPRISE_PAYG'
        )
        ON CONFLICT (account_number) DO NOTHING;

        -- Create initial deposit transaction record
        INSERT INTO public.accounting_transactions (
            company_account_id, user_id, type, amount_cents, credits_change,
            balance_after_cents, description, status
        )
        SELECT id, NEW.id, 'DEPOSIT', 50000, 500, 50000, 'Welcome enterprise verification grant', 'COMPLETED'
        FROM public.company_accounts WHERE user_id = NEW.id LIMIT 1;

    ELSIF v_role = 'VERIFIER' THEN
        -- Attach to default institution or specified
        INSERT INTO public.verifier_profiles (user_id, institution_id, role, status)
        VALUES (
            NEW.id,
            '11111111-1111-1111-1111-111111111111',
            'VERIFIER',
            'ACTIVE'
        )
        ON CONFLICT (user_id) DO NOTHING;
    END IF;

    RETURN NEW;
EXCEPTION
    WHEN OTHERS THEN
        RETURN NEW;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- Rebind trigger to auth.users
DROP TRIGGER IF EXISTS on_auth_user_created ON auth.users;
CREATE TRIGGER on_auth_user_created
    AFTER INSERT ON auth.users
    FOR EACH ROW EXECUTE FUNCTION handle_new_user();

-- 8. Row Level Security for Accounting Tables
ALTER TABLE public.company_accounts ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.accounting_transactions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.invoices ENABLE ROW LEVEL SECURITY;

-- 8.1 Company Accounts Policies
CREATE POLICY "Users can read own company accounts"
    ON public.company_accounts FOR SELECT TO authenticated
    USING (user_id = auth.uid());

CREATE POLICY "Users can update own company accounts"
    ON public.company_accounts FOR UPDATE TO authenticated
    USING (user_id = auth.uid())
    WITH CHECK (user_id = auth.uid());

CREATE POLICY "Service role manages company accounts"
    ON public.company_accounts FOR ALL TO service_role
    USING (true) WITH CHECK (true);

-- 8.2 Accounting Transactions Policies
CREATE POLICY "Users can read own accounting transactions"
    ON public.accounting_transactions FOR SELECT TO authenticated
    USING (
        user_id = auth.uid() OR
        company_account_id IN (SELECT id FROM public.company_accounts WHERE user_id = auth.uid())
    );

CREATE POLICY "Users can insert own transactions"
    ON public.accounting_transactions FOR INSERT TO authenticated
    WITH CHECK (
        company_account_id IN (SELECT id FROM public.company_accounts WHERE user_id = auth.uid())
    );

CREATE POLICY "Service role manages accounting transactions"
    ON public.accounting_transactions FOR ALL TO service_role
    USING (true) WITH CHECK (true);

-- 8.3 Invoices Policies
CREATE POLICY "Users can view own invoices"
    ON public.invoices FOR SELECT TO authenticated
    USING (
        company_account_id IN (SELECT id FROM public.company_accounts WHERE user_id = auth.uid())
    );

CREATE POLICY "Service role manages invoices"
    ON public.invoices FOR ALL TO service_role
    USING (true) WITH CHECK (true);

-- 9. Enable Realtime on all critical tables
-- (Allows instant live updates for requests, rejections, verifications, and accounting balance)
DO $$ BEGIN
    ALTER PUBLICATION supabase_realtime ADD TABLE public.access_requests;
EXCEPTION WHEN OTHERS THEN NULL; END $$;

DO $$ BEGIN
    ALTER PUBLICATION supabase_realtime ADD TABLE public.access_permissions;
EXCEPTION WHEN OTHERS THEN NULL; END $$;

DO $$ BEGIN
    ALTER PUBLICATION supabase_realtime ADD TABLE public.kyc_submissions;
EXCEPTION WHEN OTHERS THEN NULL; END $$;

DO $$ BEGIN
    ALTER PUBLICATION supabase_realtime ADD TABLE public.documents;
EXCEPTION WHEN OTHERS THEN NULL; END $$;

DO $$ BEGIN
    ALTER PUBLICATION supabase_realtime ADD TABLE public.company_accounts;
EXCEPTION WHEN OTHERS THEN NULL; END $$;

DO $$ BEGIN
    ALTER PUBLICATION supabase_realtime ADD TABLE public.accounting_transactions;
EXCEPTION WHEN OTHERS THEN NULL; END $$;

DO $$ BEGIN
    ALTER PUBLICATION supabase_realtime ADD TABLE public.invoices;
EXCEPTION WHEN OTHERS THEN NULL; END $$;

-- 10. Sample Accounting & Company Seed Data
INSERT INTO public.institutions (id, name, registration_id, status)
VALUES ('33333333-3333-3333-3333-333333333333', 'Nova Fintech Corporation', 'FIN-NOVA-89100', 'VERIFIED')
ON CONFLICT (registration_id) DO NOTHING;

INSERT INTO public.company_accounts (
    id, user_id, institution_id, account_number, company_name, registration_id,
    balance_cents, credit_balance, currency, billing_plan, total_spent_cents, total_verifications_count
)
VALUES (
    '44444444-4444-4444-4444-444444444444',
    'user-demo-id',
    '33333333-3333-3333-3333-333333333333',
    'ACC-BID-889124',
    'Nova Fintech Corporation',
    'FIN-NOVA-89100',
    48500, -- $485.00
    485,   -- 485 credits
    'USD',
    'ENTERPRISE_PAYG',
    1500,  -- $15.00 spent
    15
)
ON CONFLICT (account_number) DO NOTHING;

INSERT INTO public.accounting_transactions (
    id, company_account_id, type, amount_cents, credits_change,
    balance_after_cents, description, reference_id, status, created_at
)
VALUES
    (
        '55555555-5555-5555-5555-555555555551',
        '44444444-4444-4444-4444-444444444444',
        'DEPOSIT',
        50000,
        500,
        50000,
        'Enterprise Verification Credits Pack (500 Credits)',
        'PAY-STRIPE-8912',
        'COMPLETED',
        now() - interval '5 days'
    ),
    (
        '55555555-5555-5555-5555-555555555552',
        '44444444-4444-4444-4444-444444444444',
        'VERIFICATION_FEE',
        -100,
        -1,
        49900,
        'Instant KYC Verification - BID-94A2B81F (PAN Verification)',
        'REQ-88910-PAN',
        'COMPLETED',
        now() - interval '2 days'
    ),
    (
        '55555555-5555-5555-5555-555555555553',
        '44444444-4444-4444-4444-444444444444',
        'VERIFICATION_FEE',
        -100,
        -1,
        48500,
        'Instant KYC Verification - BID-77C1E204 (Aadhaar Check)',
        'REQ-88911-ADH',
        'COMPLETED',
        now() - interval '4 hours'
    )
ON CONFLICT (id) DO NOTHING;

INSERT INTO public.invoices (
    id, company_account_id, invoice_number, amount_cents, items_count, status, period_start, period_end, pdf_url
)
VALUES (
    '66666666-6666-6666-6666-666666666661',
    '44444444-4444-4444-4444-444444444444',
    'INV-2026-0042',
    50000,
    500,
    'PAID',
    now() - interval '30 days',
    now(),
    'https://blockid.network/invoices/INV-2026-0042.pdf'
)
ON CONFLICT (invoice_number) DO NOTHING;
