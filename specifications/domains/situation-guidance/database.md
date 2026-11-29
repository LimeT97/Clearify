# Situation Guidance — Database

**Status:** Done for the approved MVP logical storage design. Physical persistence, runtime integration, and provider and backup retention remain open.

**Verification:** All three ER views were rendered and visually reviewed. Their entities match all 13 table definitions. Workflow steps 7 and 8 checked the 29 acceptance examples, rule coverage, ownership, local links, and cross-domain references, including the approved last-resort contact rule. These are specification checks, not executed database or application tests.

[Domain map](../../domain-analysis.md) · [Processes](./processes.md) · [Model and sequences](./model.md)

## Scope and conventions

This design stores account-owned conversations and their private context, historical messages, generated guidance, supporting-information snapshots, and change notices. Guests use private temporary session context outside these saved-history tables. Temporary session technology and retention are not selected here.

- `id` denotes a stable local identifier; its physical representation remains an implementation choice.
- Every owned table carries `conversation_id`, except `conversation`, whose `id` is that identity. This scopes all private records to one conversation.
- Unless a table has a shared or composite primary key, `id` is its primary key and `(conversation_id, id)` is also unique for composite foreign keys.
- Parent foreign keys include `conversation_id` where needed so a child, evidence link, or notice cannot link private records from different conversations.
- A required logical field is not nullable. Fields marked optional may be null.
- Dates retain the meaning and precision supplied by the owning domain. Capture time is neither publication time nor verification time.
- Account, institution, branch, reusable-procedure, content, source, and reviewer references are external logical references. Their owners' schemas, physical foreign keys, and identifier representations remain to be agreed.
- Structured circumstances, location, and filters are logical values. Their physical representation is not selected here.
- ER views show relationships, keys, and selected columns. The table definitions provide the complete proposed logical columns.

## Focused storage views

### History, context, and ownership

```mermaid
erDiagram
    conversation ||--|| conversation_context : has
    conversation ||--|{ message : contains
    conversation ||--o{ information_reference : captures
    conversation ||--o{ guidance_change_notice : has
    information_reference ||--o{ guidance_change_notice : affected_by
    guidance_change_notice ||--|{ change_notice_message : flags
    message ||--o{ change_notice_message : annotated_by

    conversation {
        id id PK
        ref owner_account_ref
        integer version
    }
    conversation_context {
        id conversation_id PK,FK
        structured circumstances
        text draft_message
    }
    message {
        id id PK
        id conversation_id FK
        integer sequence_number
        text author_kind
        text request_key
    }
    information_reference {
        id id PK
        id conversation_id FK
        ref external_content_ref
        text content_revision
        ref source_ref
        ref source_revision_ref
    }
    guidance_change_notice {
        id id PK
        id conversation_id FK
        id information_reference_id FK
        text current_change_marker
    }
    change_notice_message {
        id conversation_id PK,FK
        id notice_id PK,FK
        id message_id PK,FK
    }
```

`owner_account_ref` is required for every persisted Conversation. This is the saved-history subset of the class model: active guest Conversations have no Account owner and are outside these tables. Creating the Conversation, its initial Message, and its Context is atomic so the required children are present at commit.

### Generated guidance

```mermaid
erDiagram
    message ||--o| guidance_response : may_contain
    guidance_response ||--o{ institution_recommendation : contains
    guidance_response ||--o{ personalized_procedure : contains
    guidance_response ||--o{ contact_suggestion : contains
    personalized_procedure ||--|{ procedure_step : orders
    personalized_procedure ||--o{ checklist_item : contains

    message {
        id id PK
        id conversation_id FK
        text author_kind
    }
    guidance_response {
        id id PK
        id conversation_id FK
        id message_id FK,UK
        datetime generated_at
    }
    institution_recommendation {
        id id PK
        id conversation_id FK
        id response_id FK
        ref institution_ref
        ref branch_ref
    }
    personalized_procedure {
        id id PK
        id conversation_id FK
        id response_id FK
        ref baseline_procedure_ref
    }
    procedure_step {
        id id PK
        id conversation_id FK
        id procedure_id FK
        integer position
    }
    checklist_item {
        id id PK
        id conversation_id FK
        id procedure_id FK
        boolean ai_added
    }
    contact_suggestion {
        id id PK
        id conversation_id FK
        id response_id FK
        text relevance_explanation
    }
```

