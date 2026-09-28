# MASTER PROMPT — BUILD BLOCKID ANDROID APP

You are Claude Opus 4.6 running inside Google Antigravity. Act as a senior Android architect, senior Kotlin engineer, backend engineer, security engineer, product designer, UX designer, and QA engineer.

Your job is to BUILD the application, not merely describe it.

PROJECT NAME:
BlockID

PROJECT TYPE:
Premium Android application for decentralized KYC verification and secure digital identity management for banking/financial applications.

PRIMARY GOAL:
Build a production-quality Android application with a premium, modern, iPhone-inspired interface while remaining natively Android, technically correct, secure, fast, maintainable, and suitable for a final-year engineering project demonstration.

IMPORTANT:
Do not create a fake UI prototype.
Do not create static mock screens.
Do not hardcode fake backend responses.
Do not build only the frontend.
Build the actual Android application architecture and connect it to the cloud backend.

==================================================

1. NON-NEGOTIABLE TECHNOLOGY STACK
   ==================================================

ANDROID:

* Kotlin
* Jetpack Compose
* Material 3
* MVVM
* Clean Architecture
* Hilt for dependency injection
* Kotlin Coroutines
* Kotlin Flow / StateFlow
* Navigation Compose
* Ktor Client for networking
* Kotlin Serialization
* Room for local/offline state
* Android Keystore
* Android BiometricPrompt
* WorkManager where background work is appropriate
* Coil for image/document previews
* Reown AppKit / WalletConnect-compatible Android integration for wallet connection where required

BACKEND / CLOUD:

* Supabase
* Supabase Authentication
* Supabase PostgreSQL
* Supabase Row Level Security
* Supabase Edge Functions
* Supabase Storage only where needed for non-IPFS auxiliary assets

DECENTRALIZED STORAGE:

* IPFS
* Pinata for IPFS pinning and gateway access

BLOCKCHAIN:

* Ethereum-compatible EVM blockchain
* Sepolia testnet during development/demo
* Solidity
* Hardhat
* Alchemy RPC

NOTIFICATIONS:

* Firebase Cloud Messaging

SOURCE CONTROL:

* Git
* GitHub

SECURITY:

* Android Keystore
* Android BiometricPrompt
* AES-256-GCM for document encryption
* SHA-256 for document integrity hashing
* ECC for secure key exchange / cryptographic identity requirements
* Never expose privileged private keys in the Android app

IMPORTANT STACK RULE:

Do not replace the above stack with Flutter, React Native, Firebase-only architecture, MongoDB, or another framework unless there is a documented technical blocker that makes a specific component impossible.

If a specific dependency is outdated, use the latest stable compatible replacement while preserving the same architectural role.

Do not randomly introduce technologies simply because they are popular.

==================================================
2. CORE PRODUCT CONCEPT
=======================

BlockID is a secure digital identity and KYC verification platform.

The user should be able to:

1. Register/login
2. Verify phone number
3. Unlock the application using device biometrics
4. Create/manage their BlockID identity
5. Connect a crypto wallet
6. Submit KYC documents
7. Encrypt documents
8. Upload encrypted content to IPFS
9. Generate SHA-256 integrity hash
10. Store document verification metadata on blockchain
11. Track KYC verification status
12. View transaction/audit history
13. Control access permissions
14. Grant/revoke access to authorized institutions/verifiers
15. Receive notifications
16. Manage profile and security settings

The app must clearly communicate what is happening at every security step.

==================================================
3. DESIGN DIRECTION — VERY IMPORTANT
====================================

The interface must look like a premium modern consumer-finance application inspired by the design quality and restraint of Apple's current design language.

DO NOT COPY Apple's UI.
DO NOT COPY iOS assets.
DO NOT imitate proprietary Apple screens.
Instead use the following design principles:

* minimal
* premium
* spacious
* calm
* precise
* tactile
* elegant
* high readability
* subtle depth
* smooth transitions
* carefully controlled motion
* excellent typography
* sophisticated spacing
* polished micro-interactions

