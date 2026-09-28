# BLOCKID — PHASE 4 IMPLEMENTATION PROMPT

## ETHEREUM + SOLIDITY + HARDHAT + SEPOLIA + ALCHEMY + WALLET + ON-CHAIN AUDIT

You are continuing the existing BlockID Android application.

DO NOT restart the project.

DO NOT replace the existing Android architecture.

DO NOT redesign the application from scratch.

Preserve:

* Phase 1 design system
* Phase 2 authentication
* Phase 2 biometric security
* Phase 3 KYC pipeline
* Supabase architecture
* IPFS integration
* AES-256-GCM encryption
* SHA-256 hashing
* existing navigation
* existing UI components

This phase adds the BLOCKCHAIN LAYER.

==================================================

1. PRIMARY OBJECTIVE
   ==================================================

Connect the existing KYC system to an Ethereum-compatible blockchain.

The final flow must become:

ANDROID
↓
KYC DOCUMENT
↓
AES-256-GCM ENCRYPTION
↓
SHA-256 HASH
↓
IPFS
↓
CID
↓
BLOCKCHAIN TRANSACTION
↓
KYC REGISTRY
↓
AUDIT TRAIL
↓
SUPABASE METADATA
↓
ANDROID STATUS

The blockchain must store only the minimum information necessary for:

* integrity verification
* identity association
* verification records
* access permissions
* auditability

NEVER store raw KYC documents on-chain.

==================================================
2. BLOCKCHAIN NETWORK
=====================

Development network:

Ethereum Sepolia testnet.

Do NOT use Ethereum mainnet during development.

The application must clearly display:

Network:
Sepolia Testnet

Never make the UI imply that a testnet transaction is a production transaction.

Architecture must allow changing the network later through configuration.

==================================================
3. RPC
======

Use:

Alchemy

for RPC access.

RPC credentials must NOT be hardcoded throughout the application.

Create centralized blockchain configuration.

Server-side privileged operations must use server-side secrets.

Public RPC configuration may be exposed only when technically safe.

==================================================
4. SMART CONTRACT ARCHITECTURE
==============================

Create three logical contracts:

1. KYCRegistry
2. AccessControl
3. AuditTrail

Keep contracts simple enough to explain during an engineering project viva.

Avoid unnecessary complexity.

==================================================
5. KYC REGISTRY
===============

Purpose:

Store proof that a KYC document/identity record existed at a specific time.

Conceptual record:

KYCRecord

Fields:

recordId
owner
documentHash
ipfsCid
timestamp
status
version

Do not store:

name
phone number
Aadhaar number
PAN number
passport number
document contents
encrypted document
encryption keys
private keys

Only minimum verification metadata.

==================================================
6. KYC REGISTRY FUNCTIONS
=========================

Design functions similar to:

registerKYC(...)
updateKYCStatus(...)
getKYC(...)
verifyDocumentHash(...)
revokeKYC(...)

Use appropriate access restrictions.

Do not allow arbitrary users to mark themselves:

VERIFIED

Define authorized verifier/admin roles.

==================================================
7. EVENTS
=========

Emit events for important changes.

Examples:

KYCRegistered
KYCStatusUpdated
KYCRevoked

Events should include only safe metadata.

Example:

recordId
owner
hash
CID
timestamp

Do not emit sensitive personal data.

==================================================
8. ACCESS CONTROL CONTRACT
==========================

Purpose:

Allow an identity owner to control which institution/verifier can access the associated verification information.

Conceptual permission:

owner
requester
recordId
permission
createdAt
expiresAt
status

Possible states:

PENDING
GRANTED
DENIED
REVOKED
EXPIRED

==================================================
9. ACCESS CONTROL FUNCTIONS
===========================

Implement functions conceptually similar to:

requestAccess(...)
approveAccess(...)
denyAccess(...)
revokeAccess(...)
hasAccess(...)
getPermission(...)

Only the identity owner should be able to approve/revoke their access.

