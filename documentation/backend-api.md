# Backend API — first persistence increment

This contract covers implemented IA-01/IA-02 and IB-01 through IB-05 behavior.
The frontend is not wired to these endpoints yet. Source ingestion and exact upload
review are documented in [Sources API](./sources-api.md). Reusable content generation,
GrillMe decisions, publication and feedback are documented in
[Knowledge and feedback API](./knowledge-feedback-api.md). Full guidance retrieval
and account-owned saved chats remain unfinished.

## Sessions and request safety

Call `GET /api/auth/session` first. It returns `{ "account": null, "csrfToken": "..." }`
for a guest, or the safe current account `{id,email,role}`. Retain cookies and send the
token in `X-XSRF-TOKEN` on authentication and organizational mutation requests.
Successful sign-in sets `CLEARIFY_SESSION` as an HttpOnly, SameSite=Lax cookie.
The backend persists only its verifier; sessions end after exactly 12 hours without
sliding extension, or immediately on logout. Every protected request uses current roles.

Guest chat remains available through `POST /api/chat/stream` and retains its existing SSE
contract. It does not grant account-owned history or source-management authority.
Mutations reject missing CSRF protection. Permission and stale-version checks run again
inside the domain transaction; client roles or account IDs do not authorize writes.

## Endpoints

| Method | Path | Contract |
|---|---|---|
| GET | `/api/auth/session` | Current safe account or guest, plus CSRF token. |
| POST | `/api/auth/login` | `{email,password}`; returns safe Account and session cookie. |
| POST | `/api/auth/logout` | Ends the cookie's server session; returns 204. |
| GET | `/api/institutions` | Public organizations, excluding assignments and operation metadata. |
| GET | `/api/institutions/{id}` | Public `{id,name,location,version}`. |
| GET | `/api/institutions/{id}/branches` | Public branches of the actual institution. |
| GET | `/api/institutions/{id}/branches/{branchId}` | Public `{id,institutionId,designation,location,version}`; rejects a wrong parent. |
| GET | `/api/me/institution-scopes` | Current authenticated scope. No public account-assignment directory. |
| POST | `/api/institutions` | ADMIN onboarding; requires `Idempotency-Key`. |
| PUT | `/api/institutions/{id}` | ADMIN or main representative; `{name,location,version}`. |
| POST | `/api/institutions/{id}/branches` | Main representative only; `{designation,location}`. |
| PUT | `/api/institutions/{id}/branches/{branchId}` | Main or currently assigned local representative; `{designation,location,version}`. |
| PUT | `/api/institutions/{id}/branch-assignments` | Main representative only; atomic assignment batch, with `Idempotency-Key`. |

Organizational location is not a sourced contact card and does not approve an address,
opening hours, FAQ or procedure. Those remain content-domain responsibilities.
No branch deletion, transfer or main-representative replacement endpoint is introduced.

## Onboarding and representative reuse

`POST /api/institutions` accepts:

```json
{
  "name": "Úrad práce Košice",
  "location": "Košice",
  "representativeEmail": "representative@example.test",
  "initialPassword": "SET-LOCALLY-FOR-A-NEW-ACCOUNT"
}
```

`initialPassword` is required only when creating a new account. Existing eligible
REPRESENTATIVE accounts retain their identity and credentials. Matching a USER or ADMIN
email returns a conflict; onboarding never elevates them. Success returns
`{operationId,institutionId}` only after the institution and its main assignment commit.

The actor and request key identify one intent. Reusing a key for changed organizational
inputs is a conflict. Passwords are excluded from fingerprints and operation storage.
A pending operation has a recoverable lease; an expired worker cannot finish another
worker's claim. Account provisioning commits independently of organizational assignment.
If assignment fails, retry the same key and payload to reconcile the same Account.

## Assignment batch

```json
{
  "branches": [{"id":"BRANCH-UUID","version":0}],
  "representativeEmail":"local-representative@example.test",
  "initialPassword":"SET-LOCALLY-ONLY-WHEN-NEW"
}
```

Omit or set `representativeEmail` to null to remove the selected local assignments.
Removal never deletes accounts or unrelated assignments. Each selected branch must
belong to the institution and match its submitted version. All changes commit together,
or none do. Assignment changes increment affected branch versions. The main representative
retains control of unassigned branches. A local representative cannot delegate authority.

A matching completed retry acknowledges the prior operation before checking old submitted
versions. It does not restore old assignments after a subsequent reassignment.

## Failures and limits

Safe domain failures return `{code}` with HTTP 400 for invalid input, 401 for missing/ended
authentication, 403 for denied authority, 404 for missing records, and 409 for stale
versions, conflicting request keys, parent mismatches or active operation claims.
Database failures return 503 without SQL or credential diagnostics. Submitted edits are
not applied on rejection. Missing data and unavailable lookups are distinct outcomes.

Names/designations are nonblank and at most 200 characters, optional location text at
most 1000, request keys at most 128, and a delegation request selects 1–100 distinct branches.
Credentials and internal session/operation records are never public response projections.

## Specification-led verification

`scripts/Test-Database.ps1` verifies these APIs and domain operations on real PostgreSQL.
Tests use IA/IB acceptance cases, including authorization loss, conflicting writes,
repeated requests after later reassignment, atomic delegation and provisioning recovery.
No existing test was changed. Source ingestion and exact upload-review contracts are now
implemented separately; see [Sources API](./sources-api.md). Reusable Knowledge and Procedures,
claim review (IR-02), Situation Guidance persistence and Feedback remain pending.
