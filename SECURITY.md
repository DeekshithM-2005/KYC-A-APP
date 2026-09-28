# BlockID Security Architecture & Cryptographic Specification

## 1. Executive Summary

BlockID implements a **zero-knowledge, client-side encrypted** architecture for KYC and identity document processing. Documents submitted by users are never transmitted in plaintext across the network and are never stored unencrypted on centralized servers.

---

## 2. Threat Model

| Threat Scenario | Mitigation Strategy | Cryptographic Guarantee |
|---|---|---|
| **Compromised Supabase Database** | The database stores only ciphertext metadata, hashes, and IPFS CIDs. No document content or plaintext keys exist in the database. | Attackers gain zero access to PII or raw documents. |
| **Malicious or Compromised IPFS Node** | Only AES-256-GCM ciphertext is pinned to IPFS. Raw bytes are inaccessible without the wrapped DEK and the device's hardware Keystore. | Public IPFS network cannot decrypt stored data. |
| **Man-in-the-Middle (MitM) Network Interception** | TLS 1.3 encryption in transit + payload is already encrypted on-device before transmission. | Intercepted data is high-entropy AES ciphertext. |
| **Document Tampering in Storage** | AES-256-GCM includes a 128-bit authentication tag (`AEADBadTagException` on 1-bit alteration). SHA-256 hash verified against ledger. | Tampering is mathematically detectable before decryption. |
| **Unauthorized User Access to Other Documents** | Supabase Row Level Security (RLS) policies enforce `auth.uid() = user_id`. | Multi-tenant isolation at the database engine level. |

---

## 3. Cryptographic Pipeline Specification

The KYC pipeline executes sequentially in strict order:

```
[Raw User Document (PDF/JPEG/PNG)]
               │
               ▼
   [1. Validation & Bounds Check]
   - Max size: 10 MB
   - Non-empty & readable
               │
               ▼
   [2. Canonical SHA-256 Hash]
   - Computed on ORIGINAL PLAINTEXT bytes
   - Produces 256-bit deterministic fingerprint
               │
               ▼
   [3. AES-256-GCM Key Generation]
   - SecureRandom generates fresh 256-bit Document Encryption Key (DEK)
   - SecureRandom generates unique 12-byte (96-bit) IV nonce
               │
               ▼
   [4. AES-256-GCM Authenticated Encryption]
   - Ciphertext + 128-bit authentication tag
   - Memory zeroization of raw DEK
               │
               ▼
   [5. Hardware Keystore Key Wrapping]
   - DEK wrapped with Android Keystore TEE/StrongBox master key
   - Wrapped DEK bundled with payload
               │
               ▼
   [6. Edge Function & IPFS Pinning]
   - Ciphertext dispatched to Pinata via Supabase Edge Function
   - Content Identifier (CID) returned
               │
               ▼
               │
               ▼
   [7. Supabase Metadata Ledger Registration]
   - CID, SHA-256 hash, and wrapped DEK recorded with RLS
               │
               ▼
   [8. Ethereum Sepolia KYCRegistry Anchoring (Phase 4)]
   - Cryptographic proof anchored to KYCRegistry.sol (Chain ID 11155111)
   - Immutable block height & timestamp confirmation via Alchemy RPC
   - No PII, private keys, or raw documents transmitted on-chain
   - Controlled institutional access via KYCAccessControl.sol
   - Append-only security audit log via AuditTrail.sol
```

---

## 4. Key Management Architecture

### Document Encryption Key (DEK)
- **Algorithm**: AES-256
- **Scope**: Ephemeral, strictly unique per document
- **Lifecycle**: Generated in memory -> used for GCM encryption -> wrapped with Master Key -> raw byte array zeroed out (`fill(0)`).

### Master Key (KEK)
- **Storage**: Android Keystore Provider (`AndroidKeyStore`)
- **Backing**: Hardware Security Module (TEE / StrongBox where available)
- **Alias**: `BlockID_Document_Master_Key`
- **Specification**:
  - `KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT`
  - `KeyProperties.BLOCK_MODE_GCM`
  - `KeyProperties.ENCRYPTION_PADDING_NONE`
  - Key size: 256 bits

---

## 5. Row Level Security (RLS) Policy Audit

The Supabase PostgreSQL database enforces strict access isolation:

```sql
-- kyc_submissions policy
CREATE POLICY "Users can only read own submissions"
ON public.kyc_submissions FOR SELECT
USING (auth.uid() = user_id);

-- documents policy
CREATE POLICY "Users can only read own documents"
ON public.documents FOR SELECT
USING (auth.uid() = user_id);

-- immutability policy
CREATE POLICY "Users cannot tamper with verification status"
ON public.kyc_submissions FOR UPDATE
USING (auth.uid() = user_id)
WITH CHECK (
    -- Only service_role can alter status from DRAFT/PROCESSING
    auth.role() = 'service_role' OR status = 'DRAFT'
);
```

---

## 6. Audit Logging & Compliance

- Audit events are emitted at each pipeline phase (`DOCUMENT_SELECTED`, `DOCUMENT_ENCRYPTED`, `IPFS_UPLOAD_COMPLETED`, `KYC_SUBMITTED`, `ACCESS_REQUESTED`, `ACCESS_GRANTED`, `ACCESS_REVOKED`, `DOCUMENT_ACCESSED`).
- Audit logs contain **only operational identifiers and non-PII metadata** (e.g. document type, timestamp, masked CID prefix, institution name).
- Raw personal data, names, ID numbers, and encryption keys are strictly excluded from audit records.

---

## 7. Institutional Verifier & Access Control Security

### 7.1 Zero Raw Key Exposure
Verifiers are never provided AES master keys, document encryption keys (DEKs), or raw storage credentials. All viewing operations are mediated by the `secure-document-access` Edge Function which verifies:
1. Valid, active JWT from an authenticated verifier account.
2. Verified institutional registration status in `institutions`.
3. Existence of an active, unexpired, non-revoked permission record in `access_permissions`.
4. Strict scope enforcement: only attributes explicitly granted by the citizen are returned.

### 7.2 Hardware Biometric Re-Authentication
Granting or revoking access requires native Android `BiometricPrompt` authentication directly invoking hardware TEE/StrongBox biometric sensors (`BIOMETRIC_STRONG` or `DEVICE_CREDENTIAL`). Silent or automated background approval is architecturally impossible.

### 7.3 Screen Capture & Exfiltration Protection
The `VerifierDocumentViewerScreen` dynamically applies `FLAG_SECURE` (`WindowManager.LayoutParams.FLAG_SECURE`) to the window context:
- Screenshots and video screen recordings are blocked by the Android OS compositor.
- The app preview in the Android "Recent Apps" switcher is blanked out to prevent visual leakage.
- Disables external projection and screen mirroring without authorized secure display flags.

### 7.4 Instant Revocation & Cryptographic Boundary
Citizens can revoke any active access grant with immediate effect. Revocation instantly flags the database permission as `REVOKED`, anchors the revocation on Ethereum Sepolia via `KYCAccessControl.sol`, and emits an immutable `ACCESS_REVOKED` audit event. Subsequent requests from the verifier are immediately denied with HTTP 403.
