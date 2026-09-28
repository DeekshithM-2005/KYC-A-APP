# BLOCKID — PHASE 3 IMPLEMENTATION PROMPT

## SECURE KYC DOCUMENT MANAGEMENT + ENCRYPTION + IPFS + SUPABASE

You are continuing the existing BlockID Android application.

Do NOT restart the project.
Do NOT redesign the application from scratch.
Preserve the Phase 1 and Phase 2 architecture, design system, navigation, authentication, and security work.

This phase is about implementing the REAL KYC DOCUMENT MANAGEMENT SYSTEM.

Primary objective:

Build a secure end-to-end KYC submission pipeline from Android phone → secure cloud processing → encrypted IPFS storage → SHA-256 integrity verification → Supabase metadata → verification status tracking.

This is not a mock/demo flow.

==================================================

1. PHASE OBJECTIVE
   ==================================================

Implement:

1. KYC document selection
2. Camera/document capture where practical
3. File validation
4. Document preview
5. Secure encryption
6. SHA-256 hashing
7. Pinata IPFS upload
8. Supabase PostgreSQL persistence
9. KYC submission state machine
10. Upload progress
11. Processing progress
12. Retry handling
13. Submission history
14. Document details
15. Secure document access
16. Delete/revoke handling where appropriate
17. Error/offline states
18. Security logging
19. Automated tests

The Android application must be able to perform these operations over the internet without requiring the developer laptop to run as a server.

==================================================
2. SECURITY PRINCIPLES
======================

Security takes priority over convenience.

Never:

* upload plaintext KYC files to public IPFS
* hardcode Pinata secrets in Android
* hardcode Supabase service-role keys in Android
* hardcode private blockchain keys
* log document plaintext
* log encryption keys
* log OTPs
* store raw sensitive data unnecessarily
* expose unrestricted IPFS gateway URLs for private content
* trust a client-provided KYC status
* allow users to access another user's document metadata

All privileged operations must happen server-side where appropriate.

==================================================
3. ARCHITECTURE
===============

Use this flow:

ANDROID

KYC Screen
↓
ViewModel
↓
Use Case
↓
Repository
↓
Secure Upload Service
↓
Supabase Edge Function

SERVER

Edge Function
↓
validate request
↓
process encryption / secure upload workflow
↓
Pinata
↓
receive CID
↓
calculate/store integrity metadata
↓
write Supabase record
↓
return safe result

IMPORTANT:

If a cryptographic operation is better performed on-device, implement it there.

If a credential or privileged storage operation must remain server-side, keep it server-side.

Do not move secrets into Android merely to simplify implementation.

==================================================
4. DATA FLOW DECISION
=====================

Before implementation, determine and document:

A. What is encrypted on the Android device?

B. What is encrypted on the backend?

C. What exact byte representation is hashed?

D. Where encryption keys are generated?

E. How encryption keys are stored/protected?

F. How authorized retrieval/decryption will work later?

Do not leave these decisions implicit.

Write the final decision in:

SECURITY.md

==================================================
5. DOCUMENT TYPES
=================

Create an extensible document-type system.

Initial types may include:

* Aadhaar
* PAN
* Passport
* Driving Licence
* Voter ID
* Other Identity Document

Do not hardcode document-specific logic throughout the UI.

Create:

DocumentType

with:

id
displayName
description
allowedMimeTypes
maxFileSize
supportedCaptureMethods

The backend should validate document type IDs against an allowed set.

==================================================
6. KYC DATA MODEL
=================

Design a normalized database model.

Recommended tables:

profiles

kyc_submissions

documents

document_versions

verification_requests

access_permissions

audit_events

Do not create unnecessary duplicate tables.

==================================================
7. KYC SUBMISSIONS TABLE
========================

Create a table conceptually similar to:

kyc_submissions

Fields:

id
user_id
status
submitted_at
reviewed_at
verified_at
rejected_at
rejection_reason
created_at
updated_at

Status values must be controlled.

Suggested:

DRAFT
PROCESSING
PENDING_REVIEW
UNDER_REVIEW
VERIFIED
REJECTED
EXPIRED
REVOKED

Use database constraints where practical.

Do not let the client write arbitrary statuses.

