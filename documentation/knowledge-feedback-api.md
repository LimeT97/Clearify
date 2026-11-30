# Reusable knowledge, GrillMe and feedback API

Implemented backend increment, 2026-11-30. These endpoints require a real server
session. The existing frontend has not yet been connected to them. Source ingestion
is described in [Sources API](./sources-api.md), and account/institution setup in
[Backend API](./backend-api.md).

## Request safety

Retain the session and XSRF cookies. Obtain the current token from
`GET /api/auth/session` and send `X-XSRF-TOKEN` on every mutation. Handle an expired
session by signing in again. Account role, current assignment, institution/branch
membership and submitted versions are checked on the server. An arbitrary account
ID, institution ID or role selected in the local frontend grants no authority.

## Generate and review

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/institutions/{institution}/knowledge/generate` | Scoped manager requests a profile or named procedure. |
| GET | `/api/institutions/{institution}/knowledge/managed?branchId=…` | Scoped manager reads exact retained revisions. |
| GET | `/api/institutions/{institution}/knowledge?branchId=…` | Signed-in reader gets eligible accepted current content for this scope. |
| GET | `/api/knowledge/{item}` | Signed-in reader gets one accepted current revision or an explained failure. |
| POST | `/api/knowledge-revisions/{revision}/reviews` | Scoped reviewer opens an actual review using `{requestKey}`. |
| GET | `/api/knowledge-reviews/{session}` | Scoped reviewer sees exact content, steps, checklist and permitted evidence. |
| POST | `/api/knowledge-reviews/{session}/decision` | Scoped reviewer confirms or rejects that exact target. |
| PUT | `/api/knowledge/freshness-policy` | ADMIN appends a versioned global or institution policy. |

Generation body:

```json
{
  "branchId": null,
  "procedureName": "Vydanie potvrdenia",
  "itemId": null,
  "itemVersion": null,
  "correction": null
}
```

Omit `procedureName` to prepare separate profile claims: information, hours, contacts
and FAQ. The name requests model generation rather than manual step authoring.
Custom steps still enter through admitted TXT/DOCX source files. A correction supplies
an existing `itemId`, its latest `itemVersion` and reviewer clarification; a procedure
request also supplies its name. It produces another immutable revision. It does not
edit the old body, children, evidence, approval or verification date. When correcting
a pending revision, also provide its current `reviewSessionId` and
`reviewSessionVersion`. The same pending session is retargeted with a version
increment; an older review window cannot finalize the replaced target. A completed
session stays frozen and a later revision receives a separate actual review.

Preparation selects active applicable sources. Files must have accepted upload
admission; pending replacements never displace their earlier eligible revision.
The accepted upload understanding is retained as context, while model citations
must quote actual extracted source text. Generation runs outside the transaction;
current scope, source state and version are rechecked before any draft is saved.
No complete result is saved on missing evidence, malformed model output, authority
loss or source removal during generation. Large context returns a limitation rather
than silently dropping part of the sources. The model adapter is replaceable and
shares the bounded worker/capacity infrastructure with chat.

Generation returns an array of `{itemId,revisionId,itemVersion,reviewSessionId}`.
New claims and procedures are pending, not ordinary published baselines. Matching
existing content retains its own review identity rather than inheriting another
revision's approval. Profile generation does not approve an entire institution.

Review decision body:

```json
{
  "revisionId": "<exact revision UUID>",
  "sessionVersion": 0,
  "observedDecisionOrder": 0,
  "outcome": "CONFIRMED"
}
```

`REJECTED` is the other supported outcome. Use versions/order from the review view,
not an assumed initial zero. A matching retry returns the original decision/date;
a conflicting repeat or stale order returns 409. A new review of unchanged text
uses a fresh `requestKey`. Decision, exact owner projection and delivery receipt
commit atomically in the shared PostgreSQL database. A late older-revision decision
cannot displace newer accepted content. A pending replacement leaves the current
accepted revision in use. Rejection excludes its target from current delivery.

The review view includes ordered steps and checklist and protected `evidence` in
addition to safe source attribution. An authorized representative can open exact
originals through the existing protected Sources route. An ADMIN never receives
an internal original or precise internal quote from this view. Ordinary delivery
of internal-source provenance contains only `{name,label:"internal file"}`.

Accepted output includes exact content/review IDs and versions, actual reviewer ID,
actual last verification date, policy version, due date and current-verification
status. Calendar-month expiry keeps the content visible and its actual date intact.
An accepted local version of the same kind/title overrides its general baseline
only for that branch. Removed source material is excluded from new preparation;
it does not automatically declare all previously reviewed derived claims false.
Source disclosure is re-evaluated for each projection.

Policy body: `{institutionId:null,version:1,months:1}` for the global scope. For a
first institution override, submit that institution and version 0. Only positive
whole months are accepted. Concurrent updates of the same expected version conflict.
The initial system default is one calendar month; it supplies no verification date
or invented reviewer. Later versions identify the authorizing ADMIN.

## Feedback

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/feedback/{kind}/{target}/rating` | Separate institution/procedure totals and own current choice. |
| PUT | `/api/feedback/{kind}/{target}/rating` | USER submits or replaces `{direction:1}` or `{direction:-1}`. |
| POST | `/api/procedures/{procedure}/reviews` | USER explicitly submits `{revisionId,requestKey,body}`. |
| GET | `/api/procedures/{procedure}/reviews` | Read submitted reviews, exact revisions, older-version labels and karma. |
| PUT | `/api/written-reviews/{review}/vote` | USER sets one current binary vote; repetitions have no extra effect. |
| POST | `/api/content-reports` | USER submits `{targetKind,targetId,revisionId,reason}`. |
| GET | `/api/institutions/{institution}/reports?branchId=…` | Currently scoped reviewer receives manual content reports. |

Rating `kind` is `INSTITUTION` or `PROCEDURE`. JSON direction must be the integer
1 or -1; zero, floats, strings, booleans and out-of-range values are rejected.
There is no implicit toggle-off on a repeated choice.

A rating stands alone. A written review is a separate explicit submission to the
exact current procedure revision. `requestKey` is a client-generated UUID retained
for retries; the same key/body returns the original review. Different content under
that key conflicts. A concurrent duplicate produces one review. There is no edit
endpoint: submitted written experiences remain immutable. A newer current revision
adds `earlierRevision:true` without moving the review. Votes determine author karma
as received upvotes minus downvotes; they never change content verification.

Report target kinds are `INSTITUTION` (no revision) and `KNOWLEDGE` (exact current
revision). Private conversations are not report targets or handoff payloads.
Reports remain available for manual scoped handling; they neither approve nor reject
content. Authoritative correction/rejection uses the GrillMe endpoints above.
Automatic triage, retention rules, email outreach and reminders are deferred.

## Current boundary and verification

This increment supplies reusable generation/review/publication and feedback APIs.
It does not connect account-owned guidance history, structured recommendations,
database → supplied-source → internet retrieval or the frontend. Guest access to
these new routes is not enabled. Existing source-original restrictions and chat
routes are unchanged. Live AI/Firecrawl credentials and end-to-end UI integration
have not been verified by the new isolated tests.

Flyway V4 adds the remaining reusable knowledge tables; V5 adds the four feedback
tables. Existing V1–V3 migration checksums are unchanged. Run the existing
`scripts/Test-Database.ps1` for disposable PostgreSQL acceptance tests and
`scripts/Test-Documents.ps1` for actual Tika parsing. The application database and
local `.env` are not used by either test runner.
