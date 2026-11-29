# Institutions and Branches — Model

**Status:** Done — approved specification scope. The class diagram and five sequence diagrams cover IB-01 through IB-05; logical storage is defined in database.md. Implementation and external Account/role integration remain pending.

**Verification:** The class diagram and all five sequence diagrams were rendered and visually reviewed. Together with the ER view, all seven diagrams and all 31 process scenarios were checked against logical storage, authority scope, retry recovery, and ownership boundaries. Participant labels were wrapped for readability. Rendering tools and previews are in ignored `.cache/`. No runtime implementation or database execution is established by this model.

[Domain map](../../domain-analysis.md) · [Processes](./processes.md) · [Database](./database.md)

## Responsibilities

Institutions and Branches owns organizational identities, institution/branch membership, locations, and assignments. An institution's main representative controls the institution and all its branches; a branch representative controls only assigned branches. Account identity and authentication remain external.

| Concept | Responsibility | Process coverage |
|---|---|---|
| Institution | Identifies the organization, maintains its name and applicable location, and anchors institution-wide representative authority. | IB-01, IB-02, IB-03, IB-04, IB-05 |
| Branch | Identifies a local instance, holds its designation and location, and belongs to one institution. | IB-03, IB-04, IB-05 |
| MainRepresentativeAssignment | Links one Account to the institution-wide authority of its main representative. | IB-01, IB-02, IB-03, IB-04, IB-05 |
| BranchRepresentativeAssignment | Links one Account to authority over one branch under its institution's main representative. | IB-03, IB-04, IB-05 |
| Account | Supplies identity, roles, creation, and access through Identity and Access. It is referenced rather than owned here. | IB-01, IB-02, IB-03, IB-04, IB-05 |

Main representative and branch representative are assignment responsibilities within the REPRESENTATIVE role, not additional Account roles. ADMIN is a role supplied by Identity and Access, not another institution or assignment class.

## Class diagram

### Organizational hierarchy and current representative authority

```mermaid
classDiagram
    direction TB
    class Institution
    class Branch
    class MainRepresentativeAssignment
    class BranchRepresentativeAssignment
    class Account {
        <<external>>
    }

    Institution "1" -- "0..*" Branch : has branches
    Institution "1" -- "1" MainRepresentativeAssignment : main authority
    Branch "1" -- "0..1" BranchRepresentativeAssignment : local authority
    Account "1" -- "0..*" MainRepresentativeAssignment : holds
    Account "1" -- "0..*" BranchRepresentativeAssignment : holds
```

- Each Branch belongs to exactly one Institution; an Institution may have no branches or many branches. Several branches may exist in the same city under IB-R11 and IB-R15.
- Each Institution has exactly one current MainRepresentativeAssignment, linked to exactly one Account. This models the completed institution, not an intermediate failed onboarding attempt, under IB-R02 and IB-R04.
- Each Branch has zero or one current BranchRepresentativeAssignment. Each assignment belongs to exactly one Branch and references exactly one Account, under IB-R14 and IB-R18.
- An Account can hold zero or many assignments. Several branch assignments can reference the same Account; branch delegation reuses an existing Account under IB-R20. Account participation across institutions does not merge their assignment scopes.
- A branch representative reports to the main representative of the Branch's Institution. This relationship follows institution membership; it is not a global manager field on Account. A branch assignment does not authorize another branch, institution-wide editing, or further delegation, under IB-R13 and IB-R19.
- Location is organizational data held by Institution where applicable and by Branch; this view does not introduce a separate Location class, storage table, geocoding provider, or coordinate format.

## Sequence diagrams

