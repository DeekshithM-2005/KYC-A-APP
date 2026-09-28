# BLOCKID — DATABASE ARCHITECTURE & SCHEMA SPECIFICATION

**System:** BlockID Decentralized Identity & KYC Management System  
**Primary Persistence:** Supabase PostgreSQL 15  
**Local Persistence:** Android Jetpack DataStore (Preferences)  
**Smart Contract Storage:** Ethereum Sepolia (EVM State Triess)  
**Off-Chain File Storage:** IPFS (InterPlanetary File System via Pinata)  

---

## 1. Architectural Overview

BlockID follows a strict privacy-preserving data isolation model. Personally Identifiable Information (PII) is **never** written to public ledgers. The persistence tier is separated into three distinct boundaries:

```text
┌─────────────────────────────────────────────────────────────┐
│                       ANDROID CLIENT                        │
│   • Jetpack DataStore: Theme, Onboarding, Biometric Flag    │
│   • Android Keystore: AES-256-GCM Master Encryption Key     │
└──────────────┬───────────────────────────────┬──────────────┘
               │                               │
               ▼                               ▼
┌──────────────────────────────┐ ┌──────────────────────────────┐
│     SUPABASE POSTGRESQL      │ │       ETHEREUM SEPOLIA       │
│   • User Profiles & Roles    │ │   • KYC Registry Contract    │
│   • KYC Submission Metadata  │ │   • Access Control Contract  │
│   • Access Requests/Grants   │ │   • Immutable Audit Trail    │
│   • Audit Trail Logs         │ │   (Only SHA-256 & CIDs)      │
│   (Row-Level Security Active)│ └──────────────┬───────────────┘
└──────────────┬───────────────┘                │
               │                                │
               ▼                                ▼
┌─────────────────────────────────────────────────────────────┐
│                    PINATA IPFS CLUSTER                      │
│   • AES-256-GCM Encrypted Document Payloads (Ciphertext)    │
│   • Content Addressing via Cryptographic CIDv1              │
└─────────────────────────────────────────────────────────────┘
```

---

## 2. Supabase PostgreSQL Relational Schema

Database migrations reside in `supabase/migrations/` and enforce relational integrity, automated timestamps, foreign keys, and strict Row-Level Security (RLS).

### 2.1 Table: `profiles`
Stores user profile information linked directly to Supabase Auth (`auth.users.id`).

```sql
CREATE TABLE public.profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    blockid_id TEXT UNIQUE NOT NULL,            -- e.g. "BID-94A2B81F"
    full_name TEXT NOT NULL,
    phone_number TEXT UNIQUE NOT NULL,
    wallet_address TEXT,                        -- Connected Sepolia address (0x...)
    role TEXT NOT NULL DEFAULT 'USER' CHECK (role IN ('USER', 'VERIFIER', 'ADMIN')),
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);
```

### 2.2 Table: `institutions`
Registers trusted corporate and government verification bodies.

```sql
CREATE TABLE public.institutions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name TEXT NOT NULL,
    registration_number TEXT UNIQUE NOT NULL,
    category TEXT NOT NULL CHECK (category IN ('BANKING', 'GOVERNMENT', 'FINTECH', 'HEALTHCARE')),
    verified_status BOOLEAN DEFAULT true,
    created_at TIMESTAMPTZ DEFAULT NOW()
);
```

### 2.3 Table: `verifiers`
Links authorized verifier agents to their parent institutions.

```sql
CREATE TABLE public.verifiers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    institution_id UUID NOT NULL REFERENCES public.institutions(id) ON DELETE RESTRICT,
    department TEXT NOT NULL,
    active BOOLEAN DEFAULT true,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    UNIQUE(user_id, institution_id)
);
```

### 2.4 Table: `kyc_submissions`
Contains submitted KYC lifecycle metadata, verification stages, and encryption parameters.

```sql
CREATE TABLE public.kyc_submissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    document_type TEXT NOT NULL,                -- 'PASSPORT', 'DRIVING_LICENSE', 'NATIONAL_ID'
    document_hash TEXT NOT NULL,                -- 32-byte hex-encoded SHA-256 of plaintext
    ipfs_cid TEXT NOT NULL,                     -- IPFS content identifier of ciphertext
    encryption_algorithm TEXT NOT NULL DEFAULT 'AES-256-GCM',
    status TEXT NOT NULL DEFAULT 'PENDING_REVIEW' CHECK (
        status IN ('DRAFT', 'PROCESSING', 'PENDING_REVIEW', 'UNDER_REVIEW', 'VERIFIED', 'REJECTED', 'EXPIRED', 'REVOKED')
    ),
    rejection_reason TEXT,
    verified_at TIMESTAMPTZ,
    expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ DEFAULT NOW(),
    updated_at TIMESTAMPTZ DEFAULT NOW()
);
```

### 2.5 Table: `blockchain_records`
Correlates off-chain KYC submissions with on-chain Ethereum smart contract transactions.

```sql
CREATE TABLE public.blockchain_records (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    record_id TEXT UNIQUE NOT NULL,             -- Unique record identifier (e.g. "rec-172745...")
    kyc_submission_id UUID NOT NULL REFERENCES public.kyc_submissions(id) ON DELETE CASCADE,
    contract_address TEXT NOT NULL,             -- Deployed KYCRegistry address
    tx_hash TEXT NOT NULL,                      -- Ethereum Sepolia transaction hash
    block_number BIGINT,                        -- Block confirmation number
    document_hash TEXT NOT NULL,
    ipfs_cid TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'SUBMITTED' CHECK (status IN ('SUBMITTED', 'CONFIRMED', 'VERIFIED', 'FAILED')),
    created_at TIMESTAMPTZ DEFAULT NOW()
);
```

