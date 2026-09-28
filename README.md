<<<<<<< HEAD
# BlockID: Sovereign Decentralized Identity Platform

BlockID is an enterprise-grade, privacy-first decentralized identity (DID) platform built on **Android (Jetpack Compose)**, **Ethereum Sepolia Testnet**, and **Supabase**.

It enables users to securely verify their identity credentials with zero plaintext exposure to centralized servers, anchoring cryptographic proofs directly to Ethereum smart contracts.

---

## Architecture Overview

```
 ┌────────────────────────────────────────────────────────┐
 │            Android Application (Kotlin / Compose)      │
 │  - Biometric Authentication & Android Keystore         │
 │  - Canonical SHA-256 Plaintext Hashing                 │
 │  - AES-256-GCM Hardware-Backed Envelope Encryption     │
 │  - Controlled 5-Stage Blockchain Transaction Engine    │
 └───────────────────────┬────────────────────────────────┘
                         │
        ┌────────────────┴────────────────┐
        ▼                                 ▼
┌──────────────────┐            ┌───────────────────────────┐
│   Pinata IPFS    │            │     Ethereum Sepolia      │
│ (Ciphertext blob)│            │   (Chain ID: 11155111)    │
└──────────────────┘            ├───────────────────────────┤
                                │ 1. KYCRegistry.sol        │
                                │ 2. KYCAccessControl.sol   │
                                │ 3. AuditTrail.sol         │
                                └───────────────────────────┘
```

---

## Key Features

- **Decentralized KYC Proof Anchoring**: Cryptographically anchors identity proofs to `KYCRegistry.sol` on Ethereum Sepolia.
- **Zero-Knowledge Privacy**: No PII, names, phone numbers, or raw documents are ever stored on-chain. Only canonical SHA-256 hashes and encrypted IPFS CIDs are anchored.
- **Controlled Transaction Lifecycle**: Strictly prevents fake successes by transitioning through:
  `Idle` → `Preparing` → `AwaitingWallet` → `Submitted` → `Pending` → `Confirmed` (Receipt verified via Alchemy RPC) / `Failed`.
- **Cryptographic Tamper Detection**: Real-time comparison between locally computed document hashes and immutable on-chain records.
- **Institutional Access Control**: Sovereign owner-controlled access requests, approvals, and revocations via `KYCAccessControl.sol`.
- **Verifier Portal & Zero Raw Key Exposure**: Dedicated institutional portal allowing authorized banks to issue scoped, time-bound requests. Controlled document viewing with zero plaintext key leakage.
- **Hardware-Backed Biometrics & FLAG_SECURE**: BiometricPrompt authorization for grants/revocations; screen capture protection during sensitive credential inspection.
- **Hardware-Backed Encryption**: AES-256-GCM authenticated encryption with master keys protected by Android Keystore (StrongBox/TEE).
- **Immutable On-Chain Audit Ledger**: Chronological security and verification event ledger via `AuditTrail.sol` and real-time `DOCUMENT_ACCESSED` transparency alerts.

---

## Project Structure

```
APP-project-v2.0/
├── app/                                # Android Jetpack Compose App
│   ├── src/main/java/com/blockid/app/
│   │   ├── core/                       # Design system, security, preferences
│   │   ├── di/                         # Hilt dependency injection modules
│   │   ├── feature/access/             # Phase 5 sovereign access control & requests
│   │   ├── feature/activity/           # Activity & on-chain audit trail + access logs
│   │   ├── feature/auth/               # Biometric & Supabase GoTrue auth + SessionManager
│   │   ├── feature/blockchain/         # Phase 4 Ethereum Sepolia integration
│   │   ├── feature/home/               # Home dashboard with Web3 wallet card
│   │   ├── feature/identity/           # Identity screen with on-chain badges
│   │   ├── feature/kyc/                # KYC upload, AES-256, IPFS pipeline
│   │   └── feature/verifier/           # Phase 5 Institutional Verifier Portal & Viewer
│   └── src/test/                       # 88 passing unit tests
├── blockchain/                         # Hardhat Smart Contracts Subsystem
│   ├── contracts/
│   │   ├── KYCRegistry.sol             # Core identity proof registry
│   │   ├── KYCAccessControl.sol        # Institutional access control
│   │   └── AuditTrail.sol              # Append-only audit ledger
│   ├── test/                           # 22 passing Hardhat unit tests
│   ├── scripts/                        # Deploy and verify scripts
│   └── hardhat.config.ts               # Solidity 0.8.24, Sepolia, Etherscan config
├── supabase/                           # Backend Database & Edge Functions
│   ├── migrations/                     # SQL schema (001-004) & Row Level Security (RLS)
│   └── functions/                      # Deno Edge functions (access, verification, submit)
├── ARCHITECTURE.md                     # System architecture & component topology
├── ACCESS_CONTROL.md                   # Sovereign access control & permission lifecycle
├── VERIFIER_PORTAL.md                  # Institutional verifier guide & portal documentation
├── SMART_CONTRACTS.md                  # Comprehensive smart contract documentation
├── BLOCKCHAIN_EXPLANATION.md           # Plain-English blockchain & privacy explanation
├── SECURITY.md                         # Threat model & cryptographic specification
└── API.md                              # Edge functions & REST API documentation
```

---

## Build & Test Instructions

### Android Application
```bash
# Run all 88 unit tests
./gradlew test

# Assemble Debug APK
./gradlew assembleDebug
```

### Smart Contracts (Hardhat)
```bash
cd blockchain

# Run all 22 contract tests
npm test

# Deploy to Sepolia Testnet
npx hardhat run scripts/deploy.ts --network sepolia
```
=======
# KYC-A-APP
>>>>>>> 7f036f1e85db62baba469f71cdb8a16f8696740c