Each generated response belongs to one assistant Message. Clarification messages do not have to contain a structured response. Guidance can contain recommendations, personalized procedures, or contact suggestions in the combinations appropriate to the outcome. A personalized procedure has ordered steps; the application validates that it is not committed as an empty procedure.

### Supporting information and evidence

```mermaid
erDiagram
    information_reference ||--o{ guidance_evidence : supports
    guidance_response |o--o{ guidance_evidence : response_target
    institution_recommendation |o--o{ guidance_evidence : recommendation_target
    personalized_procedure |o--o{ guidance_evidence : procedure_target
    checklist_item |o--o{ guidance_evidence : checklist_target
    contact_suggestion |o--o{ guidance_evidence : contact_target

    information_reference {
        id id PK
        id conversation_id FK
        ref external_content_ref
        text content_revision
        ref source_ref
        ref source_revision_ref
        text review_revision
        date publication_date
        date verification_date
        text review_outcome
    }
    guidance_evidence {
        id id PK
        id conversation_id FK
        id information_reference_id FK
        id target_response_id FK
        id target_recommendation_id FK
        id target_procedure_id FK
        id target_checklist_item_id FK
        id target_contact_suggestion_id FK
    }
    guidance_response {
        id id PK
        id conversation_id FK
    }
    institution_recommendation {
        id id PK
        id conversation_id FK
    }
    personalized_procedure {
        id id PK
        id conversation_id FK
    }
    checklist_item {
        id id PK
        id conversation_id FK
        boolean ai_added
    }
    contact_suggestion {
        id id PK
        id conversation_id FK
    }
```

The five target relationships are individually optional because each evidence row selects exactly one target. A row-level constraint enforces that exactly one target column is non-null; composite foreign keys enforce that the selected target and information reference belong to the same Conversation. Each AI-added ChecklistItem must have at least one evidence link with source provenance, checked before the complete answer transaction commits.

## Table definitions

### conversation

**Purpose:** Root of saved private history; enforces Account ownership and coordinates concurrent updates.

| Column | Meaning | Requirement |
|---|---|---|
| `id` | Conversation identity. | Primary key. |
| `owner_account_ref` | Account owning the saved conversation. | Required external reference; never replaced by a role-based permission. |
| `created_at` | Creation time. | Required. |
| `updated_at` | Last saved change time. | Required. |
| `version` | Version used to detect concurrent guidance-context changes. | Required non-negative integer. |

Ownership is checked for listing, reading, modifying, resuming, and deleting. Owner-filtered history lookup is an access boundary, not an optional frontend filter. No automatic conversation expiry is introduced.

### conversation_context

**Purpose:** Current circumstances and selected context needed to continue the conversation.

| Column | Meaning | Requirement |
|---|---|---|
| `conversation_id` | Owning conversation. | Shared primary key and foreign key to `conversation.id`. |
| `circumstances` | Accumulated situation context and relevant answers. | Required logical structured value; may initially contain only known circumstances. |
| `draft_message` | Unsubmitted text preserved when the chat closes. | Optional. |
| `selected_institution_ref` | Institution currently selected. | Optional external reference. |
| `selected_branch_ref` | Branch currently selected. | Optional external reference. |
| `selected_procedure_ref` | Reusable procedure currently selected. | Optional external reference. |
| `location_context` | Device-derived or manually entered target location used for guidance. | Optional logical structured value. |
| `filter_context` | Applicable relevance, distance, or opening filters. | Optional logical structured value. |

Exactly one Context exists per saved Conversation at commit. Selected references must be consistent with their owning domains; this table does not redefine institution/branch membership. Guidance-context changes participate in the Conversation version check. Updating guidance must not overwrite an independently saved draft; unsubmitted draft text is not an answer-generating circumstance.

### message

**Purpose:** Preserve submitted questions and generated answers in their historical order.

