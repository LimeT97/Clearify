# Knowledge and Procedures — Database

**Status:** Done — approved specification scope. Logical design approved with combined workflow steps 4–6: nine tables and three focused ER views. No database product, physical migration, executable integration, or runtime implementation is selected.

**Verification:** All three ER views and the four related sequences rendered and passed visual review. The nine tables match ER entities/selected columns; the 28 rules, 32 acceptance scenarios, and all domain links/anchors were checked. Consistency review and consumer cross-references are complete. Enforcement below is a logical requirement, not evidence of executed database, permission, review, or concurrency tests.

[Domain map](../../domain-analysis.md) · [Processes](./processes.md) · [Model and sequences](./model.md)

## Scope and conventions

- This domain stores reusable knowledge identities/revisions, procedure steps and what-to-bring items, exact evidence associations, staged-file interpretations, ADMIN freshness policies, and durable integration work. It does not duplicate source originals, organizational assignments, authoritative review history, or private conversations.
- `id` is a stable logical primary key. `ref`, `date`, `timestamp`, `text`, `structured`, `enum`, `integer`, and `boolean` are logical types; their physical representation remains unspecified. Unmarked fields are required; explicitly optional fields can be null.
- Local foreign keys and composite keys enforce ownership. External Account/Institution/Branch/Source/SourceRevision/ReviewDecision references retain their owners' identities; their concrete foreign-key and revocation protocols remain open.
- Reuse [IB-05](../institutions-and-branches/processes.md#ib-05--obtain-institution-and-branch-records) for actual institutional membership/current authority, [source_revision](../sources/database.md#source_revision) for file admission, and [source_change](../sources/database.md#source_change) for source events. Information Review owns actual decisions, targets, reviewers, and review history.
- Content bodies and their evidence/children are immutable after review submission; correcting content creates a distinct revision or interpretation. Current pointers, delivery state, and owner-supplied review projections can change through version-checked transactions. Retain old content and evidence; never cascade a source removal into historical deletion.
- Existence/current selection is not permission or approval. Ordinary reads recheck rejection, applicable scope, source/file eligibility, and current disclosure. Historical source references must not be silently replaced with latest revisions.
- Publication, retrieval, preparation, actual verification, and delivery times have separate meanings. Null unknown dates stay null. No capture/generation event supplies a verification date.
- ER views show selected fields. Table definitions below are authoritative for the complete logical field set. `external_*` entities are references owned elsewhere and are not additional local tables.

## Focused storage views

### Reusable content and owned procedure elements

```mermaid
erDiagram
    knowledge_item ||--o{ knowledge_revision : versions
    knowledge_item |o--o| knowledge_revision : selects_current
    knowledge_revision ||--o{ procedure_step : ordered_steps
    knowledge_revision ||--o{ checklist_item : what_to_bring
    knowledge_item {
        id id PK
        enum kind
        ref institution_ref
        ref branch_ref
        id current_revision_id FK
        integer version
    }
    knowledge_revision {
        id id PK
        id knowledge_item_id FK
        integer revision_number
        text title
        text body
        enum review_state
        ref review_decision_ref
        date last_verified_on
        integer review_version
    }
    procedure_step {
        id id PK
        id knowledge_revision_id FK
        integer position
        text instruction
    }
    checklist_item {
        id id PK
        id knowledge_revision_id FK
        integer position
        text description
    }
```

The selected revision must belong to the selecting item. Optional ER cardinalities allow partial drafts, not empty successful procedures or non-procedure children.

### Evidence links and exact staged interpretations

```mermaid
erDiagram
    evidence_reference ||--o{ evidence_binding : supports
    knowledge_revision ||--o{ evidence_binding : owns
    procedure_step |o--o{ evidence_binding : step_target
    checklist_item |o--o{ evidence_binding : checklist_target
    external_source_revision |o--o{ evidence_reference : exact_material
    external_source_revision ||--o{ upload_interpretation : interpreted_as
    evidence_reference {
        id id PK
        enum kind
        ref source_ref
        ref source_revision_ref
        ref review_decision_ref
        text protected_locator
    }
    evidence_binding {
        id id PK
        id evidence_reference_id FK
        id knowledge_revision_id FK
        id procedure_step_id FK
        id checklist_item_id FK
    }
    upload_interpretation {
        id id PK
        ref source_ref
        ref source_revision_ref
        integer source_version_at_preparation
        integer interpretation_number
        text interpreted_content
        ref review_decision_ref
    }
    external_source_revision {
        ref id PK
    }
```

Each binding targets either the whole revision or one of its own steps/items. Each interpretation targets exactly one staged source revision; several retained interpretations can exist for that revision. Sources' current interpretation reference, rather than maximum interpretation number alone, identifies admission eligibility. External review references are defined in the tables without inventing an Information Review ER schema.

### Freshness and durable integration

```mermaid
erDiagram
    external_institution |o--o{ freshness_policy : optional_override
    external_institution |o--o{ knowledge_item : institutional_scope
    knowledge_item |o--o{ integration_event : optional_target
    knowledge_revision |o--o{ integration_event : optional_revision
    upload_interpretation |o--o{ integration_event : optional_interpretation
    freshness_policy {
        id id PK
        ref institution_ref
        integer policy_version
        integer interval_months
        timestamp effective_from
        ref changed_by_account_ref
    }
    integration_event {
        id id PK
        enum direction
        text owner
        text operation_key
        enum kind
        enum state
        id knowledge_item_id FK
        id knowledge_revision_id FK
        id upload_interpretation_id FK
    }
    external_institution {
        ref id PK
    }
```

Freshness policy is resolved by scope/version, not copied per item; the global default also serves unscoped system candidates. Event target links are optional because an initial source event can arrive before any local knowledge exists. Their presence never grants authority or creates an external review decision.

## Table definitions

### knowledge_item

Stable reusable identity and institutional applicability.

| Field | Logical definition |
|---|---|
| id | Primary key. |
| kind | INFORMATION, HOURS, CONTACT, FAQ, or PROCEDURE. |
| origin | REPRESENTATIVE or SYSTEM; identifies authoring route, not review authority. |
| institution_ref | Optional external Institution; required for REPRESENTATIVE origin. |
| branch_ref | Optional external Branch; requires institution_ref and its actual parent relationship. |
| current_revision_id | Optional FK to knowledge_revision belonging to this item. |
| version | Nonnegative optimistic concurrency counter for current selection/applicability changes. |
| created_by_account_ref | Optional initiating Account; required for representative-authored requests. |
| created_at | Actual creation timestamp. |

Current selection uses `(id, current_revision_id)` against unique `(knowledge_item_id, id)` on knowledge_revision. A procedure cannot become ordinary usable output without supported ordered steps and a matching accepted review. Unscoped SYSTEM candidates do not register institutions or allow representatives to bypass scope. Branch policy precedence is computed from actual applicability and matching approval; a local attachment/draft is insufficient. Scope changes are not an authorized move/merge process here.

### knowledge_revision

Immutable prepared content plus an owner-supplied current review projection.

| Field | Logical definition |
|---|---|
| id | Primary key; also unique with knowledge_item_id. |
| knowledge_item_id | FK to owning knowledge_item. |
| revision_number | Positive, unique within the owning item; allocated atomically. |
| title | Display title, including procedure name where applicable. |
| body | Prepared reusable content; excludes private conversation context. |
| content_fingerprint | Stable digest/identity check for the reviewed content including owned steps/items and evidence associations; canonicalization deferred to implementation. |
| prepared_at | Actual preparation timestamp; never a verification date. |
| prepared_by_account_ref | Optional initiating Account; system preparation need not invent one. |
| review_state | UNREVIEWED, PENDING, ACCEPTED, or REJECTED; projection of the actual matching owner outcome, not a locally invented decision. |
| review_decision_ref | Optional authoritative current ReviewDecision; required for ACCEPTED/REJECTED. |
| review_version | Nonnegative local projection counter, incremented only when a validated matching owner update is applied. |
| owner_review_order_ref | Optional when no outcome has been applied. For a validated content outcome retain the Information Review per-target order defined in the [review decision](../information-review/database.md#review_decision). |
| last_verified_on | Optional actual successful verification date supplied by Information Review for this exact revision. |
| verified_by_account_ref | Optional actual reviewer supplied by Information Review; never inferred from initiating actor. |

Review submission freezes content/children/evidence. A correction creates a new immutable revision and exact review target; no approval/date copying to new content. Re-review of unchanged content may update only its matching review projection. Retain previous decisions/history at Information Review with durable received event references here. A later rejection excludes the revision even when a prior actual verification date remains recorded. `last_verified_on` changes only on a validated actual successful review; rejection, expiry, generation, and source refresh never advance it. Unknown reviewer/date precision must not be fabricated; a projection lacking sufficient actual verification metadata is not currently verified.

UNREVIEWED/PENDING internet candidates can be supplied only under [KP-R16](./processes.md#rules-and-responsibility-2) and the existing Situation Guidance contract with explicit review status. This is not a procedure-draft or staged-upload bypass. Projection version is not an external ordering token: if the owner cannot establish whether a conflicting outcome is newer, block current application and request authoritative reconciliation.

### procedure_step

| Field | Logical definition |
|---|---|
| id | Primary key; also unique with knowledge_revision_id. |
| knowledge_revision_id | FK to a revision of a PROCEDURE item. |
| position | Positive order; unique within revision. |
| instruction | Supported institutional step text. |

No cross-institution assembly or personalized completion state is stored here. A usable procedure has at least one supported step. Drafts may be partial. Foreign keys enforce ownership; item-kind and usable-step requirements need application checks or equivalent database enforcement.

### checklist_item

| Field | Logical definition |
|---|---|
| id | Primary key; also unique with knowledge_revision_id. |
| knowledge_revision_id | FK to a PROCEDURE revision. |
| position | Positive display order; unique within revision. |
| description | What to bring. |

No mandatory/recommended/conditional or completion columns. AI-added items require supporting evidence; ordinary publication checks evidence bindings rather than accepting an unsupported model assertion. Personalized checklist state remains in Situation Guidance.

### evidence_reference

| Field | Logical definition |
|---|---|
| id | Primary key. |
| kind | SOURCE or REVIEW_PROVENANCE. |
| source_ref | Optional external Source; required for SOURCE. |
| source_revision_ref | Optional exact external SourceRevision; if present requires source_ref and same-source validation. Preserve whenever the owner supplies it. |
| review_decision_ref | Optional actual review provenance; required for REVIEW_PROVENANCE. |
| protected_locator | Optional exact passage/location metadata, always subject to source disclosure restrictions. |
| recorded_at | Actual association-preparation timestamp; not source publication/retrieval/verification. |

SOURCE evidence lacking a supplied revision does not invent one or substitute latest; enforce any exact-revision requirement before ordinary use. REVIEW_PROVENANCE supports source-free review attribution without fabricating an original. It cannot substitute for the source requirement for AI-added checklist material. No source original/raw extraction, passwords, session data, or credential-bearing URL is stored here. Source name, dates, current visibility/availability/admission, and ordinary viewer access come through Sources. Public internal attribution is only the name plus "internal file"; protected locators and exact URLs never pass that projection. Evidence reuse is permitted only for the same exact provenance.

### evidence_binding

| Field | Logical definition |
|---|---|
| id | Primary key. |
| evidence_reference_id | FK to evidence_reference. |
| knowledge_revision_id | Required FK to owning revision. |
| procedure_step_id | Optional FK to procedure_step of that same revision. |
| checklist_item_id | Optional FK to checklist_item of that same revision. |

Both child IDs null means whole-revision evidence. At most one child ID can be nonnull. Composite foreign keys `(knowledge_revision_id, child_id)` reject cross-revision links. Unique normalized `(evidence_reference_id, knowledge_revision_id, target kind, target id)` rejects duplicate associations, including whole-revision null-target bindings; physical null-safe constraint syntax remains unspecified. Review submission freezes these associations with the content fingerprint.

### upload_interpretation

| Field | Logical definition |
|---|---|
| id | Primary key, used as the external interpretation_ref in Sources. |
| source_ref | Required external Source. |
| source_revision_ref | Required exact external staged SourceRevision of that source. |
| source_version_at_preparation | Expected source version used for current-target registration/final admission checks. |
| interpretation_number | Positive, unique within source_revision_ref. |
| interpreted_content | Exact immutable model interpretation, including resolved points from immediate GrillMe. Protect it during preparation. After admission, reuse it as context within the institution or branch and source visibility rules. |
| content_fingerprint | Identifies the exact reviewed interpretation content. |
| prepared_by_account_ref | Current authorized initiating manager. |
| prepared_at | Actual preparation timestamp. |
| supersedes_interpretation_id | Optional FK to a prior interpretation of the same source revision. |
| review_decision_ref | Optional actual matching owner outcome reference; presence alone does not admit a file. |
| review_version | Nonnegative projection/concurrency counter. |
| owner_review_order_ref | Optional owner ordering/continuity token as for knowledge_revision. |

Interpretation content and target are immutable. Corrections create another interpretation, register it as Sources' exact current admission target using the expected source state/version, and submit that target for review. Do not overwrite old text under an accepted ID. Retained rows are not an ordinary knowledge cache and cannot be returned through public knowledge/source viewers before admission. Sources alone owns admission_state, interpretation_ref, review_decision_ref, admission_source_version, and upload_completed_at. Matching authoritative acceptance, current authority/version, and same-source checks are required there; this table adds no local ACCEPTED flag that could independently complete an upload. Preparing an interpretation plus its handoff is durable; failed registration/review delivery remains retriable and does not imply upload completion.

### freshness_policy

Versioned ADMIN-controlled global default and optional institution overrides.

| Field | Logical definition |
|---|---|
| id | Primary key. |
| institution_ref | Optional external Institution; null identifies global-default scope. |
| policy_version | Positive version, unique within normalized scope, including null/global scope. |
| interval_months | Positive whole calendar months; initial global default is 1. |
| effective_from | Actual policy-change timestamp; versions are retained. |
| changed_by_account_ref | Current ADMIN who authorized the change. |

Resolve the latest effective version for the item's institution; otherwise use the latest global default. Unscoped system candidates use the default. Provision exactly one initial global policy before ordinary freshness evaluation; missing/ambiguous configuration is a reported limitation rather than assumed verification. Representatives have no policy mutation rights. Scope-version uniqueness includes null default scope and concurrent updates use expected latest version. No per-item policy copy is required.

Compute `due_on = last_verified_on + interval_months` using calendar-month addition, clamping the day to the target month's last day. Example: 31 January 2027 plus one month gives 28 February 2027. At date granularity, the item expires when the current UTC date reaches due_on. Normalize an actual review timestamp to its UTC date; retain any original precision in the owner contract rather than inventing a timestamp from a supplied date. If no actual successful verification date exists, do not mark currently verified.

Current verification requires a matching accepted outcome, sufficient actual verification metadata, and current date before due_on; rejection and ordinary source/file eligibility remain separate checks. Expiry changes current verification only, retaining content visibility, prior date, and authoritative approval history. Policy changes take effect at the next evaluation, recalculating from the same actual verification date; they can change freshness but do not create a new review, erase old decisions, or disable immediate upload GrillMe. All policy versions remain available for audit. No nightly mutation of every knowledge row or persisted expiry flag is required.

### integration_event

Durable inbound receipt/work and outbound handoff record, not another authoritative review log.

| Field | Logical definition |
|---|---|
| id | Primary key. |
| direction | INBOUND or OUTBOUND. |
| owner | Source owner for inbound or intended destination owner for outbound. |
| operation_key | Stable owner event ID or stable locally generated handoff key; unique with direction and owner. |
| kind | SOURCE_CHANGE, REVIEW_UPDATE, INTERPRETATION_REGISTER, REVIEW_REQUEST, ADMISSION_HANDOFF, or KNOWLEDGE_CHANGED. |
| state | PENDING, PROCESSING, APPLIED, SENT, or BLOCKED; direction-appropriate transition checks. |
| knowledge_item_id | Optional local FK. |
| knowledge_revision_id | Optional local FK; when item also supplied it must be that revision's parent. |
| upload_interpretation_id | Optional local FK. |
| external_target | Optional structured exact source/revision/decision references and owner ordering/version metadata; no raw source text or private context. |
| expected_local_version | Optional expected item/review version for the mutation. |
| created_at | Actual receipt/creation timestamp. |
| updated_at | Actual state-change timestamp. |
| attempt_count | Nonnegative delivery/processing count. |
| retry_after | Optional retry timestamp. |
| lease_until | Optional processing lease expiry so a crashed worker cannot permanently strand work. |
| disposition | Optional safe result/reason, including duplicate, stale, conflict, or scope denial. No credentials/internal raw content. |

Inbound identity uniqueness prevents duplicate effects; it does not order different owner events. Validate owner target/continuity independently. Repeated key with different payload/target is a conflict, not successful duplicate delivery. Outbound sends use stable operation_key; receiver acknowledgement is required before SENT. Consumers must deduplicate because a crash after remote success can cause resend. APPLIED means inbound effects or a durable continuation were committed locally; it does not mean a staged file was admitted or a remote review completed. BLOCKED/conflicting work requires safe reconciliation and cannot advance current content. Temporary dependency failures return to PENDING for bounded implementation-selected retries; no retry budget/provider is chosen here.

## Rule-to-enforcement mapping and transactions

### Rule coverage

| Rules | Storage/enforcement responsibility |
|---|---|
| KP-R01–KP-R03 | Current IB authority, exact upload_interpretation target/fingerprint, Sources current registration/admission, durable immediate review handoff; no staging/publication conflation. |
| KP-R04–KP-R07 | Eligible source checks before preparation/supply; unchanged exact matching review metadata only; Sources public/internal allowlist at every delivery; ADMIN-only GrillMe setup and truthful integration limitations. |
| KP-R08–KP-R10 | Own-institution identity, real branch parent, current manager assignment; effective approved branch policy only for its branch. |
| KP-R11–KP-R14 | Supported immutable steps/items with evidence_binding; no fabricated obligations/classification/completion flags; exact procedure review and SG-owned personalization. |
| KP-R15–KP-R17 | Application selection order: reusable DB, applicable supplied sources, internet as needed; exclude rejected/unadmitted material; return actual separate provenance/review/freshness metadata. |
| KP-R18–KP-R21 | SG-owned personalization, no private context in reusable tables; last-resort verified contacts then traceable possibilities; truthful dependency limitations. |
| KP-R22–KP-R24 | Durable distinct upload-review/material-change events, exact owner decisions, retained revisions and previous accepted replacement material; no automatic false/rejection from removal. |
| KP-R25–KP-R26 | freshness_policy scope/version, ADMIN mutation checks, calendar expiry separate from review and upload admission. |
| KP-R27–KP-R28 | Event uniqueness plus independent owner ordering/current-version checks, atomic current/review updates, retained history, derived consumer markers and protected historical projection. |

Database constraints enforce local references, unique identities/orders, normalized-scope uniqueness, child-parent ownership, allowed enums, positive values, and nullable-target combinations. Application/service checks enforce external authority/membership, semantic support, review authenticity/ordering, source admission/visibility, model immutability fingerprints, source-selection tiers, and last-resort relevance. Do not claim an application check alone provides atomic cross-domain revocation protection; implementation must coordinate checks with owning mutations or obtain authoritative versioned checks.

### T1 — Prepare and register an interpretation

1. Validate current authorized manager, exact same-source staged revision, and expected source version through Sources/IB; obtain material only for review preparation.
2. Generate/interpret outside a database transaction. Before persistence recheck the input fingerprint/target, expected source state, and authority.
3. In one local transaction create the immutable upload_interpretation, allocate its per-revision number, and create the durable INTERPRETATION_REGISTER continuation. For corrections validate same-revision supersession and preserve earlier content.
4. Register exact current interpretation in Sources with expected source/admission version. Only confirmed current registration can release the immediate REVIEW_REQUEST handoff. Persist continuation/delivery progress so a crash after registration or review success can safely resume using stable keys. A failed registration cannot submit an obsolete interpretation as current.
5. Information Review's matching accepted decision is handed to Sources using exact interpretation/source/revision references. Sources atomically owns final admission; a duplicate handoff is idempotent there. Authority loss/removal/conflicting replacement blocks admission. This domain never publishes ordinary knowledge from unadmitted bytes.

Steps across owners are not one claimed distributed transaction. Revalidate exact gate state on ordinary use even if a local review handoff appears completed.

### T2 — Prepare a reusable revision and baseline

Generate from eligible material outside the transaction. Recheck source scope/admission/availability, current authoring authority, and expected item version before publishing any preparation result. In one local transaction create/retain the item, allocate a revision, insert all ordered children/evidence bindings, validate supported publication requirements, and record exact REVIEW_REQUEST if required. Freeze the submitted content graph. A failure leaves no partial published procedure; a draft with incomplete evidence remains unavailable for ordinary usable procedure supply.

Do not change the old accepted current pointer merely because a replacement draft exists. No review metadata is copied to new content. Publication/ordinary supply requires applicable claim/procedure eligibility; permitted awaiting-review internet content stays explicitly unverified.

### T3 — Apply a review/source event

Claim the inbound event by its unique owner key with a recoverable lease. Validate authenticated owner, exact target, payload identity, owner ordering/continuity, current scope, and expected local/source version. External work occurs outside long local locks, followed by current-version recheck.

In one local transaction apply the matching review projection or distinct corrected revision/current-pointer transition, increment affected item/review versions, retain evidence/history, mark the inbound work APPLIED, and insert any KNOWLEDGE_CHANGED/outbound continuation. Only select a revision belonging to the item. Rejection excludes affected content, including when an older duplicate acceptance arrives later. A stale/conflicting event records its disposition and cannot rewind the current pointer. A source change routes UPLOAD_REVIEW_REQUIRED to T1; material changes prepare T2 work; removal/visibility changes update selection/projection checks without inventing a factual rejection or deleting historical content.

Sources acknowledgement means durable receipt/processing, never interpretation acceptance. No maximum source/revision number selection bypasses pending replacement admission. Existing reviewed reusable content is evaluated against its actual supporting evidence/review scope: removal stops new source selection, and evidence uncertainty triggers truthful limitations/review work rather than blanket falsehood. Public projection rechecks source visibility so a delayed event cannot expose internal evidence.

### T4 — Read current knowledge and markers

Select consistently from current item/revision/review versions and the effective policy. Recheck external source/file eligibility and disclosure, evaluate applicability/branch precedence and freshness, and return exact knowledge/revision IDs, item/review versions, actual review state/date, policy version/due date, and permitted attribution. These are derived markers; a policy change can change freshness without creating a new content revision. A competing rejection/source restriction invalidates stale cached permission/approval; implementation must revalidate or obtain an authoritative consistent read before delivery. If that cannot be established, report a limitation rather than claim current verification/access.

Only after no usable sourced/procedure answer exists resolve contact fallback. Verify actual current contact review/freshness before prioritizing specified contacts; possible contacts require traceable evidence and an explanation. No unsupported contact is inserted to make an empty result appear successful.

Situation Guidance owns private historical messages and notices. It may use exact IDs/versions to flag changed/rejected guidance while retaining stored originals; no private history is queried or rewritten by these reusable tables. Public/internal restrictions still apply to displayed historical evidence.

### T5 — Change effective policy and deliver handoffs

ADMIN policy update locks/checks the latest normalized-scope version, appends the new policy version, and commits atomically. Exactly one effective global fallback is resolvable; concurrent updates cannot share a version. Evaluation uses the new effective version on the next read; no review timestamps or content bodies are rewritten.

Workers claim due outbound events by lease, send using the stable operation key, then mark SENT only after acknowledgement. Rollback/crash leaves retriable work; receiver deduplication handles success-before-local-commit. Review/admission owner checks remain authoritative for every attempt. Retry state never becomes user-facing upload/approval success.

## Acceptance consistency review

| Approved scenarios | Required path through model/storage |
|---|---|
| KP-01-A01–A07 | T1/T2 authority, exact interpretations and immediate handoff; matching Sources admission; scoped profile/evidence projection; unchanged claims retain only their own actual review. |
| KP-02-A01–A07 | T2 own-institution/current branch rules, admitted TXT/DOCX custom content, approved local precedence, immutable supported ordered children, exact procedure review; SG personalization remains separate. |
| KP-03-A01–A09 | T4 tiered selection, source/admission/rejection gates, internal projection, actual dates/freshness, last-resort contact ranking/limitations, no private-context sharing. |
| KP-04-A01–A09 | T3/T5 exact owner outcomes, unique receipt plus ordering/version checks, historical retention, unchanged prior accepted replacement, derived expiry without hidden content/date fabrication, current markers to SG. |

Walk duplicate delivery, wrong-target acceptance, correction after earlier review, removal/authority loss during generation, event delivery after a worker crash, cross-revision evidence attempts, internal visibility changes before public projection, simultaneous policy writes, and month-end expiry. Physical SQL, provider parsing, authentication, distributed revocation/read consistency, and executable review integrations remain untested.

## Open policies and limitations

| Owner/boundary | Remaining implementation contract |
|---|---|
| [IA-01](../identity-and-access/processes.md#ia-01--sign-in-and-identify-the-current-account) / IB-05 | Current identity/role/assignment checks coordinated with revocation during writes/reads; reuse existing institutions/branches without local assignment copies. |
| Sources | Concrete interpretation registration/admission callbacks, source version semantics, exact same-source validation, protected preparation/viewing, and durable change/ack delivery. Existing file gate remains authoritative. |
| Information Review | Apply [IR-02](../information-review/processes.md#ir-02--review-a-reusable-claim-or-procedure) outcomes only to their exact targets. Deduplicate by stable decision ID and compare per-target order under the [delivery and retry contract](../information-review/database.md#rule-to-enforcement-mapping-and-transactions). Information Review retains authoritative history. Physical integration remains pending. |
| Situation Guidance | SG-R03 and SG-R04 preserve the actual last verification date after expiry in current and historical displays. Sources controls disclosure of internal evidence. Physical delivery remains pending. |
| [FR-02](../feedback-and-reputation/processes.md#fr-02--vote-on-a-review-or-report-content) | Scoped manual reports can lead to IR-02. Vote totals carry no authority over verification. |
| Physical implementation | Database/types/constraints, immutable-content canonicalization, safe event transport/serialization, retry scheduling/retention, protected evidence storage and consistent cross-domain cache invalidation. |

This logical design defines the domain's local responsibilities without claiming that pending owner contracts or application/database integrations are implemented.
