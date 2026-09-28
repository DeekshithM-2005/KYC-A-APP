# BLOCKID — COMPREHENSIVE VIVA VOCE QUESTIONS & ANSWERS (45 QUESTIONS)

**Project:** BlockID Decentralized Identity & KYC Verification System  
**Prepared For:** External Examiner Defense, Technical Viva, Academic Evaluation  
**Standard:** Answers reflect the **actual codebase implementation**, not theoretical generalizations.

---

## SECTION 1: ARCHITECTURE & CORE CONCEPTS

### Q1: Why did you choose blockchain for a KYC verification system?
**Answer:** Traditional KYC systems store citizen documents in centralized corporate databases, creating centralized honeypots vulnerable to data breaches, unauthorized surveillance, and lack of transparency. Furthermore, citizens have no sovereignty over who accesses their documents once shared. Blockchain provides an **immutable, decentralized audit trail** and a **tamper-proof state machine** where access permissions and cryptographic hashes can be verified by any institution without relying on a single centralized intermediary.

### Q2: Why not store KYC documents directly on the blockchain?
**Answer:** Storing raw KYC documents directly on-chain has three fatal flaws:
1. **Public Visibility:** All data stored on a public blockchain (like Ethereum) is readable by anyone in the world, violating citizen privacy and data protection laws (e.g. GDPR, DPDP Act).
2. **Immutability vs Right to be Forgotten:** Data on-chain cannot be deleted or revoked, conflicting with data privacy regulations.
3. **Prohibitive Gas Costs:** Storing 1MB of data on Ethereum at standard gas prices costs thousands of dollars.
In BlockID, **zero PII or raw documents are ever placed on-chain**. Only the 32-byte cryptographic SHA-256 hash digest, the IPFS CID of the encrypted ciphertext, and permission metadata are registered on-chain.

### Q3: What is the exact role of IPFS in this architecture?
**Answer:** IPFS (InterPlanetary File System) acts as our **decentralized, content-addressable storage layer**. Instead of storing documents on a centralized AWS S3 bucket, documents are encrypted client-side and uploaded to IPFS via Pinata. IPFS identifies files by their Content Identifier (CIDv1/v0), which is a cryptographic hash of the content itself. This ensures that the stored file cannot be secretly altered without changing its CID.

### Q4: Why do you need both AES-256-GCM and IPFS? Isn't IPFS already secure?
**Answer:** IPFS is a public peer-to-peer network; anyone who knows or discovers an IPFS CID can download the underlying bytes from any public IPFS gateway. Therefore, uploading plaintext identity documents to IPFS would be a catastrophic privacy leak. In BlockID, documents are encrypted on the mobile device using **AES-256-GCM** before being uploaded. Even if an adversary intercepts or retrieves the IPFS payload, they obtain only unreadable ciphertext.

### Q5: Why Ethereum? Why the Sepolia Testnet?
**Answer:** Ethereum is the industry standard for smart contracts, offering mature tooling (Hardhat, Etherscan, Web3j, Solidity), extensive security audits, and widespread institutional support. We selected **Ethereum Sepolia** (Chain ID: `11155111`) because it is the primary Proof-of-Stake (PoS) testnet recommended by the Ethereum Foundation for application testing, providing realistic transaction confirmation dynamics without incurring real financial costs.

### Q6: What is the role of Supabase in a "decentralized" application?
**Answer:** BlockID uses a **hybrid decentralized architecture**. While cryptographic integrity and access permissions are anchored to Ethereum and IPFS, a mobile application requires sub-second responsiveness, relational queries (e.g. searching verifiers, querying institutions), and push notifications. Supabase provides managed PostgreSQL 15, Row-Level Security (RLS), GoTrue phone authentication, and Edge Functions. If Supabase is temporarily unreachable, the on-chain smart contracts and IPFS storage remain completely intact.

### Q7: Explain the end-to-end KYC submission flow from the client perspective.
**Answer:** 
1. Citizen selects a document (PDF, PNG, or JPEG) via Android Storage Access Framework (SAF).
2. App validates MIME type and file size (<10MB).
3. Plaintext bytes are encrypted using AES-256-GCM with a hardware-backed master key from Android Keystore.
4. SHA-256 hash is computed over the original plaintext bytes.
5. Encrypted ciphertext is uploaded to IPFS via Pinata, returning a CID.
6. The SHA-256 hash and CID are sent to the `KYCRegistry.sol` smart contract on Ethereum Sepolia.
7. Verification status is monitored and mirrored in Supabase.

