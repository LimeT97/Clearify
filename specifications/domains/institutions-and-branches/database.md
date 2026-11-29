# Institutions and Branches — Database

**Status:** Done — approved specification scope. Logical ER structure, four table definitions, enforcement choices, and transaction boundaries are approved. Physical types, SQL migrations, database product, and Identity and Access integration remain unspecified. Not implemented or executed against a database.

**Verification:** The ER diagram and six model/sequence diagrams were rendered and visually reviewed. All 31 process scenarios were walked through against model and logical storage; rule IDs, table/ER column agreement, and document links were checked. Coverage below is a design review, not successful execution of database or concurrency tests.

[Domain map](../../domain-analysis.md) · [Processes](./processes.md) · [Model](./model.md)

## Scope and conventions

- This domain stores institution identity, organizational location text, branch membership, current representative assignments, and internal recovery/retry progress. It does not store credentials, private Account profiles, conversations, sourced contacts, opening hours, procedures, or review decisions.
- `id` means a stable logical identifier; no UUID/numeric representation or physical SQL type is selected. Account references and Account-provisioning correlations are external to this schema.
- `version` is a required nonnegative revision counter. Every accepted edit increments its target's version; branch assignment changes also increment the branch version. Clients submit the revision they edited rather than silently accepting a newer state.
- MainRepresentativeAssignment is stored as the required Account reference on `institution`, not a separate table. A completed institution cannot lack main authority. Pending onboarding is represented only by an operation record.
- BranchRepresentativeAssignment is a current row identified by its branch. No assignment row means an unassigned branch, not an inactive Account. Removing an assignment does not delete its Account or other assignments.
- Optional `location_text` represents a human-readable organizational location. Missing location remains missing. Coordinates, structured geographic search, geocoding, and distance matching require a later contract; text alone does not provide those capabilities.
- Backend authority checks use current identity/role information and the locally current assignment. A database foreign key cannot enforce external role eligibility or external Account revocation freshness.

## Focused storage views

### Institutions, branches, and local authority

```mermaid
erDiagram
    institution ||--o{ branch : has
    branch ||--o| branch_representative_assignment : delegates
    institution |o--o{ institution_operation : scopes_or_results
    institution {
        id id PK
        text name
        text location_text
        ref main_representative_account_ref
        counter version
    }
    branch {
        id id PK
        id institution_id FK
        text designation
        text location_text
        counter version
    }
    branch_representative_assignment {
        id branch_id PK,FK
        ref account_ref
    }
    institution_operation {
        id id PK
        ref actor_account_ref
        token request_key
        enum operation_kind
        fingerprint input_fingerprint
        enum progress_state
        token provisioning_correlation
        ref resolved_account_ref
        id institution_id FK
    }
```

Account is an external reference, not a locally owned table. An institution has exactly one main Account reference, which can be shared across institutions without sharing their authority scopes. A branch has zero or one local assignment; the same Account reference may occur in several assignments. An operation has zero or one institution reference: onboarding has none until its institution commits, while branch-assignment operations reference the existing institution. Operation rows are internal coordination records, not public organizational records.

## Table definitions

### institution

**Purpose:** Identify a completed registered organization and its main representative.

| Column | Purpose | Keys and constraints |
|---|---|---|
| `id` | Stable institution identity consumed by guidance and other domains. | Primary key; required. |
| `name` | Organizational name. | Required and nonblank; no uniqueness assumption. |
| `location_text` | Applicable organizational location. | Optional; no fabricated address when absent. |
| `main_representative_account_ref` | Account holding the institution's main assignment. | Required external reference; current role/eligibility checked through Identity and Access. |
| `version` | Current organizational revision. | Required nonnegative counter; compared and incremented on an accepted edit. |

One required Account column enforces exactly one current main assignment per completed institution under IB-R02. There is no globally unique constraint on that Account reference. Account existence is not established by a local foreign key until the owning identity schema/integration is agreed. The allowed processes create the reference through IB-01; replacing the main representative is not an added mutation endpoint. Institution names alone are not legal or duplicate-detection identifiers.

### branch

**Purpose:** Identify a local instance and its actual parent institution.

| Column | Purpose | Keys and constraints |
|---|---|---|
| `id` | Stable branch identity. | Primary key; required. |
| `institution_id` | Actual parent institution. | Required foreign key to `institution.id`. |
| `designation` | Human-readable branch designation. | Required and nonblank; not globally or city-unique. |
| `location_text` | Branch location. | Optional; does not imply known coordinates or opening status. |
| `version` | Revision shared by branch detail and assignment changes. | Required nonnegative counter; compared before edits and delegation changes. |

