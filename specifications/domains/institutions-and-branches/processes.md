# Institutions and Branches — Processes

**Status:** Done — approved specification scope. IB-01 through IB-05, the class model, all five sequences, and the logical database design are approved. Seven diagrams were rendered and reviewed; all 31 scenarios were checked across the three views. Cross-domain reference and contact-ownership corrections are applied and recorded in database.md. Implementation and external integrations remain pending; no runtime verification is established.

[Domain map](../../domain-analysis.md) · [MVP decisions](../../decisions.md) · [Model](./model.md) · [Database](./database.md)

## Scope and ownership

Institutions and Branches owns institution and branch identities, institution-to-branch relationships, locations, and representative assignments. ADMIN creates an institution and its main representative. Any external submission or validation leading to creation is outside these processes.

An institution has one main representative and may have no branches or several branches. Its main representative manages the institution and every branch, creates branches and branch representative accounts, and assigns, removes, or reassigns branch representatives without ADMIN approval. A branch has zero or one branch representative: it may temporarily be unassigned, while the main representative retains control. One representative may manage several branches within that institution. A branch representative can edit only their assigned branches and reports to the institution's main representative.

Main representative and branch representative describe assignment responsibilities within the REPRESENTATIVE role; they do not introduce additional account roles.

| Dependency | Responsibility outside this domain |
|---|---|
| [IA-01](../identity-and-access/processes.md#ia-01--sign-in-and-identify-the-current-account) and [IA-02](../identity-and-access/processes.md#ia-02--provision-a-representative-account) | Account creation, account identity, sign-in, roles, and account access. This domain defines the institutional authority to request representative creation and owns the resulting assignments. Matching retries resolve the same Account through Identity and Access. |
| [KP-01](../knowledge-and-procedures/model.md#kp-01--interpret-sources-and-prepare-institution-information) and [KP-03](../knowledge-and-procedures/model.md#kp-03--supply-applicable-knowledge) | Sourced profile information and contacts, opening hours, reusable information, procedures, baseline checklists, and FAQ. Direct organizational edits here cover institution name, branch designation, and location; they do not bypass sourced-content review. |
| [Sources — SRC-01/SRC-03](../sources/processes.md#src-01--add-supplied-urls-and-documents) | Source scope/inheritance, retrieval/processing, visibility, and provenance. Sources reuses IB-05 authority; source addition/retrieval does not register an institution or branch. |
| [Information Review](../information-review/processes.md) | Content confirmation, correction, rejection, reviewer identity, and review dates. Organizational authority does not itself approve content. |
| [Situation Guidance](../situation-guidance/processes.md) | Recommendations, personalized guidance, selected institution/branch context, and private conversation history. This domain supplies organizational records and membership information. |
| [FR-01](../feedback-and-reputation/processes.md#fr-01--rate-a-target-and-optionally-review-a-procedure) and [FR-02](../feedback-and-reputation/processes.md#fr-02--vote-on-a-review-or-report-content) | Reviews, ratings, votes, reports, and reputation. |

Use the linked owner specifications for account provisioning, sourced content, and review. Situation Guidance references institution and branch identities and verifies branch membership through IB-05. Physical identifier formats and API endpoints remain implementation decisions.

## MVP processes

| ID | Process | Actor | Observable outcome | Status |
|---|---|---|---|---|
| IB-01 | Create an institution and its main representative | ADMIN | An institution and its single main representative account and assignment exist. | Approved below. |
| IB-02 | Maintain institution details | Main REPRESENTATIVE; ADMIN within platform administration authority | Organizational details are maintained within the actor's authority. | Approved below. |
| IB-03 | Create and maintain branches | Main REPRESENTATIVE; assigned branch REPRESENTATIVE for edits | A branch belongs to its institution; its details can be maintained only within the actor's authority. | Approved below. |
| IB-04 | Create branch representatives and manage assignments | Main REPRESENTATIVE | Branch representative accounts and assignments are created, removed, or reassigned without ADMIN approval. | Approved below. |
| IB-05 | Obtain institution and branch records | USER, Guest, consuming domains | Organizational records support browsing, guidance, and institution/branch membership checks. | Approved below. |

## IB-01 — Create an institution and its main representative

**Status:** Approved specification. Not implemented or verified at runtime.

| Field | Contract |
|---|---|
| ID and name | IB-01 — Create an institution and its main representative |
| MVP feature and outcome | Institution onboarding for the administration demonstration. An institution exists with its single main representative Account and assignment. |
| Actors and responsibilities | ADMIN enters institution and representative details. Identity and Access creates the Account. Institutions and Branches establishes the institution and its main assignment. |
| Trigger and preconditions | ADMIN starts institution creation. External submissions and validation preceding this action are outside the application processes. |
| Main flow | Follow the main flow below. |
| Rules and exceptions | Apply IB-R01 through IB-R05. |
| Acceptance examples | Use IB-01-A01 through IB-01-A05. |

### Main flow

1. Confirm the actor's current ADMIN authority.
2. Receive institution identity details and the main representative's account details.
3. Validate the details within the owning domains.
4. Request Account creation through Identity and Access.
5. Establish the institution and its single main representative assignment.
6. Report successful creation only when the institution, Account, and assignment are established.

### Rules and responsibility

| ID | Rule or exception | Responsibility |
|---|---|---|
| IB-R01 | Only ADMIN performs initial institution and main representative registration. No public submission, registration request, or approval queue is introduced here. | Institutions and Branches checks ADMIN authority supplied by Identity and Access. |
| IB-R02 | An institution has exactly one main representative. It may initially have no branches; its main representative manages it directly. | Institutions and Branches. |
| IB-R03 | Account identity, creation, credentials, and account access belong to Identity and Access. This domain owns the main representative's institutional assignment. | The named domains retain their ownership. |
| IB-R04 | Account-creation or assignment failure must not be reported as successful institution registration. A failed attempt must not leave a successfully registered institution without its required main representative. Cross-domain recovery mechanics remain to be designed. | Institutions and Branches coordinates with Identity and Access. |
| IB-R05 | Retrying a failed creation request must not create duplicate institutions or Accounts. Concrete retry correlation and recovery follow the account contract and database design. | Institutions and Branches and Identity and Access. |

### Participating concepts

- ADMIN and the main representative Account, owned by Identity and Access.
- Institution and main representative assignment, owned here.

### Open policies and contracts

- Account-creation inputs, uniqueness/account matching, and failure/retry recovery require the Identity and Access contract. The branch-account reuse rule in IB-R20 does not independently settle existing-account handling during initial institution creation.
- Detailed field validation and institution duplicate detection remain to be specified without selecting a legal identifier or assuming names are unique.
- Replacement of an institution's main representative is outside these approved flows; no branch representative receives that authority through IB-04.

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| IB-01-A01 | ADMIN creates an institution and its main representative successfully. | The institution has exactly one main representative who controls it. No branches are required. |
| IB-01-A02 | A non-ADMIN attempts initial institution creation. | The operation is rejected and no institution or assignment is created. |
| IB-01-A03 | Identity and Access fails to create the representative Account. | Registration is not reported as successful; no successfully registered institution is left without its main representative. |
| IB-01-A04 | Account creation succeeds but establishing the institution or assignment fails. | The operation reports failure; recovery must preserve IB-R04 and avoid duplication on retry. [IA-02](../identity-and-access/processes.md#ia-02--provision-a-representative-account) resolves matching retries to the same Account. |
| IB-01-A05 | The caller retries the same failed creation request. | The retry does not create duplicate institutions or Accounts. |

## IB-02 — Maintain institution details

**Status:** Approved specification. Not implemented or verified at runtime.

| Field | Contract |
|---|---|
| ID and name | IB-02 — Maintain institution details |
| MVP feature and outcome | Institution administration. Authorized actors maintain the institution's organizational details. |
| Actors and responsibilities | The institution's main representative maintains its details. ADMIN retains platform administration authority. Institutions and Branches enforces scope and detects conflicting edits. |
| Trigger and preconditions | An authorized actor opens an existing institution for editing. |
| Main flow | Follow the main flow below. |
| Rules and exceptions | Apply IB-R06 through IB-R10. |
| Acceptance examples | Use IB-02-A01 through IB-02-A06. |

### Main flow

1. Resolve the actor's current Account and authority over the selected institution.
2. Load the institution's current organizational details.
3. Receive edits to its name or applicable organizational location.
4. Validate the edits, confirm current authority again before saving, and detect conflicting concurrent changes.
5. Save the permitted update and show the updated institution, or explain the rejection/conflict.

### Rules and responsibility

| ID | Rule or exception | Responsibility |
|---|---|---|
| IB-R06 | The institution's main representative may maintain its details. ADMIN retains platform administration authority. A branch assignment alone grants no authority to edit the parent institution; representatives of other institutions gain no authority over it. | Institutions and Branches uses identity and roles from Identity and Access. |
| IB-R07 | Direct organizational edits cover institution name, branch designation, and location in the applicable process. Sourced profile information, contacts, opening hours, FAQ, and procedures follow Knowledge and Procedures and GrillMe. Updating an organizational record does not approve informational content. | Institutions and Branches; Knowledge and Procedures and Information Review own content preparation and review. |
| IB-R08 | Conflicting concurrent edits must be reported rather than silently overwriting another change. | Institutions and Branches; enforcement is designed in database.md. |
| IB-R09 | All write processes enforce permissions in the backend using current roles and assignments. If authority is lost while an edit is in progress, that edit must not be saved. Hiding controls is insufficient. | Institutions and Branches enforces assignment scope; Identity and Access supplies current account/role authority. |
| IB-R10 | Unauthorized or conflicting edits do not apply the submitted changes. | Institutions and Branches. |

### Participating concepts

- Institution and its organizational details.
- Main representative assignment and acting Account.
- Organizational edit and conflicting current record; these names do not define classes or storage structures.

### Open policies and contracts

- Approved [table definitions](./database.md#table-definitions) define nonblank names/designations and optional location text; version checks and [T2](./database.md#t2--commit-an-institution-detail-edit) enforce edit conflicts logically. Physical SQL validation/locking syntax remains open.
- Institutional assignments determine scope; the owning content domains must specify how that scope applies to their separate operations.

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| IB-02-A01 | The main representative edits their institution's name. | The permitted change is saved and shown. |
| IB-02-A02 | A branch representative attempts to edit the parent institution. | Access is rejected; the submitted change is not applied. |
| IB-02-A03 | A representative of a different institution attempts the edit. | Access is rejected; the submitted change is not applied. |
| IB-02-A04 | Another permitted edit is saved after the actor loaded the record. | A conflicting stale edit is reported without silently overwriting the newer change. |
| IB-02-A05 | The actor loses authority after opening the edit but before saving it. | Saving is rejected using current authority. |
| IB-02-A06 | An organizational edit attempts to approve opening hours or a generated procedure. | This process does not approve that content; the owning content/review processes must be used. |

## IB-03 — Create and maintain branches

**Status:** Approved specification. Not implemented or verified at runtime.

| Field | Contract |
|---|---|
| ID and name | IB-03 — Create and maintain branches |
| MVP feature and outcome | Institution and local branch administration. A branch belongs to its institution and has organizational details maintainable within the actor's authority. |
| Actors and responsibilities | The institution's main representative creates branches and can edit every branch. A branch representative edits only assigned branches. |
| Trigger and preconditions | The institution exists and an authorized actor requests branch creation or an edit. |
| Main flow | Follow the main flow below. |
| Rules and exceptions | Apply IB-R11 through IB-R16 and IB-R07 through IB-R10 where applicable. |
| Acceptance examples | Use IB-03-A01 through IB-03-A06. |

### Main flow

1. Resolve the actor's identity, current assignment, and parent institution.
2. For creation, confirm main representative authority and receive branch designation and location.
3. For an edit, load the branch and confirm main representative or assigned branch representative authority.
4. Validate the organizational details and the branch's relationship to the institution.
5. Recheck current authority and conflicts before saving.
6. Show the created or updated branch under its institution. Delegate branch responsibility separately through IB-04 when needed.

### Rules and responsibility

| ID | Rule or exception | Responsibility |
|---|---|---|
| IB-R11 | Each branch belongs to exactly one institution. An institution may have zero or many branches. | Institutions and Branches. |
| IB-R12 | The main representative creates branches and can edit every branch of their institution, whether or not a branch representative is assigned. | Institutions and Branches. |
| IB-R13 | A branch representative can edit only their assigned branches. That assignment does not permit creating branches or editing other branches. | Institutions and Branches. |
| IB-R14 | A branch may be created without a branch representative and may remain temporarily unassigned after removal. The institution's main representative retains control. | Institutions and Branches. |
| IB-R15 | A city alone does not identify a branch. Several branches of one institution may exist in the same city. | Institutions and Branches. |
| IB-R16 | Moving branches between institutions, closure, and deletion are outside this approved process increment. | Institutions and Branches scope. |

### Participating concepts

- Institution and branch, with their parent relationship.
- Branch designation and location.
- Main and branch representative assignments; Account identity remains external.

### Open policies and contracts

- The approved [branch table](./database.md#branch) stores required designation and optional location text. Structured geographic search, geocoding, and coordinate representation remain unspecified.
- Closure, deletion, or transfer needs a separate proposal accounting for references from guidance, sources, content, and feedback.

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| IB-03-A01 | The main representative creates branches in two cities without assigning local representatives yet. | Both belong to the institution; the main representative can maintain both. |
| IB-03-A02 | A branch representative is assigned to two branches and edits each. | Both edits are permitted within their scope. |
| IB-03-A03 | A representative assigned to only one branch edits another branch. | The edit is rejected without changing the other branch. |
| IB-03-A04 | A branch representative attempts to create a branch, or a main representative attempts creation under another institution. | The attempt is rejected. |
| IB-03-A05 | The main representative creates two distinct branches in the same city. | City equality alone does not prevent creation or merge their identities. |
| IB-03-A06 | A branch assignment is removed while its representative is editing the branch. | The edit cannot be saved; the main representative retains control of the branch. |

## IB-04 — Create branch representatives and manage assignments

**Status:** Approved specification. Not implemented or verified at runtime.

| Field | Contract |
|---|---|
| ID and name | IB-04 — Create branch representatives and manage assignments |
| MVP feature and outcome | Delegated branch management. Representative Accounts and branch assignments are created, removed, or reassigned under the institution's main representative. |
| Actors and responsibilities | The main representative selects branches and manages delegation. Identity and Access creates or identifies the Account. Institutions and Branches manages institutional scope. |
| Trigger and preconditions | The institution and selected branches exist; the actor is their institution's current main representative. |
| Main flow | Follow the main flow below. |
| Rules and exceptions | Apply IB-R17 through IB-R23 and IB-R09 through IB-R10. |
| Acceptance examples | Use IB-04-A01 through IB-04-A08. |

### Main flow

1. Confirm the actor's current main representative assignment.
2. Select branches within their institution and the requested assignment change.
3. When adding a representative, reuse their existing Account if one exists; otherwise request Account creation through Identity and Access.
4. Validate Account eligibility and the selected branches' current assignments.
5. Recheck authority and conflicting assignment changes, then establish, replace, or remove all selected assignments together in one local transaction, or apply none of the batch changes.
6. Show the representative's resulting scope and any branches left temporarily unassigned.

### Rules and responsibility

| ID | Rule or exception | Responsibility |
|---|---|---|
| IB-R17 | The main representative creates branch representative Accounts and assigns, removes, or reassigns branch representatives within their institution. These actions require no ADMIN approval. | Institutions and Branches authorizes the action; Identity and Access owns account operations. |
| IB-R18 | Each branch has zero or one branch representative. One representative may manage several branches within that institution. Branch representatives report to its main representative. | Institutions and Branches. |
| IB-R19 | Branch representatives cannot delegate their authority. An assignment under this process does not create main representative authority. | Institutions and Branches. |
| IB-R20 | Reuse an existing Account when the representative already has one; do not create another Account for a new branch assignment. Matching and account eligibility belong to Identity and Access. | Institutions and Branches consumes the Identity and Access contract. |
| IB-R21 | Removing an assignment removes authority for that branch without deleting the Account or unrelated assignments. Replacing a representative removes the old representative's branch authority and establishes the new assignment. An unassigned branch remains under the main representative. | Institutions and Branches. |
| IB-R22 | Account creation alone grants no branch authority. Failed Account creation or assignment must not be reported as successful delegation. Cross-domain recovery and retry mechanics require the account and database contracts. | Institutions and Branches and Identity and Access. |
| IB-R23 | Competing assignment changes must not leave two branch representatives on one branch or silently overwrite a conflicting change. A selected multi-branch assignment batch commits together or applies none of its assignment changes. | Institutions and Branches; enforcement and transaction details are defined in database.md. |

### Participating concepts

- Institution, branch, main representative assignment, and branch representative assignment.
- New or existing representative Account, owned by Identity and Access.
- Assignment removal/replacement changes scope, not Account ownership or private conversation access.

### Open policies and contracts

- Account matching, representative eligibility, credential activation, and granting the REPRESENTATIVE role require Identity and Access specifications. This process authorizes delegation, not a specific authentication mechanism.
- Approved [T4](./database.md#t4--change-a-branch-assignment-batch) defines all-or-none local assignment batches and branch-version coordination. The [operation record](./database.md#institution_operation) correlates provisioning/recovery; external Account reconciliation and role freshness still require Identity and Access.

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| IB-04-A01 | The main representative creates a branch representative and assigns two branches. | One Account manages both branches and reports to that institution's main representative; ADMIN approval is unnecessary. |
| IB-04-A02 | The selected representative already has an eligible Account. | That Account is reused without creating a duplicate. |
| IB-04-A03 | The main representative replaces a branch's representative. | The new representative gains the branch assignment and the previous one loses that branch authority. |
| IB-04-A04 | A representative has two branch assignments and the main representative removes one. | Only the removed branch authority is lost; the Account and other assignment remain. |
| IB-04-A05 | The main representative removes the branch's only local representative. | The branch is temporarily unassigned and remains manageable by the main representative. |
| IB-04-A06 | A branch representative attempts to appoint another representative or assign themselves another branch. | The operation is rejected without changing scope. |
| IB-04-A07 | Two competing changes attempt to assign different representatives to the same branch. | At most one assignment is current; a conflicting change is reported rather than leaving two representatives. |
| IB-04-A08 | Account creation fails, or succeeds but the branch assignment fails. | Successful delegation is not reported. Account creation by itself grants no branch access; recovery follows [IA-02](../identity-and-access/processes.md#ia-02--provision-a-representative-account). |

## IB-05 — Obtain institution and branch records

**Status:** Approved specification. Not implemented or verified at runtime.

| Field | Contract |
|---|---|
| ID and name | IB-05 — Obtain institution and branch records |
| MVP feature and outcome | Institution browsing and guidance dependencies. Public organizational records and authorized membership/scope checks support details, recommendations, and domain permission enforcement. |
| Actors and responsibilities | USER and Guest browse public records. Situation Guidance obtains identities, locations, and institution/branch membership. Other consuming domains obtain authorized assignment scope and enforce their own operation permissions. |
| Trigger and preconditions | A person or consuming domain requests institution/branch records, a membership check, or an authorized scope result. |
| Main flow | Follow the main flow below. |
| Rules and exceptions | Apply IB-R24 through IB-R28. |
| Acceptance examples | Use IB-05-A01 through IB-05-A06. |

### Main flow

1. Identify the requested institution, branch, record list, or scope/membership check.
2. Resolve public organizational records or check authority for a non-public assignment-scope request.
3. Obtain the institution/branch identities, relationships, and applicable locations.
4. Validate the institution/branch relationship when a pair is supplied.
5. Return the public records or authorized scope result, distinguishing missing records from lookup failures.

### Rules and responsibility

| ID | Rule or exception | Responsibility |
|---|---|---|
| IB-R24 | USER and Guest may browse public institution and branch records. Public access must not expose credentials or private Account details. Assignment-scope results for permission enforcement are authorized domain contracts, not unrestricted public account queries. | Institutions and Branches; private Account details remain owned by Identity and Access. |
| IB-R25 | A branch reference resolves to its actual institution. A mismatched institution/branch pair must not be accepted as valid membership. | Institutions and Branches supplies membership; consuming domains apply the result. |
| IB-R26 | Record existence does not approve informational content. Recommendation ranking and personalized guidance belong to Situation Guidance; sourced content and review decisions belong to their owning domains. | The named owning domains. |
| IB-R27 | Missing records and failed lookups are distinct results. A lookup failure is not evidence that a record or assignment exists and must not authorize an operation. | Institutions and Branches and consuming domains. |
| IB-R28 | Main or branch representative assignments do not grant access to another Account's private conversations. | Situation Guidance enforces its ownership rules; this domain supplies only institutional scope. |

### Participating concepts

- Institution identity, branch identity, location, and institution/branch membership.
- Public organizational record and authorized assignment scope.
- Account identity is an external reference; no private conversation or Account profile is returned as an institutional record.

### Open policies and contracts

- Stable reference formats, lookup contracts, error representations, and assignment-scope consistency must be specified with consuming domains; no endpoint or database identifier format is selected here.
- Existing Situation Guidance requirements are [SG-R10](../situation-guidance/processes.md#sg-02--explore-and-adapt-guidance-in-context) for branch-specific context and its [logical database conventions](../situation-guidance/database.md#scope-and-conventions) for external references. This domain supplies membership rather than redefining guidance storage.
- Public organizational fields follow the approved [read projection](./database.md#reads--public-records-and-authorized-scope). Composing these records with sourced information/contact details requires the content owner's contract; private Account fields are not public organizational fields.

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| IB-05-A01 | A Guest opens an institution with several branches. | Public organizational records show the institution and its branches without private Account details. |
| IB-05-A02 | Situation Guidance checks a branch selected under its actual institution. | The membership result confirms the relationship. |
| IB-05-A03 | A caller supplies a branch and a different parent institution. | The pair is not accepted as valid membership. |
| IB-05-A04 | An institution or branch reference does not resolve. | The missing-record result is explicit; no record is fabricated. |
| IB-05-A05 | A membership or assignment lookup fails. | The failure is reported rather than treated as proof of membership or permission. |
| IB-05-A06 | A representative uses institutional authority to request another Account's conversation. | Institutional assignment supplies no private-history authority; Situation Guidance's ownership check denies access. |

## Open policies

All five process specifications and their linked domain contracts are approved. Physical integration choices are recorded under the affected processes.

- **Allow temporarily unassigned branches — The main representative retains control while local responsibility is being assigned or replaced.** Apply IB-R14 and IB-R18.
- **Reuse existing representative Accounts — A new branch assignment does not require another Account.** Apply IB-R20; matching belongs to Identity and Access.
- **Separate organizational edits from informational content — Institution names, branch designations, and locations are maintained here; sourced profile information, contacts, hours, FAQ, and procedures follow their content and review owners.** Apply IB-R07.

The [class and sequence model](./model.md) and [logical database design](./database.md) are approved. The combined steps 7–8 review checked all 31 scenarios, ownership, rule coverage, retries, local concurrency, and currently available cross-domain contracts. Seven diagrams were rendered and visually reviewed. Approved cross-domain corrections now link Situation Guidance to IB-05 and the organizational table definitions, with sourced contact content routed through Knowledge and Procedures under its approved last-resort rule. Account integration, physical database enforcement, and the remaining owner contracts are still unimplemented.