==================================================
8. DOCUMENT TABLE
=================

Suggested fields:

id
submission_id
user_id
document_type
original_file_name
mime_type
file_size
encrypted_size
sha256_hash
ipfs_cid
encryption_version
storage_status
created_at
updated_at

Do not store plaintext document contents in PostgreSQL.

==================================================
9. DOCUMENT VERSIONING
======================

Support document replacement without destroying audit history.

Example:

Version 1
↓
Version 2

Each version should have:

version number
hash
CID
created timestamp
status

Do not silently overwrite old verification records.

==================================================
10. SUPABASE ROW LEVEL SECURITY
===============================

RLS is mandatory.

Users can:

* view their own KYC submissions
* create their own draft submission
* view their own document metadata
* view their own activity

Users cannot:

* read another user's KYC data
* modify another user's submission
* change verification state directly
* write arbitrary audit events

Create explicit policies.

Test the policies.

==================================================
11. SERVER PRIVILEGE BOUNDARY
=============================

Never place:

SUPABASE SERVICE ROLE KEY

inside Android.

Never place:

PINATA SECRET / JWT

inside Android.

Never place:

private blockchain credentials

inside Android.

Android may contain only intentionally public client configuration.

Privileged server credentials belong in:

Supabase Edge Function secrets.

==================================================
12. FILE PICKER
===============

Implement Android document selection using modern Android document APIs.

Support:

* PDF
* JPEG
* PNG

where appropriate.

Validate:

* file extension
* MIME type
* file size
* readable content

Do not trust filename extension alone.

==================================================
13. CAMERA CAPTURE
==================

Where practical, implement document capture with a native Android camera flow.

Requirements:

* camera permission handling
* preview
* capture
* retake
* confirm
* cancel

Do not add advanced computer vision unless required.

This project is about secure identity handling, not AI OCR.

==================================================
14. PHOTO / FILE ACCESS
=======================

Use modern Android scoped storage/document picker approaches.

Do not request broad filesystem permissions unnecessarily.

Minimize permissions.

Document all required permissions.

==================================================
15. DOCUMENT PREVIEW
====================

Before upload, show:

Document type
File name
File size
Preview

Actions:

Replace
Remove
Continue

For sensitive documents:

Do not unnecessarily cache permanent plaintext copies.

Use temporary/local storage carefully.

==================================================
16. FILE VALIDATION
===================

Reject:

empty files
oversized files
unsupported MIME
invalid file format

Show useful errors.

Example:

"That document type isn't supported."

"Maximum file size is 10 MB."

"Unable to read this file."

Do not show stack traces.

==================================================
17. MAXIMUM FILE SIZE
=====================

Choose a sensible initial limit, e.g.:

10 MB

Make it configurable.

Do not hardcode the same value in multiple locations.

==================================================
18. AES-256-GCM
===============

Use:

AES-256-GCM

for authenticated encryption.

Requirements:

* 256-bit key
* cryptographically secure random IV/nonce
* authenticated encryption
* no nonce reuse
* versioned encryption metadata
* integrity authentication tag

Do not invent your own encryption scheme.

Do not use ECB.

Do not use insecure random generation.

==================================================
19. ENCRYPTION METADATA
=======================

Define a versioned encrypted object format.

For example conceptually:

version
algorithm
iv
ciphertext
authenticationTag

Do not expose raw cryptographic details unnecessarily in the UI.

Document the exact format in:

SECURITY.md

==================================================
20. KEY MANAGEMENT
==================

Design key management carefully.

Determine:

* document encryption key generation
* user key ownership
* secure key wrapping
* server access limitations
* future authorized decryption

Use Android Keystore for device-protected material where appropriate.

Do not store a raw long-lived encryption key in SharedPreferences.

Do not write encryption keys to logs.

Do not send encryption keys through ordinary unencrypted API parameters.

==================================================
21. SHA-256
===========

Implement SHA-256 using a standard cryptographic implementation.

Before coding, define exactly what is hashed.

Prefer hashing the exact byte sequence used as the integrity reference.

Ensure:

# same input

same hash

Create tests.

Example conceptual output:

SHA-256

a8f0...91cd

Display shortened hash in UI:

a8f0...91cd

with:

Copy

and optional:

View full hash

==================================================
22. HASHING AND ENCRYPTION ORDER
================================

Do not make an arbitrary decision.

Choose one documented canonical approach, for example:

original document bytes
↓
SHA-256
↓
encrypted payload
↓
IPFS

OR:

original document bytes
↓
AES-256-GCM
↓
encrypted bytes
↓
SHA-256 of encrypted bytes
↓
IPFS

Whichever approach is selected must be:

* explicitly documented
* deterministic
* consistently implemented
* compatible with later verification

Do not calculate multiple conflicting hashes without purpose.

==================================================
23. IPFS ARCHITECTURE
=====================

Encrypted data only.

Flow:

encrypted payload
↓
Pinata
↓
CID
↓
Supabase metadata

Never:

plaintext document
↓
public IPFS

That is prohibited.

==================================================
24. PINATA INTEGRATION
======================

Pinata credentials must remain server-side.

Android calls:

Supabase Edge Function

Edge Function performs the privileged Pinata operation.

Return only safe metadata:

CID
upload status
document ID
hash information necessary for UI

Do not expose:

Pinata secret keys
JWTs
server credentials

==================================================
25. IPFS RETRIEVAL
==================

For future retrieval:

Android

↓

authorized backend request

↓

permission validation

↓

secure retrieval

Do not blindly construct public IPFS URLs and display content without authorization.

Build the architecture for permission-controlled access.

==================================================
26. UPLOAD PROGRESS
===================

Create a polished upload experience.

States:

Preparing document
Validating
Encrypting
Generating integrity hash
Uploading securely
Registering metadata
Completed

Use a visual vertical or horizontal progress tracker.

The user should understand what is happening.

Do not claim blockchain processing in this phase if blockchain has not been implemented yet.

Use:

"Secure record preparation"

rather than pretending blockchain confirmation exists.

==================================================
27. UPLOAD UI
=============

Create:

SecureDocumentUploadScreen

Structure:

Top:

"Secure KYC"

Subtitle:

"Your document is encrypted before secure storage."

Document card

↓

Security processing timeline

↓

Primary action:

Secure & Submit

During processing:

disable duplicate submission

show progress

allow cancellation only when safe

==================================================
28. SUCCESS SCREEN
==================

After successful IPFS/database submission:

Show:

"Document submitted securely"

Then:

Document
Status
Submission ID

Security summary:

Encrypted
Integrity hash created
Secure storage complete

Actions:

View submission
Return to dashboard

Do not claim "Verified" unless an actual verifier has verified it.

==================================================
29. KYC STATUS SCREEN
=====================

Create:

KYCStatusScreen

Show timeline:

Draft
Submitted
Processing
Pending Review
Under Review
Verified

or:

Rejected

Each status should include:

timestamp where available
description
current state

==================================================
30. REJECTED STATE
==================

If rejected:

show the real rejection reason returned from the backend.

Example:

"Document image is unclear."

Actions:

Replace document
Resubmit

Do not hide the reason.

Do not fabricate one.

==================================================
31. DOCUMENT DETAILS
====================

Create:

DocumentDetailsScreen

Show:

Document type
Submission status
Created date
Updated date
Hash
IPFS CID
Encryption version
File size
Verification status

Sensitive data should be masked where appropriate.

Example:

CID:
bafy...8x2

Hash:
7ae4...21f0

==================================================
32. CID DISPLAY
===============

Show shortened CID in UI.

Provide:

Copy CID

Do not encourage users to publicly share private KYC CIDs if the content is sensitive.

Add appropriate security warning where needed.

==================================================
33. DOCUMENT STORAGE STATUS
===========================

Use clear backend states:

LOCAL
VALIDATED
ENCRYPTED
UPLOADING
STORED
FAILED
REPLACED
REVOKED

The client must not arbitrarily declare:

VERIFIED

==================================================
34. RETRY DESIGN
================

Failures can occur at:

validation
encryption
IPFS
Supabase
network
timeout

Build retry support.

Retry must be idempotent where appropriate.

Avoid duplicate KYC records when user taps:

Retry

multiple times.

==================================================
35. IDEMPOTENCY
===============

