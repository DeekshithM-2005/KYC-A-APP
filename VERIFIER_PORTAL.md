# BlockID Verifier Portal Guide & Institutional Documentation

## 1. Overview
The **BlockID Verifier Portal** allows authorized banks, credit unions, fintech platforms, and regulatory bodies to request, review, and verify customer KYC credentials with cryptographic certainty and full regulatory transparency.

Unlike traditional identity systems where institutions retain massive unencrypted silos of PII (presenting catastrophic data breach liability), BlockID operates on a **zero-custody, permission-verified paradigm**:
- Institutions request only the explicit data elements needed for the specific business workflow.
- Access is time-bound and automatically expires.
- Citizens retain unilateral authority to approve, deny, or revoke access at any time.
- All requests and access events are recorded to immutable audit trails.

---

## 2. Institutional Onboarding & Verification

Financial institutions in BlockID are registered under the `institutions` and `verifier_profiles` schema:

```
institutions:
├── id: UUID
├── name: "Apex Global Bank"
├── registration_id: "BNK-APEX-98210"
├── status: "VERIFIED"
└── created_at: TIMESTAMPTZ

verifier_profiles:
├── id: UUID
├── user_id: UUID (Auth user)
├── institution_id: UUID (References institution)
├── role: "VERIFIER" | "INSTITUTION_ADMIN"
└── status: "ACTIVE"
```

### Verification Badging
Only institutions with a verified database record display the verified shield badge (`Verified Institution`). Unverified or suspended institutions are blocked by Supabase Row Level Security (RLS) from issuing access requests or decrypting records.

---

## 3. Creating a KYC Access Request

Verifiers create access requests using the **Create KYC Access Request** workflow:

1. **Citizen Identification**:
   - Direct entry of the citizen's unique BlockID identifier (e.g. `BID-94A2B81F`).
   - Scanning a short-lived (5-minute TTL) temporary QR token presented by the citizen in person or in app.
2. **Granular Permission Scopes**:
   - **Basic Identity**: Legal Name, Date of Birth, Verification Tier.
   - **KYC Verification Status**: Official issuance seal, verification date, issuer.
   - **Document Authenticity**: Canonical SHA-256 integrity hash, Ethereum Sepolia on-chain anchor proof.
   - **Residential Address**: Verified postal residence.
   - **Original Identity Document**: High-sensitivity visual preview of original document (carries an explicit citizen consent warning).
3. **Purpose Specification**:
   - Verifiers must choose or declare a legitimate business purpose:
     - `Account Opening`
     - `KYC Verification`
     - `Loan Application`
     - `Regulatory Compliance`
     - `Identity Confirmation`
     - `Other` (with mandatory custom note)
4. **Time-Bound Duration**:
   - Options: `1 Hour`, `1 Day`, `7 Days`, `30 Days`.
   - Access is never permanent; once `expires_at` is reached, access automatically terminates.

---

## 4. Viewing Authorized Credentials (Secure Viewer)

When a citizen approves an access request:

1. The request status updates to `APPROVED` and an active `access_permissions` record is provisioned.
2. The Verifier opens the **Credential Viewer**:
   - **Screen Capture Protection**: Android native `FLAG_SECURE` is active, preventing screenshot capture, recording, or casting while viewing sensitive credentials.
   - **Integrity Verification**: Compares the local SHA-256 hash against the Ethereum Sepolia `KYCRegistry.sol` on-chain anchor (`MATCH` indicator).
   - **Zero Key Dissemination**: Verifiers never receive AES keys or storage credentials; viewing is mediated by the Edge Function `secure-document-access`.
   - **Audit Trail Notice**: Informs the verifier that the viewing action has generated an immutable `DOCUMENT_ACCESSED` audit entry on the citizen's transparency ledger.

---

## 5. Revocation & Expiration Handling

- **Citizen Revocation**: A citizen can tap **Revoke Access** at any time. When revoked:
  - Database permission status updates to `REVOKED`.
  - Smart contract `KYCAccessControl.revokeAccess()` is triggered if on-chain.
  - Subsequent requests to `secure-document-access` immediately return `403 Forbidden`.
- **Automatic Expiration**: When `expires_at < now()`, permission status automatically evaluates to `EXPIRED` both on the client and in the backend.

---

## 6. Verifier Dashboard Key Metrics

The Verifier Dashboard provides real-time institutional metrics calculated directly from the database:
- **Pending Requests**: Number of outgoing requests awaiting citizen biometric approval.
- **Active Access**: Number of currently valid, unexpired permissions granted to the institution.
- **Completed Verifications**: Cumulative count of successfully verified identity profiles.
- **Expiring Soon**: Permissions due to expire within 24 hours.
