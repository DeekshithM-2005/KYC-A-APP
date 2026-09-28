# BLOCKID — PHASE 5 IMPLEMENTATION PROMPT

## VERIFIER / BANK PORTAL + ACCESS REQUESTS + USER APPROVAL + PERMISSIONS + AUDIT

You are continuing the existing BlockID project.

DO NOT restart the project.

DO NOT replace the existing architecture.

DO NOT remove working functionality from Phases 1–4.

Preserve:

* Kotlin
* Jetpack Compose
* MVVM
* Clean Architecture
* Hilt
* Coroutines / Flow
* Ktor
* Room
* Supabase
* PostgreSQL
* Supabase RLS
* Supabase Edge Functions
* AES-256-GCM
* SHA-256
* IPFS
* Pinata
* Ethereum Sepolia
* Solidity
* Hardhat
* Alchemy
* Reown / WalletConnect
* Firebase Cloud Messaging
* biometric authentication
* existing premium design system

This phase adds the SECOND MAJOR ACTOR:

VERIFIER / BANK / FINANCIAL INSTITUTION

The goal is to create a secure permission-based KYC access system.

==================================================

1. CORE CONCEPT
   ==================================================

BlockID must support two primary roles:

USER

and

VERIFIER / INSTITUTION

Optional future role:

ADMIN

The user owns their identity data.

A verifier cannot simply open a user's KYC documents.

The verifier must:

1. Find/select the user through an authorized workflow
2. Create an access request
3. Specify exactly what information is requested
4. Specify purpose
5. Specify duration
6. Wait for user approval
7. Receive access only after approval
8. Access permitted information
9. Every important action is audited
10. User can revoke access

==================================================
2. SECURITY PRINCIPLE
=====================

The user is the authority over KYC access.

No verifier should have unrestricted access.

Never create:

"Admin can see all documents"

unless an explicit system requirement later defines a legally appropriate administrative role.

For normal verifier operations:

REQUEST
↓
USER APPROVAL
↓
ACCESS GRANTED
↓
CONTROLLED VIEW
↓
AUDIT
↓
OPTIONAL REVOCATION

==================================================
3. ROLE ARCHITECTURE
====================

Create:

UserRole:

USER
VERIFIER
ADMIN

Institution model:

institution_id
name
registration_id
logo
status
created_at

Verifier profile:

id
user_id
institution_id
role
status

==================================================
4. AUTHENTICATION
=================

Continue using Supabase authentication.

After login:

retrieve profile

determine role

route accordingly.

User:

User Dashboard

Verifier:

Verifier Dashboard

Admin:

Admin Dashboard

Do not trust a role supplied by the Android client.

Role must be determined server-side from the authenticated user's database record.

==================================================
5. ROLE-BASED NAVIGATION
========================

USER NAVIGATION:

Home
Identity
Access
Activity

VERIFIER NAVIGATION:

Dashboard
Requests
Search / Verify
Activity
Profile

ADMIN:

Dashboard
Institutions
Users
System Activity
Settings

Do not implement unnecessary admin features yet.

Build the architecture so admin can be expanded later.

==================================================
6. VERIFIER DASHBOARD
=====================

Create a premium verifier dashboard.

Top:

Institution name

Verifier name

Security status

Dashboard sections:

Pending requests

Approved access

Recently verified

Recent activity

Quick action:

Create KYC access request

==================================================
7. VERIFIER DESIGN
==================

The verifier interface must use the same BlockID design language.

Do NOT create a generic enterprise dashboard.

No:

giant charts
random colored cards
rainbow KPI panels
AI dashboard aesthetic
excessive tables

Use:

clean lists
status cards
compact statistics
clear actions
excellent spacing

==================================================
8. DASHBOARD METRICS
====================

Possible metrics:

Pending Requests
Active Permissions
Completed Verifications
Expiring Permissions

Use real database values.

Do not hardcode statistics.

==================================================
9. REQUEST CREATION
===================

Create:

CreateAccessRequestScreen

Fields:

User / BlockID identifier

Requested information