| Column | Meaning | Requirement |
|---|---|---|
| `id` | Message identity. | Primary key. |
| `conversation_id` | Owning conversation. | Required foreign key. |
| `sequence_number` | Order within that conversation. | Required positive integer; unique with `conversation_id`. |
| `author_kind` | Person or assistant. | Required; describes message authorship, not an Account role or privilege. |
| `text` | Submitted or generated message text. | Required. |
| `created_at` | Message creation time. | Required. |
| `request_key` | Submission/retry identity for the user turn and corresponding assistant answer. | Required; unique with `conversation_id` and `author_kind`. |

Each retry of one submitted turn reuses its request key; a deliberate new turn uses a new key. A key already used for different submitted text is rejected rather than changing history. This local uniqueness contract prevents duplicate persisted messages, not repeated external AI calls. Message text is not rewritten to reflect later content corrections; notices carry those changes.

### guidance_response

**Purpose:** Structured guidance attached to one generated assistant message.

| Column | Meaning | Requirement |
|---|---|---|
| `id` | Response identity. | Primary key. |
| `conversation_id` | Owning conversation. | Required foreign key. |
| `message_id` | Assistant message containing this response. | Required same-conversation foreign key; unique. |
| `generated_at` | Generation time. | Required; not a verification or publication date. |

The application validates assistant authorship. One message has at most one structured response; a question asking for clarification may have none.

### institution_recommendation

**Purpose:** Record a relevant institution or branch and the explanation for recommending it.

| Column | Meaning | Requirement |
|---|---|---|
| `id` | Recommendation identity. | Primary key. |
| `conversation_id` | Owning conversation. | Required. |
| `response_id` | Parent response. | Required same-conversation foreign key. |
| `position` | Order among the response's recommendations. | Required positive integer; unique within the parent response. |
| `institution_ref` | Recommended institution. | Required external reference. |
| `branch_ref` | Specific branch where applicable. | Optional external reference. |
| `relevance_explanation` | Why this institution/branch is relevant to the situation. | Required. |

The application validates branch membership against Institutions and Branches. Recommending an institution does not require that institution to own an Account.

### personalized_procedure

**Purpose:** Keep the procedure adapted to this person's circumstances separately from a reusable baseline.

| Column | Meaning | Requirement |
|---|---|---|
| `id` | Personalized-procedure identity. | Primary key. |
| `conversation_id` | Owning conversation. | Required. |
| `response_id` | Parent response. | Required same-conversation foreign key. |
| `position` | Procedure order within the response. | Required positive integer; unique within the parent response. |
| `title` | Procedure title. | Required. |
| `baseline_procedure_ref` | Reusable procedure used where available. | Optional external reference; internet-derived guidance need not have an existing baseline. |

The adaptation does not update the referenced baseline. Source/content revisions actually used are captured through information references and evidence links.

### procedure_step

**Purpose:** Store the adapted steps in their required order, including cross-institution guidance.

| Column | Meaning | Requirement |
|---|---|---|
| `id` | Step identity. | Primary key. |
| `conversation_id` | Owning conversation. | Required. |
| `procedure_id` | Parent personalized procedure. | Required same-conversation foreign key. |
| `position` | Order within the procedure. | Required positive integer; unique within the parent procedure. |
| `text` | Practical step. | Required. |
| `institution_ref` | Institution involved where applicable. | Optional external reference. |
| `branch_ref` | Branch involved where applicable. | Optional external reference. |

Steps form the ordered content of the conceptual PersonalizedProcedure, rather than introducing a new independently owned domain. Supporting evidence can be attached to the parent procedure; the rendered text must preserve the references and date labels applicable to its claims.

### checklist_item

**Purpose:** Store what is useful to bring for the personalized procedure.

| Column | Meaning | Requirement |
|---|---|---|
| `id` | Item identity. | Primary key. |
| `conversation_id` | Owning conversation. | Required. |
| `procedure_id` | Parent personalized procedure. | Required same-conversation foreign key. |
| `position` | Item order. | Required positive integer; unique within the parent procedure. |
| `description` | Document or other item to bring. | Required. |
| `ai_added` | Whether the model added this item to the baseline. | Required boolean. |

Every AI-added item needs at least one evidence link with source provenance. This minimum-child requirement is validated within the answer transaction; a normal row-level foreign key alone cannot enforce it. There are no completion-status or mandatory/recommended/conditional fields.

