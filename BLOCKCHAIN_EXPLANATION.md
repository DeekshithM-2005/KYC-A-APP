# BlockID: Blockchain Architecture & Cryptographic Integrity

This document provides an executive, plain-English explanation of how BlockID integrates with the **Ethereum Sepolia testnet**, how privacy is mathematically preserved, and why transactions are verified against live block receipts.

---

## 1. Why Blockchain?

In traditional identity verification systems, users must trust a centralized server or database. If that database is hacked, altered, or wiped, identity records can be forged or lost.

BlockID uses **Ethereum Sepolia** to provide:
1. **Mathematical Non-Repudiation**: Once an identity proof is anchored in a block, neither BlockID, the cloud database, nor an attacker can alter the timestamp or hash.
2. **Decentralized Verification**: Any bank, employer, or government institution can independently verify whether a document hash is valid and certified without relying on BlockID's backend servers.
3. **User Data Sovereignty**: Users hold their cryptographic credentials on their device and selectively grant access to institutions using smart contract permissions.

---

## 2. On-Chain Data vs. Private Data

A common misconception in Web3 is that documents or personal data are stored on the blockchain. In BlockID, **this is strictly prohibited**.

| Data Element | Stored On-Chain? | Stored Where? | Security Protection |
| :--- | :--- | :--- | :--- |
| **Document Image / Photo** | ❌ **NEVER** | Device Cache / Encrypted IPFS | AES-256-GCM (Ciphertext only) |
| **Full Name, DOB, Address** | ❌ **NEVER** | User Device / Encrypted IPFS | AES-256-GCM (Ciphertext only) |
| **Phone Number & Account** | ❌ **NEVER** | Supabase Auth (Private) | Row-Level Security (RLS) |
| **Private Encryption Keys** | ❌ **NEVER** | Android Keystore | Hardware-backed TEE / StrongBox |
| **Document SHA-256 Hash** | ✅ **YES** | `KYCRegistry.sol` | 32-byte cryptographic digest |
| **IPFS Content Identifier (CID)** | ✅ **YES** | `KYCRegistry.sol` | Pointer to encrypted blob |
| **Block Timestamp & Version** | ✅ **YES** | `KYCRegistry.sol` | Ethereum consensus timestamp |
| **Verification State** | ✅ **YES** | `KYCRegistry.sol` | Verifier role signed enum |

> [!TIP]
> **Zero-Knowledge Privacy**: An on-chain inspector sees only a 64-character hexadecimal hash (`0xba7816...15ad`) and an IPFS CID (`QmXoyp...6uco`). It is mathematically impossible to reverse-engineer the user's name, document number, or photo from these values.

---

## 3. The 5-Stage Transaction Lifecycle

Mobile applications frequently display misleading "Transaction Successful" dialogs as soon as a request is broadcast, even before the transaction is mined or if it subsequently reverts.

BlockID implements a **strictly controlled state machine** that never shows success prematurely:

```
[Idle]
   │
   ▼
[Preparing] ────► ABI calldata encoding & gas estimation
   │
   ▼
[AwaitingWallet] ──► User confirms signature in connected wallet
   │
   ├─► [UserRejected] (User cancelled transaction)
   │
   ▼
[Submitted] ─────► Broadcast to Sepolia mempool (txHash generated)
   │
   ▼
[Pending] ───────► Awaiting inclusion in a Sepolia block
   │
   ├─► [Confirmed] ──► Receipt verified (status == 0x1, block # verified)
   │
   └─► [Failed] ─────► Transaction reverted or gas exhausted
```

1. **Preparing**: Encodes the function selector (`registerKYC(string,bytes32,string)`) and serializes parameters according to Ethereum ABI specifications.
2. **AwaitingWallet**: Prompts the user's connected wallet (MetaMask, Rainbow, or demo testnet session) to sign the transaction.
3. **Submitted**: The transaction receives a cryptographic transaction hash and enters the Sepolia testnet mempool.
4. **Pending**: Monitored via JSON-RPC polling (`eth_getTransactionReceipt`).
5. **Confirmed**: Only displayed after the Ethereum JSON-RPC node returns a confirmed receipt where `status == "0x1"` and a valid `blockNumber` is assigned.

---

## 4. How Document Tamper Detection Works

When a user or institution checks document integrity via `IntegrityVerificationScreen`:

1. **Step 1 (Local Computation)**: The app computes the canonical SHA-256 hash of the local document plaintext:
   $$\text{LocalHash} = \text{SHA-256}(\text{CanonicalPlaintext})$$
2. **Step 2 (On-Chain Read)**: The app queries the `KYCRegistry` contract using a gas-free `eth_call`:
   $$\text{OnChainHash} = \text{KYCRegistry.getKYC}(\text{recordId}).\text{documentHash}$$
3. **Step 3 (Cryptographic Match)**:
   - If $\text{LocalHash} == \text{OnChainHash}$, the app displays a **Cryptographic Match Verified** badge.
   - If even a single byte or pixel was altered in the document, the avalanche effect of SHA-256 causes a completely different hash, and the app immediately displays **Tamper Detected / Integrity Mismatch**.

---

## 5. Institutional Access Control

BlockID allows users to share verified identity status with institutions without sending physical document copies:

1. **Request**: A bank submits an on-chain request to `KYCAccessControl.sol` specifying the `recordId`, purpose ("Mortgage Application"), and duration (30 days).
2. **Owner Consent**: The user reviews the request in BlockID and approves it with their wallet.
3. **Verification Query**: The bank's backend calls `hasAccess(bankAddress, recordId)` and reads the verified status from `KYCRegistry`.
4. **Revocation**: The user can revoke the bank's access at any moment via `revokeAccess()`.