Purpose

Duration

Optional message

Submit request

==================================================
10. REQUESTED INFORMATION
=========================

Do not allow vague:

"Full access"

Instead provide explicit permissions.

Possible categories:

Identity
Name
Date of birth
Address
Identity document
KYC verification status
Document authenticity result

Make the requested scope explicit.

==================================================
11. PURPOSE
===========

Require a purpose.

Examples:

Account opening
KYC verification
Loan application
Regulatory verification
Identity confirmation

The verifier should not be able to submit an empty purpose.

==================================================
12. ACCESS DURATION
===================

Allow controlled duration:

1 hour
1 day
7 days
30 days
Custom where appropriate

The duration must have an actual expiration timestamp.

Do not create permanent access by default.

==================================================
13. REQUEST RECORD
==================

Create:

access_requests

Fields:

id
requester_id
institution_id
user_id
requested_scope
purpose
requested_at
expires_at
status
message
created_at
updated_at

Statuses:

PENDING
APPROVED
DENIED
EXPIRED
REVOKED
CANCELLED

==================================================
14. RLS
=======

Strict Supabase RLS.

Verifier can:

create requests for authorized users where allowed
view their own requests
view requests for their institution according to role

Verifier cannot:

read arbitrary user KYC documents
modify another verifier's unrelated requests
approve a request on behalf of the user

User can:

view requests addressed to them
approve
deny
revoke their permissions

User cannot:

modify institution identity
change verifier role
modify blockchain transaction status

==================================================
15. ACCESS REQUEST SCREEN — USER
================================

Create:

AccessRequestDetailsScreen

Display:

Institution

Verifier

Purpose

Requested information

Requested date

Expiration

Current status

Buttons:

ALLOW ACCESS

DENY REQUEST

Use explicit language.

Do not use:

Continue

Accept

Proceed

for a security decision.

==================================================
16. APPROVAL CONFIRMATION
=========================

Before granting access:

Show a bottom sheet:

"Allow access?"

Institution:
ABC Bank

Purpose:
Account opening

Requested:

Identity
KYC status
Document authenticity

Duration:

7 days

Buttons:

Allow access

Cancel

==================================================
17. RE-AUTHENTICATION
=====================

For granting or revoking sensitive access:

consider requiring fresh biometric authentication.

Flow:

Allow access

↓

BiometricPrompt

↓

Blockchain transaction if required

↓

Permission granted

This provides stronger proof of user intent.

Do not implement fake biometric screens.

Use Android BiometricPrompt.

==================================================
18. BLOCKCHAIN ACCESS PERMISSION
================================

Connect access permissions to the Phase 4 AccessControl smart contract.

Flow:

Verifier creates request

↓

Supabase request record

↓

User receives notification

↓

User approves

↓

Biometric confirmation

↓

Wallet confirmation where required

↓

AccessControl.approveAccess()

↓

Blockchain transaction

↓

Confirmation

↓

Supabase permission updated

↓

Audit event

==================================================
19. IMPORTANT WALLET UX
=======================

The user may not have a wallet connected.

If blockchain approval requires a wallet:

show:

"Connect wallet to approve this access."

Do not silently create a wallet.

Do not store private keys.

Do not request seed phrases.

==================================================
20. ACCESS PERMISSION MODEL
===========================

Create:

access_permissions

Fields:

id
access_request_id
user_id
institution_id
requester_id
record_id
scope
granted_at
expires_at
revoked_at
blockchain_record_id
status

Status:

GRANTED
EXPIRED
REVOKED

==================================================
21. PERMISSION SCOPE
====================

Scope must be structured.

Example:

{
identity: true,
kycStatus: true,
documentAuthenticity: true,
address: false,
rawDocument: false
}

Do not use an unrestricted boolean:

hasAccess = true

without defining what access means.

==================================================
22. RAW DOCUMENT ACCESS
=======================

Raw document access is more sensitive than metadata access.

Default:

rawDocument = false

If raw document access is requested:

display a stronger warning.

Example:

"This request includes access to the original identity document."