==================================================
10. AUDIT TRAIL CONTRACT
========================

Record important security events.

Examples:

KYC_REGISTERED
ACCESS_REQUESTED
ACCESS_GRANTED
ACCESS_DENIED
ACCESS_REVOKED
VERIFICATION_UPDATED

Each event should contain:

eventId
actor
recordId
eventType
timestamp
transaction reference where applicable

Do not store unnecessary personal information.

==================================================
11. SMART CONTRACT SECURITY
===========================

Follow secure Solidity practices.

Use:

* latest stable compatible Solidity version
* custom errors where appropriate
* events
* access control
* input validation
* checks-effects-interactions where applicable
* reentrancy protection when actually necessary
* sensible visibility modifiers
* no tx.origin authentication
* no arbitrary delegatecall
* no unsafe external calls

Do not add security libraries simply for appearance.

Use OpenZeppelin components where appropriate.

==================================================
12. ACCESS ROLES
================

Define clear roles.

Possible roles:

OWNER
VERIFIER
ADMIN

Do not give every user admin privileges.

The application should distinguish:

Identity owner

Verifier/institution

System administrator

==================================================
13. SMART CONTRACT TESTING
==========================

Create comprehensive Hardhat tests.

Test:

KYC registration
Duplicate record
Invalid hash
Invalid CID
Owner permissions
Verifier permissions
Status changes
Unauthorized status update
Access request
Access approval
Access denial
Access revocation
Expired permission
Audit event creation
Unauthorized calls

Include negative tests.

Do not test only successful scenarios.

==================================================
14. HARDHAT PROJECT
===================

Create/maintain a clean Hardhat structure.

Example:

blockchain/
contracts/
KYCRegistry.sol
AccessControl.sol
AuditTrail.sol

scripts/
deploy.ts
verify.ts

test/
KYCRegistry.test.ts
AccessControl.test.ts
AuditTrail.test.ts

hardhat.config.ts

Use TypeScript if consistent with the existing project.

Do not introduce a second incompatible Solidity tooling system.

==================================================
15. DEPLOYMENT
==============

Create deployment scripts for:

Sepolia

Deployment should output:

contract address
network
deployment block
transaction hash

Store deployed addresses in a controlled configuration file.

Do not manually paste addresses throughout Android code.

==================================================
16. CONTRACT ADDRESS MANAGEMENT
===============================

Create environment/configuration:

SEPOLIA_KYC_REGISTRY_ADDRESS
SEPOLIA_ACCESS_CONTROL_ADDRESS
SEPOLIA_AUDIT_TRAIL_ADDRESS

Keep configuration centralized.

Never hardcode the same address in multiple files.

==================================================
17. CONTRACT VERIFICATION
=========================

Provide a script for contract verification on the appropriate block explorer.

Verification should happen only after deployment.

Do not claim a contract is verified unless the verification actually succeeds.

==================================================
18. WALLET CONNECTION
=====================

Integrate Android wallet connectivity using:

Reown AppKit / WalletConnect-compatible technology.

The user should be able to:

Connect wallet
View connected address
Disconnect wallet

Display:

0x12AB...89CD

Never display:

private key
seed phrase

Never request a seed phrase.

==================================================
19. WALLET SCREEN
=================

Create a premium wallet screen.

State 1:

Wallet not connected

Title:

"Connect your wallet"

Description:

"Use your wallet to associate your BlockID identity with blockchain records."

Button:

Connect wallet

State 2:

Connected

Display:

Wallet address
Network
Connection status

Actions:

Copy address
Disconnect

==================================================
20. NETWORK VALIDATION
======================

Before blockchain operations:

verify selected network.

Expected:

Sepolia

If wrong network:

show:

"Wrong network"

"Switch to Sepolia to continue."

Provide:

Switch network

if supported by the wallet integration.

Do not silently submit transactions on an unintended network.

==================================================
21. KYC → BLOCKCHAIN PIPELINE
=============================