The result should feel like a serious financial/security product designed by a professional product team.

==================================================
4. ABSOLUTELY AVOID "AI GENERATED DESIGN"
=========================================

This is a strict requirement.

DO NOT use:

* random gradients
* neon purple/blue AI gradients
* excessive cyan
* cyberpunk styling
* glowing cards everywhere
* huge floating blobs
* random glass panels
* excessive blur
* rainbow backgrounds
* random accent colors
* generic SaaS dashboard design
* generic AI startup aesthetics
* visual noise
* excessive 3D decoration
* excessive particles
* fake futuristic HUDs
* excessive shadows
* giant hero typography
* unnecessary decorative illustrations

Do not ask an image-generation model to decide the visual identity.

The visual system must be deliberately designed in code.

==================================================
5. COLOR SYSTEM
===============

Use a restrained professional palette.

PRIMARY:

* deep graphite / near-black
* warm white / off-white
* soft neutral gray
* muted green as the primary trust/security accent

OPTIONAL SECONDARY:

* very restrained muted gold for important identity/verification highlights

DO NOT use:

* bright purple
* neon green
* neon blue
* pink
* rainbow gradients
* "AI blue/purple" color combinations

Use one coherent accent system throughout the application.

The user should feel:

SECURITY
TRUST
PREMIUM
FINANCIAL
MODERN
CALM

not:

GAMING
AI DEMO
CRYPTO MEME
CYBERPUNK

==================================================
6. GLASSMORPHISM
================

Use glassmorphism carefully.

Glass should be:

* subtle
* translucent
* soft
* readable
* functional
* restrained

Use glass surfaces for:

* top navigation
* floating action areas
* selected cards
* dialogs
* bottom sheets
* wallet connection panel
* security confirmation surfaces

Do not make the entire screen glass.

Do not stack multiple glass layers on top of each other unnecessarily.

Use:

* low-opacity surfaces
* controlled blur
* thin borders
* subtle elevation
* strong text contrast

Glass must NEVER reduce readability or accessibility.

The design should look premium even with blur disabled.

==================================================
7. TYPOGRAPHY
=============

Typography must be extremely clean.

Use Android system typography or a highly appropriate modern sans-serif.

Priorities:

* excellent hierarchy
* large readable primary headings
* restrained weight changes
* comfortable line height
* clear financial numbers
* small metadata text
* consistent capitalization

Do not use decorative fonts.

Use typography rather than gradients or decoration to create visual hierarchy.

==================================================
8. SHAPE LANGUAGE
=================

Use:

* rounded rectangles
* carefully controlled corner radii
* soft cards
* pill buttons only when appropriate
* compact icons
* generous spacing

Avoid:

* excessive circles
* huge rounded bubbles
* childish UI
* randomly different corner radii

Create one consistent shape language.

==================================================
9. MOTION / ANIMATION
=====================

Motion must feel expensive and intentional.

Use:

* fade
* scale
* slide
* shared-axis transitions
* spring physics
* subtle parallax where useful
* micro-interactions
* loading transitions
* button feedback
* success confirmation animation
* biometric authentication feedback
* document upload progress
* blockchain confirmation progress

Do NOT use:

* excessive bouncing
* spinning everything
* flashy transitions
* slow cinematic animations that hurt productivity

Animation should generally be fast and responsive.

The application must feel 60fps-class on normal Android hardware.

==================================================
10. APP ENTRY EXPERIENCE
========================

Build a premium startup flow.

Sequence:

1. Native splash screen
2. Minimal BlockID identity mark
3. Subtle entrance animation
4. Session validation
5. Route to appropriate screen

The splash must be short and functional.

Never trap the user in an animation loop.

If data loading fails, provide a useful fallback state.

==================================================
11. AUTHENTICATION FLOW
=======================

Authentication must use:

PHONE NUMBER + OTP

After successful first-time authentication:

Offer:

"Use fingerprint / biometric to unlock BlockID"

Use:

Android BiometricPrompt

Support:

* fingerprint
* supported face biometrics
* device biometric authentication supported by Android

Do not pretend every phone has fingerprint hardware.

Detect biometric availability correctly.

If biometrics are unavailable:

fall back to secure device credential authentication where appropriate.

IMPORTANT:

Biometric authentication should unlock the local application session.

Do NOT store the user's fingerprint data.

The app should never attempt to access raw biometric data.

Store only secure authentication/session state using Android Keystore-backed mechanisms.

==================================================
12. LOGIN SCREEN
================

Create a premium authentication screen.

Elements:

* BlockID logo
* subtle supporting statement
* phone number input
* country code selection
* continue button
* OTP flow
* resend timer
* error states
* biometric unlock option after enrollment
* terms/privacy text

The screen should feel minimal and premium.

Do not overload it.

Example hierarchy:

BLOCKID

"Your identity.
Your access.
Your control."

Phone number

[ Continue ]

After enrollment:

[ Unlock with fingerprint ]

==================================================
13. ONBOARDING
==============

Create a short onboarding flow.

Maximum 3 meaningful screens.

Explain:

1. Secure digital identity
2. User-controlled KYC access
3. Blockchain-backed verification

Use minimal illustration/iconography.

Avoid cartoon graphics.

Allow:

Skip

Get Started

==================================================
14. MAIN APP NAVIGATION
=======================

Use a premium bottom navigation structure.

Suggested primary tabs:

HOME
IDENTITY
ACCESS
ACTIVITY

Profile/security can be accessed from the top-right profile button.

Alternative navigation can be used if UX testing shows a better structure.

Do not overcrowd the bottom navigation.

==================================================
15. HOME / DASHBOARD
====================

The home screen should be the visual centerpiece.

Display:

* greeting
* identity verification status
* BlockID identity card
* KYC status
* recent activity
* active access grants
* security status
* connected wallet status

Example:

"Good afternoon"

"Your identity"

VERIFIED

BlockID ID
BID-XXXX-XXXX

Security
Protected

Recent activity

KYC verified
2 min ago

Bank access granted
Yesterday

Use subtle glass cards.

Financial information must be highly readable.

==================================================
16. DIGITAL IDENTITY SCREEN
===========================

Create a premium digital identity card.

Show:

* profile image/avatar if available
* full name
* BlockID identifier
* verification status
* issue date
* verification status
* wallet address shortened
* QR code for controlled verification if applicable

Include:

"Verified"

"View verification details"

"Share identity"

But sharing must never expose private KYC documents automatically.

==================================================
17. KYC DOCUMENT UPLOAD
=======================

Create a professional document upload flow.

Supported examples:

* Aadhaar
* PAN
* Passport
* Driving Licence
* other supported identity documents

DO NOT assume or hardcode only one country-specific document type if the architecture can support a configurable list.

Flow:

Select document type

↓

Capture / choose document

↓

Preview

↓

Validate

↓

Encrypt

↓

Generate hash

↓

Upload to IPFS

↓

Store blockchain metadata

↓

Create verification record

↓

Show status

==================================================
18. DOCUMENT SECURITY UX
========================

Make the security process understandable.

Show a visual secure-processing sequence:

DOCUMENT SELECTED

↓

ENCRYPTED

↓

INTEGRITY HASH CREATED

↓

UPLOADED TO DECENTRALIZED STORAGE

↓

BLOCKCHAIN RECORD CREATED

↓

KYC SUBMISSION COMPLETE

Use a clean progress timeline.

Do not expose raw encryption keys.

Do not display full sensitive hashes unless useful.

Hashes can be truncated visually with a "view more" option.

==================================================
19. ENCRYPTION
==============

Use AES-256-GCM for encrypted document payloads.

Use strong random nonces/IVs.

Never reuse GCM nonce improperly.

Keys must not be hardcoded.

Use Android Keystore for locally protected secrets/keys where applicable.

