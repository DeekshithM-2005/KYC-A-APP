-- ============================================================
-- BlockID Phase 7 — Fix handle_new_user trigger for email signup
-- ============================================================
-- The original trigger only handled phone-based signups.
-- This update handles email signups gracefully, with error
-- recovery so signup never fails due to profile creation.
-- ============================================================

-- Drop and recreate with better error handling + email support
CREATE OR REPLACE FUNCTION handle_new_user()
RETURNS TRIGGER AS $$
BEGIN
    INSERT INTO profiles (id, phone, display_name, block_id)
    VALUES (
        NEW.id,
        COALESCE(NEW.phone, NULL),
        COALESCE(
            NEW.raw_user_meta_data->>'name',
            SPLIT_PART(COALESCE(NEW.email, ''), '@', 1),
            'BlockID User'
        ),
        'BID-' || UPPER(SUBSTRING(NEW.id::text FROM 1 FOR 4)) || '-' || UPPER(SUBSTRING(NEW.id::text FROM 33 FOR 4))
    )
    ON CONFLICT (id) DO NOTHING;
    RETURN NEW;
EXCEPTION
    WHEN OTHERS THEN
        -- Never block user signup due to profile creation failure
        RETURN NEW;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;