Require explicit user approval.

==================================================
23. DOCUMENT VIEWER
===================

Create a secure document viewer.

The verifier sees only documents they are authorized to view.

Display:

Document type
Verification status
Document authenticity
Hash
CID reference where appropriate

Do not expose encryption keys.

Do not expose unnecessary storage credentials.

==================================================
24. CONTROLLED DECRYPTION
=========================

Never give the verifier:

raw AES key

or:

storage credentials.

When authorized access is granted:

Verifier requests document

↓

Backend verifies:

authenticated verifier
institution
permission
scope
expiration
record ownership

↓

Backend retrieves encrypted object

↓

Secure decryption flow

↓

Return only authorized content

Do not bypass authorization because the verifier has the IPFS CID.

==================================================
25. IPFS SECURITY
=================

The IPFS CID alone must NOT automatically mean:

"anyone can access this KYC document."

The encrypted object remains protected.

Authorization happens before controlled retrieval/decryption.

==================================================
26. ACCESS EXPIRATION
=====================

When:

expires_at < current_time

permission becomes:

EXPIRED

The verifier must lose access.

Do not rely only on UI hiding the permission.

Backend authorization must check expiration.

==================================================
27. REVOCATION
==============

User can revoke active permission.

Flow:

Access screen

↓

Select permission

↓

Revoke

↓

Confirmation

↓

Biometric authentication

↓

Blockchain revoke transaction where applicable

↓

Backend verification

↓

Permission REVOKED

↓

Verifier loses access

==================================================
28. REVOKE UI
=============

Show:

"Revoke access?"

Institution

Permission scope

Granted date

Expiration

Button:

REVOKE ACCESS

Use clear consequences.

==================================================
29. VERIFIER REQUEST LIST
=========================

Create:

RequestsScreen

Tabs or filters:

Pending
Approved
Denied
Expired

Each request:

Institution/user
Purpose
Requested scope
Date
Status

Use LazyColumn.

==================================================
30. USER ACCESS SCREEN
======================

Update existing Access screen.

Sections:

Pending requests

Active access

Expired

Revoked

Example:

ABC Bank

KYC verification

Requested:
Identity + KYC status

Expires:
25 Sep 2026

PENDING

[View request]

==================================================
31. NOTIFICATIONS
=================

Use FCM.

When verifier creates request:

User receives:

"New KYC access request"

When user approves:

Verifier receives:

"KYC access approved"

When revoked:

Verifier receives:

"KYC access revoked"

When permission is about to expire:

send an appropriate notification.

Do not spam users.

==================================================
32. DEEP LINKS
==============

Notification:

tap

↓

AccessRequestDetailsScreen

Notification:

permission revoked

↓

PermissionDetailsScreen

Notification:

KYC verification updated

↓

KYCStatusScreen

Implement proper deep-link routing.

==================================================
33. AUDIT TRAIL
===============

Record:

REQUEST_CREATED
REQUEST_VIEWED
REQUEST_APPROVED
REQUEST_DENIED
ACCESS_GRANTED
DOCUMENT_ACCESSED
ACCESS_REVOKED
ACCESS_EXPIRED

Audit events must include:

actor
institution
record
timestamp
action

Never include:

document plaintext
encryption key
password
OTP

==================================================
34. DOCUMENT ACCESS AUDIT
=========================

Every time an authorized verifier views a protected document:

create:

DOCUMENT_ACCESSED

Audit record.

Show the user:

"ABC Bank accessed your PAN document"

with:

timestamp

This is one of the key transparency features of BlockID.

==================================================
35. USER AUDIT SCREEN
=====================

Create:

SecurityActivityScreen

Show:

Who accessed data

What was accessed

Why

When

Duration

Status

Example:

ABC Bank

Accessed:
KYC verification

Purpose:
Account opening

19 Sep 2026
14:32

This should feel like a premium security log.

==================================================
36. VERIFIER ACTIVITY
=====================

Verifier sees:

Request created
Request approved
Document accessed
Permission expired
Permission revoked

Do not show data outside the verifier's authorized scope.