If server-side cryptography is used, keep privileged secrets inside Supabase Edge Function secrets.

Do not put Pinata secret keys or blockchain private keys in the Android APK.

==================================================
20. HASHING
===========

Calculate SHA-256 hash for document integrity.

The hash should be generated from a clearly defined canonical encrypted/plain payload depending on the architecture.

Document the exact hashing order.

Make sure Android and backend produce deterministic results.

Add tests to verify hash consistency.

==================================================
21. ECC
=======

ECC should be used deliberately for cryptographic key management / secure key exchange where needed.

Do not add ECC merely to claim that ECC exists.

Document:

* algorithm/curve selected
* why it is used
* where keys are generated
* where private keys are stored
* how key rotation works
* what data is actually protected

If the chosen ECC mechanism is not appropriate for direct file encryption, use ECC for key exchange/key wrapping and AES-GCM for bulk encryption.

==================================================
22. IPFS FLOW
=============

Encrypted KYC document:

Android / secure backend processing

↓

Pinata

↓

IPFS CID returned

Store:

* CID
* document type
* hash
* timestamp
* owner identifier
* verification status

Never upload raw unencrypted KYC documents to public IPFS.

==================================================
23. BLOCKCHAIN FLOW
===================

Use Ethereum-compatible Sepolia testnet during development.

Smart contract should store only minimum required verification metadata.

Example conceptual structure:

KYCRecord:

* owner wallet
* document hash
* IPFS CID
* timestamp
* verification status
* version

Do not store:

* raw Aadhaar
* raw PAN
* passwords
* private keys
* raw documents
* unnecessary personal information

Blockchain is for integrity, ownership/association, verification events, and auditability.

==================================================
24. SMART CONTRACT ARCHITECTURE
===============================

Create clean Solidity contracts.

Suggested contracts:

KYCRegistry
AccessControl
AuditTrail

Requirements:

* events for important state changes
* access restrictions
* input validation
* reentrancy awareness where applicable
* custom errors
* clear comments
* tests using Hardhat
* deployment scripts
* testnet deployment configuration

Do not over-engineer the contracts.

Keep them understandable for an academic project review/viva.

==================================================
25. WALLET CONNECTION
=====================

Support wallet connection using a proper Android-compatible WalletConnect/Reown integration.

Show:

CONNECT WALLET

Connected:

0x12AB...89CD

Network:

Sepolia

Provide:

Copy address
Disconnect
Switch network where supported

Never display a private key.

Never request seed phrases.

==================================================
26. KYC ACCESS CONTROL
======================

Create a dedicated ACCESS screen.

Display:

Pending requests
Active permissions
Expired permissions
Revoked permissions

Example:

ABC Bank
KYC verification request

Requested:
Identity verification
Address verification

Requested on:
18 Sep 2026

Actions:

DENY
ALLOW

When user approves:

Show confirmation sheet:

"Allow this institution to access your verification record?"

Show exactly what is being shared.

Require explicit confirmation.

==================================================
27. ACCESS PERMISSION UX
========================

Never use vague buttons like:

"Continue"

when a security decision is being made.

Use explicit actions:

ALLOW ACCESS
DENY REQUEST
REVOKE ACCESS

Before approval, show:

Organization
Requested data
Duration
Purpose
Current status

==================================================
28. ACTIVITY / AUDIT SCREEN
===========================

Create a polished activity timeline.

Events:

* Login
* KYC submitted
* Document encrypted
* IPFS upload
* Blockchain registration
* Institution access request
* Access granted
* Access revoked
* Verification completed

Each event can display:

icon
event name
timestamp
status

Add transaction detail screen.

==================================================
29. TRANSACTION DETAIL
======================

Show:

Transaction status
Transaction hash
Block number
Network
Timestamp
Contract
Gas information where useful

Provide:

Copy hash
Open in block explorer

Do not fabricate transaction data.

==================================================
30. NOTIFICATIONS
=================