Connect Phase 3 to Phase 4.

Final workflow:

User submits KYC
↓
Document validated
↓
AES-256 encrypted
↓
SHA-256 hash generated
↓
Encrypted file uploaded to IPFS
↓
CID returned
↓
User reviews blockchain record
↓
Wallet transaction requested
↓
User approves transaction
↓
KYCRegistry.registerKYC()
↓
Transaction submitted
↓
Transaction pending
↓
Blockchain confirmation
↓
Supabase metadata updated
↓
AuditTrail event
↓
UI shows completed

==================================================
22. IMPORTANT TRANSACTION PRINCIPLE
===================================

The Android application must NEVER pretend a transaction succeeded before blockchain confirmation.

States:

PREPARING
AWAITING_WALLET
USER_REJECTED
SUBMITTED
PENDING
CONFIRMED
FAILED

Do not simplify these into:

SUCCESS

until confirmation is received.

==================================================
23. TRANSACTION UI
==================

Create:

BlockchainTransactionScreen

Visual timeline:

Prepare record
↓
Wallet confirmation
↓
Transaction submitted
↓
Waiting for confirmation
↓
Blockchain confirmed

Show:

Network
Contract
Transaction hash
Status

==================================================
24. USER WALLET APPROVAL
========================

Before the wallet request:

Show confirmation:

"Register your KYC verification record?"

Display:

Document:
PAN

Integrity hash:
7ae4...21f0

IPFS CID:
bafy...8x2

Network:
Sepolia

Then:

Confirm in wallet

The user must understand what they are approving.

==================================================
25. GAS
=======

The application should explain:

"Sepolia test ETH is required to submit this transaction."

Do not ask users for real ETH during development.

Do not build a fake gas balance.

If balance is insufficient:

show:

"Insufficient Sepolia test ETH."

Provide a developer/demo-friendly path to obtain test ETH where appropriate.

==================================================
26. TRANSACTION HASH
====================

After submission:

show shortened hash:

0x8a72...91cd

Actions:

Copy

Open explorer

Use the correct Sepolia explorer.

Do not fabricate links.

==================================================
27. BLOCK EXPLORER
==================

Create:

TransactionDetailsScreen

Display:

Transaction hash
Block number
Timestamp
From
To
Network
Status

Provide:

View on Sepolia explorer

The URL should be generated from the actual transaction hash and configured network.

==================================================
28. SUPABASE SYNCHRONIZATION
============================

After blockchain confirmation:

update:

blockchain_transactions

and relevant KYC records.

Store:

transaction_hash
network
contract_address
block_number
record_id
status
confirmed_at

Do not let Android arbitrarily mark:

confirmed

The backend should verify transaction state where appropriate.

==================================================
29. BLOCKCHAIN TRANSACTION TABLE
================================

Create:

blockchain_transactions

Fields:

id
user_id
record_id
network
contract_address
transaction_hash
block_number
status
gas_used
created_at
submitted_at
confirmed_at

Use appropriate indexes.

==================================================
30. BLOCKCHAIN RECORD TABLE
===========================

Create:

blockchain_records

Fields:

id
user_id
kyc_submission_id
contract_address
record_id
document_hash
ipfs_cid
transaction_id
created_at

Do not duplicate sensitive personal data.

==================================================
31. HASH VERIFICATION
=====================

Implement a verification feature.

User can select:

Verify document integrity

System:

retrieve permitted document
↓
calculate hash
↓
retrieve blockchain hash
↓
compare

Result:

MATCH

or:

MISMATCH

Do not display:

"Blockchain verified"

unless an actual comparison happened.

==================================================
32. VERIFICATION UI
===================

Create:

IntegrityVerificationScreen

Display:

Document

Stored blockchain hash:
7ae4...21f0

Calculated hash:
7ae4...21f0

Result:

INTEGRITY VERIFIED

If mismatch:

INTEGRITY MISMATCH

Explain:

"The current document does not match the hash recorded on the blockchain."

