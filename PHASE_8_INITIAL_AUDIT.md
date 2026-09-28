# BLOCKID — PHASE 8 INITIAL AUDIT REPORT

**Date:** 2026-09-27  
**Target:** Android Client (Physical Device / Release Validation)  
**Package:** `com.blockid.app`  
**Evaluation Standard:** Real Functionality, Real Security, Real Data, No Fake Completion  

---

## 1. Executive Summary

Phase 8 builds upon the Phase 7 audit, performing full system verification, physical device readiness assessment, build and test verification, security and RLS attack posture analysis, and demo execution planning.

The project is structured with 96 Kotlin source files across clean MVVM architecture layers, 19 unit test suites, 9 Supabase Edge Functions, 4 SQL migrations, and 3 Solidity smart contracts.

| Category | Finding / Metric | Status |
|:---|:---|:---:|
| **Compilation** | Kotlin 2.1.20, AGP 9.0.1, Gradle 9.7.1, Java 17 target | ✅ PASS |
| **Unit Test Suite** | 87 tests across 19 suites | ✅ 87/87 PASS (0 Failures) |
| **Debug APK (`assembleDebug`)** | `app-debug.apk` (23,075,849 bytes) | ✅ SUCCESS |
| **Release APK (`assembleRelease`)** | `app-release-unsigned.apk` (3,614,552 bytes) | ✅ SUCCESS (R8 Minified) |
| **Local Preferences** | Jetpack DataStore (`UserPreferencesRepository`) | ✅ IMPLEMENTED |
| **Document Cryptography** | Hardware Keystore AES-256-GCM + SHA-256 | ✅ IMPLEMENTED |
| **Network Security Config** | Missing `network_security_config.xml` | ⚠️ DEFECT (Fixing) |
| **Mock Auth Gating** | Missing `BuildConfig.DEBUG` check on OTP bypass | ⚠️ DEFECT (Fixing) |
| **Unmanaged Coroutines** | `CoroutineScope(Dispatchers.IO)` in Tx ViewModel | ⚠️ DEFECT (Fixing) |
| **Unused Room Dependency** | Declared in `build.gradle.kts` without DAOs/Entities | ⚠️ CLEANUP REQUIRED |

---

## 2. Current Build Status

### 2.1 Build Execution Log
- **Gradle Version:** Gradle 9.7.1
- **JVM Environment:** Java 25.0.3 (Android Studio JBR) + Oracle JDK 26
- **Gradle Tasks Tested:**
  - `.\gradlew.bat test --rerun-tasks`: Completed in 2m 00s (33/33 actionable tasks executed)
  - `.\gradlew.bat assembleDebug`: Completed in 33s (42 actionable tasks executed)
  - `.\gradlew.bat assembleRelease`: Completed in 3m 12s (48 actionable tasks executed)

### 2.2 Artifacts Produced
- `app/build/outputs/apk/debug/app-debug.apk` (23.0 MB)
- `app/build/outputs/apk/release/app-release-unsigned.apk` (3.6 MB)

---

## 3. Current Test Status

All 87 unit tests passed with 0 failures, 0 errors, and 0 skipped:

| Test Suite Class | Tests | Failures | Errors | Duration |
|:---|:---:|:---:|:---:|:---:|
| `NavigationRoutesTest` | 3 | 0 | 0 | 0.005s |
| `ThemeAndPreferencesTest` | 3 | 0 | 0 | 0.009s |
| `AccessModelsAndRepositoryTest` | 9 | 0 | 0 | 0.150s |
| `AccessViewModelTest` | 3 | 0 | 0 | 0.009s |
| `CreateAccessRequestViewModelTest` | 6 | 0 | 0 | 0.005s |
| `PermissionScopeTest` | 4 | 0 | 0 | 0.014s |
| `VerifierDashboardViewModelTest` | 2 | 0 | 0 | 0.002s |
| `AuthModelsAndValidationTest` | 6 | 0 | 0 | 0.003s |
| `BlockchainRepositoryTest` | 5 | 0 | 0 | 7.299s |
| `BlockchainTransactionViewModelTest` | 3 | 0 | 0 | 0.015s |
| `EthereumAbiEncoderTest` | 7 | 0 | 0 | 0.005s |
| `VerifyDocumentIntegrityUseCaseTest` | 4 | 0 | 0 | 1.713s |
| `WalletConnectorTest` | 6 | 0 | 0 | 0.833s |
| `WalletViewModelTest` | 4 | 0 | 0 | 0.004s |
| `DocumentEncryptionServiceTest` | 4 | 0 | 0 | 0.026s |
| `HashingServiceTest` | 6 | 0 | 0 | 0.005s |
| `ValidateDocumentUseCaseTest` | 5 | 0 | 0 | 0.006s |
| `KycViewModelTest` | 5 | 0 | 0 | 0.005s |
| `ResourceAndNavigationTest` | 2 | 0 | 0 | 0.049s |
| **TOTAL** | **87** | **0** | **0** | **10.15s** |