Integrate Firebase Cloud Messaging.

Notifications for:

* KYC status changes
* access requests
* verification completed
* access revoked
* important security events

Tapping a notification should deep-link into the correct screen.

==================================================
31. PROFILE
===========

Profile screen:

* profile information
* phone number
* BlockID ID
* wallet
* verification status
* biometric settings
* notification settings
* privacy
* security
* app information
* logout

==================================================
32. SECURITY SETTINGS
=====================

Include:

Biometric unlock
Session timeout
Notification controls
Connected wallet
Security activity
Logout from all sessions where supported

Biometric toggle:

"Unlock BlockID with biometrics"

Status:

Enabled / Disabled

==================================================
33. OFFLINE / NETWORK STATES
============================

Design excellent states for:

* no internet
* slow network
* backend unavailable
* blockchain RPC unavailable
* IPFS unavailable
* session expired
* transaction pending

Do not simply display:

"Error"

Instead:

"What happened"

"What you can do"

"Retry"

Example:

"Blockchain connection unavailable"

"Your document has not been lost. Try again when the network connection is restored."

==================================================
34. LOADING STATES
==================

Never use blank white screens.

Use:

* skeleton loaders
* shimmer used sparingly
* progress indicators where appropriate
* compact progress states
* document-processing timeline

The loading animation must not look generic.

Avoid giant spinning circles everywhere.

==================================================
35. ERROR HANDLING
==================

Create centralized error handling.

Convert technical exceptions into useful UI messages.

For example:

Raw:
SocketTimeoutException

UI:
"Connection timed out. Please check your internet connection and try again."

Log technical details securely for developers without exposing them to users.

==================================================
36. ACCESSIBILITY
=================

Ensure:

* high contrast
* dynamic font support
* content descriptions
* touch targets
* readable text
* screen-reader compatibility where practical
* reduced-motion consideration
* color must never be the only indicator of status

Never sacrifice usability for glassmorphism.

==================================================
37. PERFORMANCE
===============

Target excellent performance.

Rules:

* avoid unnecessary recomposition
* use stable state models
* use remember appropriately
* lazy lists
* image caching
* lifecycle-aware collection
* background work using Coroutines/WorkManager
* do not block main thread
* avoid excessive blur
* avoid expensive animations
* avoid unnecessary network calls
* cache appropriate data locally

Test on mid-range Android hardware.

The app should not feel like a heavy visual demo.

==================================================
38. DATABASE DESIGN
===================

Use Supabase PostgreSQL for cloud persistence.

Create sensible tables such as:

profiles
kyc_submissions
documents
document_versions
verification_requests
access_permissions
blockchain_transactions
audit_events
notifications

Use relational foreign keys properly.

Use timestamps consistently.

Use UUIDs where appropriate.

Do not store sensitive document plaintext.

==================================================
39. ROW LEVEL SECURITY
======================

Supabase RLS is mandatory.

Users must only be able to access resources they are authorized to access.

Write explicit policies.

Do not disable RLS simply to make the app work.

Document every policy.

==================================================
40. EDGE FUNCTIONS
==================

Use Supabase Edge Functions for server-side logic where appropriate.

Possible functions:

create-kyc-submission
process-document
upload-to-ipfs
create-blockchain-record
request-access
approve-access
revoke-access
get-transaction-status

Do not expose privileged credentials to Android.

Store secrets server-side.

==================================================
41. API DESIGN
==============

Create a clear API layer.

Android should not directly scatter network requests across Composables.

Use:

UI
↓
ViewModel
↓
Use Case
↓
Repository
↓
Remote Data Source
↓
Supabase / Edge Functions

Do not put business logic inside Composables.

==================================================
42. PROJECT STRUCTURE
=====================

Use a scalable package structure.

Example:

app/
src/main/java/com/blockid/
core/
common/
network/
security/
database/
navigation/
designsystem/
utils/

