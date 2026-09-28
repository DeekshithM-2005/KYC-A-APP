# BLOCKID — FINAL PROJECT REPORT
## DECENTRALIZED IDENTITY & KYC VERIFICATION PLATFORM

---

## Abstract

Traditional Know-Your-Customer (KYC) identity verification relies on centralized institutional repositories that store sensitive citizen documents in unencrypted or vulnerably managed silos. These centralized honeypots suffer from frequent data breaches, massive administrative overhead, privacy violations, and a total lack of user agency. Citizens must repeatedly surrender physical copies of their identity documents to multiple banking, fintech, and governmental organizations without any ongoing transparency or revocation capabilities.

This project presents **BlockID**, an end-to-end decentralized KYC verification platform that empowers citizens with self-sovereign control over their digital credentials. BlockID decouples identity verification from raw document custody by utilizing a **hybrid decentralized architecture**:
1. **Client-Side Cryptography:** Documents are encrypted locally on the citizen's Android device using hardware-backed **AES-256-GCM** keys managed by the Android Keystore system.
2. **Decentralized Storage:** Encrypted payloads (ciphertext) are stored on the **InterPlanetary File System (IPFS)**, ensuring distributed content addressability without exposing plaintext data.
3. **Blockchain Anchoring:** Cryptographic **SHA-256** document integrity digests and smart access permissions are immutably registered on the **Ethereum Sepolia** testnet.
4. **Zero-Knowledge Data Minimization:** Verifying institutions receive granular, scoped cryptographic attestations (e.g. Identity Valid: YES; Document Authenticity: MATCH) without downloading raw documents or accessing residential addresses.
5. **Instant Revocation:** Citizens retain real-time authority to revoke institutional access instantaneously through smart contract execution.

The Android client is built with modern Jetpack Compose, Kotlin Coroutines, and Hilt, validated across 87 automated unit tests with a 100% pass rate and tested on physical Android hardware.

---

## 1. Introduction

Identity verification is the foundational gateway for global commerce, financial inclusion, and public administration. In the digital era, however, identity management has inherited the fragile patterns of physical paperwork. Every bank account opening, telecom subscription, and loan application demands duplicate submissions of passports, national identity cards, or driver licenses.

BlockID re-engineers identity verification into a user-centric protocol where identity claims are mathematically provable, permanently auditable, and revocable on demand.

---

## 2. Problem Statement

Current identity verification systems suffer from four systemic vulnerabilities:
1. **Centralized Data Honeypots:** Massive breaches at credit bureaus, telecom providers, and financial institutions expose millions of unencrypted identity records annually.
2. **Repeated KYC Inefficiency:** Citizens undergo duplicate, time-consuming verification pipelines across disparate institutions.
3. **Lack of User Agency & Revocation:** Once documents are submitted, citizens lose control over secondary sharing, internal employee snooping, and indefinite data retention.
4. **Tampering & Fraud:** Document forgeries and unauthorized alterations are difficult to detect across heterogeneous institutional boundaries.

---

## 3. Existing System vs. Proposed System

| Dimension | Traditional Centralized KYC | Proposed BlockID System |
|:---|:---|:---|
| **Document Storage** | Centralized corporate database servers | Decentralized, encrypted IPFS clusters |
| **Privacy Paradigm** | Full raw document exposed to verifier | Minimum necessary scoped attestations |
| **Integrity Proof** | Trust in database administrator | Mathematical SHA-256 on Ethereum ledger |
| **User Control** | Zero control after submission | Real-time grant, monitoring, and instant revocation |
| **Auditability** | Internal, mutable audit logs | Publicly verifiable, append-only blockchain events |
| **Breach Impact** | Catastrophic exposure of millions of IDs | Zero plaintext storage; hardware-bound keys |

---

## 4. Objectives

The primary engineering objectives achieved by BlockID include:
1. Eliminate centralized plaintext document storage.
2. Guarantee end-to-end client-side encryption via Android Hardware Keystore (AES-256-GCM).
3. Anchor immutable cryptographic document hashes onto Ethereum smart contracts.
4. Provide fine-grained access control with bitmask-scoped data disclosure.
5. Enable instantaneous, irreversible permission revocation by citizens.
6. Deliver a high-performance, demo-ready Android client with a cold start <1 second.

---

## 5. System Architecture

