# BlockID KYC API & Edge Function Specification

## 1. Overview

The BlockID KYC subsystem interacts with Supabase via two complementary layers:
1. **Supabase Edge Functions** (TypeScript/Deno) for secure actions requiring secret API tokens (e.g. Pinata IPFS keys) and elevated database privileges.
2. **Supabase PostgREST API** for direct, authenticated CRUD operations protected by Row Level Security (RLS).

---

## 2. Supabase Edge Functions

### 2.1 Submit KYC Document (`/submit-kyc`)

Submits an encrypted document, pins the ciphertext to IPFS via Pinata, registers document metadata in PostgreSQL, and updates submission status.

- **Method**: `POST`
- **URL**: `https://<PROJECT-REF>.supabase.co/functions/v1/submit-kyc`
- **Headers**:
  ```http
  Authorization: Bearer <SUPABASE_USER_JWT>
  Content-Type: application/json
  ```

#### Request Payload:
```json
{
  "submission_id": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "document_type": "PAN",
  "file_name": "pan_card.pdf",
  "mime_type": "application/pdf",
  "file_size": 1048576,
  "sha256_hash": "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
  "encrypted_payload": {
    "version": "v1",
    "algorithm": "AES-256-GCM",
    "ivBase64": "G5oV9c1eF8k...",
    "ciphertextBase64": "K83fL0pM2w...",
    "wrappedKeyBase64": "P2qR4sT6u...",
    "originalSize": 1048576
  }
}
```

#### Success Response (`200 OK`):
```json
{
  "success": true,
  "document_id": "a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
  "ipfs_cid": "QmXoypizjW3WknFiJnKLwHCnL72vedxjQkDDP1mXWo6uco",
  "sha256_hash": "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
  "status": "PROCESSING"
}
```

---

### 2.2 Direct IPFS Upload (`/upload-to-ipfs`)

Uploads pre-encrypted bytes directly to Pinata without storing database metadata.

- **Method**: `POST`
- **URL**: `https://<PROJECT-REF>.supabase.co/functions/v1/upload-to-ipfs`
- **Headers**:
  ```http
  Authorization: Bearer <SUPABASE_USER_JWT>
  Content-Type: application/json
  ```

#### Success Response (`200 OK`):
```json
{
  "success": true,
  "ipfs_cid": "QmXoypizjW3WknFiJnKLwHCnL72vedxjQkDDP1mXWo6uco",
  "pin_size": 1052400,
  "timestamp": "2026-09-20T10:00:00Z"
}
```

---

### 2.3 Retrieve Document (`/retrieve-document`)

Fetches ciphertext and wrapped key for authorized verifiers or the document owner.

- **Method**: `GET`
- **URL**: `https://<PROJECT-REF>.supabase.co/functions/v1/retrieve-document?document_id=<UUID>`
- **Headers**:
  ```http
  Authorization: Bearer <SUPABASE_USER_JWT>
  ```

#### Success Response (`200 OK`):
```json
{
  "document_id": "a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
  "ipfs_cid": "QmXoypizjW3WknFiJnKLwHCnL72vedxjQkDDP1mXWo6uco",
  "encrypted_bytes_base64": "K83fL0pM2w...",
  "wrapped_key_base64": "P2qR4sT6u..."
}
```

---

### 2.4 Verify Blockchain Transaction (`/verify-blockchain-tx`)

Server-side verification of Ethereum Sepolia transaction receipts via Alchemy RPC. Updates transaction and submission state with elevated service role privileges.

- **Method**: `POST`
- **URL**: `https://<PROJECT-REF>.supabase.co/functions/v1/verify-blockchain-tx`
- **Headers**:
  ```http
  Authorization: Bearer <SUPABASE_USER_JWT>
  Content-Type: application/json
  ```

#### Request Payload:
```json
{
  "transaction_hash": "0x8f3c4e92a1b5d6e7f8a9b0c1d2e3f4a5b6c7d8e9f0a1b2c3d4e5f6a7b8c9d0e1",
  "record_id": "rec-12345",
  "submission_id": "3fa85f64-5717-4562-b3fc-2c963f66afa6",
  "network": "sepolia"
}
```

#### Success Response (`200 OK`):
```json
{
  "success": true,
  "confirmed": true,
  "status": "CONFIRMED",
  "block_number": 5892140,
  "gas_used": 124500,
  "transaction_hash": "0x8f3c4e92a1b5d6e7f8a9b0c1d2e3f4a5b6c7d8e9f0a1b2c3d4e5f6a7b8c9d0e1"
}
```

---

### 2.4 Create Access Request (`/create-access-request`)

Enables verified institutions to submit a scoped, time-bound KYC access request to a citizen.

- **Method**: `POST`
- **URL**: `https://<PROJECT-REF>.supabase.co/functions/v1/create-access-request`
- **Headers**:
  ```http
  Authorization: Bearer <SUPABASE_VERIFIER_JWT>
  Content-Type: application/json
  ```

#### Request Payload:
```json
{
  "target_identifier": "BID-94A2B81F",
  "scope": {
    "identity": true,
    "kyc_status": true,
    "document_authenticity": true,
    "address": false,
    "raw_document": false
  },
  "purpose": "Account Opening",
  "duration_seconds": 604800,
  "message": "Verification for premium banking account."
}
```

