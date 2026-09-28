-- ============================================================================
-- BlockID Phase 4: Blockchain Integration Schema Migration
-- Tables: blockchain_transactions, blockchain_records
-- ============================================================================

-- 1. Blockchain Transactions Table
CREATE TABLE IF NOT EXISTS public.blockchain_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    record_id TEXT NOT NULL,
    network TEXT NOT NULL DEFAULT 'sepolia',
    contract_address TEXT NOT NULL,
    transaction_hash TEXT NOT NULL,
    block_number BIGINT,
    status TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN (
        'PREPARING',
        'AWAITING_WALLET',
        'SUBMITTED',
        'PENDING',
        'CONFIRMED',
        'FAILED',
        'USER_REJECTED'
    )),
    gas_used NUMERIC,
    error_message TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    submitted_at TIMESTAMPTZ,
    confirmed_at TIMESTAMPTZ
);

-- Indexes for performance and lookup
CREATE INDEX IF NOT EXISTS idx_bt_user_id ON public.blockchain_transactions(user_id);
CREATE INDEX IF NOT EXISTS idx_bt_tx_hash ON public.blockchain_transactions(transaction_hash);
CREATE INDEX IF NOT EXISTS idx_bt_record_id ON public.blockchain_transactions(record_id);
CREATE INDEX IF NOT EXISTS idx_bt_status ON public.blockchain_transactions(status);

-- 2. Blockchain Records Table
CREATE TABLE IF NOT EXISTS public.blockchain_records (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    kyc_submission_id UUID REFERENCES public.kyc_submissions(id) ON DELETE CASCADE,
    contract_address TEXT NOT NULL,
    record_id TEXT NOT NULL,
    document_hash TEXT NOT NULL,
    ipfs_cid TEXT NOT NULL,
    transaction_id UUID REFERENCES public.blockchain_transactions(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_record_id UNIQUE (record_id)
);

CREATE INDEX IF NOT EXISTS idx_br_user_id ON public.blockchain_records(user_id);
CREATE INDEX IF NOT EXISTS idx_br_submission_id ON public.blockchain_records(kyc_submission_id);
CREATE INDEX IF NOT EXISTS idx_br_record_id ON public.blockchain_records(record_id);
CREATE INDEX IF NOT EXISTS idx_br_doc_hash ON public.blockchain_records(document_hash);

-- 3. Row Level Security (RLS) Policies
ALTER TABLE public.blockchain_transactions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.blockchain_records ENABLE ROW LEVEL SECURITY;

-- Users can only read their own transactions
CREATE POLICY "Users can read own blockchain transactions"
    ON public.blockchain_transactions
    FOR SELECT
    TO authenticated
    USING (auth.uid() = user_id);

-- Users can submit their own transaction records in initial states
CREATE POLICY "Users can insert own blockchain transactions"
    ON public.blockchain_transactions
    FOR INSERT
    TO authenticated
    WITH CHECK (
        auth.uid() = user_id AND
        status IN ('PREPARING', 'AWAITING_WALLET', 'SUBMITTED', 'PENDING')
    );

-- Users can only update their own transaction to USER_REJECTED or FAILED
-- Status CONFIRMED is restricted to service_role (Edge Functions)
CREATE POLICY "Users can update own non-terminal transactions"
    ON public.blockchain_transactions
    FOR UPDATE
    TO authenticated
    USING (auth.uid() = user_id)
    WITH CHECK (
        auth.uid() = user_id AND
        status IN ('USER_REJECTED', 'FAILED', 'SUBMITTED', 'PENDING')
    );

-- Service role full access on blockchain_transactions
CREATE POLICY "Service role manages blockchain transactions"
    ON public.blockchain_transactions
    FOR ALL
    TO service_role
    USING (true)
    WITH CHECK (true);

-- Users can only read their own blockchain records
CREATE POLICY "Users can read own blockchain records"
    ON public.blockchain_records
    FOR SELECT
    TO authenticated
    USING (auth.uid() = user_id);

-- Service role manages blockchain records
CREATE POLICY "Service role manages blockchain records"
    ON public.blockchain_records
    FOR ALL
    TO service_role
    USING (true)
    WITH CHECK (true);
