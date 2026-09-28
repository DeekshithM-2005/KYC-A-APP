# BLOCKID — OFFICIAL DEMONSTRATION SCRIPT & MASTER RUNBOOK

**Target Duration:** 10–15 Minutes  
**Audience:** College Evaluation Committee, External Examiners, Security Auditors  
**Primary Device:** Physical Android Device (Redmi Note 13 / Android 14)  
**Artifact:** `app-release.apk`  

---

## Pre-Demo Checklist (T-Minus 5 Minutes)

- [ ] Physical phone connected to Wi-Fi / Cellular Data.
- [ ] Fresh installation of `app-release.apk` (`adb install -r app/build/outputs/apk/release/app-release.apk`).
- [ ] Phone biometric (Fingerprint / Face Unlock) enrolled on device.
- [ ] Sample KYC document image or PDF ready on the phone storage.
- [ ] Metamask / Web3 wallet installed on device or testnet address prepared.

---

## DEMO TIMELINE OVERVIEW

```text
[ 00:00 - 02:00 ] Part 1: Architecture & Problem Introduction
[ 02:00 - 05:00 ] Part 2: Citizen Flow (Auth, Keystore Encryption, SHA-256, IPFS, Blockchain)
[ 05:00 - 07:00 ] Part 3: Verifier Portal (Search, Scoped Permission Request)
[ 07:00 - 09:00 ] Part 4: Citizen Consent & Biometric Confirmation
[ 09:00 - 11:00 ] Part 5: Controlled Verifier Inspection & Access Enforcement
[ 11:00 - 13:00 ] Part 6: Instant Permission Revocation Demo
[ 13:00 - 15:00 ] Part 7: Admin Oversight, Audit Trail & Viva Q&A
```

---

## PART 1 — INTRODUCTION (2 Minutes)

### Narrative to Presenters:
> "Good morning, respected examiners. Today, traditional KYC processes suffer from three critical flaws:
> 1. **Centralized Data Honeypots:** Institutions store unencrypted citizen documents in centralized databases prone to breaches.
> 2. **Repeated KYC Fatigue:** Citizens must submit physical documents repeatedly for every bank, insurer, or fintech service.
> 3. **Lack of User Sovereignty:** Once documents are given away, citizens have zero visibility or ability to revoke access.
>
> BlockID solves this through a **Decentralized KYC Architecture**. 
> Crucially: **No raw identity documents or PII are ever stored on the blockchain.**
> Instead, documents are encrypted client-side using Android Hardware Keystore AES-256-GCM, stored in decentralized IPFS, and anchored to Ethereum Sepolia smart contracts using SHA-256 cryptographic hashes and smart access control."

---

## PART 2 — CITIZEN FLOW: ONBOARDING, ENCRYPTION & BLOCKCHAIN (3 Minutes)

### Step 2.1: Authentication & Biometrics
1. Launch BlockID on the Android phone.
2. Observe the native splash screen and smooth transition into the Phone OTP screen.
3. Enter citizen phone number `+91 98765 43210` and submit.
4. Input OTP code `123456` to authenticate session.
5. Demonstrate Biometric enrollment prompt — touch fingerprint sensor to enroll Keystore protection.
6. The Home dashboard loads displaying the **Citizen Digital Identity Card** (`BID-94A2B81F`).

### Step 2.2: KYC Document Upload & Encryption Pipeline
1. Navigate to **Submit KYC** tab.
2. Select Document Type: `Passport`.
3. Pick a sample document via Android Storage Access Framework (SAF).
4. Point out the real-time processing timeline:
   - **Document Selected:** Validated MIME type (PDF/PNG/JPEG) & file size (<10MB).
   - **Hardware Encrypted:** AES-256-GCM authenticated encryption using hardware key.
   - **SHA-256 Hash Generated:** Integrity digest computed over plaintext bytes.
   - **Uploaded to IPFS:** Ciphertext uploaded to Pinata decentralized cluster, returning CID (`Qm...`).
5. Proceed to **Blockchain Registration**:
   - Displays Sepolia Testnet (Chain ID 11155111).
   - Shows Target Smart Contract (`KYCRegistry.sol`).
   - Click **Submit to Blockchain**.
   - Displays real-time transaction state: `Preparing` -> `Awaiting Wallet` -> `Submitted` -> `Confirmed`.
   - Explains that the resulting transaction hash links directly to Sepolia Etherscan.

---

## PART 3 — VERIFIER FLOW: CREATING ACCESS REQUEST (2 Minutes)

