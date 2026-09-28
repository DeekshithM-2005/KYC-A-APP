# BlockID System Architecture & Technical Specification

## 1. Executive Summary
**BlockID** is a sovereign, decentralized identity (DID) and KYC permission management platform designed for privacy-preserving credential issuance, verification, and auditability. It bridges mobile hardware-backed security (**Android Keystore / Biometrics**), decentralized storage (**IPFS via Pinata**), immutable smart contracts on Ethereum (**Sepolia Testnet**), and real-time backend synchronization (**Supabase PostgREST & Edge Functions**).

Citizens maintain absolute sovereignty over their data: no centralized party holds unencrypted personal identifiable information (PII), and verifiers can never view, download, or decrypt credentials without explicit, time-bound, user-approved cryptographic authorization.

---

## 2. High-Level System Architecture

```
                                  ┌────────────────────────────────────────────────┐
                                  │             Android Client Application         │
                                  │                (Kotlin / Compose)              │
                                  │  - BiometricPrompt & Android Keystore          │
                                  │  - Canonical Plaintext SHA-256 Hashing         │
                                  │  - AES-256-GCM Hardware Envelope Encryption    │
                                  │  - Role-Adaptive UI (Citizen vs Verifier)      │
                                  └──────────┬───────────────────────┬─────────────┘
                                             │                       │
                       JSON-RPC (Alchemy)    │                       │  HTTPS / REST / WSS
                                             ▼                       ▼
            ┌────────────────────────────────────────┐     ┌───────────────────────────────────┐
            │       Ethereum Sepolia Testnet         │     │         Supabase Cloud            │
            │          (Chain ID: 11155111)          │     │                                   │
            ├────────────────────────────────────────┤     ├───────────────────────────────────┤
            │ 1. KYCRegistry.sol                     │     │ - PostgreSQL + Row-Level Security │
            │    Identity proofs & status            │     │   (profiles, institutions,        │
            │                                        │     │    access_requests, permissions)  │
            │ 2. KYCAccessControl.sol                │     │                                   │
            │    On-chain verifier permissions       │     │ - Deno Edge Functions:            │
            │                                        │     │   * create-access-request         │
            │ 3. AuditTrail.sol                      │     │   * approve-access-request        │
            │    Append-only security event ledger   │     │   * deny-access-request           │
            └────────────────────────────────────────┘     │   * revoke-access                 │
                                                           │   * secure-document-access        │
                                                           │   * verify-blockchain-tx          │
                                                           └─────────────────┬─────────────────┘
                                                                             │
                                                                             ▼
                                                           ┌───────────────────────────────────┐
                                                           │           Pinata IPFS             │
                                                           │  (Encrypted Ciphertext Blobs)     │
                                                           └───────────────────────────────────┘
```

---

## 3. Dual-Actor Security Model

BlockID defines two distinct operational roles within a unified codebase:

### 3.1 Citizen / User
- **Sovereignty**: Complete ownership of identity credentials.
- **Biometric Enforcement**: Approvals and revocations require hardware `BiometricPrompt` re-authentication.
- **Granular Approvals**: Can selectively approve or deny scopes (`identity`, `kycStatus`, `documentAuthenticity`, `address`, `rawDocument`).
- **Instant Revocation**: Unilateral termination of active verifier access with zero delay.
- **Complete Transparency**: Full audit timeline displays all verification and `DOCUMENT_ACCESSED` events.

### 3.2 Verifier / Financial Institution
- **Zero Raw Custody**: Never stores citizen documents locally.
- **Formal Access Requests**: Must declare target citizen, business purpose, granular scopes, and time-bound duration.
- **Zero Key Exposure**: Verifiers receive rendered document representations or scoped metadata through server-controlled decryption streams. AES master keys and envelope keys are never returned.
- **Screen Capture Protection**: All document inspection interfaces enforce Android `WindowManager.LayoutParams.FLAG_SECURE`.

---

## 4. Cryptographic Pipeline Specification

The core document lifecycle enforces cryptographic integrity across five stages:

```
[Raw Document (PDF/JPEG/PNG)]
             │
             ▼
[1. Plaintext Canonical SHA-256 Fingerprint]
- Computed on original bytes prior to any transformation
- Forms the canonical hash anchored to Ethereum KYCRegistry.sol
             │
             ▼
[2. Envelope Encryption (AES-256-GCM)]
- SecureRandom generates unique 256-bit Document Encryption Key (DEK)
- SecureRandom generates unique 12-byte IV nonce
- AES/GCM/NoPadding produces Ciphertext + 128-bit authentication tag
- Raw DEK zeroized immediately from memory
             │
             ▼
[3. Hardware Key Wrapping]
- DEK encrypted with Android Keystore TEE/StrongBox master key
- Packaged as versioned envelope metadata
             │
             ▼
[4. Decentralized Storage (IPFS)]
- Ciphertext payload pinned to IPFS via Pinata
- Immutable Content Identifier (CID) returned
             │
             ▼
[5. On-Chain Anchoring (Ethereum Sepolia)]
- Hash, CID, and document type submitted to KYCRegistry.sol
- Verified via receipt confirmation on Alchemy JSON-RPC
```

---

## 5. Smart Contracts Architecture

Smart contracts are written in Solidity `^0.8.24` and deployed to Ethereum Sepolia:

| Contract | Address | Purpose |
| :--- | :--- | :--- |
| **`KYCRegistry.sol`** | `0x5FbDB2315678afecb367f032d93F642f64180aa3` | Primary record ledger tracking KYC record IDs, document hashes, IPFS CIDs, and lifecycle status. |
| **`KYCAccessControl.sol`** | `0xe7f1725E7734CE288F8367e1Bb143E90bb3F0512` | Sovereign access delegation tracking permitted institutions, expiration timestamps, and revocations. |
| **`AuditTrail.sol`** | `0x9fE46736679d2D9a65F0992F2272dE9f3c7fa6e0` | Append-only chronological audit log emitting `RecordAudited` events for tamper-proof compliance. |

---

## 6. Access Control & Permission Flow

```
VERIFIER                               CITIZEN                          BACKEND / CHAIN
   │                                      │                                    │
   │─── 1. POST /create-access-request ───┼───────────────────────────────────>│ (Status: PENDING)
   │                                      │<── 2. Real-time Incoming Alert ────│
   │                                      │                                    │
   │                                      │─── 3. Review Scope & Purpose       │
   │                                      │─── 4. Hardware Biometric Prompt    │
   │                                      │─── 5. Optional Sepolia Grant ──────│──> KYCAccessControl
   │                                      │─── 6. POST /approve-access-request>│ (Status: GRANTED)
   │                                      │                                    │
   │<── 7. Access Active Notification ────┼────────────────────────────────────│
   │─── 8. POST /secure-document-access ──┼───────────────────────────────────>│ (Validate Scope & TTL)
   │                                      │<── 9. Transparency Event Log ──────│ (DOCUMENT_ACCESSED)
   │<── 10. Scoped Payload (FLAG_SECURE) ─┼────────────────────────────────────│ (Zero Raw Keys)
   │                                      │                                    │
   │                                      │─── 11. POST /revoke-access ────────>│ (Status: REVOKED)
   │─── 12. Subsequent Access Blocked ────┼───────────────────────────────────>│ (HTTP 403 Forbidden)
```

---

## 7. Security Hardening & Defenses

1. **Android StrongBox / TEE**: Cryptographic keys never leave hardware isolation.
2. **`FLAG_SECURE` Protection**: Screenshotting, screen mirroring, and recent-app thumbnail capture are prohibited during document viewing.
3. **Multi-Tenant Row-Level Security (RLS)**: Database queries strictly enforced at the PostgreSQL engine level; no cross-user or unapproved verifier data leakage.
4. **AEAD Integrity**: AES-256-GCM 128-bit authentication tag guarantees detection of any single-bit ciphertext modification.
5. **No Long-Lived Authorization**: Verifier access is strictly time-bound with non-negotiable TTL.