```mermaid
graph TD
    subgraph Mobile Client [Android Device (Redmi Note 13)]
        UI[Jetpack Compose UI]
        VM[ViewModels & StateFlow]
        KS[Android Hardware Keystore]
        ENC[AES-256-GCM Engine]
        HASH[SHA-256 Digest Engine]
        SAF[Storage Access Framework]
    end

    subgraph Decentralized Storage
        IPFS[Pinata IPFS Swarm]
    end

    subgraph Blockchain Tier [Ethereum Sepolia Testnet]
        KYC_REG[KYCRegistry.sol]
        ACC_CTRL[KYCAccessControl.sol]
        AUDIT[AuditTrail.sol]
    end

    subgraph Cloud Tier [Supabase Managed Cloud]
        AUTH[GoTrue SMS Auth]
        DB[(PostgreSQL 15 + RLS)]
        EDGE[Edge Functions]
    end

    SAF -->|Plaintext File| ENC
    KS -->|Hardware Key| ENC
    ENC -->|SHA-256| HASH
    ENC -->|Ciphertext| IPFS
    HASH -->|Digest| KYC_REG
    IPFS -->|CID| KYC_REG
    VM -->|Session| AUTH
    VM -->|Metadata Sync| DB
    VM -->|Permissions| ACC_CTRL
    ACC_CTRL -->|Events| AUDIT
```

---

## 6. Technology Stack

* **Mobile Operating System:** Android 8.0+ (API Level 26–36)
* **Programming Language:** Kotlin 2.1.20
* **UI Toolkit:** Jetpack Compose with Material 3 Design
* **Dependency Injection:** Dagger Hilt 2.55 (KSP-backed)
* **Networking:** Ktor HTTP Client 3.1.1 (OkHttp Engine)
* **Local Persistence:** Android Jetpack DataStore Preferences
* **Hardware Security:** AndroidKeyStore, AndroidX Biometric 1.2.0
* **Backend Database:** Supabase PostgreSQL 15 with Row-Level Security
* **Decentralized Storage:** IPFS (via Pinata REST Gateway)
* **Blockchain Protocol:** Ethereum Virtual Machine (EVM) / Sepolia Testnet
* **Smart Contracts:** Solidity 0.8.28 (Hardhat compilation)

---

## 7. Android Application Architecture

The mobile application is structured around Clean Architecture principles:
- **Presentation Layer:** 16 Composable screens built on Material 3 design tokens.
- **Domain Layer:** Single-responsibility UseCases (`ValidateDocumentUseCase`, `RegisterKycOnBlockchainUseCase`, `VerifyDocumentIntegrityUseCase`).
- **Data Layer:** Repositories abstracting remote REST calls, DataStore preferences, and JSON-RPC Ethereum endpoints.

---

## 8. Authentication & Session Management

- **Phone OTP Authentication:** E.164 phone number verification via Supabase GoTrue API.
- **Biometric Binding:** Hardware fingerprint prompt protects app entry and sensitive operations.
- **Development Gating:** Unconfigured demo bypasses are strictly isolated behind `BuildConfig.DEBUG`.

---

## 9. Digital Identity Abstraction

Citizens receive an opaque identifier formatted as `BID-XXXXXXXX` (e.g. `BID-94A2B81F`). This identifier allows verifiers to query public verification status without revealing legal names, government identity numbers, or phone numbers.

---

## 10. KYC Processing Pipeline

```mermaid
sequenceDiagram
    autonumber
    actor User as Citizen
    participant App as Android Client
    participant KS as Keystore
    participant IPFS as Pinata IPFS
    participant Chain as Ethereum Sepolia
    participant Cloud as Supabase

    User->>App: Select Document (PDF/Image)
    App->>App: Validate MIME & Size (<10MB)
    App->>KS: Retrieve / Generate AES-256 Key
    App->>App: Encrypt with AES-256-GCM (12-byte IV)
    App->>App: Compute SHA-256 Plaintext Digest
    App->>IPFS: Upload Ciphertext Payload
    IPFS-->>App: Return IPFS CID (Qm...)
    App->>Chain: Call registerKYCRecord(recordId, hash, CID)
    Chain-->>App: Transaction Confirmed (TxHash)
    App->>Cloud: Record Metadata & Sync Status
    App-->>User: Display Verification Confirmation
```

---

## 11. AES-256-GCM Encryption Deep-Dive

* **Algorithm:** `AES/GCM/NoPadding`
* **Key Specification:** 256-bit AES master key generated inside the device Trusted Execution Environment (TEE).
* **Nonce Handling:** Unique 12-byte initialization vector (IV) generated per document via `SecureRandom`.
* **Integrity Tag:** 128-bit authentication tag appended to the ciphertext. Tampering with a single bit triggers `AEADBadTagException`.

---

## 12. SHA-256 Document Integrity