Design submission requests with an idempotency mechanism.

Example:

client_submission_id

or another unique request identifier.

Repeated network calls must not create duplicate records accidentally.

==================================================
36. NETWORK RESILIENCE
======================

Handle:

offline
slow connection
timeout
connection reset
server error
Pinata unavailable

Use:

exponential backoff where appropriate

Do not retry forever.

Do not retry security-sensitive operations blindly.

==================================================
37. BACKGROUND UPLOAD
=====================

Evaluate whether uploads should use:

WorkManager

for longer-running reliable operations.

If implemented:

allow the app to resume an interrupted submission.

Persist only the minimum required local state.

Do not persist plaintext unnecessarily.

==================================================
38. LOCAL SENSITIVE FILE CLEANUP
================================

After successful processing:

remove temporary plaintext copies where safe.

Make cleanup robust.

If cleanup fails, do not expose sensitive paths to the user.

Document the lifecycle.

==================================================
39. USER KYC HISTORY
====================

Create:

KYC History screen

Show:

document type
submission date
status
updated date

Tap:

Document details

Use LazyColumn.

Use real repository data.

==================================================
40. DASHBOARD INTEGRATION
=========================

Update Home screen to show:

KYC status

Examples:

Not started
In progress
Pending review
Verified
Needs attention

Use actual Supabase data.

Do not hardcode the status inside the Home composable.

==================================================
41. DATABASE ↔ DOMAIN SEPARATION
================================

Create separate:

database DTOs
domain models
UI state models

Do not expose Supabase models directly to UI.

Mapping:

Supabase DTO
↓
Repository
↓
Domain Model
↓
ViewModel
↓
UiState

==================================================
42. REPOSITORIES
================

Create appropriate repositories:

KycRepository
DocumentRepository
SecureUploadRepository

Recommended architecture:

UI
↓
ViewModel
↓
UseCase
↓
Repository
↓
Remote/Local datasource

==================================================
43. USE CASES
=============

Create use cases such as:

CreateKycSubmissionUseCase
ValidateDocumentUseCase
EncryptDocumentUseCase
HashDocumentUseCase
UploadDocumentUseCase
GetKycStatusUseCase
GetKycHistoryUseCase
GetDocumentDetailsUseCase
RetryKycSubmissionUseCase

Do not put all functionality into one massive use case.

==================================================
44. UI STATE
============

Use strongly typed state.

Example conceptual:

KycUiState

Loading
Idle
DocumentSelected
Validating
Encrypting
Uploading
Submitted
Error

Do not represent important states using dozens of unrelated booleans.

==================================================
45. SECURITY EVENTS
===================

Create audit events for important operations.

Examples:

KYC_CREATED
DOCUMENT_SELECTED
DOCUMENT_ENCRYPTION_STARTED
DOCUMENT_ENCRYPTED
IPFS_UPLOAD_COMPLETED
KYC_SUBMITTED
KYC_RESUBMITTED

Audit event creation must occur server-side for trusted events where practical.

Do not allow users to forge arbitrary audit entries.

==================================================
46. AUDIT DATA
==============

Store:

event_id
user_id
event_type
related_resource_id
timestamp
metadata_safe_subset

Never store:

encryption keys
document plaintext
OTP
private wallet secrets

==================================================
47. ACCESS SECURITY
===================

Before exposing sensitive document information:

verify:

authenticated user

and:

resource belongs to user

For future institution access:

require explicit permission.

Do not implement a bypass simply for testing.

==================================================
48. DOCUMENT DELETE
===================

Before deletion:

show confirmation.

Explain:

"Deleting this local record may affect your ability to continue verification."

Be careful with immutable blockchain records later.

For now, define a safe deletion policy.

Do not claim that an IPFS object can always be physically erased from the decentralized network.

Document actual deletion semantics.

==================================================
49. PRIVACY LANGUAGE
====================

Use clear microcopy.

Example:

"Your document is encrypted before decentralized storage."

"BlockID stores verification metadata separately from the document itself."

Avoid claims that are technically stronger than the implementation.

Do not say:

"100% unhackable"

"completely anonymous"

"military-grade"

unless technically and legally justified.

==================================================
50. SECURITY CHECKLIST
======================

