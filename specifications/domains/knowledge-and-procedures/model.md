# Knowledge and Procedures — Model

**Status:** Done — approved specification scope. Class model and combined workflow steps 4–6 are approved. Three class views and four sequences cover KP-01 through KP-04; logical storage is defined in database.md. Consistency review and consumer cross-references are complete. Not implemented or verified at runtime.

**Verification:** All three class views, four sequences, and three related ER views were rendered and visually reviewed. The 28 rules, 32 scenarios, nine table definitions/selected ER columns, and local links/anchors were checked across the domain. No physical schema, review integration, or model-provider execution is established by these concepts.

[Domain map](../../domain-analysis.md) · [Processes](./processes.md) · [Database](./database.md)

## Responsibilities

Knowledge and Procedures owns reusable knowledge/revisions, institution-specific procedures and baseline checklists, exact upload interpretations, evidence associations, and source-selection/freshness policy. It consumes source admission and review outcomes without taking ownership of originals, institutional assignments, private conversations, or authoritative review decisions.

| Concept | Responsibility | Process coverage |
|---|---|---|
| KnowledgeItem | Stable identity and kind for reusable institutional information, hours, contacts, FAQ, or a procedure; preserves applicable organizational scope. | KP-01, KP-02, KP-03, KP-04 |
| KnowledgeRevision | Versioned prepared content with evidence and externally supplied review metadata; supports exact historical references and current selection. | KP-01, KP-02, KP-03, KP-04 |
| ProcedureStep | Ordered institutional step belonging to a procedure revision, with supporting evidence. | KP-02, KP-03 |
| ChecklistItem | What-to-bring item belonging to a procedure revision; preserves supporting evidence without classification/completion statuses. | KP-02, KP-03 |
| EvidenceReference | Associates knowledge with exact source/revision references and supplied review/provenance metadata without owning source material or creating approval. | KP-01, KP-02, KP-03, KP-04 |
| UploadInterpretation | Identifies the exact current interpretation of a staged file revision for immediate GrillMe. A corrected interpretation must be distinguishable from the earlier draft. | KP-01, KP-04 |
| FreshnessPolicy | Supplies the effective ADMIN-controlled recheck interval, initially monthly; expiry is evaluated separately from historical review. | KP-03, KP-04 |
| Change marker | Identifies corrected/rejected/current reusable content for consumers. A marker is a logical revision/review result, not necessarily a separate class or table. | KP-03, KP-04 |

## Class diagrams

### Reusable knowledge, versions, and procedural content

```mermaid
classDiagram
    direction TB
    class KnowledgeItem
    class KnowledgeRevision
    class ProcedureStep
    class ChecklistItem
    class EvidenceReference

    KnowledgeItem "1" -- "0..*" KnowledgeRevision : versions
    KnowledgeItem "0..1" --> "0..1" KnowledgeRevision : selects current
    KnowledgeRevision "1" *-- "0..*" ProcedureStep : ordered steps
    KnowledgeRevision "1" *-- "0..*" ChecklistItem : what to bring
    KnowledgeRevision "0..*" --> "0..*" EvidenceReference : supports content
    ProcedureStep "0..*" --> "0..*" EvidenceReference : supports step
    ChecklistItem "0..*" --> "0..*" EvidenceReference : supports item
```

- Each KnowledgeRevision belongs to exactly one KnowledgeItem. An item can have no prepared revision yet, or several retained versions.
- An item selects at most one current revision, which must be one of its own revisions. A revision is selected by at most its owning item. Selection is not approval or a permission bypass: current supply still applies review, source admission/availability, applicability, and freshness under KP-R15 through KP-R20.
- Procedure revisions own ordered ProcedureSteps and zero or more ChecklistItems. Non-procedure revisions have neither. The general diagram permits draft/partial preparation; an ordinary usable procedure must contain real supported steps rather than a fabricated/empty successful result.
- ProcedureStep/ChecklistItem belongs to exactly one revision. Correcting a procedure retains the old revision and its steps/items rather than mutating historical evidence. Personalized steps/checklists remain owned by Situation Guidance under KP-R14 and KP-R18.
- EvidenceReference can support several content elements/revisions when it identifies the same exact evidence. The general optional relationships do not relax the source requirement for AI-added checklist items or unsupported claims under KP-R11/KP-R12. Evidence selection must not confuse one source/revision with another.
- ChecklistItem describes what to bring; there are no mandatory/recommended/conditional or completion-status concepts.

### Institutional scope and effective freshness policy