```
data/
  local/
  remote/
  repository/

domain/
  model/
  repository/
  usecase/

feature/
  auth/
  onboarding/
  home/
  identity/
  kyc/
  access/
  activity/
  wallet/
  profile/
  security/
  notifications/

MainActivity.kt
```

Use feature-based organization where appropriate.

==================================================
43. DESIGN SYSTEM
=================

Create reusable components instead of duplicating UI.

Examples:

BlockIDButton
BlockIDOutlinedButton
BlockIDGlassCard
BlockIDTopBar
BlockIDBottomBar
BlockIDStatusBadge
BlockIDIdentityCard
BlockIDDocumentCard
BlockIDTransactionRow
BlockIDPermissionCard
BlockIDSecuritySheet
BlockIDLoadingState
BlockIDErrorState
BlockIDEmptyState

Create:

Spacing
Typography
Shapes
Elevation
Colors
Motion

in a centralized design system.

==================================================
44. ICONOGRAPHY
===============

Use consistent professional icons.

Prefer Material Symbols or another coherent icon family.

Do not mix many different icon styles.

No random 3D icons.

No emoji as primary UI icons.

==================================================
45. RESPONSIVE DESIGN
=====================

Support:

* normal phones
* small phones
* large phones
* portrait
* landscape where practical
* different density configurations

Do not hardcode absolute screen positions.

==================================================
46. PRIVACY
===========

Never log:

* passwords
* OTPs
* private keys
* seed phrases
* sensitive KYC plaintext
* encryption keys
* secrets

Mask sensitive information.

Example:

Phone:
+91 ******1234

Wallet:
0x12AB...89CD

==================================================
47. TESTING
===========

Build:

Unit tests
Repository tests
ViewModel tests
Use-case tests
database tests
API tests where practical
smart contract tests

Add Compose UI tests for critical flows:

Login
Biometric unlock
KYC submission
Access approval
Logout

Critical security functionality must have automated tests.

==================================================
48. DOCUMENTATION
=================

Create:

README.md
ARCHITECTURE.md
SECURITY.md
DATABASE.md
SMART_CONTRACTS.md
API.md
SETUP.md

Explain how another developer can clone the repository and run the project.

Include:

Android setup
Supabase setup
Pinata setup
Alchemy setup
Wallet setup
Hardhat setup
Sepolia setup
FCM setup
environment variables

==================================================
49. ENVIRONMENT VARIABLES
=========================

Never hardcode production secrets.

Use configuration for:

SUPABASE_URL
SUPABASE_ANON_KEY
PINATA credentials
ALCHEMY RPC
blockchain contract addresses
FCM configuration where appropriate

Clearly distinguish public client configuration from server secrets.

==================================================
50. DEVELOPMENT ENVIRONMENT
===========================

The Android app must communicate through the public cloud backend.

The user should NOT need to keep their laptop running for the deployed/test environment.

Local development can use local emulators/dev services where useful.

Production/demo architecture:

ANDROID PHONE
↓
INTERNET
↓
SUPABASE
↓
IPFS / BLOCKCHAIN / DATABASE

Therefore:

Do not create a backend that requires:

localhost
192.168.x.x
USB tethering
laptop server
Android Studio running

for the deployed demo environment.

==================================================
51. ANDROID BUILD REQUIREMENTS
==============================

Create a proper Gradle project.

Use:

* Gradle Version Catalog if appropriate
* Kotlin DSL
* Compose BOM
* modular dependency organization where justified

Use stable compatible versions.

Do not blindly copy deprecated libraries.

Before adding dependencies, verify that they are compatible with the current Android toolchain.

==================================================
52. DEEP LINKS
==============

Implement deep links for:

* verification requests
* notifications
* wallet connection callbacks where required
* transaction detail

==================================================
53. APP STATES
==============

Implement a clear state model:

Loading
Success
Error
Empty
Unauthorized
Offline
Pending

Every screen should have intentional states.

==================================================
54. REAL DATA
=============

The application must use real service integrations.

DO NOT populate the UI with fake transactions after connecting the backend.

