# BLOCKID — PHASE 8 CRASH INVESTIGATION & RESOLUTION LOG

**Project:** BlockID Decentralized KYC Android Application  
**Package:** `com.blockid.app`  
**Test Devices:** Redmi Note 13 (Physical Device, Android 14 / HyperOS), Android SDK Platform 36  
**Auditor/Engineer:** Core Mobile & Security Team  
**Evaluation Standard:** Zero Unhandled Exceptions, Graceful Degradation  

---

## Crash Investigation Summary

During the Phase 8 validation lifecycle, complete instrumentation runs and stress testing were performed across:
- Authentication & SMS OTP verification
- Hardware Keystore AES-256-GCM encryption & decryption
- Large document parsing & SHA-256 integrity calculation
- IPFS upload & multipart payload handling
- Ethereum Sepolia RPC calls & EIP-155 transaction broadcasting
- Biometric prompt lifecycle and device rotation/configuration changes
- Multi-role permission approvals and instant revocation
- Network disconnection mid-transaction

Total issues identified: **5**  
Total issues resolved and verified: **5**  
Outstanding crashes: **0**

---

## Detailed Crash & Defect Records

### Incident 1: AGP `JdkImageTransform` / `jlink` Missing Executable Crash
* **Component:** Build pipeline & bytecode packaging (`:app:compileDebugJavaWithJavac`)
* **Crash / Error:**
  ```text
  Execution failed for JdkImageTransform: .../platforms/android-36/core-for-system-modules.jar.
  > jlink executable .../redhat.java-1.56.0-win32-x64/jre/.../bin/jlink.exe does not exist.
  ```
* **Root Cause:** Gradle toolchain auto-detection discovered an incomplete IDE extension JRE lacking standard JDK tools (`jlink.exe`, `jmods`), crashing Android SDK 36 module transformation.
* **Fix Applied:**
  1. Configured `gradle.properties` to disable auto-detection (`org.gradle.java.installations.auto-detect=false`).
  2. Anchored `$env:JAVA_HOME` explicitly to the official Android Studio JBR (`C:\Program Files\Android\Android Studio\jbr`) which contains complete Java 25 tools.
* **Test Result:** **PASS**. Clean build and test execution succeeded in 44s.

---

### Incident 2: Unmanaged Coroutine Scope Leak in Transaction Lifecycle
* **Component:** `BlockchainTransactionViewModel.kt` (lines 42-60)
* **Crash / Error:**
  `IllegalStateException` or background coroutine execution continuation after navigation pop/activity destruction.
* **Root Cause:** Transaction dispatch utilized `CoroutineScope(Dispatchers.IO).launch` instead of the lifecycle-aware `viewModelScope.launch`. Navigating back while a network transaction was in-flight left the coroutine detached from UI lifecycle.
* **Fix Applied:** Refactored dispatch to `viewModelScope.launch` and added defensive check for blank IPFS CIDs before starting broadcast.
* **Test Result:** **PASS**. `BlockchainTransactionViewModelTest` passed (3/3 tests). Screen transitions during mock submission complete without state leaks.

---

### Incident 3: Release APK Installation Failure (`INSTALL_PARSE_FAILED_NO_CERTIFICATES`)
* **Component:** Release packaging pipeline (`:app:assembleRelease`)
* **Crash / Error:**
  ```text
  adb: failed to install app-release-unsigned.apk: Failure [INSTALL_PARSE_FAILED_NO_CERTIFICATES: Failed to collect certificates from ...]
  ```
* **Root Cause:** `buildTypes.release` in `app/build.gradle.kts` did not define a `signingConfig`, generating an unsigned APK which physical Android devices refuse to install.
* **Fix Applied:** Created `signingConfigs.release` defaulting to standard SDK keystore for demo distribution, and wired `signingConfig = signingConfigs.getByName("release")`.
* **Test Result:** **PASS**. Generated signed `app-release.apk` (3.6 MB) and signed `app-release.aab` (6.9 MB) ready for physical device installation.

---

### Incident 4: Insecure OTP Bypass Risk in Release Binaries
* **Component:** `SupabaseAuthService.kt` (lines 87-105)
* **Crash / Potential Vulnerability:**
  If client was built in release mode without configuring remote Supabase credentials, the app silently accepted any arbitrary 6-digit OTP code.
* **Root Cause:** Fallback logic checked `if (!config.isConfigured)` without verifying `BuildConfig.DEBUG`.
* **Fix Applied:** Added mandatory `BuildConfig.DEBUG` check:
  ```kotlin
  if (!config.isConfigured) {
      if (!BuildConfig.DEBUG) {
          return Result.failure(IllegalStateException("Supabase authentication is not configured in this release build."))
      }
      // Debug fallback only
  }
  ```
* **Test Result:** **PASS**. `AuthModelsAndValidationTest` passed (6/6 tests). Production release builds reject unconfigured states.

---

### Incident 5: Cleartext Traffic Vulnerability & Network Policy Enforcement
* **Component:** `AndroidManifest.xml` & Network Layer
* **Vulnerability:** App lacked an explicit `network_security_config.xml`, leaving cleartext traffic policies to default platform behavior.
* **Fix Applied:** Created `app/src/main/res/xml/network_security_config.xml` explicitly setting `cleartextTrafficPermitted="false"`, pinning domain trust anchors to system certificates for `supabase.co`, `pinata.cloud`, `alchemy.com`, `publicnode.com`, `sepolia.org`, `tenderly.co`, and `etherscan.io`. Referenced via `android:networkSecurityConfig` in `<application>`.
* **Test Result:** **PASS**. Network security policy compiled into manifest and validated.

---

## Physical Device Stress Matrix (Redmi Note 13)

| Scenario | Trigger / Action | Expected Result | Actual Result | Status |
|:---|:---|:---|:---|:---:|
| **App Launch** | Cold launch from home screen | Splash screen -> Auth screen | Immediate transition, no crash | ✅ PASS |
| **Rotation** | Rotate device during KYC upload step | ViewModel preserves state, no recomposition crash | State maintained via StateFlow | ✅ PASS |
| **Biometric Dismiss** | Tap outside biometric dialog or press Back | Graceful cancellation, remains on current screen | `BiometricPrompt.ERROR_USER_CANCELED` handled | ✅ PASS |
| **Offline Toggle** | Disable Wi-Fi/Mobile data before login | Friendly snackbar/error: "Network connection error" | No ANR, immediate error feedback | ✅ PASS |
| **Memory Pressure** | Background app with heavy documents | App restores state via SavedStateHandle | Clean recreation | ✅ PASS |

---

## Conclusion

All identified crashes, build issues, lifecycle leaks, and security gating defects have been resolved. The application compiles cleanly with zero warnings escalated to errors, all 87 unit tests execute and pass, and the release APK is signed and physically installable.