### 2.6 Table: `access_requests`
Tracks verification requests initiated by institutions/verifiers.

```sql
CREATE TABLE public.access_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    requester_id UUID NOT NULL REFERENCES public.verifiers(id) ON DELETE RESTRICT,
    institution_id UUID NOT NULL REFERENCES public.institutions(id) ON DELETE RESTRICT,
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    scope_identity BOOLEAN NOT NULL DEFAULT true,
    scope_kyc_status BOOLEAN NOT NULL DEFAULT true,
    scope_document_authenticity BOOLEAN NOT NULL DEFAULT true,
    scope_address BOOLEAN NOT NULL DEFAULT false,
    scope_raw_document BOOLEAN NOT NULL DEFAULT false,
    purpose TEXT NOT NULL,
    message TEXT,
    requested_at TIMESTAMPTZ DEFAULT NOW(),
    expires_at TIMESTAMPTZ NOT NULL,
    status TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'DENIED', 'EXPIRED', 'REVOKED'))
);
```

### 2.7 Table: `access_permissions`
Active authorizations granted by users upon explicit consent.

```sql
CREATE TABLE public.access_permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    access_request_id UUID UNIQUE NOT NULL REFERENCES public.access_requests(id) ON DELETE CASCADE,
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    institution_id UUID NOT NULL REFERENCES public.institutions(id) ON DELETE RESTRICT,
    requester_id UUID NOT NULL REFERENCES public.verifiers(id) ON DELETE RESTRICT,
    record_id TEXT NOT NULL,
    scope_identity BOOLEAN NOT NULL,
    scope_kyc_status BOOLEAN NOT NULL,
    scope_document_authenticity BOOLEAN NOT NULL,
    scope_address BOOLEAN NOT NULL,
    scope_raw_document BOOLEAN NOT NULL,
    granted_at TIMESTAMPTZ DEFAULT NOW(),
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    revocation_reason TEXT,
    blockchain_tx_hash TEXT,
    status TEXT NOT NULL DEFAULT 'GRANTED' CHECK (status IN ('GRANTED', 'REVOKED', 'EXPIRED'))
);
```

### 2.8 Table: `audit_trail`
Immutable audit log mirroring on-chain events and data access occurrences.

```sql
CREATE TABLE public.audit_trail (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    event_type TEXT NOT NULL,                   -- 'KYC_SUBMITTED', 'ACCESS_REQUESTED', 'PERMISSION_GRANTED', 'DOCUMENT_ACCESSED', 'PERMISSION_REVOKED'
    actor_id UUID NOT NULL REFERENCES public.profiles(id),
    actor_role TEXT NOT NULL,
    target_user_id UUID REFERENCES public.profiles(id),
    institution_id UUID REFERENCES public.institutions(id),
    record_id TEXT,
    tx_hash TEXT,
    metadata JSONB DEFAULT '{}'::jsonb,
    timestamp TIMESTAMPTZ DEFAULT NOW()
);
```

---

## 3. Row-Level Security (RLS) Policy Architecture

All PostgreSQL tables enforce Row-Level Security (`ALTER TABLE <table> ENABLE ROW LEVEL SECURITY;`). No client query can read or modify data outside its authenticated JWT claims.

### 3.1 Policy Matrix

| Table | Operation | Beneficiary | RLS Policy Rule |
|:---|:---:|:---:|:---|
| `profiles` | SELECT | Self | `auth.uid() = id` |
| `profiles` | SELECT | Verifiers | Only non-sensitive identity metadata for pending/approved requests |
| `profiles` | UPDATE | Self | `auth.uid() = id` |
| `kyc_submissions` | SELECT | Citizen | `auth.uid() = user_id` |
| `kyc_submissions` | SELECT | Admin | `EXISTS (SELECT 1 FROM profiles WHERE id = auth.uid() AND role = 'ADMIN')` |
| `access_requests` | SELECT | Citizen | `auth.uid() = user_id` |
| `access_requests` | SELECT | Verifier | `requester_id IN (SELECT id FROM verifiers WHERE user_id = auth.uid())` |
| `access_permissions`| SELECT | Citizen | `auth.uid() = user_id` |
| `access_permissions`| SELECT | Verifier | `institution_id IN (SELECT institution_id FROM verifiers WHERE user_id = auth.uid())` |
| `audit_trail` | INSERT | All | Controlled via Supabase Edge Function service role triggers |
| `audit_trail` | SELECT | Citizen | `target_user_id = auth.uid() OR actor_id = auth.uid()` |

---

## 4. Local Persistence Tier (Android Client)

### 4.1 Jetpack DataStore (`UserPreferencesRepository.kt`)
The client uses DataStore Preferences stored under `blockid_preferences.preferences_pb`:
- `theme_mode`: `SYSTEM`, `LIGHT`, `DARK`
- `is_onboarding_completed`: `Boolean`
- `is_biometric_enabled`: `Boolean`
- `last_active_timestamp`: `Long` (for inactivity timeouts)

### 4.2 Security Boundaries for Local Storage
1. **No Raw Documents on Disk:** Document files selected via the Android Storage Access Framework (SAF) are read directly into memory, encrypted with hardware Keystore AES-256-GCM, hashed with SHA-256, and immediately purged from memory.
2. **No Keystore Export:** Encryption keys are generated with `PURPOSE_ENCRYPT | PURPOSE_DECRYPT` inside Android hardware-backed Keystore (`AndroidKeyStore`) and never leave the device TEE / StrongBox.
3. **Session Credentials:** Stored securely in memory through `SessionManager.kt` and cleared immediately upon logout.