==================================================
33. AUDIT TRAIL
===============

Every important blockchain operation should have an audit record.

Examples:

KYC_REGISTERED
ACCESS_REQUESTED
ACCESS_GRANTED
ACCESS_REVOKED
KYC_STATUS_CHANGED

Store safe metadata only.

==================================================
34. ACTIVITY SCREEN INTEGRATION
===============================

Update Phase 2 Activity screen.

Activity should combine:

Supabase events
Blockchain events
KYC events

Examples:

KYC submitted
IPFS storage completed
Blockchain record created
Transaction confirmed
Access request received

Use timestamps from actual sources.

==================================================
35. TRANSACTION DETAIL UX
=========================

Use a premium bottom sheet/detail screen.

Sections:

Status

Transaction

Network

Block

Contract

Timestamp

Gas

Actions

Copy hash
View explorer

Keep the screen simple.

==================================================
36. WALLET SECURITY
===================

The Android app must never:

store private keys
request seed phrases
send seed phrases to backend
log wallet secrets
send private keys to Supabase

The wallet provider handles signing.

The application receives only the necessary public wallet information and transaction result.

==================================================
37. WALLET SESSION
==================

Separate:

BlockID authentication

from:

Blockchain wallet connection.

A user can be authenticated to BlockID without a wallet.

A wallet is required only for blockchain operations that require user signing.

Do not make wallet connection mandatory for every screen unless product requirements explicitly require it.

==================================================
38. USER EXPERIENCE
===================

If wallet is not connected and user reaches a blockchain operation:

show:

"Wallet connection required"

Button:

Connect wallet

Do not crash.

==================================================
39. TRANSACTION FAILURE
=======================

Handle:

user rejects transaction
wrong network
insufficient gas
RPC failure
contract revert
timeout
wallet disconnected

Example:

"Transaction cancelled"

or:

"Transaction failed"

Provide:

Try again

Do not automatically repeat a transaction without user confirmation.

==================================================
40. CONTRACT REVERT HANDLING
============================

Decode known contract errors.

Convert them into useful messages.

Example:

Raw:
AlreadyRegistered()

UI:

"This KYC record has already been registered."

Do not expose Solidity stack traces.

==================================================
41. BLOCKCHAIN OFFLINE STATE
============================

If RPC unavailable:

"Blockchain connection unavailable."

Actions:

Retry

Do not lose the local submission.

The KYC submission should remain in a recoverable state.

==================================================
42. TRANSACTION RESUMPTION
==========================

If the Android app closes after transaction submission:

On next launch:

check pending blockchain transactions

retrieve status

update UI.

Do not create duplicate blockchain records.

==================================================
43. IDEMPOTENCY
===============

Prevent:

double tapping
duplicate transaction
duplicate record

Use:

client submission ID

and blockchain record identity.

Before creating a new record:

check whether one already exists.

==================================================
44. BACKEND VERIFICATION
========================

Where practical, Supabase Edge Functions should verify transaction results rather than trusting Android-reported confirmation.

Do not trust:

client says transaction succeeded

without independent verification.

==================================================
45. AUDIT TRAIL DESIGN
======================

Create a clean event model.

Example:

AuditEvent:

id
recordId
actor
eventType
timestamp
transactionHash

Do not store raw KYC information.

==================================================
46. ADMIN / VERIFIER ROLE PREPARATION
=====================================

Do not fully build the verifier dashboard yet.

But design contracts and database models to support:

Verifier
Institution
Admin

without requiring a rewrite later.

==================================================
47. SMART CONTRACT ADMINISTRATION
=================================

Admin functions must be limited.

Do not create an unrestricted:

setEverything()

function.

Use explicit role-based permissions.

==================================================
48. CONTRACT UPGRADEABILITY
===========================

Do not introduce upgradeable proxy architecture unless there is a clear requirement.

For this academic project, prioritize:

simplicity
auditability
understandability

Document that deployed contracts are testnet contracts.

