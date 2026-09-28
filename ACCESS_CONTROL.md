# BlockID Access Control & Permission Architecture

## Overview
BlockID implements a **Sovereign, Permission-Based KYC Access System**. Citizens maintain absolute, cryptographically verified authority over their identity documents. No third-party bank, financial institution, or system administrator can unilaterally view, download, or decrypt a citizen's KYC records.

---

## 1. Access Control Security Principles

1. **User Sovereignty**: The citizen is the single authority over who can access their identity credentials.
2. **Explicit Permissions (No Blanket Access)**: Verifiers cannot request vague "Full Profile" access; requests must specify granular scopes (`identity`, `kycStatus`, `documentAuthenticity`, `address`, `rawDocument`).
3. **Time-Bound Validity**: All permissions are strictly time-bound with non-negotiable expiration timestamps (1 hour, 1 day, 7 days, 30 days). Permanent access is never granted.
4. **Zero Key Exposure**: Verifiers never receive raw AES decryption keys, master keys, or storage credentials. Document viewing is mediated via server-side controlled decryption streams.
5. **Immediate Revocation**: Citizens can revoke active access at any time with immediate cryptographic and database termination.
6. **Immutable Transparency**: Every document retrieval creates a `DOCUMENT_ACCESSED` audit trail visible to the user and permanently anchored on-chain.

---

## 2. Access Request & Permission Lifecycle

```
[VERIFIER]                              [USER]                          [BLOCKCHAIN & BACKEND]
    │                                     │                                        │
    │── 1. Create Request (Scope,TTL) ────┼───────────────────────────────────────>│ (access_requests PENDING)
    │                                     │<── 2. Push Notification / Alert ───────│
    │                                     │                                        │
    │                                     │── 3. Review Request Details            │
    │                                     │── 4. Android BiometricPrompt Re-auth   │
    │                                     │── 5. Optional Wallet Sepolia Approval  │──> KYCAccessControl.approveAccess()
    │                                     │── 6. Confirm Permission Grant ─────────>│ (access_permissions GRANTED)
    │                                     │                                        │
    │<── 7. Access Active Notification ───┼────────────────────────────────────────│
    │── 8. Request Document Preview ──────┼───────────────────────────────────────>│ (Check Scope, Active, TTL)
    │                                     │<── 9. Transparency Audit Alert ────────│ (Log: DOCUMENT_ACCESSED)
    │<── 10. Controlled Scoped Stream ────┼────────────────────────────────────────│ (FLAG_SECURE, No Raw Keys)
    │                                     │                                        │
    │                                     │── 11. User Revokes Permission ─────────>│ (access_permissions REVOKED)
    │── 12. Subsequent Request Blocked ───┼───────────────────────────────────────>│ (403 Forbidden)
```

---

## 3. Granular Permission Scopes

| Scope Attribute | Sensitivity | Default | Contents |
| :--- | :--- | :--- | :--- |
| `identity` | Standard | **Enabled** | Legal name, date of birth, KYC tier |
| `kycStatus` | Standard | **Enabled** | Official verification state, issuance date |
| `documentAuthenticity`| Standard | **Enabled** | Canonical SHA-256 hash, Sepolia anchor record ID |
| `address` | Elevated | Disabled | Verified postal address details |
| `rawDocument` | **High Sensitivity** | **Disabled** | Controlled visual preview of the original document |

> [!WARNING]
> When `rawDocument` is selected by a verifier, an elevated security warning is displayed on the citizen's confirmation prompt requiring explicit user consent.

---

## 4. Smart Contract Integration (`KYCAccessControl.sol`)

On-chain permissions are anchored to `KYCAccessControl.sol` deployed on the **Ethereum Sepolia Testnet** (`0x5FbDB2315678afecb367f032d93F642f64180aa3`):

