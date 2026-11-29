# Sources — Model

**Status:** Done — approved specification scope. Two class views and five sequences cover SRC-01 through SRC-05, including uploaded-file replacement. Logical storage and completed consistency/cross-domain review are defined in database.md; physical storage and external integrations remain pending. Not implemented or verified at runtime.

**Verification:** Both class views and all five sequences were rendered and visually reviewed, together with the two ER views in database.md. All 38 process scenarios were checked against logical storage; rule references, provenance/visibility, source-free no-result attempts, and external ownership were reviewed. Rendering tools/previews are in ignored `.cache/`. No physical schema, authentication integration, or executable retrieval behavior is established by these concepts.

[Domain map](../../domain-analysis.md) · [Processes](./processes.md) · [Database](./database.md)

## Responsibilities

Sources owns source identity, organizational applicability, visibility and availability, captured material/provenance, retrieval outcomes, processing results, and authorized source-attribution representations. Knowledge and Procedures owns source-selection/freshness policy and reusable content; Information Review owns approval and its configuration.

| Concept | Responsibility | Process coverage |
|---|---|---|
| Source | Identifies uploaded or linked/discovered material, origin, institutional/branch scope, visibility, and pending-upload/active/removed availability. | SRC-01, SRC-02, SRC-03, SRC-04, SRC-05 |
| SourceRevision | Retains original material and provenance for a particular captured revision, including source/publication metadata where known. It does not receive approval from capture alone. | SRC-02, SRC-03, SRC-04, SRC-05 |
| RetrievalAttempt | Records access/retrieval outcome and actual retrieval time, including failure, authentication pending, or a captured/reused revision. | SRC-02, SRC-04 |
| ProcessingResult | Records extracted material or an explicit processing limitation for its source revision. It is not a generated reusable procedure or review decision. | SRC-03 |
| SourceAttribution | Projects provenance for a public or restricted audience. For an internal source, the public projection contains its name and the label "internal file"; complete provenance remains restricted. | SRC-03, SRC-05 |
| Account, Institution, Branch | External identities and organizational membership used for scope/access checks; owned by Identity and Access and Institutions and Branches. | SRC-01, SRC-02, SRC-03, SRC-04, SRC-05 |

## Class diagrams

### Material, attempts, processing, and attribution

```mermaid
classDiagram
    direction TB
    class Source
    class SourceRevision {
        admissionState
        interpretationRef
        reviewDecisionRef
    }
    class RetrievalAttempt
    class ProcessingResult
    class SourceAttribution

    Source "1" -- "0..*" SourceRevision : retained material
    Source "0..1" -- "0..*" RetrievalAttempt : retrieval outcomes
    RetrievalAttempt "0..*" --> "0..1" SourceRevision : captures or reuses
    SourceRevision "1" -- "0..*" ProcessingResult : processing outcomes
    SourceRevision "1" -- "0..*" SourceAttribution : audience projections
```

- Each SourceRevision belongs to exactly one Source. Uploaded-file revisions have staged, review-pending, or accepted admission metadata; physical receipt is not a completed upload. Captured URL revisions use the separate non-upload path. A registered but inaccessible link can have no revisions yet.
- Each RetrievalAttempt references zero or one Source and zero or one SourceRevision. Targeted access to a known source uses its Source reference. A search with no candidate source can record no relevant result without inventing a Source. Authentication-pending, failed, or no-result attempts need not produce material. A successful unchanged retrieval may reference an existing revision; changed material creates a new revision under SRC-R19.
- The revision referenced by an attempt must belong to that attempt's Source. An initial upload or explicit replacement upload can supply a revision without requiring a remote RetrievalAttempt. Replacement preserves the Source identity and previous revisions.
- Each ProcessingResult belongs to one SourceRevision. A revision can have no results before processing or several retained outcomes as processing is attempted; the precise processing-retry and selection policy remains open. A limitation is not fabricated extracted content under SRC-R13.
- Each SourceAttribution is derived from one SourceRevision. A revision can be projected repeatedly for different requests/audiences; this relationship does not require a stored attribution row or duplicate material.
- Publication metadata belongs to the captured source material; actual retrieval times belong to attempts. A failed attempt does not replace a publication date or create a verification date under SRC-R12. Review metadata is supplied by Information Review and remains externally owned.