#### Success Response (`200 OK`):
```json
{
  "success": true,
  "request_id": "req-9821-ab12-cd34",
  "status": "PENDING",
  "expires_at": "2026-09-27T16:00:00Z"
}
```

---

### 2.5 Approve Access Request (`/approve-access-request`)

Allows the citizen to grant scoped permissions following hardware biometric re-authentication.

- **Method**: `POST`
- **URL**: `https://<PROJECT-REF>.supabase.co/functions/v1/approve-access-request`
- **Headers**:
  ```http
  Authorization: Bearer <SUPABASE_USER_JWT>
  Content-Type: application/json
  ```

#### Request Payload:
```json
{
  "request_id": "req-9821-ab12-cd34",
  "blockchain_tx_hash": "0x8f3c4e92a1b5d6e7f8a9b0c1d2e3f4a5b6c7d8e9f0a1b2c3d4e5f6a7b8c9d0e1",
  "blockchain_record_id": "rec-pan-001"
}
```

#### Success Response (`200 OK`):
```json
{
  "success": true,
  "permission_id": "perm-7712-ef56-gh78",
  "status": "GRANTED",
  "expires_at": "2026-09-27T16:00:00Z"
}
```

---

### 2.6 Deny Access Request (`/deny-access-request`)

Marks a pending request as denied.

- **Method**: `POST`
- **URL**: `https://<PROJECT-REF>.supabase.co/functions/v1/deny-access-request`

#### Request Payload:
```json
{
  "request_id": "req-9821-ab12-cd34",
  "reason": "User denied access request."
}
```

---

### 2.7 Revoke Access Permission (`/revoke-access`)

Allows the citizen to immediately revoke active access permissions.

- **Method**: `POST`
- **URL**: `https://<PROJECT-REF>.supabase.co/functions/v1/revoke-access`

#### Request Payload:
```json
{
  "permission_id": "perm-7712-ef56-gh78",
  "reason": "Revoked by user in app settings."
}
```

---

### 2.8 Controlled Document Access (`/secure-document-access`)

Validates verifier authorization, enforces time-bound scope, logs `DOCUMENT_ACCESSED` audit trail, and delivers scoped payload with **zero raw key exposure**.

- **Method**: `POST`
- **URL**: `https://<PROJECT-REF>.supabase.co/functions/v1/secure-document-access`

#### Request Payload:
```json
{
  "permission_id": "perm-7712-ef56-gh78"
}
```

#### Success Response (`200 OK`):
```json
{
  "success": true,
  "identity": {
    "name": "Alex Mercer",
    "dob": "1992-05-14",
    "tier": "TIER_2"
  },
  "kyc_status": {
    "verified": true,
    "status": "VERIFIED",
    "verified_at": "2026-09-15T10:00:00Z"
  },
  "document_authenticity": {
    "sha256_hash": "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
    "blockchain_record_id": "rec-pan-001",
    "blockchain_tx_hash": "0x8f3c4e..."
  },
  "address": null,
  "rendered_document_base64": null
}
```

---

## 3. PostgREST REST Endpoints

All endpoints use `https://<PROJECT-REF>.supabase.co/rest/v1/` and require:
- `apikey: <SUPABASE_ANON_KEY>`
- `Authorization: Bearer <SUPABASE_USER_JWT>`

| Table | Endpoint | Permitted Actions |
|---|---|---|
| `kyc_submissions` | `/kyc_submissions` | `GET` (own submissions), `POST` (create draft) |
| `documents` | `/documents` | `GET` (own documents), `PATCH` (soft delete/revoke) |
| `document_versions`| `/document_versions`| `GET` (own version history) |
| `audit_events` | `/audit_events` | `GET` (own audit logs), `POST` (append log) |
| `blockchain_transactions` | `/blockchain_transactions` | `GET` (own transactions), `POST` (record pending), `PATCH` (reject/fail) |
| `blockchain_records` | `/blockchain_records` | `GET` (own on-chain anchors), `POST` (with service role) |
| `institutions` | `/institutions` | `GET` (verified institutions list) |
| `verifier_profiles` | `/verifier_profiles` | `GET` (own profile if verifier role) |
| `access_requests` | `/access_requests` | `GET` (own incoming or created requests), `POST` (create request) |
| `access_permissions` | `/access_permissions` | `GET` (active/historical grants for own user or verifier) |
| `temporary_qr_tokens`| `/temporary_qr_tokens`| `POST` (generate 5-minute token), `GET` (lookup by verifier) |

---

## 4. Ethereum Sepolia JSON-RPC Interface

BlockID communicates with Alchemy Sepolia endpoints (`eth-sepolia.g.alchemy.com/v2/...`):

| Method | Parameters | Description |
|---|---|---|
| `eth_blockNumber` | `[]` | Retrieves latest mined Sepolia block height |
| `eth_getBalance` | `[address, "latest"]` | Queries user account testnet balance in wei |
| `eth_getTransactionReceipt` | `[txHash]` | Returns block inclusion status (`0x1` = success) |
| `eth_call` | `[callObject, "latest"]` | Executes read-only contract methods (`verifyDocumentHash`, `recordExists`, `hasAccess`) |