Verify:

[ ] plaintext documents never go to IPFS
[ ] Pinata secret never enters APK
[ ] service role key never enters APK
[ ] no encryption keys in logs
[ ] no sensitive files unnecessarily persisted
[ ] AES-256-GCM
[ ] secure IV generation
[ ] SHA-256 deterministic
[ ] RLS enabled
[ ] server-side validation
[ ] authenticated API requests
[ ] ownership checks
[ ] retry protection
[ ] duplicate submission prevention
[ ] temporary file cleanup
[ ] useful error handling

==================================================
51. TESTING — CRYPTOGRAPHY
==========================

Write tests for:

Encryption/decryption round trip

plaintext
→ encrypt
→ decrypt
=========

original plaintext

Hash consistency:

# same bytes

same SHA-256

Tampering:

# encrypted payload modified

authentication failure

Wrong key:

=
failure

Unique IV generation:

# multiple encryptions

non-reused IVs

==================================================
52. TESTING — KYC FLOW
======================

Test:

Document selected
Document rejected
Oversized file
Unsupported file
Encryption success
Encryption failure
Hash success
IPFS success
IPFS failure
Supabase failure
Retry
Duplicate submit
Offline mode
Session expired

==================================================
53. TESTING — DATABASE SECURITY
===============================

Test RLS.

User A:

can read A's documents

cannot read B's documents

User B:

can read B's documents

cannot read A's documents

User cannot manually change:

VERIFIED

without authorized backend logic.

==================================================
54. UI QUALITY
==============

Maintain Phase 2 design language.

KYC screens must feel:

premium
calm
secure
minimal

Do not turn KYC pages into a dense enterprise admin interface.

Use:

glass cards sparingly
clear progress
excellent spacing
clear typography
subtle green trust accent

==================================================
55. DOCUMENT CARD DESIGN
========================

Create a premium document card.

Example:

┌───────────────────────────────┐
│ Identity Document        ✓    │
│ PAN Card                      │
│                               │
│ Securely encrypted            │
│ Stored on IPFS                │
│                               │
│ Hash      7ae4...21f0         │
│                               │
│ View details             ›    │
└───────────────────────────────┘

Do not make cards visually huge.

==================================================
56. SECURITY PROCESS TIMELINE
=============================

Create a reusable component:

SecureProcessingTimeline

Steps:

Document selected
↓
Validated
↓
Encrypted
↓
Integrity verified
↓
Stored securely
↓
Submitted

Each step:

Pending
Active
Completed
Failed

Use animation subtly.

==================================================
57. NO FAKE PROGRESS
====================

Progress must represent actual work.

Do NOT show:

25%
50%
75%
100%

unless the underlying process can actually provide meaningful progress.

When progress is indeterminate:

show an indeterminate state.

==================================================
58. ACCESSIBILITY
=================

Ensure all document states communicate through:

text
icon
semantics

Do not depend only on green/red.

==================================================
59. PERFORMANCE
===============

Large files must not freeze UI.

Use:

streaming/chunked processing where appropriate

background execution

memory-safe file handling

Do not load a 10 MB document unnecessarily as a huge bitmap.

Do not process heavy files on the main thread.

==================================================
60. LOGGING
===========

Create safe structured logging.

Allowed:

documentId
submissionId
status
request timing
non-sensitive error classification

Never log:

plaintext document
document contents
AES keys
ECC private keys
OTP
auth token
service-role key
Pinata credentials

==================================================
61. CONFIGURATION
=================

Create clean environment/configuration handling.

Required external configuration should be documented.

Do not put secrets directly into source code.

Clearly separate:

public configuration

from:

server secrets

==================================================
62. README UPDATE
=================

Update README with:

KYC architecture

Document security flow

IPFS flow

Supabase schema

Environment variables

Local setup

Testing instructions

Demo flow

==================================================
63. SECURITY DOCUMENT
=====================

Create/update:

SECURITY.md

Include:

Threat model
Encryption design
Hashing design
Key management
IPFS security
Supabase security
RLS
Authentication
Biometric security
Secret handling
Known limitations

Use technically accurate language.

==================================================
64. API DOCUMENTATION
=====================