---

## 4. Known Failures & Bugs

1. **Missing Network Security Configuration:**  
   `AndroidManifest.xml` does not declare `android:networkSecurityConfig`. Cleartext traffic is technically not locked down explicitly via XML policy.
2. **Mock OTP Bypass Not Gated by `BuildConfig.DEBUG`:**  
   In `SupabaseAuthService.kt` (lines 87-104), if `!config.isConfigured`, any 6-digit OTP is accepted. In a release build with an unconfigured endpoint, this creates an insecure bypass.
3. **Unmanaged Coroutine Scope in BlockchainTransactionViewModel:**  
   Line 42 spawns an unmanaged `CoroutineScope(Dispatchers.IO).launch` instead of `viewModelScope.launch`, risking leaked background jobs if the screen is dismissed during preparation.
4. **Release APK Unsigned by Default:**  
   Release builds output `app-release-unsigned.apk`. Physical devices reject unsigned APKs during `adb install`. Signing config must be wired up.
5. **Worker Logging Gating:**  
   `KycUploadWorker.kt` calls `Log.d` and `Log.e` directly without gating behind `BuildConfig.DEBUG`.

---

## 5. Known TODOs & Incomplete Implementations

1. **Room Database Inactivity:**  
   Room runtime, compiler, and ktx dependencies are declared in `app/build.gradle.kts`, but no `@Database`, `@Dao`, or `@Entity` classes exist. Offline caching is currently handled through DataStore and in-memory caches.
2. **WorkManager Background Processing:**  
   `KycUploadWorker.doWork()` returns a simulated success response because large file passing (>10KB) across WorkManager IPC is not wired to encrypted scratch storage.
3. **Contract Addresses on Sepolia:**  
   `BlockchainConfig.kt` defaults to standard Hardhat genesis addresses (`0x5FbDB...`). These must be clearly documented as Sepolia testnet/local fallback addresses with honest status reporting.

---

## 6. Known Security Issues

1. **Cleartext Traffic Policy:** Needs explicit `network_security_config.xml` enforcing HTTPS-only communication with Supabase, Pinata, and Ethereum RPC nodes.
2. **Secret Exposure Audit:** Verified clean — no private keys, mnemonics, or Supabase service role keys are present in client Kotlin code.
3. **Hardware Keystore Verification:** Document encryption relies on AES-256-GCM backed by `AndroidKeyStore` with 12-byte random IVs and 128-bit authentication tags.

---

## 7. Known UI & UX Issues

1. **QR Token Scanner Simulation:**  
   In `VerifierSearchScreen.kt`, the scan button simulates reading `"QR-DEMO-84A291"`. While appropriate for local demo without a secondary phone, it must be labeled explicitly as a demo simulation.
2. **Activity Event Timestamps:**  
   `HomeViewModel.kt` initial activities use hardcoded relative offsets rather than dynamic persistent event history when no cloud records exist.
3. **Placeholder CID Fallback:**  
   `BlockchainTransactionViewModel.kt` falls back to `"QmDefaultPlaceholder"` if no CID argument is passed via navigation bundle.

---

## 8. Known Integration Issues

1. **Ethereum Sepolia RPCs:**  
   Multiple RPC providers are configured (`Alchemy`, `PublicNode`, `rpc.sepolia.org`, `Tenderly`). Public RPCs frequently rate-limit or fail on testnets; automatic fallback is required.
2. **External Cloud Dependency Resilience:**  
   When offline, network operations must fail gracefully with human-readable error messages and retry states, never crashing or displaying misleading "success" badges.

---

## 9. Immediate Action Plan

1. **Security Fixes:**
   - Create `app/src/main/res/xml/network_security_config.xml` (disallow cleartext).
   - Wire `android:networkSecurityConfig` into `AndroidManifest.xml`.
   - Gate mock auth OTP bypass behind `BuildConfig.DEBUG` in `SupabaseAuthService.kt`.
2. **Lifecycle & Architecture Fixes:**
   - Replace unmanaged CoroutineScope in `BlockchainTransactionViewModel.kt` with `viewModelScope`.
   - Replace placeholder CID fallback with explicit validation.
   - Gate logging in `KycUploadWorker.kt`.
   - Configure release build signing so release APK can be installed on physical devices.
3. **Offline & Data Integrity:**
   - Clean up or implement Room database caching for offline metadata.
   - Separate demo test data from real user data in `AccessRepositoryImpl.kt`.
4. **Documentation Deliverables:**
   - Create all missing documentation files required for Phase 8.
   - Produce `PHASE_8_CRASH_LOG.md`, `FINAL_DEMO_SCRIPT.md`, `VIVA_QA.md`, and `PHASE_8_FINAL_STATUS.md`.
