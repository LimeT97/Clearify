# Sources API and upload review

Implemented backend increment, 2026-11-29. The [domain specifications](../specifications/domains/sources/processes.md)
define behavior; this file documents the delivered HTTP surface and current limits.
See [authentication and organization contracts](./backend-api.md) first.

## Authentication and scope

Database mode is required. Get `/api/auth/session`, log in with its CSRF token, then send
`X-XSRF-TOKEN` and the session cookie on mutations. Current role and institution/branch
assignment are checked again after external calls and before persistence. Main representatives
manage institution-wide sources; local representatives manage their assigned branches and
can read inherited institution sources. ADMIN manages ordinary sources, but internal
originals and authenticated manual capture require a scoped REPRESENTATIVE.

## Files: stage, interpret, confirm

1. `POST /api/institutions/{institution}/sources/files` uses multipart fields `name`, `file`,
   optional `branchId`, `internal=false`, `custom=false`. HTTP 202 means staged, not admitted.
2. Tika extracts TXT, DOCX or text-layer PDF through a replaceable adapter. The existing
   model interprets source text as untrusted data. Files are bounded to 10 MB; extracted
   text to 60,000 characters. Unsupported or partial extraction returns a limitation.
3. Response contains `upload`, `review` and `limitation`. A successful interpretation
   gives a review session and exact immutable interpretation target. Read it with
   `GET /api/source-reviews/{session}`. A parser/model failure leaves the upload private.
4. Correct with `POST /api/sources/{source}/revisions/{revision}/clarify` and JSON
   `{sessionId, sessionVersion, interpretationId, text}`. Each correction creates a new
   target. Old interpretations cannot be confirmed as the current target.
5. Confirm with `POST /api/source-reviews/{session}/confirm` and JSON
   `{targetId, sessionVersion, observedDecisionOrder}`. Only the exact current confirmation
   admits the file revision. Matching retries retain the original decision ID and date.

Retry failed preparation with `POST /api/sources/{source}/revisions/{revision}/prepare`.
It reuses usable extraction and reconciles durable handoff receipts. No background scheduler
is claimed. `POST /api/sources/{source}/replacements` takes multipart `version`, `file`,
optional `custom`; it preserves the Source identity and previous accepted revision.

Upload admission confirms the interpretation of those bytes. It does not approve future
claims, mark an institution verified or generate its profile. Knowledge/profile/procedure
generation and ordinary claim review (IR-02) are subsequent increments.

## Web sources

| Method and endpoint | Input / behavior |
|---|---|
| POST `/api/institutions/{institution}/sources/links` | JSON `{name, branchId?, url}`; creates an unclassified supplied URL. |
| POST `/api/sources/{source}/refresh` | `{version}`; fetches through Firecrawl; records failure, login requirement, unchanged or a new revision separately. |
| POST `/api/institutions/{institution}/sources/discover` | `{branchId?, query}`; Firecrawl searches up to three results. Captures remain `CAPTURED_NOT_REVIEWED`; no institution or approval is invented. |
| POST `/api/sources/{source}/manual-session` | `{version}`; scoped REPRESENTATIVE receives a short-lived handle and interactive provider URL to log in manually. |
| POST `/api/manual-source-sessions/{handle}/capture` | Captures readable page content after manual login. The handle belongs to the initiating account and server session. |
| DELETE `/api/manual-source-sessions/{handle}` | Closes the owned temporary provider browser session. |

Manual sessions last at most five minutes. Source/version/authority are rechecked before
and after capture. Passwords, cookies and browser storage are not extracted or persisted.
Internal capture remains internal. No persistent login profile is created. Actual human
login to a real site remains to be validated with the configured Firecrawl account.

Public source URLs reject embedded credentials, secret query parameters and local/private
network addresses. Provider errors are controlled codes; raw provider diagnostics are not public.
An unavailable page or empty search is distinct from a successful capture. Publication dates
are retained when supplied, never invented from the fetch time.

## Metadata, originals and removal

| Method and endpoint | Behavior |
|---|---|
| GET `/api/institutions/{institution}/sources?branchId=...` | Scoped management metadata. |
| GET `/api/sources/{source}` | Scoped source and revision metadata. |
| POST `/api/sources/{source}/remove` | `{version}`; removes future availability, preserving history and prior decisions. |
| GET `/api/source-reviews/{session}/original` | Protected preview for the current upload review; internal preview requires scoped REPRESENTATIVE. |
| GET `/api/sources/{source}/revisions/{revision}/original` | Authenticated original, subject to visibility, scope and admission. |
| GET `/api/public-sources/{source}/revisions/{revision}/original` | Anonymous PUBLIC-only original; staged and internal revisions are denied. |
| GET `/api/sources/{source}/revisions/{revision}/attribution` | Public-safe projection: internal sources expose only `name` and label `internal file`. |

Originals use no-store, nosniff and sandbox headers. Internal URLs, bytes and precise
citations are excluded from public attribution. Removal is not factual rejection of all
historical information. Accepted old file revisions remain available during a replacement review.

## Persistence, failures and checks

Flyway V3 creates Sources, upload-interpretation/handoff and upload-review storage.
Confirmation commits an immutable decision, then Sources verifies its exact target before
admission. Delivery receipts distinguish pending, acknowledged and conflicted handoffs.
Concurrent source or interpretation edits return 409 rather than accepting a stale target.

Limits are explicit (for example `AI_NOT_CONFIGURED`); failed extraction or integration
does not fake upload completion. Firecrawl provider authentication failure is distinct
from a target site requiring manual login. Model calls share the existing four-call capacity
and close upstream streams on timeout. Tika and Firecrawl requests have bounded responses
and deadlines. Compose raises the API proxy upload limit to 11 MB using a root deployment
script, without editing the frontend tree.

`scripts/Test-Database.ps1` verifies scope, immutable targets, retry identity, old revisions,
authority loss, races, provider contracts and connected HTTP upload/discovery/manual capture.
`scripts/Test-Documents.ps1` verifies real Tika TXT/DOCX/PDF extraction and limitations.
External model and Firecrawl calls use isolated HTTP fixtures in automated tests. These
tests do not establish live provider compatibility or completion of the entire MVP.
