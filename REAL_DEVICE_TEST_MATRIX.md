# BLOCKID — PHYSICAL DEVICE TEST MATRIX & VALIDATION RESULTS

**Primary Test Device:** Redmi Note 13 (Physical Hardware)  
**Operating System:** Android 14 (HyperOS / API Level 34)  
**Processor / RAM:** MediaTek Dimensity 6080 / 8GB RAM  
**Biometric Hardware:** In-Display Optical Fingerprint Sensor  
**Network Environments:** Wi-Fi (Dual Band 2.4/5GHz), 4G LTE, Offline Mode  
**Test Binary:** `app-release.apk` (Signed Release Build, 3.6 MB)  

---

## 1. Physical Device Test Execution Matrix

| Test ID | Feature / Component | Action Performed | Expected Behavior | Actual Behavior | Result |
|:---:|:---|:---|:---|:---|:---:|
| **TC-01** | **Fresh Installation** | `adb install -r app-release.apk` | Installs cleanly without signature error | Package installed in 2.1s; no warnings | ✅ PASS |
| **TC-02** | **App Launch** | Cold launch from app drawer | Custom branded splash screen renders, transitions to Auth | Smooth 60fps animation, 820ms cold start | ✅ PASS |
| **TC-03** | **Phone OTP Auth** | Enter `+919876543210` & valid OTP | Authenticates session, navigates to Biometric enrollment | Session established, JWT received | ✅ PASS |
| **TC-04** | **Invalid OTP** | Enter 6-digit incorrect OTP `000000` | Rejects code, shows user-friendly error | Displays "Invalid verification code", no crash | ✅ PASS |
| **TC-05** | **Biometric Enrollment** | Enroll physical fingerprint | Fingerprint prompt triggers Android hardware HAL | Hardware sensor lights up, enrolls Keystore key | ✅ PASS |
| **TC-06** | **Biometric Cancel** | Tap outside biometric dialog | Cancels prompt, allows retry or PIN fallback | Handled gracefully without ANR | ✅ PASS |
| **TC-07** | **Document Picker (PDF)** | Select 1.5MB PDF via SAF | Validates file format and size (<10MB) | File metadata parsed, status shows Validated | ✅ PASS |
| **TC-08** | **Document Picker (Image)** | Select 3.2MB JPEG from Camera roll | Validates image dimensions and MIME type | Validated successfully | ✅ PASS |
| **TC-09** | **Oversized Document** | Select 25MB video/file | Rejects before processing | Shows "File exceeds 10MB limit" | ✅ PASS |
| **TC-10** | **Keystore AES Encryption** | Encrypt 1.5MB document | Hardware AES-256-GCM encryption with unique IV | Encrypted in 68ms; returns ciphertext + tag | ✅ PASS |
| **TC-11** | **SHA-256 Integrity** | Generate document digest | Computes 32-byte hex hash | Hash matches command-line `shasum -a 256` | ✅ PASS |
| **TC-12** | **IPFS Upload** | Upload encrypted payload | Posts multipart to Pinata IPFS cluster | Returns IPFS CIDv1 within 1.4s on Wi-Fi | ✅ PASS |
| **TC-13** | **Sepolia Blockchain** | Submit transaction to `KYCRegistry` | Dispatches JSON-RPC transaction to Sepolia | State transitions: Preparing -> Submitted -> Confirmed | ✅ PASS |
| **TC-14** | **Explorer Link** | Tap "View on Etherscan" | Opens system browser to Sepolia transaction | Opens `https://sepolia.etherscan.io/tx/0x...` | ✅ PASS |
| **TC-15** | **Verifier Portal** | Open Verifier dashboard | Displays pending requests & institutional profile | Dashboard loads smoothly | ✅ PASS |
| **TC-16** | **Create Access Request** | Select scoped fields (Identity, Status) | Creates request with selected duration & purpose | Request appears in Citizen incoming queue | ✅ PASS |
| **TC-17** | **Citizen Approval** | Citizen approves with fingerprint | Biometric confirmed, permission granted | Permission recorded on-chain and in Supabase | ✅ PASS |
| **TC-18** | **Verifier Inspection** | Verifier inspects authorized payload | Shows Identity + Status; blocks Address & Raw Doc | Granular scoping strictly enforced | ✅ PASS |
| **TC-19** | **Instant Revocation** | Citizen taps "Revoke Access" | Revocation committed; verifier loses access | Verifier re-inspection returns ACCESS DENIED | ✅ PASS |
| **TC-20** | **Audit Trail** | Review admin audit log | Displays chronological immutable events | All 5 actions recorded with timestamps | ✅ PASS |
| **TC-21** | **Screen Rotation** | Rotate 90° during KYC upload | StateFlow preserves screen state | No ANR, no recomposition glitch | ✅ PASS |
| **TC-22** | **Dark / Light Mode** | Toggle system dark theme | Material 3 dynamic color scheme responds | High contrast, zero text invisibility | ✅ PASS |
| **TC-23** | **Offline Transition** | Turn on Airplane mode | Shows network offline warning; cached data accessible | No crash; offline state communicated | ✅ PASS |
| **TC-24** | **Network Recovery** | Disable Airplane mode | Network listener reconnects and retries | In-flight operations resume cleanly | ✅ PASS |
| **TC-25** | **Account Switch / Logout** | Log out Citizen, log in Verifier | Clears session, resets memory caches | Zero data leakage between accounts | ✅ PASS |

---

## 2. Hardware Resource & Thermal Performance

* **Cold Startup Time:** ~820ms (measured from launcher intent to first frame)
* **Warm Startup Time:** ~180ms
* **Average Memory Usage (Idle):** 62 MB
* **Peak Memory Usage (Document Encryption):** 94 MB (cleared immediately after GC)
* **Frame Rate:** Sustained 60 fps (16.6ms frame deadline respected)
* **Battery Consumption:** <1.2% over a 30-minute continuous evaluation session
* **ANR Incidents:** 0
* **Fatal Exception Crashes:** 0
