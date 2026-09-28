# BLOCKID — DEPLOYMENT & ENVIRONMENT SETUP GUIDE

**Target Network:** Ethereum Sepolia Testnet (Chain ID: 11155111)  
**Backend:** Supabase Managed Cloud (PostgreSQL + Edge Functions)  
**Storage Cluster:** Pinata IPFS (Decentralized Pinning Service)  
**Mobile Distribution:** Android APK / AAB (minSdk 26, compileSdk 36)  

---

## 1. Prerequisites & Tooling

To deploy or rebuild BlockID components, ensure the following tools are available:
1. **Android Build Environment:**
   - Android Studio Ladybug / Meerkat (bundled with Android SDK 36)
   - Java 17 / Java 21 / Java 25 (Android Studio JBR recommended)
   - Android SDK Platform 36, Build-Tools 36.0.0
2. **Blockchain Development Environment:**
   - Node.js v18+ & npm / pnpm
   - Hardhat (`npm install --save-dev hardhat`)
   - Ethereum Sepolia testnet ETH from faucets (`sepoliafaucet.com`, `cloud.google.com/application/web3/faucet/ethereum/sepolia`)
3. **Cloud & Storage:**
   - Supabase CLI (`supabase`)
   - Pinata API keys (`PINATA_API_KEY`, `PINATA_SECRET_KEY`)

---

## 2. Smart Contract Deployment (Ethereum Sepolia)

Smart contract Solidity source files are located in `blockchain/contracts/`:
- `KYCRegistry.sol`: Registers document hashes, IPFS CIDs, and metadata.
- `KYCAccessControl.sol`: Manages permission grants, duration expirations, and revocations.
- `AuditTrail.sol`: Append-only event logging for all verification actions.

### 2.1 Deployment Steps via Hardhat
```bash
cd blockchain

# 1. Install dependencies
npm install

# 2. Configure environment variables in blockchain/.env:
# SEPOLIA_RPC_URL="https://eth-sepolia.g.alchemy.com/v2/YOUR_ALCHEMY_KEY"
# PRIVATE_KEY="0x..." # Deployment testnet wallet (funded with Sepolia ETH)
# ETHERSCAN_API_KEY="YOUR_ETHERSCAN_KEY"

# 3. Compile contracts
npx hardhat compile

# 4. Deploy to Sepolia
npx hardhat run scripts/deploy.js --network sepolia
```

### 2.2 Updating Client Configuration
After deployment, update contract addresses in:
`app/src/main/java/com/blockid/app/feature/blockchain/data/BlockchainConfig.kt`:
```kotlin
object BlockchainConfig {
    var kycRegistryAddress: String = "0x<YOUR_DEPLOYED_ADDRESS>"
    var kycAccessControlAddress: String = "0x<YOUR_DEPLOYED_ADDRESS>"
    var auditTrailAddress: String = "0x<YOUR_DEPLOYED_ADDRESS>"
}
```

---

## 3. Supabase Backend Deployment

### 3.1 Applying Database Migrations
Migrations are in `supabase/migrations/`:
```bash
# Login to Supabase CLI
supabase login

# Link your remote Supabase project
supabase link --project-ref <your-project-id>

# Push migrations to remote database
supabase db push
```

### 3.2 Deploying Edge Functions
Functions are located in `supabase/functions/`:
- `verify-blockchain-tx`: Validates transaction receipts on Sepolia.
- `issue-verification-token`: Generates short-lived citizen QR verification tokens.
- `audit-event-logger`: Records immutable audit events.

```bash
# Deploy all functions
supabase functions deploy verify-blockchain-tx
supabase functions deploy issue-verification-token
supabase functions deploy audit-event-logger
```

### 3.3 Client Supabase Configuration
Update endpoints in `app/src/main/java/com/blockid/app/feature/kyc/data/remote/SupabaseKycConfig.kt`:
```kotlin
open class SupabaseKycConfig {
    open val supabaseUrl: String = "https://<your-project>.supabase.co"
    open val supabaseAnonKey: String = "<your-anon-public-key>"
}
```

---

## 4. Android APK & AAB Compilation

All commands should be executed from the project root (`e:\APP-project-v2.0`):

### 4.1 Debug APK (Development & Testing)
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat assembleDebug
```
Output:
`app/build/outputs/apk/debug/app-debug.apk` (~23.0 MB)

### 4.2 Signed Release APK (Physical Device Demo)
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat assembleRelease
```
Output:
`app/build/outputs/apk/release/app-release.apk` (~3.6 MB)

### 4.3 Production App Bundle (AAB for Google Play)
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat bundleRelease
```
Output:
`app/build/outputs/bundle/release/app-release.aab` (~6.9 MB)

---

## 5. Physical Device Installation (Redmi Note 13 / Any Android Phone)

Connect device via USB with **USB Debugging** enabled:

```bash
# 1. Verify device connection
adb devices

# 2. Install signed release APK
adb install -r app/build/outputs/apk/release/app-release.apk

# 3. Launch application directly
adb shell am start -n com.blockid.app/.MainActivity
```