### Step 3.1: Verifier Search
1. Switch to Verifier view (or log in as Verifier agent from Apex Global Bank).
2. Verifier navigates to **Search / Verify Citizen**.
3. Inputs citizen identifier (`BID-94A2B81F`) or taps **[Demo] Simulate Citizen QR Scan**.

### Step 3.2: Scoped Minimum-Privilege Access Request
1. Explain the **Principle of Minimum Necessary Privilege**:
   - Verifier selects Purpose: `Account Opening`.
   - Verifier selects Duration: `7 Days`.
   - Demonstrates the Granular Scope toggles:
     * `Identity Verification`: **YES**
     * `KYC Verification Status`: **YES**
     * `Document Authenticity (SHA-256 Match)`: **YES**
     * `Residential Address`: **NO**
     * `Raw Original Document`: **NO**
2. Click **Submit Access Request**.
3. Verifier dashboard shows request in `PENDING` state awaiting citizen consent.

---

## PART 4 — CITIZEN CONSENT & APPROVAL (2 Minutes)

### Step 4.1: Reviewing Verification Request
1. Return to Citizen view.
2. Open **Access Requests** tab.
3. Citizen sees pending request from **Apex Global Bank**:
   - Institution Registration: `BNK-APEX-98210`
   - Purpose: `Account Opening`
   - Duration: `7 Days`
   - Scoped Fields: Identity, Status, Authenticity (Address & Raw Document excluded).
4. Tap **Review & Approve**.

### Step 4.2: Biometric Authorization
1. App prompts Android `BiometricPrompt` to authorize release of credentials.
2. Touch fingerprint sensor.
3. App dispatches approval to `KYCAccessControl.sol` smart contract.
4. Permission status updates to **GRANTED**.

---

## PART 5 — VERIFIER INSPECTION & ACCESS ENFORCEMENT (2 Minutes)

### Step 5.1: Authorized Inspection
1. Return to Verifier portal.
2. The request status is now **APPROVED**.
3. Verifier clicks **Inspect Verification Payload**.
4. Point out what the verifier can see:
   - Citizen Name & BlockID ID: **Visible**
   - KYC Verification Status: **VERIFIED**
   - Cryptographic Integrity: **MATCH (Local SHA-256 == On-Chain SHA-256)**
5. Point out what the verifier CANNOT see:
   - Residential Address: **RESTRICTED / ACCESS DENIED**
   - Raw Document Download: **RESTRICTED / ACCESS DENIED**
   - Plaintext Encryption Keys: **NEVER EXPOSED**
6. Explain that an immutable audit log (`DOCUMENT_ACCESSED`) has been recorded in the audit trail.

---

## PART 6 — INSTANT PERMISSION REVOCATION (2 Minutes)

### Step 6.1: Citizen Revocation
1. Citizen navigates to **Activity / Active Permissions**.
2. Finds the active permission granted to **Apex Global Bank**.
3. Taps **Revoke Access**.
4. Confirm revocation dialog: "Are you sure you want to revoke access immediately?"
5. Confirms with fingerprint.
6. Revocation is committed on-chain and in PostgreSQL. Status transitions to **REVOKED**.

### Step 6.2: Verifier Immediate Access Denial
1. Immediately switch back to the Verifier portal.
2. Verifier attempts to reload or re-inspect the citizen payload.
3. System responds:
   ```text
   ACCESS DENIED (403): Permission has been revoked by citizen.
   ```
4. This demonstrates real-time decentralized sovereignty over personal data.

---

## PART 7 — ADMIN MONITORING & AUDIT TRAIL (2 Minutes)

1. Navigate to **Admin Portal**.
2. Displays system-wide telemetry:
   - Active Institutions & Verifier Registry.
   - Aggregate KYC Metrics (Verified, Pending, Revoked).
   - Blockchain Transaction Health (Average block confirmation time).
3. View **Audit Trail**:
   - Shows complete cryptographic history: `KYC_SUBMITTED` -> `ACCESS_REQUESTED` -> `PERMISSION_GRANTED` -> `DOCUMENT_ACCESSED` -> `PERMISSION_REVOKED`.
   - Every event contains timestamp, actor ID, institution ID, and transaction hash.

---

## PART 8 — CONCLUSION (1 Minute)

> "In summary, BlockID delivers:
> 1. True user sovereignty over personal identity.
> 2. Zero-knowledge privacy through off-chain AES-256-GCM and IPFS.
> 3. Mathematically verifiable authenticity through SHA-256 and Ethereum smart contracts.
> 4. Instant revocation enforced at both smart contract and API gateway layers.
>
> We are now ready to take your questions."