---

## SECTION 2: CRYPTOGRAPHY & SECURITY

### Q8: Why AES-256-GCM instead of AES-CBC?
**Answer:** AES-CBC requires separate message authentication (such as HMAC) to prevent padding oracle attacks and bit-flipping tampering. **AES-GCM (Galois/Counter Mode)** is an Authenticated Encryption with Associated Data (AEAD) scheme. It provides both confidentiality and cryptographic integrity in a single pass, appending a 128-bit authentication tag. If an attacker tampers with even one bit of the ciphertext, decryption immediately throws an `AEADBadTagException`.

### Q9: How are cryptographic keys generated and stored on the Android phone?
**Answer:** Keys are generated using Android's hardware-backed **`AndroidKeyStore`** provider via `KeyGenParameterSpec.Builder`. The key is configured with `PURPOSE_ENCRYPT | PURPOSE_DECRYPT`, `BLOCK_MODE_GCM`, and `ENCRYPTION_PADDING_NONE`. The key material is generated inside the device's Trusted Execution Environment (TEE) or StrongBox Keymaster, meaning the raw key bytes can **never** be exported or extracted by malware or root access.

### Q10: How does SHA-256 prove document authenticity?
**Answer:** SHA-256 is a one-way cryptographic hash function with the property of **pre-image resistance** and **collision resistance**. In BlockID:
1. Citizen generates `H_orig = SHA-256(Document)` during upload.
2. `H_orig` is permanently recorded in the `KYCRegistry.sol` smart contract.
3. When a verifier inspects the document, the verifier computes `H_verify = SHA-256(ReceivedDocument)`.
4. If `H_verify == H_orig`, the document is mathematically identical to what was certified on-chain. If a single pixel or character was altered, the avalanche effect results in a completely different hash, immediately triggering `TAMPER_DETECTED`.

### Q11: What is an Initialization Vector (IV) and how is it handled in your app?
**Answer:** In AES-GCM, the IV (nonce) ensures that encrypting identical documents produces completely different ciphertexts. Using the same IV twice with the same key breaks GCM security. Our `DocumentEncryptionService` generates a cryptographically secure random 12-byte IV for every encryption operation using `SecureRandom`. The 12-byte IV is prepended to the ciphertext so the decrypter can extract it, while the key remains safely inside Keystore.

### Q12: How does BlockID prevent Insecure Direct Object References (IDOR)?
**Answer:** We prevent IDOR at the database and API gateway layers using **Supabase Row-Level Security (RLS)**. Every database query checks the authenticated user's JWT claim (`auth.uid()`). A user cannot query or approve another user's `kyc_submissions` or `access_requests` because PostgreSQL policies enforce `WHERE user_id = auth.uid()`. Additionally, smart contracts check `msg.sender == owner`.

### Q13: What does `network_security_config.xml` do in your app?
**Answer:** It enforces strict Transport Layer Security (TLS 1.3) and **completely disables cleartext HTTP traffic** (`cleartextTrafficPermitted="false"`). It also pins trust anchors to system CA certificates for specific domains used by our backend (`supabase.co`, `pinata.cloud`, `alchemy.com`, `publicnode.com`, `sepolia.org`, `etherscan.io`), preventing Man-in-the-Middle (MitM) attacks.

### Q14: Why is `android:allowBackup="false"` set in AndroidManifest.xml?
**Answer:** When `allowBackup` is true, an attacker with physical access to an unlocked phone could run `adb backup` and dump the private sandbox storage (DataStore preferences, cached tokens) onto a laptop. Disabling backup ensures that Android OS blocks ADB extraction.

---

## SECTION 3: SMART CONTRACTS & BLOCKCHAIN

### Q15: What smart contracts exist in BlockID and what are their responsibilities?
**Answer:** 
1. **`KYCRegistry.sol`**: Maintains identity records mapped by `recordId`. Stores `owner`, `documentType`, `documentHash` (bytes32), `ipfsCid`, `timestamp`, and `isVerified`.
2. **`KYCAccessControl.sol`**: Implements fine-grained access control. Stores access requests, citizen approvals, granular permission bitmasks, expiration timestamps, and revocations.
3. **`AuditTrail.sol`**: An append-only audit ledger recording every verification and data access event (`DOCUMENT_SUBMITTED`, `PERMISSION_GRANTED`, `DOCUMENT_ACCESSED`, `PERMISSION_REVOKED`).

