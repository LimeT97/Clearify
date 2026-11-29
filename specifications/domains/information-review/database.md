# Information Review (GrillMe) — Database

**Status:** Done for the approved MVP specification scope. Physical persistence and runtime integration remain pending.

[Processes](./processes.md) · [Model and sequences](./model.md)

## Scope and conventions

The design stores sessions, final decisions, and admin setup. Account, institution, branch, source revision, upload interpretation, and knowledge revision are external references validated against their owners. Sources retains admission, and Knowledge and Procedures retains the resolved interpretation, reusable content, and freshness policy. Review records hold references to the target and its scope.

## Focused storage view

```mermaid
erDiagram
    grillme_setup ||--o{ review_session : configures
    review_session ||--o| review_decision : records
    grillme_setup {
        id id PK
        ref institution_ref
        integer version
    }
    review_session {
        id id PK
        id setup_id FK
        text intake_key UK
        enum target_kind
        ref current_target_ref
        integer version
    }
    review_decision {
        id id PK
        id session_id FK,UK
        enum target_kind
        ref decided_target_ref
        ref reviewer_account_ref
        enum outcome
        timestamp decided_at
        integer target_decision_order
        enum delivery_state
    }
```

## Table definitions

### grillme_setup

| Field | Definition |
|---|---|
| id | Stable setup version identity. |
| institution_ref | Optional institution override scope. Empty identifies the global default. |
| version | Positive version unique within the institution or global default scope. |
| setup_payload | Admin-provisioned setup. Setting names and types remain deferred. |
| effective_at | When the setup takes effect. |

Provision a global default. At session creation use the latest effective version for its institution, falling back to the global default. Retain the selected version on the session. Only admins can manage these records. The immediate upload requirement is enforced by the process and applies to every setup.

### review_session

| Field | Definition |
|---|---|
| id | Stable session identity. |
| setup_id | Required reference to the selected setup version. |
| intake_key | Unique trusted submission key. A retry uses the same key, and a new actual review uses a new key. |
| target_kind | UPLOAD_INTERPRETATION or KNOWLEDGE_REVISION. |
| current_target_ref | Exact current interpretation or reusable revision reference. |
| subject_ref | Stable source revision or knowledge item reference, respectively. A correction stays on that subject. |
| institution_ref, branch_ref | Scope supplied by the target owner. A branch requires its actual parent institution. |
| created_at | Actual creation time. |
| version | Counter used to check concurrent target changes and finalization. |

A session without a decision is pending. An ended session without confirmation leaves its file pending. Replace its current target only with an authorized and valid correction for the same subject while no decision exists. A completed session freezes its target. Scope is validated through the target owner and current identity and assignment authority.

### review_decision

| Field | Definition |
|---|---|
| id | Stable decision and delivery identity. |
| session_id | Required and unique reference to the session. |
| target_kind | Copy of the session target kind. |
| decided_target_ref | Exact target copied from the session at finalization. |
| reviewer_account_ref | Account that committed the reviewer action. |
| outcome | CONFIRMED or REJECTED. Upload interpretations can only be CONFIRMED. A corrected target receives its own exact confirmation. |
| decided_at | Actual server-recorded decision timestamp. A confirmed content decision supplies the actual verification date. |
| target_decision_order | Positive order unique for the target kind and exact target. Serialize allocation per target. |
| delivery_state | PENDING, ACKNOWLEDGED, or CONFLICT. Only delivery metadata can change after the decision is recorded. |

Use a target-keyed lock or equivalent database serialization to allocate decision order, with a uniqueness constraint on target kind, exact target and order. A reviewer action on a known target must match the expected session version and latest decision order observed when the target was presented. If either changed, return a conflict and have the reviewer inspect the current state before deciding.

## Rule-to-enforcement mapping and transactions

| Rules | Enforcement |
|---|---|
| IR-R01 | Check current scope and evidence permission when displaying a target and current authority before recording the outcome. |
| IR-R02–IR-R04 | Bind the session to the exact staged revision and registered interpretation. Allow only confirmation on upload targets. Sources validates the decision, target, scope, and version before admission. |
| IR-R05–IR-R06 | Match decisions to the exact reusable revision. Knowledge and Procedures rejects stale updates to current content and preserves earlier outcomes. |
| IR-R07 | Record the actual confirmation time. Knowledge and Procedures derives freshness from actual verification and its existing policy. |

1. **Open or update a session.** Validate the trusted intake and target scope. Deduplicate by intake key and flag a reused key with conflicting submission data. For a correction, prepare and validate the new target through its owner, then update the pending session with an expected-version check. Upload correction also requires current registration in Sources.
2. **Finalize.** Under the session and target ordering checks, verify current authority, exact target, and allowed outcome. Atomically persist the immutable decision and its pending delivery state. A matching repeat returns the recorded decision. A conflicting repeat leaves it intact. Cross-domain consumers revalidate their own current state before applying the result.
3. **Deliver.** Retry pending decisions under the stable decision ID. Sources receives upload confirmations. Knowledge and Procedures receives content decisions with their per-target order. Consumers deduplicate by ID and reject stale application. Acknowledge only durable receipt. Retain conflicts for reconciliation and keep the original decision and timestamp.

## Acceptance consistency review

| Cases | Design coverage |
|---|---|
| IR-01-A01–A03 | Exact upload confirmation, distinct corrected target, scoped clarification context, and pending unconfirmed replacements. |
| IR-01-A04–A05 | Current scope and target checks, stable decision identity, and repeat delivery without another admission. |
| IR-02-A01–A03 | Confirmation, corrected revision, and rejection recorded with exact target and actual reviewer/date. |
| IR-02-A04–A05 | Stale decisions cannot overwrite the current revision. Actual successful re-review supplies a new date while policy expiry retains the existing date. |

## Open policies and limitations

Physical locking, target version exchange, transport, retry scheduling, and identity integration are implementation contracts. The MVP defers the settings UI, feedback-driven queue, scheduler, and reminders.