==================================================
37. SEARCH / USER DISCOVERY
===========================

Do not create an unrestricted user directory.

If a verifier needs to identify a user:

use an appropriate BlockID identifier or controlled invitation/request mechanism.

Possible:

BlockID ID
QR-based request
verified identifier

Avoid exposing user phone numbers unnecessarily.

==================================================
38. QR REQUEST FLOW
===================

Optional but recommended:

User can generate a temporary verification QR.

Verifier scans QR.

QR contains:

temporary request/reference identifier

NOT:

raw KYC data

NOT:

private information

NOT:

encryption keys

NOT:

permanent public document URL

QR should expire.

==================================================
39. TEMPORARY IDENTIFIER
========================

If QR is implemented:

Use a short-lived token/reference.

Backend resolves:

token
→ authenticated user
→ controlled request creation

Do not put sensitive information directly in the QR payload.

==================================================
40. VERIFIER PROFILE
====================

Verifier profile:

Name
Institution
Role
Verification status
Institution ID

Show:

"Verified institution"

only if the backend actually verifies the institution.

Do not use fake verification badges.

==================================================
41. INSTITUTION MODEL
=====================

Create:

institutions

Fields:

id
name
registration_id
status
created_at
updated_at

Status:

PENDING
VERIFIED
SUSPENDED
REVOKED

Only authorized admin workflows should modify institution verification.

==================================================
42. VERIFIER MODEL
==================

Create:

verifier_profiles

Fields:

id
user_id
institution_id
role
status
created_at

Possible:

VERIFIER
INSTITUTION_ADMIN

==================================================
43. SERVER-SIDE AUTHORIZATION
=============================

Every protected Edge Function must verify:

authenticated user

role

institution

request ownership

permission scope

expiration

resource ownership

Do not trust Android-provided:

user_id
institution_id
role
permission status

Derive trusted identity from the authenticated session.

==================================================
44. ACCESS FUNCTION API
=======================

Implement Edge Functions conceptually:

create-access-request
get-access-requests
approve-access-request
deny-access-request
revoke-access
get-permission
get-audit-events
secure-document-access

Each function must:

authenticate

authorize

validate input

perform action

write audit event

return safe response

==================================================
45. DATABASE TRANSACTION SAFETY
===============================

Where multiple database records must change together:

use transactional database logic where appropriate.

Example:

approve request

should not leave:

request APPROVED

while:

permission creation failed

Design atomic behavior.

==================================================
46. BLOCKCHAIN / DATABASE CONSISTENCY
=====================================

Blockchain and PostgreSQL cannot be assumed to update atomically.

Design explicit states.

Example:

APPROVAL_REQUESTED

BLOCKCHAIN_PENDING

BLOCKCHAIN_CONFIRMED

ACTIVE

BLOCKCHAIN_FAILED

Do not mark permission:

ACTIVE

before required blockchain confirmation.

==================================================
47. RECOVERY
============

If:

wallet transaction succeeds

but Android loses network:

backend must be able to recover transaction state.

If:

Supabase update fails

after blockchain confirmation:

do not create another blockchain transaction automatically.

Use transaction hash to reconcile state.

==================================================
48. VERIFIER DOCUMENT VIEW
==========================

Build a clean secure view.

Header:

ABC Bank

Verified institution

Document:

PAN

Verification:

Verified

Integrity:

MATCH

Access:

Granted until 25 Sep 2026

Actions:

View document
View verification details

Do not show unnecessary personal information.

==================================================
49. SCREEN CAPTURE CONSIDERATION
================================

For highly sensitive document screens, evaluate Android secure-window protections.

If appropriate:

FLAG_SECURE

to prevent screenshots/screen recording.

Do not apply it blindly to every screen.

Document the decision.

==================================================
50. CLIPBOARD SECURITY
======================

If user copies:

wallet address
hash
BlockID ID

allow it.

Do not provide copy buttons for:

encryption keys
private secrets

For highly sensitive values:

show warning before copying where appropriate.

==================================================
51. UI DESIGN
=============

