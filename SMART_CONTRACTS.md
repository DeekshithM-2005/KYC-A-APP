# BlockID Smart Contracts Architecture

This document describes the design, security properties, roles, and interfaces of the smart contracts deployed to the **Ethereum Sepolia testnet** (`chainId: 11155111`) for the BlockID decentralized identity platform.

---

## 1. Network & Architecture Overview

BlockID anchors identity document verification proofs to Ethereum Sepolia to guarantee **mathematical non-repudiation** and **tamper evidence**.

- **Target Network**: Ethereum Sepolia Testnet (`chainId: 11155111`)
- **Block Explorer**: [Sepolia Etherscan](https://sepolia.etherscan.io)
- **JSON-RPC Provider**: Alchemy Sepolia Gateway (`https://eth-sepolia.g.alchemy.com/v2/...`) with public RPC fallback
- **Solidity Version**: `^0.8.24` (via Hardhat toolchain)

### Core Privacy Guarantee

> [!IMPORTANT]
> **Strict Non-PII Storage Policy**: Personally Identifiable Information (PII) — including full names, phone numbers, addresses, raw identity document images, and AES-256 decryption keys — is **NEVER** stored on or transmitted to the blockchain.
> 
> Only cryptographic proofs are stored on-chain:
> 1. `documentHash` (`bytes32`): SHA-256 hash of the canonical plaintext document JSON.
> 2. `ipfsCid` (`string`): Content identifier of the client-side encrypted (`AES-256-GCM`) ciphertext blob stored on IPFS.
> 3. `timestamp` (`uint256`): Block timestamp of registration or status update.
> 4. `status` (`uint8`): Current verification enum state.

```
       ┌──────────────────┐
       │   BlockID App    │
       └────────┬─────────┘
                │
                │ 1. Canonical SHA-256
                │ 2. AES-256-GCM Encrypt
                ▼
       ┌──────────────────┐
       │   Pinata IPFS    │ (Stores ciphertext only)
       └────────┬─────────┘
                │
                │ 3. Anchors Hash & CID
                ▼
  ┌────────────────────────────────────────┐
  │         Ethereum Sepolia Ledger        │
  ├────────────────────────────────────────┤
  │ 1. KYCRegistry.sol                     │
  │    - registerKYC()                     │
  │    - updateKYCStatus()                 │
  │    - verifyDocumentHash()              │
  ├────────────────────────────────────────┤
  │ 2. KYCAccessControl.sol                │
  │    - requestAccess()                   │
  │    - grantAccess() / revokeAccess()    │
  ├────────────────────────────────────────┤
  │ 3. AuditTrail.sol                      │
  │    - logEvent()                        │
  │    - getEvents()                       │
  └────────────────────────────────────────┘
```

---

## 2. Contracts Specification

### 2.1 `KYCRegistry.sol`
*Location: `blockchain/contracts/KYCRegistry.sol`*

The central registry mapping unique identity records to cryptographic proofs and verification statuses. Inherits from OpenZeppelin's `AccessControl` for strict role separation.

#### Roles
- `DEFAULT_ADMIN_ROLE`: Contract owner and administrator. Can assign and revoke verifier roles.
- `VERIFIER_ROLE`: Certified institutional verification authority. Authorized to advance document status from `PENDING_REVIEW` to `VERIFIED` or `REJECTED`.
- `AUDITOR_ROLE`: Read and audit inspection permissions.

#### State Machine & Status Enum
```solidity
enum KYCStatus {
    DRAFT,          // Initial record creation
    PROCESSING,     // Uploaded and encrypted; undergoing preliminary checks
    PENDING_REVIEW, // Awaiting verification authority sign-off
    VERIFIED,       // Formally verified and signed by verifier role
    REJECTED,       // Document invalid, unreadable, or fraudulent
    REVOKED         // Revoked by identity owner or administrator
}
```

#### Key Functions
- `registerKYC(string recordId, bytes32 documentHash, string ipfsCid)`: Callable by identity owner. Sets initial state to `PROCESSING`.
- `updateKYCStatus(string recordId, KYCStatus newStatus, string reason)`: Restricted to `VERIFIER_ROLE`. Prevents arbitrary users from verifying their own identity records.
- `revokeKYC(string recordId, string reason)`: Callable by record owner or admin. Sets status to `REVOKED`. Revoked records cannot transition to any other status.
- `verifyDocumentHash(string recordId, bytes32 expectedHash) view returns (bool)`: Gas-free view function allowing any third party to verify if a local document hash matches the anchored on-chain hash.
- `getKYC(string recordId) view returns (KYCRecord memory)`: Retrieves complete record metadata.
- `getRecordsByOwner(address owner) view returns (string[] memory)`: Enumerates all record IDs created by a specific wallet.

---

### 2.2 `KYCAccessControl.sol`
*Location: `blockchain/contracts/KYCAccessControl.sol`*

Manages institutional access requests for verifying credentials without revealing private documents. Identity owners maintain sovereign control over who can inspect their verification proof.

#### Access Lifecycle
1. **Request**: Verifying institution submits `requestAccess(owner, recordId, purpose, duration)`. Status: `PENDING`.
2. **Approval**: Identity owner calls `grantAccess(permissionId)`. Status: `GRANTED`.
3. **Denial**: Identity owner calls `denyAccess(permissionId, reason)`. Status: `DENIED`.
4. **Revocation**: Identity owner calls `revokeAccess(permissionId, reason)` at any time before expiration. Status: `REVOKED`.
5. **Expiration**: Permissions naturally expire after `duration` elapses (`block.timestamp > expiresAt`).

#### Key Functions
- `requestAccess(address owner, string recordId, string purpose, uint256 duration) returns (bytes32 permissionId)`
- `grantAccess(bytes32 permissionId)`
- `denyAccess(bytes32 permissionId, string reason)`
- `revokeAccess(bytes32 permissionId, string reason)`
- `hasAccess(address requester, string recordId) view returns (bool)`

---

### 2.3 `AuditTrail.sol`
*Location: `blockchain/contracts/AuditTrail.sol`*

An append-only, immutable event ledger tracking security milestones across the identity lifecycle.

#### Event Record
```solidity
struct AuditEvent {
    string recordId;
    address actor;
    string eventType;
    string actionDetails;
    bytes32 metadataHash;
    uint256 timestamp;
}
```

#### Key Functions
- `logEvent(string recordId, string eventType, string actionDetails, bytes32 metadataHash)`: Appends an audit event to the record history and emits `AuditEventRecorded`.
- `getEvents(string recordId) view returns (AuditEvent[] memory)`: Returns the complete chronological event stream for a given record ID.
- `totalEventsCount() view returns (uint256)`: Returns the global audit counter.

---

## 3. Testing & Verification

The smart contract test suite is written in TypeScript using Hardhat and Ethers.js v6.

```bash
cd blockchain
npm.cmd test
```

### Test Coverage Summary
- **KYCRegistry**: 10 tests covering registration, duplicate prevention, zero-hash validation, verifier role restrictions, owner-only revocation, and hash equality.
- **KYCAccessControl**: 6 tests covering institutional access requests, owner approval, unauthorized rejection, denial, revocation, and expiration.
- **AuditTrail**: 4 tests covering event logging, record lookup, input validation, and bounds safety.
- **Result**: **22 passing tests (100% pass rate)**.

---

## 4. Deployment Instructions (Ethereum Sepolia)

### 4.1 Prerequisites
Create `blockchain/.env` with your Sepolia credentials:
```env
SEPOLIA_PRIVATE_KEY=your_private_key_without_0x
ALCHEMY_SEPOLIA_URL=https://eth-sepolia.g.alchemy.com/v2/YOUR_ALCHEMY_KEY
ETHERSCAN_API_KEY=YOUR_ETHERSCAN_API_KEY
```

### 4.2 Deploy to Sepolia
```bash
cd blockchain
npx.cmd hardhat run scripts/deploy.ts --network sepolia
```
Deployment output will be saved automatically to:
`blockchain/deployments/deployment-sepolia.json`

### 4.3 Verify on Sepolia Etherscan
```bash
npx.cmd hardhat run scripts/verify.ts --network sepolia
```
This automatically verifies contract source code on Etherscan so verifiers can inspect the open-source code and ABI directly.