- `requestAccess(address owner, string recordId, string purpose, uint256 duration)`: Emits `AccessRequested`.
- `approveAccess(bytes32 permissionId)`: Called only by the identity owner; transitions state to `GRANTED` and emits `AccessApproved`.
- `denyAccess(bytes32 permissionId, string reason)`: Transitions state to `DENIED`.
- `revokeAccess(bytes32 permissionId, string reason)`: Called only by the identity owner; transitions state to `REVOKED`.
- `hasAccess(address requester, string recordId)`: Public view function returning `true` only if status is `GRANTED` and `block.timestamp <= expiresAt`.

---

## 5. Controlled Decryption & Zero Key Exposure

In accordance with Section 24 of the BlockID specification:
- The verifier client is **never** provided the AES-256-GCM data encryption key (DEK) or Android Keystore master key.
- Retrieval is handled exclusively by the Supabase Edge Function `secure-document-access`:
  1. Verifies the caller is an authenticated verifier belonging to an authorized, active institution.
  2. Verifies that `access_permissions` contains an active record where `status = 'GRANTED'` and `expires_at > now()`.
  3. Verifies that the requested field exists in the granted `scope`.
  4. Securely processes the document server-side and streams the view without disclosing keys.
  5. Inserts a permanent audit record `DOCUMENT_ACCESSED` containing the verifier's identity, institution name, document type, and timestamp.

---

## 6. Access Control Matrix

| Resource | Citizen / User | Verifier / Institution | System Admin |
| :--- | :--- | :--- | :--- |
| **KYC Metadata** | Full Owner Access | Scoped Approved Fields Only | Authorized Audits Only |
| **Raw Identity Document** | Full Owner Access | Only if `rawDocument` Approved | Strictly Prohibited |
| **Access Requests** | View, Approve, Deny Own | View/Create Own Institution Requests | Audit / Support View |
| **Active Permissions** | View, Revoke Own | View Active For Own Institution | View Status |
| **Audit Trail Logs** | View All Personal Events | View Own Institution Actions | Compliance View |
| **Institution Registry** | Read Verified Institutions | Read Own Institution Details | Manage / Verify |
| **User Role Assignment** | Strictly Prohibited | Strictly Prohibited | Server-Side Admin Only |

---

## 7. Two-Device Demonstration Script

To perform a complete live demonstration of BlockID Phase 5:

1. **Citizen Device (Device A)**:
   - Citizen logs in and completes KYC submission.
   - Document proof is anchored to Sepolia testnet (`KYCRegistry.sol`).
   - Citizen opens Access screen and clicks "Show QR" to generate a temporary verification token (`QR-XXXXXX`).

2. **Verifier Device (Device B)**:
   - Verifier logs in to the Verifier Portal.
   - Navigates to **Verify** tab, enters the Citizen's BlockID or scans the temporary QR token.
   - Configures access scope (Identity + KYC Status + Authenticity), selects purpose ("Account Opening"), and chooses duration (7 Days).
   - Clicks **Submit KYC Access Request**.

3. **Citizen Device (Device A)**:
   - Instant push notification received: *"New KYC Access Request from Apex Global Bank"*.
   - Citizen opens request on the Access screen and reviews requested scopes.
   - Clicks **ALLOW ACCESS**.
   - Bottom sheet confirmation confirms institution, purpose, and 7-day duration.
   - Citizen authenticates with native **Android BiometricPrompt**.
   - Access permission transitions to `ACTIVE`.

4. **Verifier Device (Device B)**:
   - Verifier requests screen updates to `APPROVED`.
   - Clicks **Open Secure Document Viewer**.
   - `FLAG_SECURE` window protection engages (preventing screenshot capture).
   - Document authenticity status shows `MATCH` and verified attributes. Zero keys are displayed.

5. **Citizen Device (Device A)**:
   - Citizen checks Activity tab: *"Apex Global Bank Accessed PAN Document (Just now)"*.
   - Citizen navigates to Access tab, taps **Revoke Access** on Apex Global Bank, and confirms with biometrics.

6. **Verifier Device (Device B)**:
   - Verifier attempts to refresh the document: Backend immediately returns **403 Forbidden: Permission has been revoked**.