For development only, create clearly separated seed/demo data scripts.

Never mix demo data into production logic.

==================================================
55. DASHBOARD VISUAL QUALITY
============================

The home dashboard must look like a premium fintech/security application.

Think:

Apple-level restraint
Modern banking clarity
Professional security product
Soft glass surfaces
Excellent spacing
Strong typography
Subtle motion

Do NOT make it look like:

crypto exchange
gaming dashboard
AI startup landing page
college project template
Bootstrap admin panel

==================================================
56. DESIGN DETAIL
=================

Use a visual hierarchy like:

Background
↓
Primary content
↓
Elevated/glass surfaces
↓
Primary action
↓
Secondary metadata

Each screen should have breathing room.

Use whitespace deliberately.

Never fill empty space just because there is room.

==================================================
57. BUTTON DESIGN
=================

Primary buttons:

* clear
* large enough for touch
* strong contrast
* subtle press animation

Example:

Continue

Verify identity

Upload document

Allow access

Revoke access

Connect wallet

Avoid buttons like:

Click here
Proceed
Submit

when a more descriptive label is available.

==================================================
58. SECURITY CONFIRMATION UX
============================

For sensitive actions:

* grant access
* revoke access
* connect wallet
* delete document
* logout all sessions

Use bottom sheets or confirmation dialogs.

Clearly explain the action.

Do not hide the important consequence in tiny text.

==================================================
59. KYC STATUS SYSTEM
=====================

Use statuses:

DRAFT
UPLOADING
ENCRYPTING
PROCESSING
SUBMITTED
PENDING
UNDER_REVIEW
VERIFIED
REJECTED
EXPIRED
REVOKED

Create a consistent status visual language.

Never rely on color alone.

==================================================
60. WALLET STATUS
=================

Wallet card:

Not connected

or:

Connected
0x12AB...89CD
Sepolia

Provide clear connection state.

==================================================
61. BLOCKCHAIN TRANSACTION UX
=============================

When submitting blockchain transaction:

Show:

Preparing transaction
Wallet confirmation required
Transaction submitted
Waiting for confirmation
Confirmed

If pending for a long time:

Transaction pending

View transaction

Retry only when technically safe.

==================================================
62. PROFESSIONAL MICROCOPY
==========================

Use concise professional language.

Avoid AI-style marketing phrases such as:

"Next-gen AI-powered revolutionary..."

Instead use:

"Your identity, under your control."

"Secure KYC verification."

"Access granted only with your permission."

==================================================
63. NO UNNECESSARY AI FEATURES
==============================

This is NOT an AI application.

Do not introduce:

AI color generation
AI design generation
AI image effects
AI chat assistant
AI dashboard summaries
AI document classification

unless explicitly requested later.

The product should stand on its cryptography, blockchain, KYC, and security architecture.

==================================================
64. FIRST IMPLEMENTATION ORDER
==============================

Do not attempt to generate the entire system blindly in one pass.

Work in controlled phases.

PHASE 1:
Project initialization
Gradle
Kotlin
Compose
theme
design system
navigation
dependency injection

PHASE 2:
Authentication
phone OTP
session
biometric unlock

PHASE 3:
Home
Identity
Profile
Security

PHASE 4:
Supabase
database schema
RLS
repositories
API layer

PHASE 5:
KYC document flow
encryption
hashing
IPFS

PHASE 6:
Blockchain
wallet
contracts
Sepolia
transactions

PHASE 7:
Access control
verification requests
permissions
audit

PHASE 8:
Notifications
FCM
deep links

PHASE 9:
Error states
offline mode
loading states
performance

PHASE 10:
Testing
security review
UI polish
documentation
release build

==================================================
65. IMPORTANT AGENT BEHAVIOR
============================

Before writing major code:

1. Inspect the existing repository.
2. Determine whether an Android project already exists.
3. Do not destroy working code unnecessarily.
4. Reuse good existing components.
5. Refactor poor architecture instead of duplicating it.
6. Identify configuration gaps.
7. Create a written implementation plan.
8. Then execute the plan.

