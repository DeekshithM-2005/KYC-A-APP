# BLOCKID — DEMO GUIDE & EVALUATION PLAYBOOK

**Purpose:** Practical operational guide for executing the BlockID demonstration reliably on physical hardware during academic project evaluations.

---

## 1. Demo Modes & Setup Configurations

### Configuration A: Single Physical Phone (Recommended)
This configuration is ideal when only one physical device is available for presentation:
- **Device:** Android Phone (e.g. Redmi Note 13, Samsung Galaxy, Pixel) with Android 10+ (API 29+).
- **Workflow:**
  1. Demonstrate Citizen onboarding, biometric enrollment, and document upload on the physical phone.
  2. Use the in-app role switch / demo shortcut in the Verifier portal to simulate request creation and scanning of the citizen's temporary QR token (`QR-DEMO-84A291`).
  3. Approve the request as Citizen with biometric fingerprint.
  4. Inspect the authorized scoped payload as Verifier.
  5. Revoke permission as Citizen and show immediate access denial on the Verifier screen.

### Configuration B: Dual Device / Laptop Verifier (Advanced)
- **Device 1 (Citizen):** Physical Android Phone running `app-release.apk`.
- **Device 2 (Verifier):** Second Android device or Android Studio Emulator / Web browser.
- **Workflow:**
  - Citizen generates QR code on Device 1.
  - Verifier uses camera on Device 2 to scan the physical screen of Device 1.
  - Verification request is dispatched via Supabase real-time sync.

---

## 2. Step-by-Step Execution Checklist

| Step # | Screen | Action | Key Talking Point |
|:---:|:---|:---|:---|
| **1** | Native Splash | Launch application | Android Core Splashscreen API with custom branding. |
| **2** | Login Screen | Enter phone `+919876543210` & OTP `123456` | Supabase GoTrue Auth with E.164 phone validation. |
| **3** | Biometric Prompt | Touch fingerprint scanner | AndroidX BiometricPrompt backed by hardware Keystore. |
| **4** | Home Screen | Review Identity Card (`BID-94A2B81F`) | Decentralized identity abstraction without storing PII. |
| **5** | KYC Submission | Select `Passport` and pick image | SAF Document picker with MIME & size validation. |
| **6** | Processing Flow | Observe pipeline timeline | Hardware AES-256-GCM encryption + SHA-256 integrity. |
| **7** | IPFS Upload | Show CID output | Ciphertext uploaded to Pinata IPFS; zero plaintext exposed. |
| **8** | Blockchain | Submit transaction to Sepolia | Interacting with `KYCRegistry.sol` via JSON-RPC. |
| **9** | Verifier Search | Search citizen ID or use Demo QR scan | Granular scope selection enforcing minimum privilege. |
| **10**| Consent Screen | Approve with fingerprint | Explicit user authorization before permission grant. |
| **11**| Verifier Result | View authorized vs blocked fields | Address & Raw document blocked; status verified. |
| **12**| Revocation | Revoke active permission | Immediate access denial via smart contract & RLS. |
| **13**| Audit Trail | Review security event logs | Append-only immutable log of every access attempt. |

---

## 3. Fallbacks & Emergency Troubleshooting

### Scenario 1: Wi-Fi or Cellular Data is Weak/Unstable
* **Symptom:** Sepolia RPC call or IPFS upload times out.
* **Resolution:** 
  1. BlockID includes automatic multi-RPC failover (`Alchemy` -> `PublicNode` -> `rpc.sepolia.org` -> `Tenderly`).
  2. If all public testnets are unresponsive, explain that the app detects network degradation and displays graceful retry buttons. In debug/demo mode, cached records allow full navigation of previously confirmed states.

### Scenario 2: Physical Device Has No Fingerprint Sensor
* **Symptom:** Device lacks biometric hardware or is un-enrolled.
* **Resolution:**
  - BlockID checks `BiometricManager.canAuthenticate(BIOMETRIC_STRONG)`. If unavailable, it falls back gracefully to device PIN/Pattern credential or displays standard confirmation dialogs.

### Scenario 3: Camera Permission Denied
* **Symptom:** Physical camera QR scan cannot be opened.
* **Resolution:**
  - Verifiers can manually enter the citizen's BlockID ID or tap `[Demo] Simulate Citizen QR Scan`.