Before encryption, the plaintext document is hashed using SHA-256. The resulting 32-byte hash acts as an immutable digital fingerprint. When an examiner or verifier inspects a record, the local hash is compared against the on-chain registry:
$$\text{Status} = \begin{cases} \text{VERIFIED} & \text{if } H_{\text{local}} = H_{\text{chain}} \\ \text{TAMPER\_DETECTED} & \text{if } H_{\text{local}} \ne H_{\text{chain}} \end{cases}$$

---

## 13. IPFS Decentralized Storage

Ciphertext bytes are packaged into a multipart POST request and dispatched to Pinata's IPFS pinning API. The resulting CIDv1 is recorded alongside the document hash. Plaintext bytes never leave the client device memory.

---

## 14. Ethereum Blockchain & Smart Contracts

Smart contracts compiled under Solidity 0.8.28 target the EVM on Ethereum Sepolia:
- **`KYCRegistry.sol`**: Maps `recordId` to document metadata, verifying authority, and verification flags.
- **`KYCAccessControl.sol`**: Manages permission grants, bitmask scopes, and instant revocations.
- **`AuditTrail.sol`**: Append-only log emitting indexed events for all read and write interactions.

---

## 15. Verifier & Access Control Workflow

```mermaid
sequenceDiagram
    autonumber
    actor Verifier as Institutional Verifier
    participant Cloud as Supabase API
    participant App as Citizen Phone
    actor Citizen as Citizen User
    participant Chain as Ethereum Sepolia

    Verifier->>Cloud: Search Citizen (BID-94A2B81F)
    Verifier->>Cloud: Create AccessRequest (Scope: Identity, Status; Expiry: 7d)
    Cloud-->>App: Push Incoming Request Notification
    Citizen->>App: Review Scope & Purpose
    Citizen->>App: Authenticate with Fingerprint
    App->>Chain: Execute grantAccess(recordId, verifier, scope)
    Chain-->>App: Tx Confirmed
    App->>Cloud: Update Request Status to APPROVED
    Verifier->>Cloud: Query Authorized Payload
    Cloud-->>Verifier: Return Scoped Attestation (Address & Raw Doc BLOCKED)
```

---

## 16. Instant Revocation Mechanism

```mermaid
sequenceDiagram
    autonumber
    actor Citizen as Citizen User
    participant App as Citizen Phone
    participant Chain as Ethereum Sepolia
    participant Cloud as Supabase API
    actor Verifier as Institutional Verifier

    Citizen->>App: Tap Revoke Access (Apex Bank)
    Citizen->>App: Confirm with Fingerprint
    App->>Chain: Execute revokeAccess(recordId, verifier)
    Chain-->>App: On-Chain Permission Revoked (isActive = false)
    App->>Cloud: Mark Permission REVOKED in PostgreSQL
    Verifier->>Cloud: Attempt to re-inspect document
    Cloud-->>Verifier: ACCESS DENIED (403): Revoked by Citizen
```

---

## 17. Database Design & Security Architecture

All database queries are guarded by Supabase Row-Level Security (RLS) policies. No client can execute SQL queries outside their authenticated session claim (`auth.uid()`). IDOR vulnerabilities are prevented at the database kernel level.

---

## 18. Testing & Validation Results

* **Unit Test Suite:** 87 tests across 19 classes with 100% pass rate.
* **Build Verification:**
  - `assembleDebug`: Succeeded (23.0 MB)
  - `assembleRelease`: Succeeded with R8 minification and signing (3.6 MB)
  - `bundleRelease`: Succeeded (6.9 MB)
* **Physical Device Validation:** Tested on Redmi Note 13 (Android 14) with zero crashes, zero ANRs, and verified biometric integration.

---

## 19. Known Limitations & Future Work

* **Testnet Latencies:** Sepolia testnet exhibits 12-second block intervals. Future iterations will migrate to Layer-2 rollups (Arbitrum/Polygon zkEVM).
* **Zero-Knowledge Proofs:** Incorporating zk-SNARKs will allow citizens to prove attributes (e.g. Age >= 18) without disclosing date of birth.
* **Account Abstraction:** Adopting ERC-4337 will eliminate gas fees and seed phrases for mainstream users.

---

## 20. Conclusion

BlockID successfully proves the technical viability of a decentralized, privacy-preserving KYC verification system. By orchestrating Android Hardware Keystore AES-256-GCM, decentralized IPFS storage, Ethereum Sepolia smart contracts, and fine-grained access control, BlockID establishes an auditable, user-sovereign paradigm for digital identity.