### Q16: How is access permission granted on the blockchain?
**Answer:** When a citizen approves a verification request, the client executes `grantAccess(recordId, verifierAddress, scopeBitmask, durationSeconds)` on `KYCAccessControl.sol`. The contract checks that `msg.sender == recordOwner`, sets `isActive = true`, and calculates `expiresAt = block.timestamp + durationSeconds`.

### Q17: How is access revoked, and why is revocation instantaneous?
**Answer:** The citizen calls `revokeAccess(recordId, verifierAddress)` on `KYCAccessControl.sol`. The smart contract sets `isActive = false` and `revokedAt = block.timestamp`. Any subsequent call to `hasAccess(recordId, verifierAddress)` immediately returns `false`. Concurrently, Supabase updates the permission record to `REVOKED`. The verifier's subsequent query to inspect the document is rejected with `ACCESS DENIED (403)`.

### Q18: What is a permission scope bitmask?
**Answer:** Instead of giving verifiers all-or-nothing access, permissions are scoped using a bitmask:
- Bit 0: Identity metadata (Name, BlockID ID)
- Bit 1: KYC verification status (VERIFIED / REJECTED)
- Bit 2: Document authenticity (SHA-256 match confirmation)
- Bit 3: Residential address
- Bit 4: Raw document access
This enforces the **Principle of Minimum Necessary Privilege**. A bank opening an account might receive Bits 0, 1, and 2, but have Bits 3 and 4 explicitly denied.

### Q19: What is the Ethereum ABI and how does your Android app encode transactions?
**Answer:** ABI stands for **Application Binary Interface**. It defines the standard way to encode function calls and argument payloads into raw bytecode for the Ethereum Virtual Machine (EVM). Our `EthereumAbiEncoder.kt` computes the Keccak-256 hash of the function signature (e.g. `registerKYCRecord(string,string,bytes32,string)`), takes the first 4 bytes as the function selector, and encodes arguments into 32-byte padded words according to EVM specifications.

### Q20: How does the app interact with Ethereum without running a full node on the phone?
**Answer:** The app connects to the Ethereum Sepolia network via **JSON-RPC over HTTPS** using high-availability RPC node providers (`Alchemy`, `PublicNode`, `rpc.sepolia.org`, `Tenderly`). Read calls use `eth_call` or `eth_blockNumber`, while state-modifying transactions are dispatched using `eth_sendRawTransaction`.

---

## SECTION 4: ANDROID CLIENT & SOFTWARE ENGINEERING

### Q21: What architecture pattern does the Android client follow?
**Answer:** The client follows **Modern Android Architecture (MVVM + Clean Architecture)**:
- **Presentation Layer:** Jetpack Compose UI + StateFlow + ViewModels (`@HiltViewModel`).
- **Domain Layer:** Pure Kotlin UseCases (`ValidateDocumentUseCase`, `RegisterKycOnBlockchainUseCase`, `VerifyDocumentIntegrityUseCase`) encapsulating single business rules.
- **Data Layer:** Repositories (`KycRepositoryImpl`, `BlockchainRepositoryImpl`, `AccessRepositoryImpl`) coordinating between local DataStore, Supabase Ktor HTTP client, and Ethereum RPC services.

### Q22: Why Jetpack Compose instead of XML layouts?
**Answer:** Jetpack Compose is Android's modern declarative UI toolkit. It eliminates boilerplate XML layouts and `findViewById`, reduces UI state bugs by modeling UI as a pure function of state (`State<T>`), simplifies dark/light mode transitions, and provides built-in Material 3 styling and animations.

### Q23: Why Ktor Client instead of Retrofit?
**Answer:** Ktor is a modern, lightweight, multiplatform HTTP client built natively for Kotlin Coroutines and Kotlinx Serialization. It provides full control over OkHttp engine configuration, streaming request bodies, and custom serialization pipelines without requiring heavy annotation processors.

### Q24: How does Hilt / Dependency Injection work in this app?
**Answer:** Hilt provides compile-time dependency injection built on top of Dagger. We define modules (`AppModule`, `NetworkModule`, `CryptoModule`, `BlockchainModule`, `AccessModule`) with `@Provides` and `@Singleton` annotations. Hilt injects singletons (like `SessionManager`, `WalletConnector`, `DocumentEncryptionService`) directly into ViewModels via constructor injection (`@Inject`).