If the repository is empty:

Create the project from scratch.

If the repository already contains an Android project:

Adapt it instead of rebuilding blindly.

==================================================
66. DO NOT STOP AFTER PLANNING
==============================

You are an implementation agent.

After planning:

* create files
* edit files
* install dependencies
* configure Gradle
* build
* run tests
* fix compilation errors
* fix lint problems
* inspect UI
* improve UX
* repeat

Do not stop at:

"I have created the architecture."

Actually implement it.

==================================================
67. BUILD VALIDATION LOOP
=========================

After every major feature:

RUN BUILD

Then:

RUN TESTS

Then inspect errors.

Fix issues before proceeding.

At the end:

* clean build
* debug APK
* release-ready configuration
* unit tests
* UI tests where possible

Do not declare success if compilation is broken.

==================================================
68. UI VALIDATION
=================

After creating major screens, inspect the rendered application.

Check:

* spacing
* typography
* alignment
* contrast
* component consistency
* navigation
* animations
* keyboard behavior
* accessibility
* error states

Fix visual defects.

Do not assume generated UI is correct just because it compiles.

==================================================
69. QUALITY BAR
===============

The final application should feel like:

A premium fintech/security product

not:

A student CRUD application.

The code should feel:

professional
structured
testable
secure
maintainable

The UI should feel:

modern
minimal
premium
calm
responsive
native
deliberate

==================================================
70. FINAL DELIVERABLE
=====================

At the end provide:

1. Fully implemented Android project
2. Cloud backend integration
3. Database schema
4. RLS policies
5. Supabase Edge Functions
6. IPFS integration
7. Blockchain contracts
8. Sepolia deployment configuration
9. Wallet integration
10. Phone OTP authentication
11. Biometric authentication
12. FCM notifications
13. Complete navigation
14. Premium design system
15. Tests
16. Documentation
17. Setup instructions
18. Debug APK build
19. List of required environment variables
20. List of remaining external credentials/configuration required

==================================================
71. IMPORTANT FINAL RULES
=========================

RULE 1:
Build real functionality.

RULE 2:
Do not hardcode secrets.

RULE 3:
Do not upload raw KYC documents to public IPFS.

RULE 4:
Do not expose private keys or seed phrases.

RULE 5:
Do not put privileged backend credentials in the APK.

RULE 6:
Use Android biometric APIs correctly.

RULE 7:
Do not store biometric data.

RULE 8:
Use Supabase RLS.

RULE 9:
Use testnet blockchain during development.

RULE 10:
Never make the user depend on a laptop-running backend for the deployed demo.

RULE 11:
Do not use random AI-generated color palettes.

RULE 12:
Do not introduce unnecessary AI features.

RULE 13:
Do not overuse glassmorphism.

RULE 14:
Do not sacrifice performance for visual effects.

RULE 15:
Do not stop after generating a plan.

RULE 16:
Compile, test, inspect, debug, and polish.

RULE 17:
When a technical decision is ambiguous, choose the simplest secure production-appropriate solution and document the decision.

RULE 18:
Do not fabricate successful integrations. Clearly identify anything requiring a user credential or external dashboard setup.

==================================================
72. START NOW
=============

First inspect the current repository and environment.

Then produce:

A. Current project assessment
B. Proposed architecture
C. File/folder plan
D. Implementation phases
E. Dependency plan
F. Database schema
G. Security model

Then immediately begin implementation.

Do not wait for additional instructions between normal implementation phases unless a real external credential or irreversible decision is required.

The final result must be a polished Android application that can be installed on a physical Android phone and communicate with the cloud backend over the internet without requiring the developer laptop to stay online.

The design must be unmistakably premium, modern, restrained, and professional.

NO GENERIC AI AESTHETICS.

NO RANDOM COLORS.

NO FAKE FEATURES.

BUILD THE REAL PRODUCT.