```mermaid
classDiagram
    direction TB
    class KnowledgeItem
    class FreshnessPolicy
    class Institution {
        <<external>>
    }
    class Branch {
        <<external>>
    }
    class Account {
        <<external>>
    }

    KnowledgeItem "0..*" --> "0..1" Institution : institution scope
    KnowledgeItem "0..*" --> "0..1" Branch : local scope
    FreshnessPolicy "1" --> "0..*" KnowledgeItem : effective interval
    Account ..> KnowledgeItem : current authoring authority
```

- Representative-authored knowledge requires exactly one existing institution and optionally one branch whose actual parent is that institution. Main/local authoring scope reuses [IB-05](../institutions-and-branches/processes.md#ib-05--obtain-institution-and-branch-records), not a new account-assignment model.
- System-discovered internet candidates can have no registered institutional scope; this permits a sourced candidate without inventing an institution or allowing representatives to author outside their scope. Applicable approved branch policy has precedence only for that branch under KP-R10.
- Each KnowledgeItem uses one effective FreshnessPolicy at evaluation time; a policy can serve many items. The effective interval is ADMIN-controlled and initially monthly. The approved default/override storage and calendar-month calculation are defined in [freshness policy storage](./database.md#freshness_policy).
- Current verification is derived from actual review and freshness, not from source visibility or a new model claim. When the interval passes, information is not currently verified but remains visible with its actual last verification date and retained approval history under KP-R25.
- Expiry neither rejects content nor creates a new review date. Information Review supplies actual new verification; this domain evaluates freshness. Explicit rejection and current source/file eligibility remain independent checks.

### Staged interpretations and externally owned evidence/review

```mermaid
classDiagram
    direction TB
    class UploadInterpretation
    class EvidenceReference
    class KnowledgeRevision
    class SourceRevision {
        <<external>>
    }
    class ReviewDecision {
        <<external>>
    }

    UploadInterpretation "0..*" --> "1" SourceRevision : exact staged target
    EvidenceReference "0..*" --> "0..1" SourceRevision : exact source material
    UploadInterpretation ..> ReviewDecision : actual admission decision
    KnowledgeRevision ..> ReviewDecision : actual content review
    EvidenceReference ..> ReviewDecision : supplied review provenance
```

- Each UploadInterpretation targets one exact staged SourceRevision. A source revision can have several prepared/corrected interpretations; Sources' current admission target and the matching review decision identify which one can complete the upload. Corrected content must have distinguishable current identity under KP-R02/KP-R03.
- Staged material is used only for authorized interpretation/immediate GrillMe. KnowledgeRevision ordinary preparation/supply cannot use it until Sources finalizes accepted admission. Acknowledgement, extraction success, unconfirmed review, or a stale accepted decision does not complete that gate.
- SourceRevision is owned by [Sources](../sources/database.md#source_revision), which owns originals, revision admission fields, internal/public visibility, and finalization. This diagram creates no local duplicate of the source revision or file.
- EvidenceReference preserves the exact source/revision pair where supplied. The optional link permits evidence without a public URL or source-free review provenance; it does not permit fabricated sources or replacing a historical revision with the current latest one. Full provenance stays protected, and public internal-source attribution is only its name marked "internal file" under KP-R06.
- ReviewDecision is an external placeholder for the Information Review contract. Dashed dependencies do not prescribe that domain's classes, table keys, cardinalities, or decision schema. Admission and claim review have different targets/scopes; acceptance of a file interpretation is not blanket approval of unrelated/future knowledge.

## Process sequences

Each sequence follows its process contract and rules rather than adding another approval mechanism. Remote generation/retrieval/review happens outside local database transactions; a delayed result must pass current target, scope, version, and eligibility checks before publication. Transaction details are in [the storage design](./database.md#rule-to-enforcement-mapping-and-transactions).

### KP-01 — Interpret sources and prepare institution information

```mermaid
sequenceDiagram
    actor R as Authorized manager
    participant IB as Identity / IB-05
    participant S as Sources
    participant K as Knowledge
    participant IR as GrillMe
    S->>K: UPLOAD_REVIEW_REQUIRED(event, exact staged revision)
    K->>IB: Resolve current manager and institutional scope
    alt Unauthorized or wrong target
        K-->>S: Preparation blocked, no admission
    else Authorized exact staged revision
        K->>S: Obtain material for interpretation/review only
        S-->>K: Protected material and source version
        K->>K: Persist immutable interpretation and review handoff
        K->>S: Register exact current interpretation with expected version
        S-->>K: Current registration confirmed or conflict blocks handoff
        break Registration failed or target stale
            K->>K: Retain blocked work, do not submit obsolete target
        end
        K->>IR: Immediate GrillMe(exact interpretation, revision)
        IR-->>R: Present interpretation for clarification
        opt Correction requested
            R->>IR: Resolve misunderstandings and contradictions
            IR->>K: Prepare distinguishable corrected interpretation
            K->>K: Retain old draft, save resolutions in corrected target
            K->>S: Register corrected target with current expected version
            break Corrected registration failed
                K->>K: Stop obsolete review handoff
            end
            K->>IR: Review exact corrected target
        end
        alt Exact current interpretation accepted
            IR->>S: Authoritative decision and exact target references
            S->>IB: Recheck current admission authority
            break Authority lost or target/version no longer matches
                S-->>K: Admission blocked, retain staged revision
            end
            S->>S: Match current target/version, atomically complete upload
            S-->>K: Accepted admission and material-change event
            K->>K: Prepare institution information from eligible material
            K->>IR: Review new/changed claims, reuse matching old outcomes
        else Unconfirmed, unavailable, or stale review
            IR-->>K: Return pending status or stale confirmation
            K->>K: Retain draft/history, no ordinary use
        end
    end
    Note over S,K: Event receipt/retry is idempotent, receipt never completes upload
```

The accepted branch still depends on Sources successfully matching its current target/version. Lost authority, removal, or a conflicting replacement blocks finalization. Ordinary institution-information requests use admitted/otherwise eligible material without rerunning upload review. Public/internal source projections remain enforced independently under KP-R01 through KP-R07.

### KP-02 — Prepare institutional procedures and baseline checklists

```mermaid
sequenceDiagram
    actor R as Representative or ADMIN
    participant IB as Identity / IB-05
    participant K as Knowledge
    participant S as Sources
    participant IR as GrillMe
    R->>K: Procedure name or admitted custom TXT/DOCX reference
    K->>IB: Check current own-institution and branch authority
    alt Outside scope or custom direct-entry request
        K-->>R: Deny scope or explain required TXT/DOCX upload
    else Authorized
        K->>S: Obtain eligible institution and applicable branch material
        alt Missing evidence or staged custom file
            K-->>R: Explain limitation or finish upload GrillMe first
        else Usable material
            K->>K: Draft ordered steps and sourced what-to-bring items
            Note over K: Applicable approved local policy wins only for that branch
            K->>K: Persist exact revision, children, evidence, and handoff
            K->>IR: GrillMe exact procedure revision
            IR-->>R: Confirm, correct, or reject
            R->>IR: Submit review action
            opt Correction requested
                IR->>K: Corrected content proposal
                K->>K: Retain draft and persist distinct corrected revision
                K->>IR: Review exact corrected revision
            end
            alt Exact accepted or corrected-and-accepted revision
                IR->>K: Authoritative matching outcome
                K->>IB: Recheck current authority
                break Authority lost or target/version invalid
                    K-->>R: Current publication blocked
                end
                K->>K: Validate target/version, select eligible accepted revision
                K-->>R: Baseline available with actual review metadata
            else Rejected, stale, or unfinished review
                IR-->>K: Outcome or pending status
                K->>K: Retain history, exclude rejected/unaccepted draft
            end
        end
    end
```

Corrections have a distinct immutable revision, with fresh exact review targeting. Checklist rows contain what to bring, without classification or completion flags. Situation Guidance personalizes the returned baseline without mutating it (KP-R08 through KP-R14).

### KP-03 — Supply applicable knowledge

```mermaid
sequenceDiagram
    participant G as Situation Guidance
    participant K as Knowledge
    participant DB as Knowledge store
    participant S as Sources
    participant IR as GrillMe
    G->>K: Situation-relevant query and applicability filters
    K->>DB: Select relevant revisions and actual review metadata
    K->>K: Evaluate scope, rejection, source eligibility, and freshness
    opt Missing information or freshness requires lookup
        K->>S: Applicable supplied sources first
        S-->>K: Eligible material or truthful limitation
        opt Still insufficient
            K->>S: Internet discovery/retrieval
            S-->>K: Exact evidence or access/no-result failure
        end
        K->>K: Prepare supported candidates, no copied approval
        opt Applicable new-claim review
            K->>IR: Exact candidate for review
        end
    end
    alt Usable answer/procedure exists
        K-->>G: Content revision, evidence, dates, and current verification
    else Sources/procedures cannot answer
        K->>DB: Find relevant contact knowledge
        alt Specified currently verified contacts exist
            K-->>G: Those contacts first
        else Traceable possible contacts exist
            K-->>G: Possible contacts with relevance and uncertainty
        else No supported contacts
            K-->>G: Explicit limitation
        end
    end
    Note over K,G: Public internal attribution is name plus internal file, no precise evidence
```

Expired verification alone does not hide usable content or create a new verification date. Awaiting-review internet candidates follow Situation Guidance's existing rules; that is distinct from blocked staged-file admission and procedure drafts awaiting acceptance. Dependency failures are returned as limitations rather than successful empty searches. No private conversation is stored as reusable knowledge (KP-R15 through KP-R21).

### KP-04 — Maintain revisions and freshness

```mermaid
sequenceDiagram
    participant O as Source or review owner
    participant K as Knowledge
    participant DB as Knowledge store
    participant IB as Identity / IB-05
    participant G as Situation Guidance
    O->>K: Event identity, exact target, owner version/outcome
    K->>DB: Claim unique inbound event
    alt Duplicate already applied
        K-->>O: Idempotent acknowledgement
    else New event
        alt Upload review required
            K->>DB: Persist KP-01 preparation handoff
        else Source or review change
            K->>IB: Check current authority where mutation requires it
            K->>K: Validate owner, exact target, source and content versions
            alt Stale, conflicting, or wrong target
                K->>DB: Retain event disposition, no current overwrite
            else Valid change
                K->>DB: Atomically retain revisions, update projection/current and handoff
                Note over K,DB: Removal stops new source selection, no blanket factual rejection
            end
        end
        K-->>O: Acknowledge durable processing or queued continuation
    end
    G->>K: Obtain current knowledge and change markers
    K->>DB: Resolve current revision, actual review and effective policy
    K->>K: Calculate calendar-month expiry from actual verification date
    K-->>G: Actual date, freshness, revision/review version and change markers
    Note over K,G: Expiry retains visibility/history, Guidance owns private message notices
```

Failed processing remains retryable and is not acknowledged as successfully applied. A durable queued continuation may acknowledge receipt while still remaining incomplete. Replayed accepted decisions cannot restore rejected content or an obsolete current pointer. ADMIN-only policy changes apply at the next evaluation without changing actual review history (KP-R22 through KP-R28).

## Coverage and boundaries

### Ownership and lifecycle

- KP-01 prepares exact staged interpretations and reusable institutional information from eligible material; KP-02 prepares institution-only procedure/checklist revisions. Custom authoring uses admitted TXT/DOCX, not a direct content-entry field.
- KP-03 first selects reusable database knowledge, then supplied sources, then internet as needed under the approved selection/freshness policy. Selection returns actual revision/provenance/review metadata and does not approve it.
- Contact knowledge is supplied as a last resort only after sources/procedures cannot answer. Relevant specified, currently verified contacts take precedence; otherwise supply traceable possible contacts with relevance/uncertainty, or an explicit limitation. Situation Guidance owns the final personal explanation under SG-R20.
- KP-04 applies authoritative source/review changes to exact targets, preserves earlier knowledge/evidence and approval history, and supplies current revision/review change markers without rewriting private messages. Duplicate/stale events cannot silently overwrite current content.
- Source removal stops new source selection; old reusable knowledge follows its actual evidence/review eligibility. Pending replacements do not displace old accepted material solely by staging under KP-R24.
- ADMIN controls effective intervals and Information Review controls actual decisions/default GrillMe configuration. Representatives cannot disable either gate/setup through this model.
- No Account owns another person's situation through an institution role. KnowledgeItem/KnowledgeRevision are reusable institutional knowledge, not shared copies of private user conversations.

### External concepts and open contracts

| Owner | Concepts/contracts referenced here |
|---|---|
| [Sources](../sources/model.md) | Source/SourceRevision, admission state, source_change events, authorized preparation access, exact provenance, and restricted/public source attribution. |
| [Information Review model](../information-review/model.md#class-diagram) | Authoritative interpretation, claim, and procedure outcomes, exact target references, actual reviewer and date, and ADMIN-only GrillMe setup. |
| [Institutions and Branches](../institutions-and-branches/model.md) | Institution, Branch, actual membership, and current main/local scope under IB-05. |
| [IA-01](../identity-and-access/processes.md#ia-01--sign-in-and-identify-the-current-account) | Account identity and current role. Physical authorization consistency remains open. |
| [Situation Guidance](../situation-guidance/model.md) | Personalized procedures/checklists, private context/history, exact historical information references, change notices, and user-facing source/date presentation. |
| [FR-01](../feedback-and-reputation/processes.md#fr-01--rate-a-target-and-optionally-review-a-procedure) and [FR-02](../feedback-and-reputation/processes.md#fr-02--vote-on-a-review-or-report-content) | Reviews/reports and non-private requests for content review; no votes approve facts here. |

The model does not select API endpoints, a provider, SQL types, or one table per class. Change markers derive from revision/current/review versions rather than a separate content class. [Logical storage](./database.md) defines event idempotency, calendar-month calculation, policy storage, and local transactions. Concrete reference formats and cross-domain authority/review ordering protocols still require their owning domains. Situation Guidance displays the actual last verification date after expiry under SG-R03 and SG-R04.
