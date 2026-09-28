# BLOCKID — THREAT MODEL & SECURITY RISK ANALYSIS

**Standard:** Microsoft STRIDE & OWASP Mobile Top 10  
**Scope:** Android Mobile Client, Edge Functions, Smart Contracts, IPFS, Cloud Database  
**Classification:** Major Academic Project Security Blueprint  

---

## 1. System Overview & Trust Boundaries

BlockID decentralizes identity verification by decoupling identity claims, encrypted document storage, and access authorization:

```text
[ Trust Boundary 1: Mobile Client Device ]
        │ (Android Keystore / Biometrics / UI)
        ▼
[ Trust Boundary 2: Network Transport (TLS 1.3 / Certificate Pinning) ]
        │
        ├──▶ [ Trust Boundary 3: Supabase Cloud / Edge Functions / PostgreSQL ]
        ├──▶ [ Trust Boundary 4: Pinata IPFS Decentralized Storage ]
        └──▶ [ Trust Boundary 5: Ethereum Sepolia Smart Contracts ]
```

---

## 2. STRIDE Threat Analysis

### 2.1 Spoofing (Identity Deception)
* **Threat:** Malicious actor attempts to forge another user's identity or verification state.
* **Attack Vectors:**
  - Phone OTP interception or SIM swapping.
  - Submitting a fake Ethereum transaction hash to claim KYC verification.
* **Mitigations:**
  1. Supabase GoTrue SMS OTP verification with rate limiting.
  2. Cryptographic signature check on wallet connection (EIP-712/personal_sign).
  3. Server-side transaction verification in Supabase Edge Functions (`verifyBlockchainTx`) checking `getTransactionReceipt` directly on Sepolia RPC before updating database status to `VERIFIED`.

### 2.2 Tampering (Data Manipulation)
* **Threat:** Modifying document contents or altering access control parameters.
* **Attack Vectors:**
  - Altering document bytes stored on IPFS.
  - Modifying local cached document hash.
* **Mitigations:**
  1. **SHA-256 Immutability:** Any single-bit alteration in the original document results in a completely different hash ($H_1 \ne H_2$).
  2. **Smart Contract Anchor:** The original SHA-256 hash is immutably committed to the `KYCRegistry.sol` smart contract on Ethereum Sepolia.
  3. **Content Addressability:** IPFS CIDs are derived cryptographically from ciphertext content; tampering with the data produces a non-matching CID.

### 2.3 Repudiation (Denial of Action)
* **Threat:** User or verifier denies having approved, viewed, or revoked an access request.
* **Mitigations:**
  1. On-chain event emission (`PermissionGranted`, `PermissionRevoked`, `RecordAccessed`).
  2. Append-only `AuditTrail.sol` smart contract recording `msg.sender`, `recordId`, `actionType`, and `block.timestamp`.
  3. Mirrored `audit_trail` table in PostgreSQL guarded by database triggers preventing `UPDATE` and `DELETE` operations.

### 2.4 Information Disclosure (Privacy Leakage)
* **Threat:** Unauthorized third parties, verifiers, or database administrators viewing citizen PII.
* **Mitigations:**
  1. **Zero Raw PII on Blockchain:** Only SHA-256 hash digests and IPFS CIDs are stored on Ethereum.
  2. **End-to-End Encryption:** Documents uploaded to IPFS are encrypted client-side using AES-256-GCM prior to transmission.
  3. **Scoped Permissioning:** Verifiers only receive authorized fields (e.g. Identity status: YES; Document authenticity: MATCH; Address: NOT AUTHORIZED).
  4. **PostgreSQL RLS:** All database queries are filtered by authenticated user UUID via Row-Level Security.

### 2.5 Denial of Service (Service Disruption)
* **Threat:** Exhausting RPC node quotas or spamming access requests.
* **Mitigations:**
  1. **Multi-RPC Failover:** `BlockchainConfig.kt` maintains four distinct Sepolia RPC endpoints (Alchemy, PublicNode, Sepolia.org, Tenderly) with automated failover.
  2. **Client-side Debouncing:** WorkManager backoff criteria and UI debouncing on transaction broadcasts.

### 2.6 Elevation of Privilege (Unauthorized Access)
* **Threat:** A standard `USER` role account accessing verifier or administrator dashboards.
* **Mitigations:**
  1. Role claim verification in PostgreSQL RLS (`role IN ('VERIFIER', 'ADMIN')`).
  2. Navigation graph guard checks and ViewModel-level authorization checks.
  3. Verifier identity verified against registered `institutions` table.

---

## 3. Insecure Direct Object Reference (IDOR) Assessment

| IDOR Vector | Target Parameter | Protection Mechanism | Test Result |
|:---|:---|:---|:---:|
| User A requests User B's KYC Submission | `submission_id` | RLS: `auth.uid() = user_id` | **BLOCKED (403)** |
| Verifier A accesses non-approved user's doc | `record_id` | Contract `hasAccess()` + RLS verification | **BLOCKED (403)** |
| User A approves request intended for User B | `request_id` | RLS check on `target_user_id` | **BLOCKED (403)** |
| Modifying Audit Trail records | `id` | PostgreSQL rule: `NO UPDATE/DELETE` allowed | **BLOCKED (403)** |

---

## 4. Mobile Client Security Implementation

1. **Android Hardware Keystore:**  
   Key generation uses `KeyGenParameterSpec` with `PURPOSE_ENCRYPT | PURPOSE_DECRYPT`, `BLOCK_MODE_GCM`, and `ENCRYPTION_PADDING_NONE`.
2. **Cleartext Traffic Blocking:**  
   `network_security_config.xml` strictly enforces TLS 1.3 for all outgoing network connections.
3. **ProGuard / R8 Obfuscation:**  
   Release APK is minified and obfuscated, stripping debug logs, symbols, and internal method names.
4. **Zero Keystore Backup:**  
   `android:allowBackup="false"` in `AndroidManifest.xml` prevents ADB extraction of application sandbox data.