### contact_suggestion

**Purpose:** Record a last-resort specified, verified contact, or otherwise an unconfirmed possible contact with a traceable basis and relevance explanation under SG-R20.

| Column | Meaning | Requirement |
|---|---|---|
| `id` | Suggestion identity. | Primary key. |
| `conversation_id` | Owning conversation. | Required. |
| `response_id` | Parent response. | Required same-conversation foreign key. |
| `position` | Contact order. | Required positive integer; unique within the parent response. |
| `contact_details` | Contact information supplied by the owning domains. | Required. |
| `institution_ref` | Related institution where known. | Optional external reference. |
| `branch_ref` | Related branch where known. | Optional external reference. |
| `related_subject` | Closest relevant information or subject group used for matching. | Required. |
| `relevance_explanation` | Why this contact may help with the question. | Required. |

Contacts are stored as fallback suggestions only after available sources and procedures cannot provide a usable answer. Choose relevant specified, verified contacts when available; otherwise explain why traceable possible contacts could help and clearly identify them as unconfirmed. Do not invent contact details or guarantee resolution. If none has a traceable basis, store the limitation in the answer instead of a fabricated contact row. This is a private historical suggestion, not a new authoritative contact-directory record.

Each contact row requires at least one same-conversation `guidance_evidence` link to the supporting `information_reference`. Preserve the actual supplied source, reviewer/outcome, and date information there; the historical answer preserves the verified/unconfirmed presentation. Account/organizational identity alone is not contact evidence. T2 validates the fallback condition, verified-contact preference, evidence, and uncertainty wording before committing the complete response. No new table or diagram entity is required.

### information_reference

**Purpose:** Preserve the origin, dates, revision, and supplied review information of content used in historical guidance.

| Column | Meaning | Requirement |
|---|---|---|
| `id` | Captured information-reference identity. | Primary key. |
| `conversation_id` | Owning conversation. | Required foreign key. |
| `external_content_ref` | Stable reference to the information used. | Required external reference; concrete owner format remains pending. |
| `content_revision` | Content revision used by the answer. | Required owner-supplied marker; concrete contract remains pending. |
| `source_ref` | Source identity where one exists. | Optional external reference. |
| `source_revision_ref` | Exact captured material revision where supplied by Sources through Knowledge and Procedures. | Optional external reference to source_revision.id; requires source_ref and matching revision ownership. |
| `origin` | Supplied origin of the information. | Required; approval without a public URL must retain its supplied origin. |
| `source_url` | Public source URL where available. | Optional. |
| `publication_date` | Supplied publication date. | Optional; preserve supplied precision. |
| `verification_date` | Supplied actual verification date. | Optional; never generated from capture time. |
| `reviewer_account_ref` | Approving person where supplied. | Optional external reference. |
| `review_outcome` | Review outcome as supplied by Information Review, including absence of verification. | Required logical value; this domain does not assign an approval. |
| `review_revision` | Review-state marker used with the historical answer. | Required owner-supplied marker; concrete contract remains pending. |
| `captured_at` | Time this historical reference was captured. | Required; never displayed as a substitute verification/publication date. |