==================================================
49. BLOCKCHAIN COST
===================

Optimize storage.

Do not put large strings or documents on-chain.

Store:

hash
CID
IDs
timestamps
status

Keep strings reasonably bounded where practical.

==================================================
50. SECURITY REVIEW — SMART CONTRACTS
=====================================

Perform a security review for:

access control
reentrancy
integer overflow
duplicate records
unauthorized updates
event correctness
input validation
role management
timestamp assumptions
external calls

Run:

Hardhat tests

and static analysis if available.

==================================================
51. TEST CONTRACTS
==================

Required scenarios:

REGISTER:

valid record → success

duplicate record → fail

invalid hash → fail

unauthorized update → fail

STATUS:

authorized verifier → success

unauthorized user → fail

ACCESS:

request → success

owner approve → success

owner revoke → success

unauthorized revoke → fail

AUDIT:

valid event → success

unauthorized event → fail

==================================================
52. ANDROID BLOCKCHAIN REPOSITORY
=================================

Create:

BlockchainRepository

Methods conceptually:

connectWallet()
disconnectWallet()
getWalletAddress()
getNetwork()
registerKyc()
getKycRecord()
verifyHash()
requestAccess()
approveAccess()
revokeAccess()
getTransactionStatus()

Do not expose blockchain implementation details directly to Composables.

==================================================
53. DOMAIN USE CASES
====================

Create:

ConnectWalletUseCase

RegisterKycOnBlockchainUseCase

GetBlockchainRecordUseCase

VerifyDocumentIntegrityUseCase

GetTransactionStatusUseCase

RequestAccessUseCase

ApproveAccessUseCase

RevokeAccessUseCase

Keep business logic out of UI.

==================================================
54. UI STATE
============

Use explicit state models.

BlockchainState:

Disconnected
Connecting
Connected
WrongNetwork
Unavailable

TransactionState:

Idle
Preparing
AwaitingWallet
Rejected
Submitted
Pending
Confirmed
Failed

Do not use multiple booleans like:

isLoading
isConnected
isPending
isSuccess
isError

for the same state machine.

==================================================
55. WALLET CARD
===============

Integrate wallet status into Home and Profile.

Example:

BLOCKCHAIN IDENTITY

Connected

0x12AB...89CD

Sepolia

View wallet

Keep this visually subtle.

Do not turn the app into a crypto wallet.

The primary product remains:

digital identity and KYC.

==================================================
56. KYC CARD UPDATE
===================

Once blockchain registration is confirmed:

KYC card can show:

VERIFIED RECORD

Blockchain registered

Hash:
7ae4...21f0

Do not label the KYC itself:

VERIFIED

unless the actual KYC verification process has occurred.

Distinguish:

Blockchain registered

from:

KYC verified

This distinction is mandatory.

==================================================
57. STATUS DEFINITIONS
======================

Use separate concepts:

Document status

Blockchain status

KYC verification status

Example:

Document:
Securely stored

Blockchain:
Confirmed

KYC:
Pending review

Do not merge all three into one generic status.

==================================================
58. SEPOLIA ONLY IN DEVELOPMENT
===============================

Add environment configuration:

development:
Sepolia

future production:
configurable

Do not accidentally connect to mainnet.

Show network visibly in development.

==================================================
59. PRIVATE KEY RULE
====================

If any development script requires a deployer private key:

store it only in local environment variables or secure secret configuration.

Never commit:

.env
private key
mnemonic
wallet JSON

Add appropriate entries to:

.gitignore

==================================================
60. GITHUB SECURITY
===================

Before completing:

scan repository for:

private keys
mnemonics
API secrets
service-role keys
Pinata tokens
Alchemy secrets

Remove any accidental secrets.

Do not simply hide them with UI.

==================================================
61. DOCUMENTATION
=================

Update:

README.md
ARCHITECTURE.md
SECURITY.md
SMART_CONTRACTS.md
API.md

Document:

contract architecture
network
deployment
wallet flow
transaction lifecycle
storage model
security boundaries
testnet limitations

==================================================
62. VIVA / PROJECT EXPLANATION
==============================

Create:

BLOCKCHAIN_EXPLANATION.md

Explain simply:

Why blockchain is used

What is stored on-chain

What remains off-chain

Why IPFS is used

Why SHA-256 is used

Why AES-256-GCM is used

Why Ethereum Sepolia is used

What smart contracts do

What wallet signing does

How auditability works

This must be understandable to an engineering examiner.

==================================================
63. NO FALSE CLAIMS
===================

Never say:

"Blockchain stores the document."

Correct:

"Blockchain stores verification metadata and integrity references."

Never say:

"IPFS encrypts the document."

Correct:

"The document is encrypted before it is uploaded to IPFS."

Never say:

"Blockchain makes the system completely secure."

Correct:

"Blockchain provides tamper-evident integrity and auditability for the recorded metadata."

==================================================
64. BUILD VALIDATION
====================

Run:

Android build

Android tests

Hardhat compile

Hardhat tests

Contract deployment to Sepolia

Contract verification where configured

Then verify Android integration.

Fix errors.

Do not declare completion with broken builds.

==================================================
65. REAL DEVICE TEST
====================

Test on a physical Android device:

1. Login
2. Biometric unlock
3. Submit KYC
4. Connect wallet
5. Confirm Sepolia network
6. Submit blockchain transaction
7. Confirm transaction
8. Close app
9. Reopen app
10. Verify transaction state
11. Open transaction details
12. Verify hash

The backend must continue working when the laptop is offline.

==================================================
66. FINAL CHECKLIST
===================

[ ] Solidity contracts compile
[ ] Hardhat tests pass
[ ] Contracts deployed to Sepolia
[ ] Contract addresses configured
[ ] Contract verification attempted/successful where configured
[ ] Wallet connection works
[ ] Network detection works
[ ] Wrong network handled
[ ] KYC → IPFS → blockchain flow works
[ ] Transaction state machine works
[ ] Transaction persistence works
[ ] Duplicate transactions prevented
[ ] Blockchain hash verification works
[ ] Audit trail works
[ ] Supabase synchronization works
[ ] Activity screen updated
[ ] No private keys in Android
[ ] No seed phrases requested
[ ] No secrets committed
[ ] APK builds
[ ] Tests pass
[ ] Physical phone tested

==================================================
67. IMPLEMENTATION RULE
=======================

BUILD THIS INCREMENTALLY.

STEP 1
Inspect Phase 3.

STEP 2
Create Solidity contracts.

STEP 3
Write contract tests.

STEP 4
Deploy to local Hardhat network.

STEP 5
Test locally.

STEP 6
Deploy to Sepolia.

STEP 7
Verify contracts.

STEP 8
Implement Android blockchain repository.

STEP 9
Implement wallet connection.

STEP 10
Connect KYC submission to blockchain.

STEP 11
Implement transaction lifecycle.

STEP 12
Implement audit trail.

STEP 13
Integrate activity/history.

STEP 14
Test on physical Android device.

STEP 15
Perform security review.

STEP 16
Build final debug APK.

At every step:

BUILD → TEST → INSPECT → FIX → CONTINUE.

Do not skip failed tests.

==================================================
68. START NOW
=============

Inspect the current repository.

Confirm Phase 3 architecture.

Then begin implementation.

Do not rewrite working authentication/KYC code.

Do not create fake blockchain transactions.

Do not simulate successful wallet confirmations.

Use actual Sepolia testnet transactions once credentials and wallet configuration are available.

If an external credential is missing:

implement the integration correctly,
document the missing configuration,
and continue all work that can be completed without it.

At the end provide:

* files created
* files modified
* contracts created
* deployment addresses
* network
* tests executed
* Android build result
* required credentials
* remaining Phase 4 limitations

Leave the repository clean, compilable, tested, and ready for Phase 5.