### Q25: How does the application survive screen rotation or process death?
**Answer:** ViewModels persist across configuration changes (such as device rotation) through Android's `ViewModelStore`. Critical navigation arguments (e.g. `recordId`, `ipfsCid`) are preserved in `SavedStateHandle`. UI state is exposed via `StateFlow` with `SharingStarted.WhileSubscribed(5000)`, preventing unnecessary recalculation while preserving state during transient recreations.

### Q26: Why was Room DB removed and how is offline state handled?
**Answer:** During the Phase 7 audit, Room DB dependencies were found in `build.gradle.kts` without any active entities or DAOs. Rather than bloating APK size and build times with unused dependencies, we followed the specification: removed unused Room dependencies and documented our lean persistence architecture. Lightweight user preferences are persisted via **Jetpack DataStore**, while session states and cryptographic keys are maintained securely in memory and Android Keystore.

### Q27: How is Biometric Authentication implemented?
**Answer:** We use the official `androidx.biometric.BiometricPrompt` API. When the user launches the app or approves a sensitive verification request, `BiometricPrompt.authenticate()` is invoked. The system checks `BiometricManager.Authenticators.BIOMETRIC_STRONG`. The biometric data (fingerprint or face) is processed exclusively by the device's secure hardware; the application never receives or stores raw biometric images.

---

## SECTION 5: ACCESS CONTROL & VERIFIER WORKFLOW

### Q28: How does a Verifier discover or query a Citizen?
**Answer:** A Verifier searches for a Citizen using either:
1. The Citizen's public BlockID ID (e.g. `BID-94A2B81F`).
2. Scanning a temporary Citizen QR token.
The verifier does **not** see the citizen's document upon searching. They must initiate an `AccessRequest` specifying the purpose, duration, and required scope fields.

### Q29: What is a Temporary Verification QR Token?
**Answer:** A Temporary QR Token (e.g. `QR-DEMO-84A291`) is an opaque, ephemeral string generated on the citizen's phone that expires in 5 minutes. It contains zero PII or private keys. When scanned by a verifier, it acts as a short-lived lookup handle to establish an access request session.

### Q30: What happens if a Verifier attempts to access an unapproved document?
**Answer:** The request fails at two levels:
1. **API Gateway / PostgreSQL Level:** Supabase RLS policies block the query because no active matching `access_permissions` record exists for that verifier and user.
2. **Smart Contract Level:** `KYCAccessControl.sol`'s `hasAccess()` returns `false`, preventing the verifier from obtaining authorization proofs.
The system displays `ACCESS DENIED (403)` and logs an unauthorized access attempt.

### Q31: What is the difference between "Document Authenticity" and "Raw Document"?
**Answer:** 
- **Document Authenticity:** The verifier receives a cryptographic attestation confirming that the document hash matches the immutable on-chain record, and that an authorized issuer has stamped it. The verifier **never downloads or sees the actual document image**.
- **Raw Document:** The verifier is granted access to download and decrypt the original document file. In BlockID, this is restricted and disabled by default under the principle of data minimization.

### Q32: What happens when an access permission expires?
**Answer:** Every permission has an `expiresAt` timestamp. Both the smart contract (`block.timestamp > expiresAt`) and the Android client (`permission.effectiveStatus`) automatically evaluate expired permissions as inactive. The verifier's access is automatically revoked without requiring manual citizen intervention.

---

## SECTION 6: TESTING, PERFORMANCE & RELEASE

### Q33: How many unit tests does the project have and what is the pass rate?
**Answer:** The project has **87 unit tests** across 19 test suites, covering navigation, preferences, access models, view models, permission scopes, authentication, Ethereum ABI encoding, wallet connection, blockchain repository, document encryption, SHA-256 hashing, and KYC document validation. All 87 tests pass with a **100% pass rate** (0 failures, 0 errors, 0 skipped).

### Q34: How did you test release minification and obfuscation?
**Answer:** We executed `./gradlew assembleRelease`, which runs **R8 / ProGuard** code shrinking and resource optimization. R8 shrunk the compiled APK from 23 MB (debug) to **3.6 MB (release)**. We verified that our data transfer objects (DTOs) annotated with `@Serializable` remain un-obfuscated through ProGuard keep rules, preventing JSON parsing crashes in release builds.

### Q35: How does the application handle offline mode?
**Answer:** When offline, the app detects lack of network connectivity. Local preferences (theme, onboarding state, biometric settings) continue to function from DataStore. For operations requiring cloud or blockchain connectivity (KYC submission, live verification), the app displays user-friendly error banners with retry options, never crashing or displaying misleading "success" indicators.