Historical references are snapshots, not mutable current-review records. Preserve the exact Source/SourceRevision pair supplied for new source-backed evidence and validate revision ownership against [Sources storage](../sources/database.md#source_revision). Existing snapshots without that reference and source-free approvals may leave source_revision_ref absent; never invent it from the current latest revision. The logical references do not require a cross-domain physical foreign key before integration design is agreed.

Current and historical display uses SG-R03 and SG-R04. Show the actual last verification date when known, including after expiry. Use the publication date if no actual verification date is known and show an unknown-date notice if neither is known. Show current verification separately using [freshness_policy](../knowledge-and-procedures/database.md#freshness_policy). Source and review lookup failures must not fabricate missing metadata or approval.

Apply [SRC-R15/SRC-R16](../sources/processes.md#src-03--process-and-supply-source-material) to answer and saved-history presentation. Public attribution for internal material contains only its name and "internal file" label; source_url is not populated with an internal URL in a public-facing snapshot, and protected file locations/precise citations/full provenance remain with Sources. Internal coordination references are not public attribution fields. Existing stored evidence or message text is retained, but restricted links/citations must be withheld from the returned public presentation rather than exposing raw snapshots or rewriting the stored originals. Unavailable classification/access checks do not authorize disclosure. This requirement also applies to structured evidence payloads and historical message rendering, not just visible citation buttons.

### guidance_evidence

**Purpose:** Associate one captured information reference with one specific guidance element.

| Column | Meaning | Requirement |
|---|---|---|
| `id` | Evidence-link identity. | Primary key. |
| `conversation_id` | Owning conversation. | Required foreign key. |
| `information_reference_id` | Captured information used. | Required same-conversation foreign key. |
| `target_response_id` | Response-level target. | Optional same-conversation foreign key. |
| `target_recommendation_id` | Recommendation target. | Optional same-conversation foreign key. |
| `target_procedure_id` | Personalized-procedure target. | Optional same-conversation foreign key. |
| `target_checklist_item_id` | Checklist-item target. | Optional same-conversation foreign key. |
| `target_contact_suggestion_id` | Contact-suggestion target. | Optional same-conversation foreign key. |

A row-level constraint requires exactly one non-null target. Each selected target/reference pair is unique, preventing duplicate evidence links. Physical conditional-uniqueness syntax depends on the chosen database; the logical constraint does not. Multiple information references can support one element and one reference can support several elements.

### guidance_change_notice

**Purpose:** Record that information supporting earlier guidance has been corrected or rejected without rewriting that history.

| Column | Meaning | Requirement |
|---|---|---|
| `id` | Notice identity. | Primary key. |
| `conversation_id` | Owning conversation. | Required foreign key. |
| `information_reference_id` | Historical information affected. | Required same-conversation foreign key. |
| `current_change_marker` | Current content/review marker identifying the detected change. | Required external logical marker; unique with conversation and historical information-reference IDs. |
| `change_description` | Correction or rejection and what changed. | Required; reflects supplied current information, not an invented review decision. |
| `detected_at` | Time this change was detected. | Required; not a verification/publication date. |

The unique change identity prevents repeat resumes from creating the same notice again. Each committed notice must link at least one affected historical message in the same Conversation. A failed current-state lookup is not itself evidence of correction, rejection, or unchanged content.

### change_notice_message

**Purpose:** Link each change notice to its affected historical messages.

| Column | Meaning | Requirement |
|---|---|---|
| `conversation_id` | Owning conversation. | Part of the composite primary key. |
| `notice_id` | Change notice. | Part of the primary key; same-conversation foreign key. |
| `message_id` | Affected historical message. | Part of the primary key; same-conversation foreign key. |

The primary key is `(conversation_id, notice_id, message_id)`. Both foreign keys include `conversation_id`. Messages must be affected by the notice's information reference, validated against the historical guidance/evidence graph before commit.

## Rule-to-enforcement mapping and transaction requirements

### Rule enforcement

| Process rules | Enforcement |
|---|---|
| SG-R01, SG-R12, SG-R18 | Situation Guidance checks missing circumstances and uses the retained Context; no database constraint can establish whether circumstances are sufficient. |
| SG-R02, SG-R05, SG-R09 | Apply the owning domains' current content/review contracts before presenting current guidance. Historical snapshots retain what was used; local storage does not approve content. |
| SG-R03, SG-R04 | Separate publication, verification, generation, capture, and detection fields; application labels the relevant information date and handles unknown dates. |
| SG-R06, SG-R07, SG-R20 | Only when sources/procedures cannot answer, select relevant specified, verified contacts; otherwise traceable possible contacts with explicit uncertainty and relevance explanations. Contact rows require evidence links; no traceable contact means an explained limitation. |
| SG-R08, SG-R22, SG-R23, SG-R27, SG-R28 | Owner-filtered application access and same-conversation foreign keys protect private history. Private data is excluded from extracted review requests; AI integration receives needed context under its agreed boundary. |
| SG-R10, SG-R11, SG-R13 | Application preserves the original situation, validates external selections, and uses ordered procedure/step rows. |
| SG-R14 | Baseline references are external; personalizing inserts owned guidance rather than writing the reusable baseline. |
| SG-R15 | Evidence foreign keys and the exactly-one-target constraint validate links; application validates at least one source-backed link for each AI-added ChecklistItem before commit. |
| SG-R16, SG-R17 | Checklist schema omits completion/classification statuses; Context retains the draft, which answer/context updates must not overwrite. |
| SG-R19 | The sequence requests internet search/scraping when a suitable baseline is absent. No local database flag substitutes for attempting retrieval. |
| SG-R21 | Feedback/review/vote records are outside this schema. |
| SG-R24, SG-R25 | Historical Messages and information snapshots stay unchanged; current lookups generate deduplicated notices for affected Messages. |
| SG-R26 | Owner-checked deletion removes the Conversation and all owned rows atomically; later completion must check existence and cannot recreate the root. |

### T1 — Start or accept a submitted turn

1. Resolve signed-in identity before accessing saved history. Guests use their active private session and do not insert these rows.
2. For a new saved Conversation, create the owner-bound root, Context, and first person Message in one transaction.
3. For an existing Conversation, check owner and existence within the operation. Before modifying Context, check the message request key. For a retry of an accepted turn, reuse that turn and any already committed answer without appending a copy or reapplying old Context.
4. For a new turn, append the person Message and update submitted guidance context atomically using the expected version. Allocate a unique sequence number and enforce the message request-key uniqueness contract, including concurrent submissions of the same key.
5. Increment the Conversation version for submitted guidance-context changes and retain the version used for the external generation work.

An external generation failure may leave an accepted person Message without an assistant answer. It must not leave a partial assistant answer, and a retry uses the same request key.

### T2 — Commit a complete answer

1. Obtain source/content, institution/contact, review, and AI results outside the database transaction. Validate current review outcomes, evidence, information dates, and any missing-baseline fallback under the process rules.
2. Start a short transaction. Check that the saved Conversation still exists and the caller still owns it. Deny access or reject the write if either check fails.
3. If the assistant answer for this request key already exists, return the existing result rather than insert duplicates. Check this after ownership/existence and before rejecting a version mismatch caused by the first successful completion of the same request.
4. Otherwise, require that the Conversation version matches the context used for generation. Serialize the version-checked update so concurrent commits cannot both overwrite the same context version. A mismatch is a retryable conflict; do not silently overwrite newer Context or recreate a deleted Conversation.
5. Insert the assistant Message, optional structured Response, recommendations/procedures/steps/checklist/contacts, captured information references, and evidence links together. Update the submitted guidance Context and Conversation version together, preserving any independently saved draft.
6. Before commit, validate required children: a saved Conversation has its Context and at least one Message; a personalized procedure has its ordered steps; every AI-added checklist item has source-backed evidence. Reject the whole answer transaction on failure.

This transaction is local to Situation Guidance. It does not lock or approve external source/review records. Atomic coordination with a review change occurring between external validation and presentation requires a confirmed cross-domain consistency contract; no guarantee of that coordination is claimed here.

### T3 — Resume and attach change notices

1. Resolve identity and read the selected saved Conversation through its owner filter. Deny access before returning private history to another Account.
2. Obtain current content revisions and review outcomes outside a storage transaction.
3. Where a correction or rejection is established, start a short transaction and recheck owner and Conversation existence. Insert the notice and all affected same-conversation Message links together. Reuse an existing notice with the same change identity.
4. Preserve historical Message text and information snapshots. New answers follow T1/T2 and use current information.

An unavailable external lookup is reported as a current-state limitation rather than proof that historical guidance is current or approved.

### T4 — Delete owned conversation data

1. Resolve identity and verify the Conversation owner in the deletion operation. Role privileges do not override this check.
2. Delete the root and all Context, Message, Response, generated guidance, information-snapshot, evidence, notice, and notice-link rows in one transaction. Use cascades or explicit ordered deletes consistent with the eventual database's constraint behavior.
3. Serialize deletion with answer/context writes through the Conversation root so either a completed answer is also deleted or a later completion finds no root and cannot commit. No late completion may insert a replacement root.
4. A deleted Conversation cannot be read or continued through saved history. Deletion does not affect external Accounts, institutions, reusable procedures, sources, or review records.

Backup cleanup, temporary guest-session retention, external-provider retention, and copies already delivered to clients are outside this local database transaction and require separate integration/operational treatment.

### Specification consistency review

The workflow step-7 walkthrough checked all 29 approved acceptance examples across the processes, class/sequence views, and logical storage. The mappings below record design coverage, not successful execution of application or database tests.

| Scenario | Model/sequence coverage | Storage/enforcement coverage |
|---|---|---|
| SG-01-A01 | SituationContext; SG-01 missing-circumstances branch. | Context records known circumstances; application asks before dependent guidance. |
| SG-01-A02 | SituationContext and GuidanceResponse; context-dependent guidance. | Context plus separate response/procedure content can represent the two study paths. |
| SG-01-A03 | InformationReference; guidance validation before display. | Separate publication/verification fields and SG-R03 display rule. |
| SG-01-A04 | InformationReference; unknown-date validation. | Nullable dates and application warning under SG-R04; capture time is not a substitute. |
| SG-01-A05 | Review outcome lookup and rejected-content exclusion. | T2 validates current outcomes; historical snapshots do not authorize current recommendations. |
| SG-01-A06 | ContactSuggestion and insufficient-information branch. | Contact details, related subject, and relevance explanation preserve the fallback. |
| SG-01-A07 | Ownerless guest Conversation and guest sequence branch. | Temporary session context stays outside account-owned history tables. |
| SG-01-A08 | Account ownership and owner checks. | Owner-filtered access and same-conversation parent/evidence references. |
| SG-02-A01 | SituationContext and selected branch; contextual follow-up. | Context retains circumstances and selected branch; external membership check. |
| SG-02-A02 | PersonalizedProcedure based on the current circumstances. | Separate personalized rows and ordered steps/checklist. |
| SG-02-A03 | Ordered personalized guidance across institutions. | Procedure order, step order, and step institution/branch references. |
| SG-02-A04 | ChecklistItem source association; baseline boundary. | AI-item evidence check before T2 commit; no writes to the external baseline. |
| SG-02-A05 | Conversation and retained draft context. | `draft_message` is retained and not overwritten by guidance-context updates. |
| SG-02-A06 | Direct-entry/missing-circumstances sequence branch. | Selected context does not invent circumstances; application requests missing inputs. |
| SG-02-A07 | InformationReference and current review validation. | SG-R02 through SG-R05 plus captured dates/provenance. |
| SG-02-A08 | Knowledge-to-Sources missing-baseline lookup. | Nullable baseline reference allows sourced personalized output; evidence is committed with it. |
| SG-02-A09 | Last-resort contact lookup after sources/procedures fail to answer. | Required related subject, evidence, and explanation; no guaranteed-resolution field. |
| SG-02-A10 | SG-02 verified-contact branch. | T2 validates relevant specified, verified contacts are used when available; captured information references retain review/source metadata. |
| SG-02-A11 | SG-02 possible-contact branch when no relevant verified contacts exist. | Evidence-linked possible contacts, relevance explanations, and explicit unconfirmed wording in the stored answer. |
| SG-02-A12 | SG-02 usable-answer branch. | T2 gives sourced guidance without invoking the last-resort contact fallback. |
| SG-02-A13 | SG-02 no-traceable-contact branch. | Store the explained limitation without inventing a contact row or evidence. |
| SG-02-A14 | InformationReference and SourceAttribution boundary. | Public current/history output applies SRC-R15/SRC-R16 while stored messages/evidence remain intact. |
| SG-02-A15 | Exact source/revision reference. | Optional source_revision_ref requires matching source_ref; no substitution of the latest revision or cross-source pair. |
| SG-03-A01 | Restored historical messages and SituationContext. | Owner-filtered saved records and ordered Messages. |
| SG-03-A02 | Wrong-owner branch before private history is returned. | Identity-backed owner check; role privileges do not override it. |
| SG-03-A03 | Current content lookup and GuidanceChangeNotice. | Append notice/message links under T3 without changing historical snapshots. |
| SG-03-A04 | Current rejection lookup and historical notice. | Preserve historical text; T2 excludes rejected information from new guidance. |
| SG-03-A05 | Owner deletion and late-response protection. | T4 atomically removes owned records; T2 requires an existing root. |
| SG-03-A06 | Saved-until-deleted lifecycle. | No automatic-expiry column or policy for account-owned conversations. |

The transaction walkthrough also checked duplicate-request handling, a context change during generation, answer-write failure, deletion during an external call, repeated resumes of the same changed information, and cross-conversation evidence/notice links. Request uniqueness, owner/version/existence checks, atomic child writes, notice uniqueness, and composite foreign keys cover these cases logically. Their physical database enforcement remains unverified until implementation.

## Open policies and limitations

| Dependency | Contract needed | Current status |
|---|---|---|
| [IA-01](../identity-and-access/processes.md#ia-01--sign-in-and-identify-the-current-account) | Stable authenticated [Account](../identity-and-access/database.md#account) identity for owner-filtered operations. | Situation Guidance checks ownership for every role. |
| [Institutions and Branches — IB-05](../institutions-and-branches/processes.md#ib-05--obtain-institution-and-branch-records) | Stable institution/branch references, actual parent membership, and organizational location. | Approved [institution](../institutions-and-branches/database.md#institution) and [branch](../institutions-and-branches/database.md#branch) definitions; physical reference representation and integration remain open. |
| [KP-03](../knowledge-and-procedures/model.md#kp-03--supply-applicable-knowledge) and [KP-04](../knowledge-and-procedures/model.md#kp-04--maintain-revisions-and-freshness) | Reusable-content/baseline references, content revisions, source-selection/freshness behavior, sourced contact content with supporting references, and related-subject matching. | Reuse [knowledge_item](../knowledge-and-procedures/database.md#knowledge_item) and [knowledge_revision](../knowledge-and-procedures/database.md#knowledge_revision) for supplied reusable content and baseline references. SG-R20 defines the last-resort trigger and verified-contact preference; adding/finding a contact does not approve it. |
| [Sources — SRC-02/SRC-03](../sources/processes.md#src-03--process-and-supply-source-material) | Retrieved material, exact source/revision identity, source dates, and restricted/public attribution. | Approved [source](../sources/database.md#source) and [source_revision](../sources/database.md#source_revision) definitions, plus [processing_result](../sources/database.md#processing_result); delivery is through Knowledge and Procedures. Physical integration remains open. |
| [IR-02](../information-review/processes.md#ir-02--review-a-reusable-claim-or-procedure) | Authoritative outcome, reviewer, and actual verification date. | Reuse the [review decision](../information-review/database.md#review_decision) identity via Knowledge and Procedures, which supplies current freshness and change markers. Guidance retains its own snapshots and notices. Physical consistency during concurrent changes remains an integration contract. |
| [FR-02](../feedback-and-reputation/processes.md#fr-02--vote-on-a-review-or-report-content) | Manual reports carry the affected content reference and reason. | Feedback owns reports. Private conversation data stays within Situation Guidance. |

No external owner schema or provider choice is established by these requirements. Physical SQL types, migrations, transaction/isolation syntax, indexes, temporary session implementation, backup cleanup, and provider retention need implementation design after the relevant choices and contracts are agreed. No executable SQL, database concurrency test, or deployed storage is provided by this document.

**Cross-domain review:** Workflow step 8 links IB-05 and its organization definitions, plus SRC-02/SRC-03, Source/SourceRevision/SourceAttribution, and source/revision/processing storage. Sourced contacts remain with Knowledge and Procedures, review outcomes with Information Review, and retrieval/provenance with Sources. Exact source_revision_ref records evidence without duplicating it here. Ordinary guidance must exclude unadmitted uploaded-file revisions under SRC-R06; public projection of admitted internal evidence applies to current answers/history. Knowledge and Procedures supplies reusable revisions and freshness/change metadata under [KP-03](../knowledge-and-procedures/model.md#kp-03--supply-applicable-knowledge) and [KP-04](../knowledge-and-procedures/model.md#kp-04--maintain-revisions-and-freshness). The account, review, and feedback contracts above are approved. Physical owner integrations remain pending.
