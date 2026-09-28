# BLOCKID — KNOWN LIMITATIONS & FUTURE SCOPE

**Evaluation Standard:** Technical Honesty & Real-World Feasibility  
**Target:** Academic Major Project Evaluation  

---

## 1. Known Architectural & Operational Limitations

### 1.1 Ethereum Testnet (Sepolia) Dependencies
* **Public RPC Reliability:** Free public Ethereum Sepolia RPC endpoints (Alchemy demo, PublicNode, rpc.sepolia.org) experience periodic rate limits and latency spikes (10s to 30s confirmation times).
* **Gas & Faucet Dependency:** Direct on-chain writes require Sepolia testnet ETH. For high-volume production, a Layer-2 rollup (e.g. Arbitrum, Polygon PoS, or Optimism) or Account Abstraction (ERC-4337 bundlers with paymasters) would be required to eliminate gas fees for end users.
* **Smart Contract Defaults:** `BlockchainConfig.kt` includes default fallback contract addresses. In production, these should be dynamically resolved via an ENS domain or remote configuration service.

### 1.2 IPFS Storage Latency & Pinning
* **Pinning Service Reliance:** Decentralized IPFS retrieval through public gateways can suffer from variable propagation delays before files become widely available across the IPFS swarm. Pinata pinning is used to ensure persistent availability, which introduces an external service dependency.
* **Client-Side Encryption:** AES-256-GCM encryption occurs on the mobile device. While fast on modern hardware (<150ms for a 2MB PDF), encrypting large batch documents (>20MB) could cause brief CPU spikes on budget Android devices.

### 1.3 WorkManager Large File Handling
* **10KB IPC Data Limit:** Android WorkManager's `Data.Builder` enforces a strict 10KB payload limit. Transferring raw file bytes to background workers requires local file storage buffers rather than Intent / Data passing. The app utilizes direct in-app coroutines for immediate uploads while WorkManager serves as an offline retry scaffold.

### 1.4 Single-Device Demo Simulation
* **QR Token Scanning:** While the app supports camera scanning, a single-phone demonstration cannot physically scan its own screen. A `[Demo] Simulate Citizen QR Scan` shortcut is provided to allow single-device evaluation committees to test the full verifier request-approval cycle.

---

## 2. Security Considerations & Boundary Delimitations

1. **Rooted Devices:**  
   While Android Hardware Keystore provides hardware-isolated key generation, on compromised or rooted devices with kernel exploits, memory scraping of in-memory plaintext during the brief decrypt operation is a theoretical threat.
2. **SMS OTP Inherent Limits:**  
   Phone OTP authentication relies on standard telecommunications infrastructure. For enterprise production, FIDO2/WebAuthn hardware tokens or Passkeys are recommended over SMS.

---

## 3. Future Scope & Roadmap

1. **Zero-Knowledge Proofs (ZKP):**  
   Implement zk-SNARKs (e.g. Circom / snarkjs) to prove claims such as "Age >= 18" or "Valid Citizen of Country X" without revealing the underlying birth date or passport details.
2. **Account Abstraction (ERC-4337):**  
   Implement smart contract wallets with social recovery and gas sponsorship, completely abstracting private keys, seed phrases, and gas fees from non-crypto users.
3. **Decentralized Identifiers (W3C DID):**  
   Migrate the internal `BID-` identity format to the standard W3C `did:ethr` or `did:ion` specification for cross-border interoperability.
4. **Push Notification Infrastructure:**  
   Deploy Firebase Cloud Messaging (FCM) server hooks to notify citizens of incoming verification requests in real-time when the application is terminated.
