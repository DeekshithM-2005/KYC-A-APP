# BLOCKID — TESTING STRATEGY & TEST SUITE DOCUMENTATION

**Test Framework:** JUnit 4, Kotlin Coroutines Test, Compose Test  
**Total Unit Tests:** 87  
**Pass Rate:** 100% (87 Passed, 0 Failed, 0 Skipped)  
**Execution Time:** ~10.15s  

---

## 1. Testing Philosophy & Standards

BlockID enforces rigorous testing across cryptographic primitives, smart contract encoding, data serialization, and UI state machines. Under Phase 8 guidelines:
- **No Mock Bypasses in Production:** Tests differentiate between local unit validation and live network integration.
- **Deterministic Cryptographic Verification:** Hashing, encryption, and ABI encoding tests verify known test vectors.
- **State Transition Testing:** Every ViewModel test verifies state machine progression from `Idle` through `Loading` to `Success` or `Failed`.

---

## 2. Test Suite Breakdown

### 2.1 Cryptographic & Security Test Suites

| Suite Class | Test Cases | Objective |
|:---|:---:|:---|
| `DocumentEncryptionServiceTest` | 4 | Verifies AES-256-GCM encryption produces unique 12-byte IVs, generates valid 128-bit authentication tags, and ensures ciphertext cannot be decrypted with an invalid key. |
| `HashingServiceTest` | 6 | Validates SHA-256 output matches standard test vectors, ensures single-bit modifications change the hash, and verifies uppercase/lowercase normalization. |
| `ValidateDocumentUseCaseTest` | 5 | Checks MIME type filtering (PDF, JPEG, PNG), file size limits (max 10MB), and empty/corrupted file detection. |

### 2.2 Blockchain & Smart Contract Test Suites

| Suite Class | Test Cases | Objective |
|:---|:---:|:---|
| `EthereumAbiEncoderTest` | 7 | Verifies 4-byte function selector generation, parameter padding (32-byte words), dynamic bytes encoding, and boolean return decoding for `registerKYCRecord`, `verifyDocumentHash`, and `hasAccess`. |
| `BlockchainRepositoryTest` | 5 | Tests RPC block number retrieval, mock transaction broadcast, document integrity checking, and record retrieval. |
| `VerifyDocumentIntegrityUseCaseTest` | 4 | Verifies local hash vs on-chain hash comparison logic, detecting tampering (`TAMPER_DETECTED`) vs match (`VERIFIED`). |
| `WalletConnectorTest` | 6 | Tests wallet connection lifecycle, network switching to Sepolia (Chain ID 11155111), and state transitions (`Idle` -> `Preparing` -> `AwaitingWallet` -> `Submitted` -> `Confirmed`). |
| `WalletViewModelTest` | 4 | Verifies ViewModel bindings for wallet connection status, balance display, and network validation. |
| `BlockchainTransactionViewModelTest` | 3 | Verifies SavedStateHandle argument parsing, user transaction cancellation (`UserRejected`), and state reset. |

### 2.3 Access Control & Authorization Test Suites

| Suite Class | Test Cases | Objective |
|:---|:---:|:---|
| `AccessModelsAndRepositoryTest` | 9 | Tests expiration calculation for requests and permissions, creation of pending requests, approval flow, denial flow, instant revocation, and verifier metrics aggregation. |
| `AccessViewModelTest` | 3 | Verifies incoming request listing, tab switching, and consent state. |
| `CreateAccessRequestViewModelTest` | 6 | Tests scope toggle logic (Identity, KYC Status, Authenticity, Address, Raw Doc), duration selection, and form validation. |
| `PermissionScopeTest` | 4 | Validates bitmask representation, granular scope combinations, and default minimum necessary privilege. |
| `VerifierDashboardViewModelTest` | 2 | Verifies verifier statistics calculation and active request queries. |

### 2.4 Authentication & Preferences Test Suites

| Suite Class | Test Cases | Objective |
|:---|:---:|:---|
| `AuthModelsAndValidationTest` | 6 | Tests E.164 phone number formatting, 6-digit OTP validation, session expiry checks, and user model deserialization. |
| `ThemeAndPreferencesTest` | 3 | Verifies DataStore theme mode selection (`SYSTEM`, `LIGHT`, `DARK`) and onboarding flag persistence. |
| `ResourceAndNavigationTest` | 2 | Validates string resource presence, navigation route uniqueness, and route argument integrity. |
| `NavigationRoutesTest` | 3 | Tests route string patterns and deep link URI structures. |
| `KycViewModelTest` | 5 | Tests KYC submission flow state transitions and document validation. |

---

## 3. How to Run the Tests

### 3.1 Command Line Execution (Windows PowerShell)

```powershell
# Set JAVA_HOME to Android Studio JBR
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"

# Run all unit tests with freshly recomputed outputs
.\gradlew.bat test --rerun-tasks

# Run a specific test suite class
.\gradlew.bat test --tests "com.blockid.app.feature.kyc.crypto.DocumentEncryptionServiceTest"

# Run with verbose logging
.\gradlew.bat test --info
```

### 3.2 Test Results Report Location
After running tests, Gradle generates interactive HTML reports viewable at:
```text
file:///E:/APP-project-v2.0/app/build/reports/tests/testDebugUnitTest/index.html
```
and XML test outputs at:
```text
E:\APP-project-v2.0\app\build\test-results\testDebugUnitTest\
```

---

## 4. End-to-End Verification Pipeline

```text
[ Developer Code ]
       │
       ▼
[ ./gradlew test ] ──▶ 87 Unit Tests Pass
       │
       ▼
[ ./gradlew lint ] ──▶ Code Quality & Resource Hygiene Check
       │
       ▼
[ ./gradlew assembleDebug ] ──▶ Generates app-debug.apk (23 MB)
       │
       ▼
[ ./gradlew assembleRelease ] ──▶ R8 Minification + Signing ──▶ app-release.apk (3.6 MB)
       │
       ▼
[ ./gradlew bundleRelease ] ──▶ Generates app-release.aab (6.9 MB)
```