Maintain the BlockID visual system.

Verifier UI should use:

dark/light themes
subtle glass
muted green
excellent typography
soft cards
clear status hierarchy

Do not turn the verifier interface into:

a spreadsheet

or:

old banking software.

==================================================
52. TABLES
==========

Avoid desktop-style tables on phones.

Use:

cards
list rows
bottom sheets
filter chips

If large datasets are needed:

lazy lists

==================================================
53. FILTERING
=============

Verifier requests can filter:

Pending
Approved
Denied
Expired
Revoked

Use subtle filter chips.

Do not create excessive filters.

==================================================
54. SORTING
===========

Default:

newest first

Optional:

oldest
expiring soon

Use actual timestamps.

==================================================
55. EMPTY STATES
================

Example:

No pending requests

"You don't have any KYC requests waiting for review."

For user:

"No access requests"

"No institution is currently requesting access to your identity."

Do not use fake data.

==================================================
56. LOADING
===========

Use the existing BlockID skeleton system.

Do not introduce a different loading style.

==================================================
57. ERROR HANDLING
==================

Examples:

Request failed

"Unable to create the access request. Check your connection and try again."

Unauthorized:

"You no longer have permission to access this record."

Expired:

"This access permission has expired."

Revoked:

"This access permission has been revoked."

==================================================
58. SECURITY EDGE CASES
=======================

Test:

Verifier requests nonexistent user
Verifier requests unauthorized document
User denies request
User approves request
User revokes permission
Permission expires
Verifier attempts access after expiration
Verifier attempts access after revocation
Wrong institution attempts access
Unauthenticated request
Forged user ID
Forged institution ID
Modified permission scope
Duplicate request
Repeated approval
Repeated revoke

All must be handled securely.

==================================================
59. RLS TESTING
===============

Test:

User A cannot see User B's requests.

Verifier A cannot see Institution B's private requests.

Verifier cannot approve a user request.

User cannot modify verifier role.

User cannot change institution verification status.

==================================================
60. BLOCKCHAIN TESTING
======================

Test:

Request access

Approve access

Deny access

Revoke access

Expired permission

Unauthorized permission modification

Verify events emitted.

==================================================
61. NOTIFICATION TESTING
========================

Test:

request created

approval

denial

revocation

expiration

notification deep link

notification when app is closed

==================================================
62. API SECURITY
================

Every Edge Function:

* validates authentication
* validates role
* validates ownership
* validates scope
* validates expiration
* performs server-side checks
* writes audit event

Never trust client state.

==================================================
63. ADMIN PREPARATION
=====================

Do not build a giant admin dashboard in this phase.

Only create the data model and permissions necessary for:

institution verification
verifier management
suspension

Admin UI can be Phase 6.

==================================================
64. TEST DATA
=============

Create controlled seed data for development:

Test institution
Test verifier
Test user

Clearly label:

DEVELOPMENT DATA

Do not use real personal data.

==================================================
65. PRIVACY
===========

Minimize personal data.

The verifier should receive only:

what was requested

and:

what the user approved.

No implicit full-profile access.

==================================================
66. ACCESS MATRIX
=================

Create documentation showing:

| Resource | User | Verifier | Admin |
| KYC metadata | Own | Approved only | Authorized |
| Raw document | Own | Approved scope | Authorized |
| Access request | Own | Own institution | Authorized |
| Permission | Own | Related | Authorized |
| Audit | Own | Related | Authorized |
| Institution | No modification | Read own | Manage |
| Roles | No | No | Manage |

Do not implement permissions more broadly than necessary.

==================================================
67. VIVA DOCUMENTATION
======================

Create:

ACCESS_CONTROL.md

Explain:

Why user-controlled access is important

How requests work

How permissions work

How blockchain is used

How expiration works

How revocation works

How audit logs work

How RLS protects records

How IPFS content remains encrypted

==================================================
68. DEMO FLOW
=============

Create a reliable demo sequence:

DEVICE A:

User logs in

↓

User completes KYC

↓

KYC blockchain record confirmed