Create/update:

API.md

Document each Edge Function:

request
authentication
input validation
response
errors
authorization

Do not document private secrets.

==================================================
65. IMPLEMENTATION ORDER
========================

Execute in this exact sequence:

STEP 1
Database schema

STEP 2
RLS policies

STEP 3
Domain models

STEP 4
Repository interfaces

STEP 5
Supabase integration

STEP 6
Document picker

STEP 7
Document validation

STEP 8
Encryption service

STEP 9
SHA-256 service

STEP 10
Pinata Edge Function

STEP 11
KYC submission Edge Function

STEP 12
Android upload workflow

STEP 13
KYC status screens

STEP 14
History/details screens

STEP 15
Retry/error handling

STEP 16
Audit events

STEP 17
Tests

STEP 18
UI polish

==================================================
66. BUILD LOOP
==============

After each major subsystem:

RUN BUILD

RUN TESTS

Fix errors.

Do not proceed while architecture is broken.

At minimum execute:

./gradlew assembleDebug

./gradlew test

./gradlew lint

==================================================
67. SECURITY REVIEW
===================

Before completing this phase, perform a manual security review.

Look for:

hardcoded secrets
plaintext uploads
insecure storage
missing RLS
unauthorized queries
client-controlled verification states
logging leaks
weak random generation
IV reuse
duplicate submissions
unsafe retries

Fix all findings that can be fixed within this phase.

==================================================
68. PHYSICAL PHONE TEST
=======================

Test the KYC flow on a real Android phone.

Verify:

file picker
camera permissions if implemented
document selection
preview
encryption
network request
upload
Supabase record creation
IPFS CID generation
status display
error handling

The application must work over normal mobile internet.

Do not require:

localhost
USB debugging connection to the backend
laptop server

==================================================
69. DEMO MODE
=============

Create a clearly separated development/demo configuration if necessary.

Demo mode may use:

test files
test accounts
Sepolia/test environment

But:

Never mix demo shortcuts into production security logic.

Any bypass must be clearly labeled:

DEVELOPMENT ONLY

==================================================
70. FINAL DELIVERABLE
=====================

At the end of this phase provide:

1. Working KYC UI
2. Working document picker
3. Secure validation
4. AES-256-GCM encryption implementation
5. SHA-256 implementation
6. Supabase schema
7. RLS policies
8. Supabase Edge Functions
9. Pinata IPFS integration
10. KYC state machine
11. Submission history
12. Document details
13. Error handling
14. Retry handling
15. Audit events
16. Unit tests
17. Security documentation
18. API documentation
19. Debug APK
20. List of external configuration still required

==================================================
71. CRITICAL RULE
=================

DO NOT FAKE THE KYC PIPELINE.

If Pinata credentials are not configured:

implement the integration completely,
show exactly where the credential is required,
and keep the project compiling.

If Supabase credentials are not configured:

create the correct configuration mechanism,
do not insert fake secrets.

If a third-party service is unavailable:

do not pretend upload succeeded.

Represent the actual state:

NOT_CONFIGURED
FAILED
PENDING
SUCCESS

==================================================
72. FINAL VALIDATION
====================

Before saying "Phase 3 complete", verify:

[ ] APK builds
[ ] App launches
[ ] Authentication still works
[ ] Navigation still works
[ ] KYC UI works
[ ] Real file picker works
[ ] Encryption implementation tested
[ ] SHA-256 tested
[ ] IPFS integration implemented
[ ] Supabase integration implemented
[ ] RLS tested
[ ] Sensitive secrets protected
[ ] No plaintext IPFS uploads
[ ] No fake success states
[ ] No duplicate submission bug
[ ] Error states work
[ ] Retry works
[ ] KYC history works
[ ] Security docs updated
[ ] Tests pass
[ ] Lint checked

==================================================
73. START IMPLEMENTATION
========================

Inspect the existing repository.

Do not ask for permission to begin normal implementation.

First inspect Phase 2.

Then implement Phase 3 incrementally.

BUILD → TEST → INSPECT → FIX → CONTINUE.

Leave the repository in a clean, compilable, testable state.

Do not begin Phase 4 blockchain/wallet implementation until Phase 3 is stable.