### Q36: What is the purpose of `KycUploadWorker`?
**Answer:** `KycUploadWorker` is an Android `CoroutineWorker` integrated with `WorkManager`. It handles background retry logic with exponential backoff constraints (`NetworkType.CONNECTED`, max 3 attempts) in case a user loses connectivity or closes the app during a file upload.

### Q37: How did you test on a physical device versus an emulator?
**Answer:** The application was validated on a physical **Redmi Note 13 (Android 14 / HyperOS)**. Physical testing is mandatory because:
1. Hardware Keystore behavior and StrongBox backing differ from the emulator.
2. Physical fingerprint hardware tests real enrollment, rejection, and cancellation callbacks.
3. Real camera and SAF document picking test physical storage permissions and memory constraints.
4. Physical network switching (Wi-Fi to 4G/5G) tests connection recovery.

### Q38: What is the startup time and performance profile of the app?
**Answer:** Cold startup time on a physical Redmi Note 13 is approximately **800ms** to first interactive frame. The APK size is 3.6 MB, memory consumption is ~65MB during regular browsing and peaks at ~95MB during 2MB document encryption/hashing, returning immediately to baseline after garbage collection.

---

## SECTION 7: CRITICAL SCENARIO & ATTACK ANALYSIS

### Q39: What if someone intercepts the IPFS CID? Can they steal my identity?
**Answer:** No. Even if an attacker obtains the CID and downloads the payload from IPFS, they only receive ciphertext encrypted with AES-256-GCM. The encryption key is locked inside the citizen's Android Hardware Keystore and was never transmitted to IPFS. Without the key, the ciphertext is computationally infeasible to decrypt.

### Q40: What if a malicious user submits a forged document with an authentic-looking hash?
**Answer:** A citizen cannot arbitrarily invent a hash and claim it is verified. When a document is submitted, its verification status begins as `PENDING_REVIEW`. Only authorized verification institutions or certified oracles can execute `verifyKYCRecord()` on `KYCRegistry.sol` to transition the on-chain status to `VERIFIED`.

### Q41: What if a verifier takes a screenshot of the citizen's data?
**Answer:** While technical watermarking and Android `FLAG_SECURE` can prevent screenshots inside the app, the primary architectural protection is **Data Minimization**. Because verifiers only receive binary attestations (e.g. Age >= 18: TRUE; Identity Valid: TRUE) without raw documents or addresses, there is minimal sensitive data available to capture or leak.

### Q42: What happens if an Ethereum RPC node goes down during a transaction?
**Answer:** `BlockchainConfig.kt` implements a list of multiple fallback RPC endpoints (Alchemy, PublicNode, Sepolia.org, Tenderly). The RPC service catches `IOException` or HTTP 5xx errors and retries against the next endpoint in the list before returning a recoverable failure to the ViewModel.

### Q43: What prevents the citizen from revoking access immediately after obtaining a loan or service fraudulently?
**Answer:** While citizens can revoke ongoing access to their data, the **Audit Trail** permanently and immutably records that access was granted and inspected at block number $N$ at timestamp $T$. The institution retains the cryptographic transaction receipt proving that valid KYC was satisfied at the time the agreement was executed.

### Q44: What are the three most significant limitations of your current implementation?
**Answer:** 
1. **Public Testnet Gas Latency:** Relying on Ethereum Sepolia public testnet introduces 12-second block intervals and testnet faucet requirements.
2. **WorkManager IPC Limit:** Android WorkManager's 10KB Data limit requires local file caching for interrupted background uploads.
3. **Pinata IPFS Dependency:** While IPFS is decentralized, pinning is coordinated via Pinata to prevent cache garbage collection.

### Q45: If you were given 3 months to scale this project into a production startup, what would you add?
**Answer:** 
1. **Account Abstraction (ERC-4337):** Implement smart contract wallets so users never see gas fees or seed phrases.
2. **Zero-Knowledge Proofs (zk-SNARKs):** Allow citizens to prove identity predicates (e.g. credit score range, age eligibility) with zero information leakage.
3. **Layer-2 Rollup Deployment:** Deploy on Arbitrum or Polygon zkEVM for sub-cent transaction fees and sub-second finality.
4. **W3C Verifiable Credentials & DIDs:** Standardize claims format to achieve global interoperability with government identity systems.