Branch designation and location are organizational fields under IB-R07. The required parent key enforces IB-R11. No city/address uniqueness is imposed under IB-R15. Branch transfer, closure, and deletion are outside the approved flows; no cascade or external-reference deletion policy is implied. Membership validation compares the supplied institution reference with this actual parent, under IB-R25.

### branch_representative_assignment

**Purpose:** Record the single current local delegate for a branch where one is assigned.

| Column | Purpose | Keys and constraints |
|---|---|---|
| `branch_id` | Branch whose local authority is delegated. | Primary key and required foreign key to `branch.id`. |
| `account_ref` | Account representing this branch. | Required external reference; no uniqueness constraint across branches. |

The branch primary key enforces at most one local representative; absence permits temporary non-assignment under IB-R14 and IB-R18. Institution and reporting relationship are derived from the branch's parent, avoiding a second potentially inconsistent parent or manager field. Application checks ensure all branches selected by a main representative belong to their institution. Removing this row removes only that branch's local authority. Account matching and REPRESENTATIVE eligibility remain external checks.

### institution_operation

**Purpose:** Correlate initial registration and representative-delegation requests with external Account provisioning and local completion. This table does not record general contributions or private conversation data.

| Column | Purpose | Keys and constraints |
|---|---|---|
| `id` | Internal operation identity. | Primary key; required. |
| `actor_account_ref` | Account initiating the operation. | Required external reference; part of retry-key uniqueness. |
| `request_key` | Correlates retries of one intended request. | Required; unique with `actor_account_ref`. |
| `operation_kind` | Distinguishes institution creation from branch-assignment changes. | Required; `CREATE_INSTITUTION` or `CHANGE_BRANCH_ASSIGNMENTS`. |
| `input_fingerprint` | Detects reuse of a key for a different request. | Required; compare normalized logical inputs, including target scope and submitted versions. Not a credential store. |
| `progress_state` | Records coordination progress. | Required; `PENDING`, `ACCOUNT_READY`, `SUCCEEDED`, or `RECOVERY_REQUIRED`. |
| `provisioning_correlation` | Stable key for external Account creation/resolution where used. | Optional; required before a provisioning call; non-null correlations unique locally. |
| `resolved_account_ref` | Account already resolved or provisioned for this request. | Optional external reference; required in `ACCOUNT_READY` and for successful institution creation. |
| `institution_id` | Existing assignment scope or completed onboarding result. | Optional foreign key to `institution.id`; required for assignment operations and every `SUCCEEDED` operation. |

Additional constraints and coordination rules:

- A caller/request-key pair identifies one operation and input. Another kind, scope, target Account, branch list, or submitted revision with that same key is a conflict, not a new mutation. A deliberately revised request uses a new key.
- `PENDING` means claimed but incomplete. `ACCOUNT_READY` means the Account reference is known; it does not grant institutional or branch authority. `RECOVERY_REQUIRED` means a local/external failure or uncertain outcome needs reconciliation through the same operation. `SUCCEEDED` is written with the local domain changes.
- Pending `CREATE_INSTITUTION` operations have no committed result institution. A successful one has an institution and Account reference consistent with that institution's required main reference. Assignment-operation parent and selected branches are checked from the supplied, fingerprint-matching inputs during the transaction.
- Account-free removals may complete without `resolved_account_ref`; provisioning correlation is absent when no provisioning call is needed. Reusing an existing eligible Account does not create a new Account.
- Reconcile uncertain outcomes through the [provisioning record](../identity-and-access/database.md#representative_provisioning). A matching retry uses the same correlation and resolves the same Account.
- Claim/resume is serialized per operation. A pending duplicate request returns pending/recovery status rather than starting independent provisioning. A completed matching request returns an authorized acknowledgement before checking old submitted record versions, without rerunning the mutation. Replaying it after subsequent changes must not restore old assignments. Current authority still gates non-public result disclosure.
- Do not store raw passwords, credentials, source documents, or full representative profile submissions. Matching fingerprints must not substitute for the account owner's privacy rules. Fingerprint canonicalization, correlation representation, and operation retention require implementation design.

## Rule-to-enforcement mapping and transaction requirements

### Rule enforcement

| Rules | Enforcement and responsibility |
|---|---|
| IB-R01, IB-R03 | Backend requires current ADMIN authority for initial registration; Identity and Access owns Account creation and roles. |
| IB-R02 | Required main Account column on every committed institution; registration commits institution and operation together. |
| IB-R04, IB-R05 | Provisioning correlation and unique operation key; account outcome recovery; T1 creates no incomplete public institution. |
| IB-R06 | Backend checks ADMIN authority or the institution's main Account reference; branch assignment alone is insufficient. |
| IB-R07 | Explicit organizational field allowlists; no sourced-content or review fields exist in these tables. |
| IB-R08, IB-R10 | Record-version comparison under lock; reject conflicts and roll back submitted changes. |
| IB-R09 | Backend identity checks plus current local scope under the write transaction; external role freshness remains an Identity and Access contract. |
| IB-R11 | Required branch-to-institution foreign key; parents checked for requested pairs and assignment batches. |
| IB-R12, IB-R13 | Main reference authorizes creation/all branches; local assignment authorizes only an existing assigned branch edit. |
| IB-R14, IB-R18 | Optional assignment row with branch primary key; main authority remains on the institution. |
| IB-R15 | No city or designation uniqueness; each branch has its own stable identifier. |
| IB-R16 | No branch move, close, or delete operation is introduced. |
| IB-R17, IB-R19 | Only current main authority enters T4; no delegation from a branch assignment and no ADMIN approval state. |
| IB-R20 | Identity and Access matching/reuse; local assignment stores the resolved Account reference. |
| IB-R21 | T4 inserts/replaces/deletes selected assignment rows only; Account and unrelated assignments are untouched. |
| IB-R22 | Provisioning outside write transactions; pending operation and Account readiness confer no assignment. |
| IB-R23 | Branch primary key, stable lock order, expected versions, and atomic T4 batch. |
| IB-R24 | Public read projections omit Account references and internal operation fields; non-public scope reads require authorization. |
| IB-R25 | Read actual branch parent; consuming domains validate supplied institution/branch pairs. |
| IB-R26 | No content approval or recommendation ranking columns/operations; use the owning domain contracts. |
| IB-R27 | Distinguish missing, denied, and unavailable; fail closed for permission/membership checks on lookup failure. |
| IB-R28 | Institutional scope never overrides Situation Guidance conversation ownership. |

### T0 — Claim or resume an Account-related operation

1. Authenticate the actor and check initial ADMIN/main authority and target scope as applicable. An unavailable identity result is not permission.
2. Claim `(actor_account_ref, request_key)` in a short local transaction, or lock/read the existing operation. Check kind and fingerprint.
3. A matching successful request returns the permitted completion acknowledgement without repeating external calls or local changes; check this before rejecting the original submitted versions as stale. A conflicting fingerprint is rejected. An already active pending request returns pending status.
4. Persist a stable provisioning correlation before any external create call. Release the transaction before calling Identity and Access. Reconcile an uncertain outcome using that correlation rather than issuing an unrelated creation.
5. Retain a resolved Account reference/progress when known. On failure, record recovery state where storage is available. If the result of a local commit is uncertain, read the operation again before retrying. No operation-state write can grant authority by itself.

Operation serialization and recovery are logical requirements; lock/claim ownership and crash-recovery mechanisms require physical design. An external Account call and local write are not one distributed atomic transaction.

### T1 — Commit institution registration

1. After Account resolution, obtain current ADMIN authority and target Account eligibility from Identity and Access. No usable result means no registration commit.
2. Lock the claimed creation operation and recheck kind, input fingerprint, progress, and actor/result identity. If it already succeeded, return that outcome without inserting another institution.
3. Insert the institution with nonblank name, optional location, required main Account reference, and initial version.
4. Set the operation's institution reference, resolved Account, and `SUCCEEDED` state in the same local transaction.
5. Roll back institution creation if any local step fails. Retain/reconcile external correlation without automatically deleting an Account. A commit acknowledgement failure is resolved through the same operation key.

No pending institution row or separate empty main-assignment row is exposed. External provisioning failure, failed local registration, and completed registration remain distinct.

### T2 — Commit an institution detail edit

1. Obtain usable current actor identity/role authority.
2. Lock the institution, then verify ADMIN or its current main representative, expected version, permitted fields, and validation.
3. On denial or conflict, make no submitted change. Otherwise update only name/location fields and increment version in the same transaction.

### T3 — Create or edit a branch

1. Obtain usable current actor identity/role authority. Lock the parent institution first; when editing, lock the branch next and validate its actual parent.
2. Creation requires the parent's main representative. Insert a branch with its required designation and parent, optional location, and initial version; no local representative is required.
3. Editing requires main authority or a current assignment row for the acting Account. Check that assignment while the branch lock is held, along with expected version and permitted fields.
4. Apply the permitted edit and increment the branch version, or reject without changes. T4 uses the same branch locks, preventing assignment removal from racing past the final local authority check.

If an edit commits before a subsequent removal, it was authorized at its local serialization point. If removal commits first, the former representative's edit cannot save. Role revocation in external Identity and Access needs the separate freshness/consistency contract below.

### T4 — Change a branch-assignment batch

1. Claim/resume the operation through T0. Resolve/reuse an eligible target Account for additions/replacements; removals require no Account creation. A failed/uncertain resolution cannot produce successful delegation.
2. Obtain current main representative identity/role authority and target eligibility where applicable. Lock the operation, then institution, then all selected branches in stable identifier order. Other writers follow the same relative operation/institution/branch order.
3. Recheck operation fingerprint/state, main Account reference, each actual parent, and all submitted branch versions. If already completed, return the existing acknowledgement before testing those old versions; never replay its assignment writes.
4. Insert, replace, or remove the selected assignment rows; increment each changed branch's version. Removing an assignment never deletes its Account. There is no change to unrelated assignments.
5. Mark the operation successful and commit the whole batch together. Any failed validation or local write rolls back every assignment/version change in that batch. Account provisioning already performed is reconciled separately.

The assignment primary key provides an additional uniqueness barrier. Conflicting concurrent requests cannot create two local representatives for a branch. Retry acknowledgement reflects the completed request, not a guarantee that later operations have left its old assignments current; obtaining current scope is an authorized read.

### Reads — Public records and authorized scope

Public projections include institution/branch identity, name/designation, location where known, and actual parent relationship. They exclude main/branch Account references, provisioning data, and internal operation records. Authorized domain lookups can return identity-linked assignment scope under the eventual Identity and Access service-access contract. Do not turn a missing reference or unavailable query into a positive membership/permission result. Historical conversation ownership remains exclusively with Situation Guidance.

### Specification consistency review

The following walkthrough maps all 31 approved scenarios to the model/sequence and logical storage. It records design coverage, not executed tests.

| Scenario | Model/sequence coverage | Storage/enforcement coverage |
|---|---|---|
| IB-01-A01 | Institution, main assignment, external Account; IB-01 success. | T1 commits required main reference and completed operation together. |
| IB-01-A02 | IB-01 unauthorized branch. | ADMIN check before provisioning/registration. |
| IB-01-A03 | IB-01 Account failure. | Pending/recovery operation; no committed incomplete institution. |
| IB-01-A04 | IB-01 failure after Account resolution. | T1 rollback and retained provisioning correlation. |
| IB-01-A05 | IB-01 matching retry. | Unique actor/request key; T0/T1 reconcile outcome before repeating creation. |
| IB-02-A01 | Main authority and institution edit. | T2 allowed fields and version increment. |
| IB-02-A02 | Local assignment does not confer main authority. | T2 rejects branch-only actor. |
| IB-02-A03 | Institution-scoped main authority. | Compare actor against actual institution main reference. |
| IB-02-A04 | IB-02 conflict branch. | Expected institution version checked under lock. |
| IB-02-A05 | IB-02 authority recheck. | Current role/identity and current local scope; external revocation freshness pending. |
| IB-02-A06 | Content/review boundary. | Field allowlist; no content approval storage here. |
| IB-03-A01 | Institution with several unassigned branches. | Parent foreign keys; no assignment row required. |
| IB-03-A02 | Same Account on several local assignments. | Non-unique account_ref; T3 verifies each selected branch scope. |
| IB-03-A03 | Branch scope is local. | T3 reads assignment for the actual branch under lock. |
| IB-03-A04 | IB-03 scope rejection. | Creation requires main reference of the selected parent. |
| IB-03-A05 | Distinct branches in one city. | Independent branch IDs; no city/designation uniqueness. |
| IB-03-A06 | Removal and edit coordinate locally. | T3/T4 share branch locks and version; committed removal prevents later edit. |
| IB-04-A01 | One external Account and two branch assignments. | T4 commits selected assignments together; no ADMIN approval column. |
| IB-04-A02 | Existing Account resolution. | Reuse resolved Account; Identity and Access owns matching. |
| IB-04-A03 | Replacement changes local authority. | T4 replaces one branch assignment and increments branch version. |
| IB-04-A04 | Selective removal preserves other scope. | Only selected rows change; no Account delete or global role removal. |
| IB-04-A05 | Unassigned branch remains under main authority. | Assignment row removed, institution main reference unchanged. |
| IB-04-A06 | Local representative cannot delegate. | T4 requires current main reference. |
| IB-04-A07 | Competing assignment branch. | Branch assignment primary key, locks, expected versions, atomic batch. |
| IB-04-A08 | Account/assignment failure branches. | No delegation on provisioning failure; T4 rollback and operation recovery. |
| IB-05-A01 | Guest public organizational lookup. | Public projection excludes Account and operation fields. |
| IB-05-A02 | Actual branch membership returned. | Required branch parent foreign key and pair comparison. |
| IB-05-A03 | Mismatched-parent branch. | Supplied institution differs from branch.institution_id; invalid membership. |
| IB-05-A04 | Missing-reference branch. | Explicit missing result; no fabricated record. |
| IB-05-A05 | Unavailable lookup branch. | Distinct unavailable result; no positive authority/membership claim. |
| IB-05-A06 | Conversation privacy remains external. | Assignment scope never authorizes another Account's private history. |

The walkthrough additionally checked an all-or-none multi-branch batch, a repeated completed assignment request after later reassignment, a changed payload using the same request key, an unknown external provisioning result, and lost local commit acknowledgements. These require the operation and transaction contracts above; no executable SQL or concurrency checks have been run.

## Open policies and limitations

| Dependency | Required contract or decision | Current position |
|---|---|---|
| [IA-01](../identity-and-access/processes.md#ia-01--sign-in-and-identify-the-current-account) and [IA-02](../identity-and-access/processes.md#ia-02--provision-a-representative-account) | Account identity, current roles/eligibility, existing-account matching, authorized domain scope queries, and correlation-based provisioning/reconciliation. | Reuse the [Account](../identity-and-access/database.md#account) and [provisioning record](../identity-and-access/database.md#representative_provisioning) definitions. Runtime integration remains pending. |
| Identity and Access consistency | Define the consistency/freshness guarantee when external Account/role revocation races with a local write. | Local locks cover local assignment changes only. No distributed revocation guarantee is claimed. |
| Institution creation | Existing-main-Account handling, duplicate institution detection, and exact input validation. | Initial onboarding flow is approved; these detailed policies remain open without assuming name uniqueness. |
| [Situation Guidance](../situation-guidance/database.md) | Stable institution/branch references and membership under IB-05; later structured location/distance needs. | Its external references remain valid; no owner schema or reference representation is silently imposed. |
| [KP-01](../knowledge-and-procedures/model.md#kp-01--interpret-sources-and-prepare-institution-information) and [knowledge_item](../knowledge-and-procedures/database.md#knowledge_item) | Sourced profile/contact content and composition with organizational identities. | Owns sourced contacts under IB-R07. Situation Guidance's approved [SG-R20](../situation-guidance/processes.md#sg-02--explore-and-adapt-guidance-in-context) uses relevant verified contacts only as a last resort after sources/procedures cannot answer, or otherwise traceable possible contacts with an explanation and uncertainty. |
| [Sources](../sources/database.md#source) | Source institution/branch references and inherited applicability reuse IB-05; source-management and internal-view checks use current scope. | Source/source_revision/processing definitions are approved; physical authorization integration remains pending. No duplicate assignment tables are introduced there. |
| [Information Review](../information-review/processes.md) | Use current institutional scope for review authorization. | GrillMe owns review decisions and admin-managed setup. Institutions and Branches supplies current representative assignments through IB-05. |
| Physical storage | SQL types/product, migration/index design, locking/isolation syntax, fingerprint canonicalization, operation claim/recovery and retention. | Logical choices only; no physical schema or migration is provided. |
| Lifecycle | Main-representative replacement, institution/branch deletion/closure/transfer, assignment history retention. | Outside the approved process increment; do not infer deletion cascades or retention rules. |

Cross-domain review reuses the approved Sources [organizational-scope model](../sources/model.md#organizational-scope-and-external-identity) and [source storage](../sources/database.md#source). Institution-wide source inheritance and local management refer to the existing parent/assignment definitions rather than duplicate tables. The approved identity, knowledge, review, and feedback contracts are linked above. Physical integration remains pending. Situation Guidance keeps its own conversation/evidence tables and references this domain through IB-05; it receives sourced content through Knowledge and Procedures. No organizational, source-material, or conversation records need consolidation across these owners.