DEVICE B / VERIFIER:

Verifier logs in

↓

Creates access request

↓

User receives notification

DEVICE A:

User opens request

↓

Reviews requested information

↓

Biometric confirmation

↓

Approves

DEVICE B:

Permission becomes active

↓

Verifier views authorized information

DEVICE A:

Activity shows:

"ABC Bank accessed your KYC"

Then:

User revokes access

↓

Verifier loses access

This should be the primary project demonstration flow.

==================================================
69. PERFORMANCE
===============

Use:

pagination
LazyColumn
efficient queries
indexes
server-side filtering
minimal payloads

Do not load every audit event at once.

==================================================
70. BUILD VALIDATION
====================

Run:

Android build

Unit tests

Compose tests

Supabase tests where available

Hardhat tests

End-to-end integration tests where practical

Fix all meaningful failures.

==================================================
71. SECURITY REVIEW
===================

Perform a complete review.

Look specifically for:

IDOR vulnerabilities

Broken access control

Client-controlled roles

Client-controlled permission status

Expired permission bypass

Revoked permission bypass

RLS gaps

Unauthorized IPFS retrieval

Private document exposure

Notification information leaks

Audit log forgery

Duplicate approval

Replay attacks

==================================================
72. NO FAKE SECURITY
====================

Do not create visual security indicators that don't correspond to real controls.

Do not show:

"Military Grade"

"100% Secure"

"Blockchain Protected"

unless the UI explains what actual protection exists.

A shield icon is not a security mechanism.

==================================================
73. FINAL CHECKLIST
===================

[ ] User role works
[ ] Verifier role works
[ ] Institution model works
[ ] Access request works
[ ] User approval works
[ ] User denial works
[ ] Biometric confirmation works
[ ] Blockchain permission works
[ ] Permission expiration works
[ ] Revocation works
[ ] Secure document access works
[ ] Document access audit works
[ ] FCM notifications work
[ ] Deep links work
[ ] RLS works
[ ] Edge Function authorization works
[ ] No client-controlled roles
[ ] No unauthorized document access
[ ] No plaintext IPFS exposure
[ ] No fake transaction states
[ ] Activity screen updated
[ ] Physical phone tested
[ ] Verifier flow tested
[ ] Tests pass
[ ] APK builds

==================================================
74. IMPLEMENTATION ORDER
========================

STEP 1
Inspect Phases 1–4.

STEP 2
Create institution/verifier database models.

STEP 3
Create access request schema.

STEP 4
Implement RLS.

STEP 5
Implement server-side authorization.

STEP 6
Implement verifier dashboard.

STEP 7
Implement request creation.

STEP 8
Implement user access request screen.

STEP 9
Implement approval/denial.

STEP 10
Integrate biometric confirmation.

STEP 11
Integrate blockchain AccessControl.

STEP 12
Implement secure document authorization.

STEP 13
Implement document access audit.

STEP 14
Implement revocation.

STEP 15
Implement expiration.

STEP 16
Implement FCM notifications.

STEP 17
Implement deep links.

STEP 18
Implement activity integration.

STEP 19
Test all authorization edge cases.

STEP 20
Perform security review.

STEP 21
Test complete two-device demo.

STEP 22
Build final debug APK.

At every step:

BUILD
→ TEST
→ INSPECT
→ FIX
→ CONTINUE

==================================================
75. START NOW
=============

Inspect the current repository first.

Do not rewrite working code.

Build the verifier/institution architecture on top of the existing BlockID system.

Use real Supabase authorization.

Use real blockchain permission transactions when configured.

Use real FCM notifications when configured.

Do not simulate access grants.

Do not bypass authorization for convenience.

If external credentials are missing:

implement the complete integration structure,
document the missing configuration,
and continue everything that does not require the credential.

At completion provide:

* files created
* files modified
* database tables
* RLS policies
* Edge Functions
* smart contract integration
* notification implementation
* tests executed
* security findings
* build result
* physical-device test result
* remaining work

Leave the repository clean, compilable, secure, and ready for Phase 6.