These show domain interactions, not API endpoints or deployment boundaries. Storage transactions are defined in [database.md](./database.md#rule-to-enforcement-mapping-and-transaction-requirements). Account calls occur outside local write transactions. Every write uses current backend authority; the freshness of external role/eligibility results requires the Identity and Access contract.

### IB-01 — Create an institution and its main representative

```mermaid
sequenceDiagram
    autonumber
    actor Admin as ADMIN
    participant IB as Institutions<br/>and Branches
    participant IA as Identity<br/>and Access
    participant DB as Institution storage
    Admin->>IB: Create institution and main representative, request key
    IB->>IA: Check current ADMIN authority
    IA-->>IB: Authority or unavailable
    alt Unauthorized or identity unavailable
        IB-->>Admin: Reject without registration
    else Authorized
        IB->>DB: Claim or resume operation with input fingerprint
        DB-->>IB: New, pending, completed, or conflicting request
        alt Completed matching request
            IB-->>Admin: Previously completed result, no new registration
        else Key reused for different input or operation busy
            IB-->>Admin: Conflict or operation pending
        else New or recoverable operation
            IB->>IA: Create Account using stable provisioning correlation
            IA-->>IB: Account reference or failure
            alt Account failed or outcome unknown
                IB->>DB: Record recoverable operation state
                IB-->>Admin: Registration incomplete
            else Account available
                IB->>DB: Retain resolved Account reference
                IB->>IA: Recheck current ADMIN authority and Account eligibility
                IA-->>IB: Current result or unavailable
                IB->>DB: T1 authorize and commit institution plus completed operation
                DB-->>IB: Commit or no registration committed
                alt Commit succeeded
                    IB-->>Admin: Institution with exactly one main representative
                else Authority lost, failure, or uncertain commit
                    IB-->>Admin: Not confirmed, retry resolves same operation
                    Note over IB,IA: Retain correlation, never blindly delete Account
                end
            end
        end
    end
```

T1 cannot commit without a usable current authority result and eligible Account reference. A lost commit acknowledgement is resolved from the operation record before another creation is attempted. A pending operation is not a public institution; recovery never publishes an institution without its required main representative.

### IB-02 — Maintain institution details

```mermaid
sequenceDiagram
    autonumber
    actor Editor as Main representative or ADMIN
    participant IB as Institutions<br/>and Branches
    participant IA as Identity<br/>and Access
    participant DB as Institution storage
    Editor->>IB: Open institution for editing
    IB->>IA: Resolve current identity and role
    IA-->>IB: Identity or unavailable
    IB->>DB: Read institution and check main assignment or ADMIN authority
    DB-->>IB: Permitted details and version, or denied
    Editor->>IB: Save organizational fields with expected version
    IB->>IA: Recheck current role and Account authority
    IA-->>IB: Current result or unavailable
    IB->>DB: T2 lock institution, recheck scope and version
    alt Not authorized, unavailable, or conflicting edit
        DB-->>IB: No submitted changes applied
        IB-->>Editor: Explain rejection or edit conflict
    else Authorized and version matches
        IB->>DB: Update permitted fields and increment version
        DB-->>IB: Commit updated institution
        IB-->>Editor: Show updated organizational details
    end
```

The initial read returns no editing details when scope is denied. A denied actor cannot gain authority by proceeding directly to save. IB-R07 limits the writable fields; this process cannot approve sourced profile information or procedures.

### IB-03 — Create and maintain branches

```mermaid
sequenceDiagram
    autonumber
    actor Editor as Main or branch representative
    participant IB as Institutions<br/>and Branches
    participant IA as Identity<br/>and Access
    participant DB as Institution storage
    Editor->>IB: Create branch or save branch edit
    IB->>IA: Check current identity and REPRESENTATIVE role
    IA-->>IB: Current identity or unavailable
    IB->>DB: T3 lock parent, then existing branch where applicable
    IB->>DB: Validate parent, scope, permitted fields, and edit version
    alt Wrong institution, no authority, or version conflict
        DB-->>IB: No submitted change applied
        IB-->>Editor: Explain rejection or conflict
    else Main representative creating a branch
        IB->>DB: Insert branch under institution without local assignment
        DB-->>IB: Commit new branch
        IB-->>Editor: Branch created under main representative control
    else Main representative or assigned branch representative editing
        IB->>DB: Update branch fields and increment branch version
        DB-->>IB: Commit branch edit
        IB-->>Editor: Show updated branch
    end
```

Branch creation requires main authority even when an editor holds a local assignment. T3 coordinates with assignment changes through the same branch lock/version; an edit cannot save after its actor's removal has committed. Several distinct branches may have the same city or designation.

### IB-04 — Create branch representatives and manage assignments

```mermaid
sequenceDiagram
    autonumber
    actor Main as Main representative
    participant IB as Institutions<br/>and Branches
    participant IA as Identity<br/>and Access
    participant DB as Institution storage
    Main->>IB: Change assignments for selected branches, request key and versions
    IB->>IA: Resolve current representative identity and role
    IA-->>IB: Current result or unavailable
    IB->>DB: Check main authority, branch parents, and claim or resume operation
    DB-->>IB: Scope result and operation state
    alt Unauthorized, wrong parent, input conflict, or busy operation
        IB-->>Main: Reject or report operation pending
    else Completed matching operation
        IB-->>Main: Previously completed result, no repeated changes
    else Permitted new or recoverable operation
        alt Assign or replace representative
            IB->>IA: Resolve existing Account or create using stable correlation
            IA-->>IB: Eligible Account reference or failure
            IB->>DB: Retain provisioning progress where applicable
        else Remove assignments
            Note over IB,IA: No Account creation or Account deletion
        end
        IB->>IA: Recheck current actor authority and target eligibility if needed
        IA-->>IB: Current result or unavailable
        IB->>DB: T4 lock institution then all selected branches in stable order
        IB->>DB: Recheck main scope, parents, versions, and operation state
        alt Any account, scope, version, or storage failure
            DB-->>IB: No batch assignment changes committed
            IB-->>Main: Incomplete or conflict, retain recovery correlation
        else All checks pass
            IB->>DB: Change all assignments, increment versions, complete operation
            DB-->>IB: Commit complete batch
            IB-->>Main: Resulting scope and unassigned branches
        end
    end
```

Account failure or unavailability cannot reach the successful assignment branch. T4 changes the selected branches together or none; it never deletes an Account. Replacing/removing assignments leaves the main representative in control and preserves unrelated assignments. Branch representatives cannot enter this flow as delegators.

### IB-05 — Obtain institution and branch records

```mermaid
sequenceDiagram
    autonumber
    actor Caller as USER, Guest, or consuming domain
    participant IB as Institutions<br/>and Branches
    participant IA as Identity<br/>and Access
    participant DB as Institution storage
    Caller->>IB: Request public records, membership, or authorized scope
    alt Non-public assignment-scope request
        IB->>IA: Authenticate caller and authorize scope lookup
        IA-->>IB: Authority or unavailable
    else Public organizational lookup
        Note over Caller,IB: Guest access allowed, no private Account data
    end
    alt Scope lookup unauthorized or identity unavailable
        IB-->>Caller: Denied or unavailable, no scope disclosure
    else Lookup permitted
        IB->>DB: Read records and actual parent membership
        DB-->>IB: Records, missing reference, or lookup failure
        alt Lookup failure
            IB-->>Caller: Unavailable, no positive membership or authority claim
        else Missing record
            IB-->>Caller: Missing record
        else Supplied parent and branch do not match
            IB-->>Caller: Invalid institution and branch pair
        else Records and requested relationship valid
            IB-->>Caller: Public fields or authorized membership and scope result
        end
    end
```

Public record projections exclude internal operation rows and Account references used for permissions. Consuming domains retain responsibility for enforcing their own operation permissions and private conversation ownership. Sourced contacts and information are obtained through their content owner, not inferred from organizational existence.

## Coverage and boundaries

### Ownership and lifecycle

- ADMIN creates the institution and its main representative through IB-01. External submissions or pre-creation validation are outside these processes.
- The main representative can maintain the institution, create and maintain all its branches, and create or reuse branch representative Accounts and manage assignments through IB-02, IB-03, and IB-04.
- A branch may be temporarily unassigned. Its institution's main representative retains control; local delegation is not required for branch creation or continued organizational management.
- Removing a branch assignment ends that assignment's authority without deleting the Account, the branch, or other assignments. Replacement ends the old local authority and establishes the new one under IB-R21. This diagram shows current relationships and does not specify an assignment-history retention policy.
- Current backend authority must be checked before writes; losing an assignment while editing prevents saving under IB-R09. Cardinalities alone do not enforce permissions or concurrency; persistence and transaction enforcement require the database design.
- Institution name, branch designation, and location can be maintained as organizational details. Sourced profile information, contacts, opening hours, FAQ, and procedures remain with their content/review owners under IB-R07.
- IB-05 exposes public organizational records and authorized membership/scope results. Neither assignment grants access to private Account details or conversations, under IB-R24 and IB-R28.
- Branch transfer, closure/deletion, and replacement of the institution's main representative are outside the approved flows. No such lifecycle transition is introduced by the diagram.

### External concepts

| Owning domain | Concepts and contracts referenced here |
|---|---|
| [IA-01](../identity-and-access/processes.md#ia-01--sign-in-and-identify-the-current-account) and [IA-02](../identity-and-access/processes.md#ia-02--provision-a-representative-account) | Account, account creation/matching, roles, sign-in, eligibility, and account-access checks. |
| [KP-01](../knowledge-and-procedures/model.md#kp-01--interpret-sources-and-prepare-institution-information) and [KP-03](../knowledge-and-procedures/model.md#kp-03--supply-applicable-knowledge) | Sourced profile information and contacts, opening hours, procedures, baseline checklists, and FAQ. |
| [Sources](../sources/model.md#class-diagrams) | Source/SourceRevision, institutional/branch applicability, retrieval and processing outcomes, and public/restricted SourceAttribution. Retrieval does not register organizations; source scope reuses IB-05. |
| [Information Review](../information-review/model.md) | Content review outcomes, reviewer identity, and relevant dates. Assignment authority is not itself a review decision. |
| [Situation Guidance](../situation-guidance/model.md) | Institution recommendations and selected institution/branch references; personalized guidance and private conversation context remain owned there. |
| [FR-01](../feedback-and-reputation/processes.md#fr-01--rate-a-target-and-optionally-review-a-procedure) and [FR-02](../feedback-and-reputation/processes.md#fr-02--vote-on-a-review-or-report-content) | Institution/procedure reviews, ratings, votes, and reports. |

This conceptual model does not require one table per class or define API endpoints. The [logical database design](./database.md) stores main authority as the institution's required external Account reference, branch authority as an optional assignment row, and recovery progress as an internal operation record. Identity representation, physical database types, and external Account contracts remain open.