### Organizational scope and external identity

```mermaid
classDiagram
    direction TB
    class Source
    class Account {
        <<external>>
    }
    class Institution {
        <<external>>
    }
    class Branch {
        <<external>>
    }

    Source "0..*" --> "0..1" Institution : organizational scope
    Source "0..*" --> "0..1" Branch : local scope
    Branch "0..*" --> "1" Institution : actual parent
    Account ..> Source : identity for access checks
```

- A supplied institution-wide source requires exactly one Institution and no Branch. It is available to all branches through institutional membership, without creating independently editable branch copies under SRC-R02.
- A supplied branch-specific source requires one Institution and one Branch whose actual parent is that Institution. It does not become applicable to other branches merely because the same representative manages them.
- Discovered internet material may have no registered organizational scope. Retrieval does not invent Institution or Branch records under SRC-R11. The general optional cardinalities permit this case; they do not make scope optional for a representative-supplied institutional source.
- Account is a dependency for current identity/role checks, not an owner of source contents or a manager field on Source. Institutional assignments and main/local authority are obtained through [IB-05](../institutions-and-branches/processes.md#ib-05--obtain-institution-and-branch-records) and the approved [institution/branch class model](../institutions-and-branches/model.md#class-diagram).
- The main representative manages institution-wide and all branch sources; local representatives manage only their assigned branch sources. Inherited availability does not grant permission to modify institution-wide sources. Current backend scope checks remain required under SRC-R01 and SRC-R15.

## Sequence diagrams

These are logical domain interactions, not HTTP endpoints, AI tool definitions, or a browser automation implementation. Account/role identity comes from Identity and Access; institutional authority comes from IB-05. Browser and parsing operations occur outside database transactions. The corresponding write/read boundaries are defined in [database.md](./database.md#rule-to-enforcement-mapping-and-transaction-requirements).

### SRC-01 — Add supplied URLs and documents

```mermaid
sequenceDiagram
    autonumber
    actor Manager as Authorized source manager
    participant S as Sources
    participant IA as Identity<br/>and Access
    participant IB as Institutions<br/>and Branches
    participant DB as Source storage
    participant KP as Knowledge<br/>and Procedures
    participant IR as Information Review
    Manager->>S: Add URL or file for institution or branch
    S->>IA: Resolve current Account and role
    IA-->>S: Identity or unavailable
    S->>IB: Obtain current scope and actual parent membership
    IB-->>S: Scope result or unavailable
    alt No authority or invalid scope
        S-->>Manager: Reject without registration
    else Scope permitted
        alt Custom step or procedure content
            S-->>Manager: Require TXT or DOCX upload, no direct content field
            Manager->>S: Supply required file
        end
        S->>S: Validate input category and initial visibility
        alt Unsupported input
            S-->>Manager: Explain unsupported format
        else Supported file or link
            alt File input
                S->>DB: T1 stage private file and durable review-preparation request
                DB-->>S: Staged revision, upload not complete
                S->>KP: Prepare interpretation for this staged revision only
                KP->>IR: Start immediate GrillMe for current interpretation
                IR-->>Manager: Present interpretation for review
                Manager->>IR: Resolve differences and confirm the interpretation
                IR-->>S: Decision bound to revision and current interpretation
                alt Matching acceptance and current authority/state
                    S->>DB: T1 finalize admission and material availability atomically
                    DB-->>S: Upload complete or finalization conflict
                    S-->>Manager: Completed only if accepted admission committed
                else Unconfirmed, stale, or unavailable review
                    S-->>Manager: Upload not complete, no ordinary use or public viewing
                end
            else Link input
                S->>DB: T1 recheck scope and register link
                DB-->>S: Registration outcome without claim approval
                S-->>Manager: Continue linked retrieval through SRC-02
            end
            Note over S,IB: File inheritance starts only after accepted admission
            Note over S,DB: Unclassified links are withheld from public viewing
        end
    end
```

An inherited institution-wide source remains managed by institution-wide authority. Temporary staged persistence is not an uploaded/available file. Parsing/model access before completion exists only to prepare and conduct its immediate GrillMe; it is not ordinary reusable-content supply. Unconfirmed or unavailable review does not complete admission. Acceptance is revision/interpretation-specific and does not approve unrelated future claims or change GrillMe settings. URL access remains SRC-02; T1 checks current authority and the selected organization scope again before completion.

### SRC-02 — Retrieve internet material

```mermaid
sequenceDiagram
    autonumber
    participant KP as Knowledge<br/>and Procedures
    participant S as Sources
    participant DB as Source storage
    participant Browser as Content retrieval<br/>boundary
    actor Rep as Scoped representative
    KP->>S: Retrieve supplied URL or search for relevant material
    S->>DB: Start attempt and read current source eligibility if known
    DB-->>S: Attempt and source version, or source unavailable
    alt Source removed or request not permitted
        S-->>KP: Explicit unavailable or denied result
    else Retrieval permitted
        S->>Browser: Search or access source content
        alt No relevant candidate
            Browser-->>S: No relevant result
            S->>DB: Record NO_RESULT attempt without fictional source
            S-->>KP: No relevant result
        else Candidate or supplied page requires login
            Browser-->>S: Authentication required, without login secrets
            S->>DB: T2 mark known source INTERNAL and attempt AUTH_REQUIRED
            alt Authorized institutional scope unresolved
                S-->>KP: Pending scope, no login request or capture
            else Scoped representative available
                S-->>Rep: Request manual login in representative-controlled session
                Rep->>Browser: Sign in directly
                Note over Rep,Browser: Login data stays outside model and source records
                alt Login not completed
                    S-->>KP: Authentication pending, no successful capture
                else Authorized session ready
                    Browser-->>S: Source content and credential-free origin metadata only
                    S->>DB: T2 compare source version and retain eligible capture
                    DB-->>S: Committed revision or stale/removed rejection
                    S-->>KP: Captured internal material or explicit limitation
                end
            end
        else Accessible non-internal content
            Browser-->>S: Material and available origin dates, or access failure
            S->>DB: T2 record outcome and conditionally commit eligible material
            DB-->>S: Revision or truthful failure/stale result
            S-->>KP: Captured material or explicit access/failure outcome
        end
    end
```

Search candidates are captured per source; a no-candidate attempt needs no source identity. An authenticated discovery cannot be publicly exposed while awaiting classification or institutional authorization. No credential values, cookies, tokens, login-page secrets, or credential-bearing URLs pass through the model/source-material boundary. The concrete browser/session mechanism is still an integration requirement, not a claim that it is implemented. Successful captures continue through SRC-03.

### SRC-03 — Process and supply source material

```mermaid
sequenceDiagram
    autonumber
    participant KP as Knowledge<br/>and Procedures
    participant S as Sources
    participant DB as Source storage
    participant Parser as Document processing<br/>boundary
    actor Viewer as USER, Guest, or scoped representative
    KP->>S: Request ordinary material or authorized upload-review preparation
    S->>DB: Check exact revision, admission, purpose, and protected original
    DB-->>S: Original material or unavailable
    alt Original material available
        S->>Parser: Process supported source material
        Parser-->>S: Extracted material or explicit limitation
        S->>DB: T3 retain result and recheck current source eligibility
        DB-->>S: Eligible processing result or not usable for future content
        S-->>KP: Material with restricted provenance or processing limitation
    else Unavailable, unadmitted ordinary use, or request denied
        S-->>KP: Explicit limitation, no fabricated processing result
    end
    Note over KP,S: Extraction is not approval, full evidence is not a public payload
    Viewer->>S: Request original viewing or source attribution
    S->>S: Resolve current visibility and viewer authority
    alt Uploaded revision not admitted and not authorized review access
        S-->>Viewer: Upload pending, no ordinary viewing
    else Internal original or raw extraction requested
        alt Authorized representative within source scope
            S-->>Viewer: Restricted original or full provenance
        else USER, Guest, unrelated, or authority unavailable
            S-->>Viewer: Denied, no file URL or raw material
        end
    else Public attribution for internal source
        S-->>Viewer: Source name marked internal file
    else Classified non-internal original
        S-->>Viewer: Original-form visual inspection
    else Unclassified or unavailable original
        S-->>Viewer: Explicit viewing limitation
    end
```

Original viewing and successful extraction are separate. Staged-file processing is permitted only for its authorized interpretation/review; a purpose label supplied by an arbitrary caller is not authorization. Ordinary content/attribution/original viewing first requires ACCEPTED admission for files, even if visibility is PUBLIC. The service boundary does not grant USER/Guest raw internal access. Removed admitted material can remain inspectable as authorized historical evidence; ordinary new use remains blocked.

### SRC-04 — Refresh source material

```mermaid
sequenceDiagram
    autonumber
    participant Requester as Authorized manager<br/>or Knowledge domain
    participant S as Sources
    participant DB as Source storage
    participant Browser as Content retrieval<br/>boundary
    actor Rep as Scoped representative
    participant KP as Knowledge<br/>and Procedures
    participant IR as Information Review
    Requester->>S: Refresh active source
    S->>DB: Check source, request authority, and starting version
    DB-->>S: Eligible source and version, or denied/removed
    alt Source not eligible
        S-->>Requester: Explicit rejection or unavailable
    else Eligible
        alt Supplied-file replacement available
            Requester->>S: Upload replacement under the same Source
            S->>S: Validate format, custom-content rule, and current scope
            S->>DB: T2 stage replacement and durable review-preparation request
            DB-->>S: Pending revision, old accepted material not displaced
            S->>KP: Interpret staged replacement for immediate GrillMe only
            KP->>IR: Review this revision and current interpretation now
            IR-->>Requester: Present interpretation to authorized reviewer
            Requester->>IR: Resolve differences and confirm the interpretation
            IR-->>S: Matching admission decision or unfinished review
        else Uploaded source awaiting manager input
            S-->>Requester: Replacement upload required, no new material
        else Linked source
            S->>Browser: Retrieve current material outside write transaction
            opt Login required or expired
                S->>DB: T2 classify INTERNAL and record authentication pending
                S-->>Rep: Request manual login
                Rep->>Browser: Sign in in own controlled session
            end
            Browser-->>S: Content-only capture, pending access, or failure
        end
        S->>DB: T2 lock source and compare current version and state
        alt Invalid, unaccepted, stale, or source/authority changed
            DB-->>S: Do not publish late material for future use
        else Authentication pending or retrieval failed
            DB-->>S: Record actual outcome, preserve earlier material
        else Linked material unchanged
            DB-->>S: Reuse existing revision and record truthful attempt
        else Changed linked material or matching accepted replacement
            S->>DB: Finalize admitted upload or linked capture with change event
            DB-->>S: Eligible revision and pending material handoff
        end
        S-->>Requester: Refresh outcome, no automatic verification
        S->>KP: Deliver pending change by stable change identity
        KP-->>S: Acknowledge or leave pending for retry
    end
```

A replacement is a private staged revision of the existing Source and does not displace its old accepted revision. Only matching acceptance of its current interpretation permits upload completion/material handoff. Unconfirmed or stale decisions cannot release it. File admission uses no fabricated remote retrieval date. Linked retrieval retains its separate classification/version rules; neither path blindly adopts another concurrent mutation. Review-preparation handoff is purpose-restricted and distinct from ordinary material-change delivery. Pending handoffs are delivered outside transactions; old evidence remains intact.

### SRC-05 — Remove a supplied source

```mermaid
sequenceDiagram
    autonumber
    actor Manager as Authorized source manager
    participant S as Sources
    participant IA as Identity<br/>and Access
    participant IB as Institutions<br/>and Branches
    participant DB as Source storage
    participant KP as Knowledge<br/>and Procedures
    Manager->>S: Remove supplied source
    S->>IA: Resolve current Account and role
    IA-->>S: Current identity or unavailable
    S->>IB: Check current source-management scope
    IB-->>S: Authority result or unavailable
    alt Not authorized or inherited institution source under local authority
        S-->>Manager: Reject without changing availability
    else Authorized
        S->>DB: T4 recheck scope, lock source, and validate version
        S->>DB: Commit REMOVED state, version, and source_change together
        DB-->>S: Removal committed or no change committed
        S-->>Manager: Removal outcome, downstream coordination state explicit
        S->>KP: Deliver pending removal change by stable identity
        KP-->>S: Acknowledge or leave pending for retry
        Note over S,DB: Retain revisions and visibility restrictions
        Note over IB,S: Institution removal stops inherited availability by membership
    end
```

A failed local write is not reported as a committed removal. A successful removal does not become unsuccessful because handoff is pending: the distinction is explicit and future source use is already blocked locally. Knowledge and Procedures and Information Review decide existing-content treatment; Situation Guidance owns preserved historical messages and notices. A late retrieval cannot override REMOVED, and removal does not expose protected originals.

## Coverage and boundaries

### Ownership and lifecycle

- A new file Source is pending upload while its revision is staged for interpretation/immediate GrillMe. Confirmation or corrected-and-accepted interpretation completes its upload and makes that revision eligible. Unconfirmed material has no ordinary supply/public-view path. Replacement stages under the same Source and leaves old accepted material intact until matching acceptance; independent old-content rejection/withdrawal still applies. Input follows SRC-R04/SRC-R05, with no direct custom-content field.
- Login-required setup marks a Source internal. The representative controls authentication; passwords, cookies, tokens, browser sessions, and other login information are not attributes of the model or source material. Content-only capture and browser/session isolation require a technical integration design under SRC-R08.
- Internal originals and raw processing output remain representative-only within authorized scope. Public derived information is allowed under content/review rules, but its SourceAttribution must hide the original URL, precise citation, and file access while showing the name marked "internal file", under SRC-R15 and SRC-R16. Model relationships are not automatic permission grants.
- Non-internal originals support visual inspection under SRC-R14. Viewability is distinct from successful extraction; a ProcessingResult limitation must not be represented as successful processed content.
- Refresh preserves previous revisions; new material is not automatically approved. A failed refresh does not declare retained information false. Unchanged content may be reused with the truthful attempt outcome under SRC-R19 through SRC-R21.
- Removal changes future availability of the Source, including inherited branch availability, rather than deleting its historical revisions. A late refresh must not reactivate it under SRC-R22 through SRC-R25. Reactivation and retention duration are not selected here.
- Effects on existing reusable content, review decisions, and private historical guidance remain with their owners under SRC-R26 and SRC-R27. This model does not silently delete or rewrite those records.
- Branch-specific applicability does not itself decide which conflicting claims prevail. GrillMe defaults/customization remain ADMIN-controlled within Information Review, not representative-editable Source properties.

### External concepts and open contracts

| Owning domain or boundary | Referenced concepts and required contract |
|---|---|
| [Institutions and Branches](../institutions-and-branches/model.md) | Institution, Branch, actual parent membership, and current representative scope through IB-05. No duplicate assignment model is introduced here. |
| [IA-01](../identity-and-access/processes.md#ia-01--sign-in-and-identify-the-current-account) | Account identity and current role. Sources checks source and evidence permissions. |
| [KP-01](../knowledge-and-procedures/model.md#kp-01--interpret-sources-and-prepare-institution-information), [KP-03](../knowledge-and-procedures/model.md#kp-03--supply-applicable-knowledge), and [KP-04](../knowledge-and-procedures/model.md#kp-04--maintain-revisions-and-freshness) | Source-selection/freshness policy, source-backed reusable content, branch-policy applicability/conflict handling, and treatment of changed/removed sources. |
| [IR-01 sequence](../information-review/model.md#ir-01--review-a-staged-file-interpretation) | Immediate clarification and exact upload confirmation, with actual reviewer/date and ADMIN-controlled setup. |
| [Situation Guidance](../situation-guidance/model.md) | InformationReference and personalized guidance consume public attribution while protected evidence remains internal; historical messages and change notices remain owned there. |
| Browser and content-processing integration | Representative-controlled authentication, content-only capture, document/URL support, and isolation of login secrets from model inputs, logs, and source persistence. |

SourceAttribution is a derived projection without its own table. The [logical storage design](./database.md) maps the model to source, revision, attempt, and processing tables and a durable source-change handoff. No class implies a particular file/object store, endpoint, search provider, identifier format, or browser mechanism. Physical identity/deduplication, processing selection, browser/session isolation, and external current-authority guarantees remain implementation/integration contracts rather than executable behavior established by this model.
