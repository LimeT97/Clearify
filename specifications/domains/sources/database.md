# Sources — Database

**Status:** Done — approved specification scope. Logical ER structure, five table definitions, enforcement/transactions, replacement-upload behavior, and cross-domain updates are approved and reviewed. Physical database/file storage and external integrations remain unspecified. Not implemented or executed against a database.

**Verification:** All nine class/sequence/ER diagrams were rendered and visually reviewed. The 38-scenario consistency walkthrough, 27 rule IDs, five table/ER column definitions, and cross-domain links/anchors were checked. The replacement sequence and two consuming guidance ER views were rerendered and visually reviewed. The coverage below is logical design review, not successful execution of authentication, parsing, access-control, or concurrency tests.

[Domain map](../../domain-analysis.md) · [Processes](./processes.md) · [Model](./model.md)

## Scope and conventions

- Store source identity/applicability/visibility/availability, original captured revisions, extracted results, retrieval outcomes, and durable handoff of source changes. Do not store passwords, cookies, tokens, authentication sessions, login-page secrets, or credential-bearing URLs as source data or diagnostic errors.
- Identifiers, references, timestamps, and counters are logical types. PostgreSQL, Spring JDBC, and Flyway are selected in the approved technical decisions. Apache Tika supplies document extraction through a replaceable adapter and Firecrawl supplies web search/capture. Physical schema details, browser-session isolation, and original-material storage remain implementation responsibilities.
- Institution, Branch, and Account references are external. Reuse [IB-05](../institutions-and-branches/processes.md#ib-05--obtain-institution-and-branch-records), the [Institution/Branch model](../institutions-and-branches/model.md#class-diagram), and [institution/branch storage](../institutions-and-branches/database.md#table-definitions); do not create local organization or assignment tables.
- Supplied sources require an existing institution. A branch-specific source also requires a branch belonging to that institution. Discovered material can remain unscoped; retrieval does not register organizations. Unscoped authenticated material cannot be exposed or captured through an unrelated representative's session: institutional authorization must first be resolved.
- Institution-wide availability is derived from source scope plus actual branch membership, not separate copied source rows. Local assignments do not grant institution-wide edit/remove authority.
- `source.version` is a nonnegative counter changed by accepted material, visibility, or availability mutations. External retrieval/parsing runs outside transactions; future-use publication rechecks current source state/version and authority.
- Publication dates describe the source, capture dates describe retained revisions, and retrieval dates describe actual successful access. No local field pretends that capture, unchanged retrieval, or internal visibility is verification.
- SourceAttribution is a derived public/restricted projection, not another table. Full provenance is available only through its authorized boundary. A database row's existence is not public-view permission or content approval.
- File receipt is private staging, not a completed upload. Only authorized interpretation/GrillMe preparation may consume staged material; ordinary content supply and public source viewing require revision-specific accepted admission. The file-only gate does not replace the existing linked/internet retrieval rules or approve unrelated future claims.

## Focused storage views

### Captured material and processing

```mermaid
erDiagram
    source ||--o{ source_revision : retains
    source |o--o{ retrieval_attempt : targets
    source_revision |o--o{ retrieval_attempt : captured_or_reused
    source_revision ||--o{ processing_result : processed_as
    source {
        id id PK
        text display_name
        enum kind
        ref institution_ref
        ref branch_ref
        text original_url
        enum visibility
        enum availability
        counter version
        timestamp removed_at
    }
    source_revision {
        id id PK
        id source_id FK
        counter revision_number
        fingerprint content_fingerprint
        material original_material
        text media_type
        text origin_url
        timestamp captured_at
        timestamp published_at
        enum admission_state
        ref interpretation_ref
        ref review_decision_ref
        counter admission_source_version
        timestamp upload_completed_at
    }
    retrieval_attempt {
        id id PK
        id source_id FK
        id revision_id FK
        counter source_version_at_start
        enum outcome
        timestamp started_at
        timestamp completed_at
        timestamp retrieved_at
        text safe_failure_code
    }
    processing_result {
        id id PK
        id revision_id FK
        enum outcome
        text extracted_text
        timestamp processed_at
        text safe_failure_code
    }
```

Each retained revision belongs to one source. Staged file material is private review preparation until accepted admission, not a successfully uploaded source. Its admission references identify the exact external interpretation and decision, while URL revisions use NOT_APPLICABLE. Retrieval/processing relationships remain unchanged; uploaded files do not require a remote retrieval attempt.

### Durable source-change handoff

```mermaid
erDiagram
    source ||--o{ source_change : records
    source_revision |o--o{ source_change : material_revision
    source {
        id id PK
        counter version
        enum visibility
        enum availability
    }
    source_revision {
        id id PK
        id source_id FK
        enum admission_state
    }
    source_change {
        id id PK
        id source_id FK
        id revision_id FK
        enum change_kind
        counter source_version
        timestamp created_at
        enum handoff_status
    }
```

The change is a durable coordination record, not a new review decision or user notification. A material event references a revision of the same source; source removal or visibility changes need not reference one. Source versions and change identities allow Knowledge and Procedures to correlate repeated/out-of-order delivery and coordinate with Information Review. No consumer's schema is defined here.

## Table definitions

### source

**Purpose:** Identify the logical resource and enforce current applicability, visibility, and future availability.

| Column | Purpose | Keys and constraints |
|---|---|---|
| `id` | Stable source reference. | Primary key; required. |
| `display_name` | Name suitable for source attribution. | Required and nonblank; public internal attribution reveals this name only with the internal label. |
| `kind` | Supplied file, supplied URL, or discovered URL. | Required enum: `SUPPLIED_FILE`, `SUPPLIED_URL`, `DISCOVERED_URL`. |
| `institution_ref` | Existing institutional scope. | Required for supplied kinds; optional for discovered material. External reference. |
| `branch_ref` | Optional local scope. | External reference; if present, institution_ref must exist and match actual branch parent. |
| `original_url` | Original linked/discovered resource where applicable. | Required for URL kinds; optional for uploaded files. Restricted when internal/unclassified; no credential-bearing URL. |
| `visibility` | Audience classification. | Required: `UNCLASSIFIED`, `PUBLIC`, or `INTERNAL`. Unclassified originals/URLs are not exposed publicly. |
| `availability` | Future source-use state. | Required: `PENDING_UPLOAD`, `ACTIVE`, or `REMOVED`; PENDING_UPLOAD is the initial supplied-file state until accepted admission. |
| `version` | Current mutation counter. | Required nonnegative counter; compared/incremented in write transactions. |
| `removed_at` | Source removal time. | Required for REMOVED; absent for PENDING_UPLOAD/ACTIVE. |

No global URL/name uniqueness merges sources across institutions or access scopes. Exact source-registration deduplication and retry identity remain a physical/integration policy; it must not collapse distinct institutional sources or expose internal originals. A supplied-file Source remains PENDING_UPLOAD until at least one exact revision/interpretation admission is accepted. A replacement can be staged while the Source remains ACTIVE for its previously accepted revision; queries must not select an unaccepted latest revision merely by maximum revision_number. ACTIVE alone also does not settle visibility or content-review eligibility.

Only positively classified PUBLIC originals may be delivered to USER/Guest. A login requirement sets INTERNAL before protected capture/public delivery. Capture does not silently downgrade an internal source to public. The model includes no automatic reactivation or visibility-downgrade operation. Public information derived from internal material is a separate approved permission, not a PUBLIC source state.

### source_revision

**Purpose:** Preserve original material and provenance without overwriting evidence previously used by other domains.

| Column | Purpose | Keys and constraints |
|---|---|---|
| `id` | Stable revision identity. | Primary key; required. |
| `source_id` | Owning source. | Required foreign key to source.id. |
| `revision_number` | Revision order within the source. | Required positive counter; unique with source_id. |
| `content_fingerprint` | Compare captured material and relevant provenance. | Required; not globally unique and not an approval marker. |
| `original_material` | Retained original file or content-only page capture. | Required logical material value. Physical inline/blob/private storage choice remains open; original and context must remain retrievable under access checks. |
| `media_type` | Original/captured material format. | Required; supported format/parser rules are checked by the application. |
| `origin_url` | Captured resource URL for historical provenance. | Optional for file uploads; present for linked captures; credential-free and restricted under source visibility. |
| `captured_at` | Revision retention time. | Required; not a substitute for publication, retrieval, or verification. |
| `published_at` | Source publication date when known. | Optional; missing remains unknown. |
| `admission_state` | File upload admission, distinct from later claim approval. | Required: `NOT_APPLICABLE` for URL captures; `STAGED`, `AWAITING_REVIEW`, or `ACCEPTED` for supplied-file revisions. |
| `interpretation_ref` | Current upload interpretation owned by Knowledge and Procedures. | Required before AWAITING_REVIEW/ACCEPTED; does not identify a parsing result or credentials. |
| `review_decision_ref` | Information Review [review decision](../information-review/database.md#review_decision) bound to this revision and current interpretation. | Required for ACCEPTED; exact decision/matching outcome validated through its owner. |
| `admission_source_version` | Source version bound to the staged admission attempt. | Required for file admission; used to reject unrelated concurrent source/replacement mutations during finalization. |
| `upload_completed_at` | Actual accepted upload completion time. | Required only for ACCEPTED; absent for all incomplete and NOT_APPLICABLE revisions. Not a fabricated source publication or claim-verification date. |

Use a unique `(source_id, id)` candidate key for same-source composite foreign keys. Original material/provenance is immutable; admission metadata can advance only through the authorized workflow, preserving the target/decision references. A completed file upload requires an accepted decision for this exact current interpretation; reception/parsing success, a missing decision, stale acceptance, or mere handoff acknowledgement is insufficient.

New file/replacement bytes can be persisted privately as STAGED and then AWAITING_REVIEW solely for immediate GrillMe. An unconfirmed clarification leaves upload_completed_at absent; no public original, attribution, ordinary content use, or user guidance can refer to that unadmitted revision. Authorized preparation/reviewer inspection is the sole exception. A corrected-and-accepted interpretation must be the exact interpretation finalized, not an old cached model draft. Acceptance does not blanket-approve unrelated/future claims. For linked retrieval, changed material creates a revision and unchanged access can reuse one under its existing rules; NOT_APPLICABLE does not mean verified.

For new content, file queries select only ACCEPTED revisions of ACTIVE sources; historical references can still identify their exact earlier accepted revision. Staging a replacement does not displace that accepted revision unless its own content/review/withdrawal rules independently require it. Fingerprint canonicalization and physical staging/retention mechanisms remain implementation choices.

### retrieval_attempt

**Purpose:** Record actual retrieval/search/access outcomes independently of claim approval or successful extraction.

| Column | Purpose | Keys and constraints |
|---|---|---|
| `id` | Attempt identity. | Primary key; required. |
| `source_id` | Known target source, if one exists. | Optional foreign key to source.id. |
| `revision_id` | Captured/reused material, where successful. | Optional; composite FK `(source_id, revision_id)` to source_revision. A non-null revision requires source_id. |
| `source_version_at_start` | Source mutation version used for external access. | Required for known-source retrieval; optional for a source-free search. |
| `outcome` | Current attempt result. | Required: `IN_PROGRESS`, `AUTH_REQUIRED`, `CAPTURED`, `NO_RESULT`, `ACCESS_UNAVAILABLE`, `FAILED`, or `STALE`. |
| `started_at` | Attempt start time. | Required. |
| `completed_at` | Terminal attempt time. | Required for CAPTURED, NO_RESULT, ACCESS_UNAVAILABLE, FAILED, STALE; optional while in progress/authentication pending. |
| `retrieved_at` | Actual successful source-access time. | Required for CAPTURED; absent for failed/pending/no-result access. |
| `safe_failure_code` | Controlled explanation of a limitation. | Optional; no raw page dumps, login values, session metadata, or secret-bearing exception payloads. |

CAPTURED requires a source and same-source revision. Non-capture outcomes do not expose partial material as an eligible capture. A source-free no-result search can end NO_RESULT; successful candidate captures are represented per actual Source, without creating fictitious organization records. An authentication continuation retains the attempt identity and may advance its starting version only for its own recorded visibility transition; unrelated mutations must be revalidated, not silently adopted.

### processing_result

**Purpose:** Retain extracted content/context or an explicit processing limitation for one immutable revision.

| Column | Purpose | Keys and constraints |
|---|---|---|
| `id` | Processing-result identity. | Primary key; required. |
| `revision_id` | Revision processed. | Required foreign key to source_revision.id. |
| `outcome` | Extraction outcome. | Required: `SUCCEEDED` or `LIMITATION`. |
| `extracted_text` | Usable extracted information/context. | Required and nonblank for SUCCEEDED; absent for LIMITATION. Remains restricted raw material when its source is internal. |
| `processed_at` | Actual processing-result time. | Required; not verification. |
| `safe_failure_code` | Controlled explanation of a processing limitation. | Required for LIMITATION; no credentials or fabricated extraction. |

Multiple outcomes can reference one revision, preserving failures and later successful processing. The consuming-domain contract must select a usable successful result for the exact revision rather than treating the latest failed attempt as invented content. Original visual viewing does not depend on extraction succeeding. Supported document inputs are TXT, DOCX, and PDF with a text layer, extracted through a replaceable Apache Tika adapter. Legacy DOC, scans, and OCR are outside this increment. Parser versioning and partial-extraction policy remain implementation details; a partial/empty extraction is not silently declared a full successful result.

### source_change

**Purpose:** Durably hand off material, visibility, or removal changes to Knowledge and Procedures for coordination with content/review owners.

| Column | Purpose | Keys and constraints |
|---|---|---|
| `id` | Stable handoff/event identity. | Primary key; required; reused across delivery retries. |
| `source_id` | Changed source. | Required foreign key to source.id. |
| `revision_id` | Relevant material where applicable. | Required for MATERIAL_CHANGED/UPLOAD_REVIEW_REQUIRED; optional otherwise; same-source composite FK when present. |
| `change_kind` | Change category. | Required: `UPLOAD_REVIEW_REQUIRED`, `MATERIAL_CHANGED`, `VISIBILITY_CHANGED`, or `REMOVED`. |
| `source_version` | Source mutation marker at creation. | Required; unique with source_id and change_kind. |
| `created_at` | Change commit time. | Required; not publication or verification. |
| `handoff_status` | Downstream acknowledgement state. | Required: `PENDING` or `ACKNOWLEDGED`. |

An event is inserted with its source mutation. UPLOAD_REVIEW_REQUIRED is a purpose-restricted request to Knowledge and Procedures for immediate interpretation/GrillMe preparation; it must never be consumed as an ordinary available-material event. A staged file emits no MATERIAL_CHANGED publication until matching accepted admission. PENDING survives failed delivery; ACKNOWLEDGED means receipt, not upload completion, claim approval, or finished downstream processing. Deliver outside transactions with stable id/version; deduplicate and recheck current state before consuming any event. Delayed review or material events cannot resurrect removed sources or release unconfirmed or stale revisions.

## Rule-to-enforcement mapping and transaction requirements

### Rule enforcement

| Rules | Enforcement and responsibility |
|---|---|
| SRC-R01 | Current backend identity/role and IB-05 assignment/membership checks on manager writes; scope is not inferred from creator identity. |
| SRC-R02, SRC-R03 | Institution/optional branch applicability and actual membership; no copied editable branch sources or automatic claim precedence. |
| SRC-R04, SRC-R05 | Input/category validation and TXT/DOCX custom-content notice; no direct custom-content authoring field. |
| SRC-R06 | File admission state and exact external interpretation/review references; T1/T2 stage privately and release only after immediate GrillMe acceptance. Pending review is not completed upload. |
| SRC-R11, SRC-R17 | Source admission is not blanket claim approval; no organization-creation or representative-editable review settings. Information Review owns decisions/configuration. |
| SRC-R07, SRC-R18 | Knowledge and Procedures issues selection/freshness requests; this schema defines no scheduler/threshold. |
| SRC-R08 | External representative-controlled authentication and content-only capture; schema/log allowlists exclude login secrets. No claim of an implemented isolation mechanism. |
| SRC-R09 | INTERNAL classification before protected capture; authentication pending is its own outcome; UNCLASSIFIED is withheld publicly. |
| SRC-R10 | Explicit retrieval outcomes and nullable source/revision references for truthful no-result/failure cases. |
| SRC-R12 | Separate publication/capture/retrieval fields; missing dates retained; no fabricated verification. |
| SRC-R13 | Extraction or LIMITATION is retained separately; staged material is accessible only to authorized interpretation/review preparation. Ordinary supply requires accepted file admission. |
| SRC-R14 | Ordinary source viewing requires accepted admission for files plus classified PUBLIC visibility; protected reviewer access is separate. |
| SRC-R15, SRC-R16 | Authorized full-provenance boundary versus public name/"internal file" projection; protected original serving and history rendering must preserve the boundary. |
| SRC-R19 | Immutable material, stable source_id, immediate review of replacements, accepted-revision selection, and final admission checks under source lock/version. |
| SRC-R20, SRC-R21 | Changed/unchanged/failure outcomes do not approve or reject claims; source_change communicates material changes without rewriting old evidence. |
| SRC-R22 | Final source eligibility/version check before future-use publication; REMOVED never becomes ACTIVE through capture. |
| SRC-R23, SRC-R24 | Manager scope check and transactional source deactivation; inherited availability derives from the same source state. |
| SRC-R25 | Retain revisions/provenance; removal keeps access restrictions and provides no public file path. |
| SRC-R26, SRC-R27 | Durable handoff to Knowledge and Procedures; review/content/history effects stay with their owners, not database cascades here. |

### T1 — Register supplied material

1. Obtain usable current Account/role and source-management scope. Require the selected institution and actual branch parent where applicable. Recheck authority at the source-write boundary through the owning contracts; no usable authority result means no write.
2. Validate URL/file format and custom-content flow. Register links with their existing availability/UNCLASSIFIED rules. For a file, create a PENDING_UPLOAD Source and private STAGED revision; bind admission_source_version to the staged source version.
3. Commit staged original, scope, version, and UPLOAD_REVIEW_REQUIRED request atomically. This is review preparation, not a completed upload or ordinary MATERIAL_CHANGED publication. A link with no successful capture has no invented revision.
4. Immediately dispatch the restricted preparation request to Knowledge and Procedures; parsing/model interpretation and GrillMe happen outside the write transaction. Retain the exact current interpretation_ref when ready and mark AWAITING_REVIEW. An unavailable or unconfirmed review never completes the upload.
5. On confirmation or corrected-and-accepted interpretation, validate the authoritative Information Review decision targets this exact revision and its current interpretation. Recheck current reviewer/manager scope, source eligibility, admission_source_version, and decision freshness; an expired or mismatched callback cannot release material.
6. Under source/revision locks, mark admission ACCEPTED, retain review_decision_ref and upload_completed_at, change a first file Source to ACTIVE, increment source.version, and insert MATERIAL_CHANGED together. Only this commit completes the upload/inherited availability. Leave unresolved clarification in AWAITING_REVIEW with no completion time or material publication.

Sources stores references to the external gate decision, not a locally invented review verdict. This admission verifies the current interpretation, not every future claim. Completion must be idempotent for an already admitted revision/decision: a repeated accepted callback returns its prior completion without another version/event mutation, after current access checks for the response. Registration/interpretation retry details and uncertain commit recovery still require physical/integration design. URL equality does not justify cross-scope merging.

### T2 — Begin, classify, and finalize retrieval or refresh

1. Check the requested source is active and the caller/owning-domain request is authorized. Record an attempt and source starting version in a short transaction. Source-free search is allowed; candidate captures subsequently resolve actual Source identities.
2. Perform search/access outside the write transaction. If login is required, lock the known source and mark it INTERNAL, increment its version, record VISIBILITY_CHANGED, and set AUTH_REQUIRED atomically. Require an existing authorized institutional scope before representative authentication/capture; unresolved scope remains pending rather than bypassing access control.
3. The representative signs in through their controlled browser boundary. Secrets do not reach model/source inputs or logs. The authorized continuation adopts the version of its own classification transition; other intervening changes require revalidation. No login completion means no capture success.
4. Finalization locks source/attempt and rechecks availability, current source version, authorization where required, and content-only capture. A removed source, lost authority, or competing mutation must not publish the late material. Record an appropriate limitation/STALE outcome rather than reactivating or overwriting the source.
5. For usable unchanged material, link the attempt to the existing source revision with actual retrieved_at; do not create verification or duplicate material. For changed material/provenance, allocate the next source-local revision, retain original material, increment source version, and insert MATERIAL_CHANGED in the same transaction.
6. Capture outcome, same-source revision reference, dates, and any visibility change commit consistently. Positively classified non-internal capture can move UNCLASSIFIED to PUBLIC with its source-version change and VISIBILITY_CHANGED handoff; successful access never silently downgrades INTERNAL. Failure/pending/no-result outcomes retain earlier evidence and do not acquire fabricated revision or verification fields.

For replacement files, check the existing ACTIVE SUPPLIED_FILE Source and current source-manager authority. Under its expected version, stage a new immutable revision under the same source_id, bind admission_source_version, increment version, and insert only UPLOAD_REVIEW_REQUIRED. Preserve the prior ACCEPTED revision as available unless its own content/withdrawal rules independently exclude it. Prepare the current interpretation and run immediate GrillMe; apply the same decision/authority/version/target checks and atomic admission completion as T1. Only matching accepted admission adds MATERIAL_CHANGED and upload_completed_at. Unconfirmed or stale replacement review does not displace old accepted material or reactivate REMOVED. Reuse the TXT/DOCX custom-content rule; no remote retrieval time is fabricated for an upload.

External access is not one transaction with local storage. Row locks, optimistic comparisons, and retry/deduplication syntax depend on the chosen database. A fingerprint detects sameness under the source lock; it is not a global source identity. Completing two overlapping refreshes or replacements cannot silently overwrite newer accepted material: a competing version is rejected/revalidated under this contract.

### T3 — Retain processing results and supply/view material

1. Resolve exact revision, admission state, and authorized request purpose. Before acceptance, permit processing/raw inspection only for the matching upload interpretation/immediate GrillMe. Reject ordinary-use and public-view requests for STAGED/AWAITING_REVIEW file revisions; PUBLIC visibility cannot bypass admission. Read authorized preparation material through its private boundary.
2. Parse outside the write transaction. Record SUCCEEDED with real extracted text or LIMITATION with a controlled explanation against the same revision; do not mutate its original evidence.
3. Before ordinary new content supply, recheck ACTIVE source and ACCEPTED file admission (or NOT_APPLICABLE for URL capture). A removed source may retain diagnostic/historical results without future-use eligibility. Do not replace an exact requested revision with a staged latest revision or silently substitute another one. Staged processing results remain review-only regardless of extraction success.
4. For ordinary viewing/attribution, check file admission first, then current source visibility and viewer scope, including original-byte routes. Unadmitted files are withheld; admitted PUBLIC originals may be viewed; INTERNAL originals/raw results require a scoped representative. Reviewer inspection before admission is limited to the matching authorized interpretation/review purpose, not unrestricted representative browsing.
5. Public internal attribution is an explicit allowlist: display_name and the label "internal file". Do not serialize origin URLs, storage references, precise citations, original payloads, or extracted_text into that representation. Derived public information and supplied review/date metadata follow the content owners' separate approved rules.

No public raw-source endpoint may bypass classification by accepting a revision/result id directly. Authorized processing of internal material by Knowledge and Procedures is a service-to-service operation for derived information, not USER/Guest raw access. Ordinary institutional authority does not grant private conversation access.

### T4 — Remove supplied material and enqueue handoff

1. Obtain current actor identity/role and institutional management scope. The branch-only assignment cannot remove an inherited institution-wide source.
2. Lock the source and recheck scope, supplied-source kind, and expected version. On a conflict/denial/storage failure, do not report successful removal.
3. Set REMOVED and removed_at, increment version, and insert the REMOVED source_change together. Preserve revisions, attempts/results, and visibility restrictions; no historical deletion cascade is implied.
4. Commit atomically. Future eligibility queries and T2/T3 finalization see removal; inherited branch availability stops because it references this source rather than independent active copies.

### Handoff — Deliver source changes

Read PENDING changes after commit and send stable id/version/kind and authorized references to Knowledge and Procedures. UPLOAD_REVIEW_REQUIRED immediately starts purpose-restricted interpretation/GrillMe preparation, not reusable-content publication; acknowledgement only confirms receipt. Mark ACKNOWLEDGED after owner acknowledgement. Lost acknowledgement may cause repeats; deduplication/current-state checks remain required. No handoff acknowledgement completes an upload, reactivates a source, or replaces the authoritative review decision. No transport or completed owner integration is selected here.

### Specification consistency review

The following maps all 38 approved scenarios to model/sequences and logical storage. These are reviewed design paths, not executed tests.

| Scenario | Model/sequence coverage | Storage/enforcement coverage |
|---|---|---|
| SRC-01-A01 | Institution-wide Source after accepted admission. | PENDING_UPLOAD becomes ACTIVE only with matching accepted interpretation; branch inheritance then follows membership. |
| SRC-01-A02 | Branch-specific staged file. | Scoped review preparation; ordinary branch availability requires admission, without blanket claim approval/precedence. |
| SRC-01-A03 | SRC-01 wrong-scope branch. | Current Account/assignment check before T1 commit. |
| SRC-01-A04 | Inherited scope versus management authority. | Local assignment does not authorize institution-wide mutation. |
| SRC-01-A05 | SRC-01 custom-content notice. | TXT/DOCX input flow; no direct custom-content field or review bypass. |
| SRC-01-A06 | Source plus AUTH_REQUIRED attempt. | UNCLASSIFIED withheld, then INTERNAL before authenticated capture. |
| SRC-01-A07 | Unsupported/processing limitation path. | Format validation and truthful processing_result; no fabricated extraction. |
| SRC-01-A08 | Staged/unfinished immediate GrillMe. | AWAITING_REVIEW has no completion timestamp or ordinary material publication; review-purpose access only. |
| SRC-01-A09 | Interpretation clarification ends without confirmation. | No ACCEPTED admission/completion; staged material remains unavailable to ordinary viewers/consumers. |
| SRC-01-A10 | Corrected-and-accepted current interpretation. | Exact interpretation/review refs plus source-version/scope checks; atomic admission completion, not stale callback reuse. |
| SRC-02-A01 | Accessible-source capture. | Revision original/origin/publication plus actual attempt retrieved_at. |
| SRC-02-A02 | Scoped representative and content-only browser boundary. | INTERNAL classification; no credentials/session fields in persistence or diagnostics. |
| SRC-02-A03 | Authentication-pending branch. | AUTH_REQUIRED with no capture/revision fabricated. |
| SRC-02-A04 | Access/failure branches. | Distinct ACCESS_UNAVAILABLE/FAILED results. |
| SRC-02-A05 | Source-free no-candidate attempt. | Nullable source reference and NO_RESULT, no fictional source/organization. |
| SRC-02-A06 | Discovered-source and external review ownership. | Optional discovered scope; no local organization or claim-approval table. |
| SRC-03-A01 | Admitted PUBLIC original viewing. | Original delivery checks file admission and current visibility; independent of extraction success. |
| SRC-03-A02 | Scoped internal viewer branch. | Current identity/IB scope before full evidence/original delivery. |
| SRC-03-A03 | Denied public internal-source access. | Backend allowlist and protected raw-material routes. |
| SRC-03-A04 | Unrelated representative denied. | REPRESENTATIVE role alone insufficient for internal scope. |
| SRC-03-A05 | Public SourceAttribution projection. | Name plus "internal file", without raw material, URL, or precise citation. |
| SRC-03-A06 | Distinct metadata concepts. | Nullable published_at; retrieved_at/captured_at never verification. |
| SRC-03-A07 | ProcessingResult limitation. | LIMITATION lacks extracted_text and explains actual parsing failure. |
| SRC-03-A08 | Approval remains external. | Admission references the authoritative external interpretation decision; visibility/extraction does not invent claim approval or verification. |
| SRC-04-A01 | New SourceRevision and material change. | T2 preserves old revision, increments version, and atomically adds source_change. |
| SRC-04-A02 | Attempt reuses revision. | Actual retrieval outcome without false verification or overwritten material. |
| SRC-04-A03 | Expired-login/manual-authentication branch. | AUTH_REQUIRED, INTERNAL, content-only boundary; no credential persistence. |
| SRC-04-A04 | Refresh failure retains evidence. | Failed attempt separate from immutable revisions and external review. |
| SRC-04-A05 | Removal versus late capture. | T2/T3 current state/version checks; no reactivation through refresh. |
| SRC-04-A06 | SRC-04 staged replacement and immediate GrillMe. | Same source_id and old accepted evidence remain; review request is distinct from publication, which requires matching acceptance. |
| SRC-04-A07 | SRC-04 invalid/conflicting replacement branch. | Validate format, scope, ACTIVE state, and expected version before inserting the revision; failed transaction applies no replacement. |
| SRC-04-A08 | Unconfirmed replacement. | Accepted-revision filtering excludes staged newest material; old accepted revision remains subject to its own eligibility rules. |
| SRC-04-A09 | Stale interpretation decision or lost authority/removal. | Exact target/decision, admission_source_version, current scope/state, and idempotent accepted completion checks. |
| SRC-05-A01 | Institution-wide source removal. | T4 changes one source; all inherited availability follows REMOVED. |
| SRC-05-A02 | Local source removal. | Only selected source/branch applicability changes. |
| SRC-05-A03 | Local actor cannot remove inherited source. | Current source-management scope checked before T4 write. |
| SRC-05-A04 | Retained revisions and owner handoff. | No history cascade or automatic derived-claim rejection; durable change record. |
| SRC-05-A05 | Removed internal material remains restricted. | Current visibility check applies to historical evidence and original viewing. |

The review additionally walks competing refreshes, same-source revision links, public requests by raw revision/result id, file viewing after extraction failure, visibility classification before authenticated capture, removal while parsing, and repeated/out-of-order handoff delivery. Physical access controls, parser isolation, SQL transactions, and concurrency remain unexecuted.

## Open policies and limitations

| Owner or boundary | Required contract | Current position |
|---|---|---|
| [IA-01](../identity-and-access/processes.md#ia-01--sign-in-and-identify-the-current-account) | Current Account/role authority, authorized internal-service access, and revocation freshness during a local source write. | Reuse [Account](../identity-and-access/database.md#account) identity. Physical coordination for concurrent revocation remains open. |
| [Institutions and Branches](../institutions-and-branches/processes.md#ib-05--obtain-institution-and-branch-records) | Actual parent membership and current management/internal-view scope. | Reuse approved definitions; source writes must coordinate with concurrent assignment removal. Exact cross-domain authorization enforcement remains to be implemented. |
| Browser/session integration | Manual representative authentication and content-only capture, including exclusion of session secrets and credential-bearing URLs. | Required, not implemented. An authenticated unscoped discovery remains pending until authorized institutional association is established. |
| [KP-01](../knowledge-and-procedures/model.md#kp-01--interpret-sources-and-prepare-institution-information) and [KP-04](../knowledge-and-procedures/model.md#kp-04--maintain-revisions-and-freshness) | Immediate staged-file interpretation, exact interpretation references, purpose-restricted preparation versus ordinary content supply, handoff acknowledgement, and revision/result selection. | Reuse [upload_interpretation](../knowledge-and-procedures/database.md#upload_interpretation) for the exact interpretation reference and [integration_event](../knowledge-and-procedures/database.md#integration_event) for durable intake. Sources owns admission. Receipt acknowledgement cannot complete admission. |
| [IR-01](../information-review/processes.md#ir-01--review-a-staged-file-interpretation) | Immediate file-interpretation GrillMe, exact target/decision validation, reviewer authority, claim review, and ADMIN-only setup. | Validate the exact confirmation and deduplicate retries by decision ID under the [delivery and retry contract](../information-review/database.md#rule-to-enforcement-mapping-and-transactions). Sources owns admission. |
| [Situation Guidance](../situation-guidance/database.md#information_reference) | Source/revision references and public versus restricted attribution, including stored historical evidence. | Existing information_reference/guidance_evidence stay owned there. Public rendering must not leak protected URLs/precise citations from captured evidence or historical messages; concrete serialization/redaction contract remains open. |
| Physical storage and ingestion | Database product/types, private original-material storage, supported Word variants, parser/viewer support, request/source deduplication, retries, locking, fingerprint canonicalization, and retention. | Logical specification only; no executable migrations or credentials are created. |
| Uploaded-file refresh | Authorized replacement upload under the existing Source, retaining earlier revisions/references. | Approved in SRC-R19 and T2; physical upload/transaction implementation remains pending. Stored bytes alone do not provide an external freshness signal. |
| Lifecycle and disclosure transitions | Explicit reactivation/visibility downgrade, repeated-removal policy, source move/merge, and retained-material cleanup. | No such new process is introduced by these tables. |

Cross-domain reconciliation now links the approved institutional scope and Situation Guidance evidence definitions without duplicating their records. Situation Guidance's [information_reference](../situation-guidance/database.md#information_reference) includes optional exact source_revision_ref with same-source validation, and its public current/history presentation applies SRC-R15/SRC-R16 while stored evidence remains intact. Institutions and Branches links Source applicability back to IB-05. Knowledge and Procedures owns [upload_interpretation](../knowledge-and-procedures/database.md#upload_interpretation) and applies material and visibility changes under [KP-04](../knowledge-and-procedures/model.md#kp-04--maintain-revisions-and-freshness). Concrete integrations with Identity and Access, Information Review, and Feedback and Reputation remain pending. Uploaded-file replacement is approved under SRC-R19/T2, with old revisions and identity retained.
