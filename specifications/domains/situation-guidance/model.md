# Situation Guidance — Model

**Status:** Done for the approved MVP specification. Two class views and three sequences cover SG-01 through SG-03. The model links to the approved owner contracts. Runtime integration remains pending.

**Verification:** All five diagrams were rendered and visually reviewed, including the updated SG-02 contact branches. The model and logical database design cover all 29 process acceptance examples. Cross-domain references point to the approved owner specifications.

[Domain map](../../domain-analysis.md) · [Processes](./processes.md) · [Database](./database.md)

## Responsibilities

Situation Guidance owns the private conversation, its context, personalized guidance, and notices about changed historical guidance. It uses information and identities supplied by other domains without taking ownership of their underlying definitions.

| Concept | Responsibility | Process coverage |
|---|---|---|
| Conversation | Holds private history and current context; supports continuation and owner deletion. | SG-01, SG-02, SG-03 |
| Message | Preserves a submitted question or generated answer in conversation order. | SG-01, SG-02, SG-03 |
| SituationContext | Holds the person's circumstances and selected institution, branch, and procedure references. | SG-01, SG-02, SG-03 |
| GuidanceChangeNotice | Flags earlier guidance that has been corrected or rejected without rewriting historical messages. | SG-03 |
| GuidanceResponse | Represents guidance produced for the current situation. | SG-01, SG-02, SG-03 |
| InstitutionRecommendation | Identifies a relevant institution or branch and explains its relevance. | SG-01, SG-02 |
| PersonalizedProcedure | Contains ordered steps adapted to the person's circumstances. | SG-01, SG-02 |
| ChecklistItem | Describes something to bring; AI-added items carry source references. | SG-02 |
| ContactSuggestion | Identifies a last-resort verified contact or, when none is available, an unconfirmed possible contact with supporting references and a relevance explanation. | SG-01, SG-02 |
| InformationReference | Connects guidance to the information used, preserving origin, relevant dates, and supplied review information. | SG-01, SG-02, SG-03 |

## Class diagrams

### Conversations, context, and privacy

```mermaid
classDiagram
    direction TB
    class Account {
        <<external>>
    }
    class Conversation
    class Message
    class SituationContext
    class GuidanceChangeNotice
    class GuidanceResponse

    Account "0..1" -- "0..*" Conversation : owns
    Conversation "1" *-- "1..*" Message : ordered history
    Conversation "1" *-- "1" SituationContext : current context
    Conversation "1" *-- "0..*" GuidanceChangeNotice : change notices
    GuidanceChangeNotice "0..*" --> "1..*" Message : flags historical guidance
    Message "1" *-- "0..1" GuidanceResponse : generated guidance

    note for Account "Owned by Identity and Access"
    note for Conversation "Saved history requires an Account owner"
    note for Message "Historical text is preserved"
```

- An Account can own zero or many conversations.
- A Conversation has zero or one Account owner. Guest conversations have none; saved conversations require exactly one.
- Each Conversation contains one or many Messages and exactly one SituationContext.
- Each Message belongs to one Conversation. A generated answer can contain one GuidanceResponse; other messages do not have to contain one.
- A Conversation can have zero or many GuidanceChangeNotices. Each notice identifies affected historical guidance within that Conversation.
- Institution, branch, and reusable procedure selections in SituationContext are references to concepts owned by other domains.

### Guidance, procedures, and supporting information

```mermaid
classDiagram
    direction TB
    class GuidanceResponse
    class InstitutionRecommendation
    class PersonalizedProcedure
    class ChecklistItem
    class ContactSuggestion
    class InformationReference

    GuidanceResponse "1" *-- "0..*" InstitutionRecommendation : recommendations
    GuidanceResponse "1" *-- "0..*" PersonalizedProcedure : adapted procedures
    GuidanceResponse "1" *-- "0..*" ContactSuggestion : possible contacts
    PersonalizedProcedure "1" *-- "0..*" ChecklistItem : what to bring

    GuidanceResponse "0..*" --> "0..*" InformationReference : supporting information
    InstitutionRecommendation "0..*" --> "0..*" InformationReference : supporting information
    PersonalizedProcedure "0..*" --> "0..*" InformationReference : supporting information
    ChecklistItem "0..*" --> "0..*" InformationReference : supporting information
    ContactSuggestion "0..*" --> "0..*" InformationReference : supporting information

    note for PersonalizedProcedure "Ordered steps; reusable baseline unchanged"
    note for ChecklistItem "Every AI-added item needs a source"
    note for ContactSuggestion "Explain why this contact may help"
    note for InformationReference "Origin, dates, and supplied review information"
```

- A GuidanceResponse belongs to exactly one generated Message in the conversation view.
- ContactSuggestion follows SG-R20: only after sources/procedures fail to provide a usable answer, use relevant specified, verified contacts first; otherwise explain traceable, unconfirmed possible contacts. Contact details are never invented. Supporting information preserves the basis and supplied review outcome for each contact.
- A response can contain zero or many recommendations, personalized procedures, and contact suggestions. A clarification question need not contain any of these.
- A PersonalizedProcedure belongs to one response, contains ordered steps, and can have zero or many ChecklistItems.
- Guidance elements reference supporting information. The general optional relationship does not relax the rule that every AI-added ChecklistItem requires at least one source reference.
- Recommendations refer to externally owned institutions or branches. A PersonalizedProcedure can refer to an externally owned baseline, where one exists.
- InformationReference represents the link from guidance to the information used; it does not own or approve source material, reusable content, or review decisions.
- GuidanceChangeNotice uses the earlier guidance and its information references to identify content that has since been corrected or rejected.

## Sequence diagrams

Current guidance and history use the actual last verification date while showing current freshness separately under SG-R03 and SG-R04. [KP-04](../knowledge-and-procedures/model.md#kp-04--maintain-revisions-and-freshness) supplies freshness and change markers. Situation Guidance owns the historical display and notices.

These are domain interactions, not HTTP endpoint definitions or a deployment design. Knowledge and Procedures owns the source-selection policy; Sources owns retrieval. Review outcomes are read from their owning domain and are never approved by Situation Guidance.

### SG-01 — Get guidance for a life situation

```mermaid
sequenceDiagram
    autonumber
    actor Person as USER or Guest
    participant SG as Situation Guidance
    participant IA as Identity and Access
    participant History as Conversation storage
    participant KP as Knowledge and Procedures
    participant IB as Institutions and Branches
    participant IR as Information Review
    participant AI as AI provider

    Person->>SG: Submit situation and request key
    alt Signed-in Account
        SG->>IA: Resolve account identity
        IA-->>SG: Account reference
        SG->>History: Owner-check and save initial message/context
        History-->>SG: Conversation and context version
    else Guest
        SG->>SG: Use private temporary session context
    end
    alt Relevant circumstances are missing
        SG-->>Person: Ask for the missing circumstances
        Note over Person,SG: Follow-up answers continue the same situation
    else Enough context for guidance
        SG->>KP: Obtain relevant information under source policy
        KP-->>SG: Information, source dates, and content references
        SG->>IB: Obtain related institution and branch details
        IB-->>SG: Institution, branch, and contact information
        SG->>IR: Read current outcomes for referenced information
        IR-->>SG: Review outcomes, dates, and change markers
        SG->>SG: Exclude rejected information
        alt Usable information is available
            SG->>AI: Request guidance with needed private context
            AI-->>SG: Draft answer and supporting references
            SG->>SG: Validate guidance, dates, evidence, and uncertainty
        else Sufficiently reliable guidance is unavailable
            SG->>SG: Explain limitation and available contact relevance
        end
        opt Signed-in Account
            SG->>History: Commit answer and guidance at expected version
            alt Write permitted
                History-->>SG: Complete answer committed
            else Write rejected
                History-->>SG: Reject write without partial guidance
            end
        end
        SG-->>Person: Guidance, explained limitation, or explicit write failure
    end
```

Clarification questions for signed-in conversations are saved as messages under the same atomic answer-commit contract; guests keep them in active session context. SG-R01 through SG-R09 govern the guidance and privacy behavior. External calls occur outside storage transactions.

### SG-02 — Explore and adapt guidance in context

```mermaid
sequenceDiagram
    autonumber
    actor Person as USER or Guest
    participant SG as Situation Guidance
    participant IB as Institutions and Branches
    participant KP as Knowledge and Procedures
    participant Sources
    participant IR as Information Review
    participant AI as AI provider
    participant History as Conversation storage

    Person->>SG: Open institution, branch, or procedure
    SG->>IB: Obtain selected institution or branch details
    IB-->>SG: Branch-specific information and references
    SG->>SG: Preserve situation and add selected context
    alt Personal guidance needs more circumstances
        SG-->>Person: Show available details and ask for missing context
    else Relevant circumstances are available
        SG->>KP: Request applicable baseline and supporting information
        alt Suitable baseline exists
            KP-->>SG: Baseline steps, checklist, and references
        else No suitable baseline
            KP->>Sources: Request internet search and scraping
            Sources-->>KP: Retrieved material or no relevant answer
            KP-->>SG: Relevant sourced information or unresolved question
        end
        alt Information can support an answer
            SG->>IR: Read current outcomes for referenced information
            IR-->>SG: Review outcomes and relevant dates
            SG->>AI: Adapt guidance using eligible information and context
            AI-->>SG: Steps, checklist, and supporting references
            SG->>SG: Exclude rejected claims and validate AI-item sources
            Note over SG,KP: Personalization does not update the reusable baseline
        else Sources and procedures still cannot provide a usable answer
            SG->>KP: Obtain relevant specified contacts and supporting references
            KP-->>SG: Available contacts, provenance, and related subject
            SG->>IR: Obtain current contact review outcomes
            IR-->>SG: Verified, unconfirmed, or rejected outcomes
            alt Relevant specified, verified contacts available
                SG->>SG: Use those contacts as last resort with source and review information
            else No relevant verified contacts
                SG->>KP: Find traceable possible contacts for the related question
                KP-->>SG: Possible contacts and references, or none found
                SG->>IR: Obtain available outcomes for candidate contact information
                IR-->>SG: Available outcomes or unknown, exclude rejected contacts
                alt Traceable eligible possible contacts found
                    SG->>SG: Explain relevance and clearly identify suggestions as unconfirmed
                else No traceable eligible contact
                    SG->>SG: Explain limitation without inventing contact details
                end
            end
        end
        opt Signed-in Account
            SG->>History: Owner/version-check and atomically save answer/context
            History-->>SG: Commit or reject without partial guidance
        end
        SG-->>Person: Guidance, last-resort contacts, or explained limitation
    end
    Note over Person,SG: Closing the chat preserves conversation and draft
```

If retrieved information is unusable after applying current review outcomes, the last-resort path applies under SG-R07 and SG-R20. Use relevant specified, verified contacts when available; otherwise explain traceable possible contacts and identify them as unconfirmed. Unknown review status does not become approval; rejected contact information is excluded. Contact content is obtained through Knowledge and Procedures, with Sources owning retrieval and Information Review owning review outcomes. Institution/branch identities and membership follow IB-05. No suggestion guarantees resolution. Guest state is not inserted into account-owned saved-history tables. Existing saved context must be loaded through an owner-filtered operation before it is used; direct entry to public details does not grant access to any saved conversation. A rejected owner/version/existence check returns an explicit write failure rather than presenting an uncommitted stale answer as a successful saved result.

### SG-03 — Resume a saved conversation

```mermaid
sequenceDiagram
    autonumber
    actor Owner as Signed-in person
    participant SG as Situation Guidance
    participant IA as Identity and Access
    participant History as Conversation storage
    participant KP as Knowledge and Procedures
    participant IR as Information Review

    Owner->>SG: Open saved history
    SG->>IA: Resolve account identity
    IA-->>SG: Account reference
    SG->>History: List conversations for this owner only
    History-->>SG: Owner's saved conversations
    Owner->>SG: Select conversation
    SG->>History: Read by conversation and owner reference
    alt Wrong owner or conversation deleted
        History-->>SG: No accessible conversation
        SG-->>Owner: Access denied or conversation unavailable
    else Owner matches
        History-->>SG: Historical messages, context, and information references
        SG->>KP: Obtain current information revisions
        KP-->>SG: Current information and change markers
        SG->>IR: Obtain current review outcomes
        IR-->>SG: Review outcomes and change markers
        alt Earlier guidance was corrected or rejected
            SG->>History: Owner-check and add deduplicated change notices
            History-->>SG: Notice commit or unavailable conversation
        else No detected correction or rejection
            SG->>SG: Preserve the historical messages
        end
        SG-->>Owner: History, retained context, and applicable notices
        alt Continue conversation
            Owner->>SG: Submit follow-up question
            Note over Owner,SG: Continue through SG-01 or SG-02 using current information
        else Delete conversation
            Owner->>SG: Delete this conversation
            SG->>History: Owner-check and delete all owned records atomically
            History-->>SG: Deletion committed
            SG-->>Owner: Conversation removed from saved history
            Note over SG,History: A late generated response cannot recreate the deleted conversation
        end
    end
```

Current information and review lookups do not rewrite historical messages or captured evidence. An unavailable external lookup is not proof that earlier guidance is unchanged or approved; the current-state limitation must remain explicit. Ownership and existence are checked again before notices or continuation are committed, under the storage transaction contract.

## Coverage and boundaries

### Ownership and lifecycle

- A guest can obtain guidance without an Account owner. This does not provide account-linked saved history.
- Saved conversations are accessible only to their Account owner and remain available until that owner deletes them, under SG-R22 and SG-R23.
- Owner deletion makes the conversation's history and context unavailable for opening or continuation under SG-R26. Composition describes domain ownership; database cleanup, backups, and provider retention require the storage and integration design.
- Historical messages remain intact when information changes. New answers use current information and change notices flag corrected or rejected historical guidance under SG-R24 and SG-R25.
- Generating or adapting guidance does not approve information or change reusable baselines, under SG-R05 and SG-R14.
- Information dates, unknown-date warnings, rejected-content exclusion, and privacy follow the process rules rather than defining new policies here.

### External concepts

| Owning domain | Concepts referenced here |
|---|---|
| [IA-01](../identity-and-access/processes.md#ia-01--sign-in-and-identify-the-current-account) | Account identity; sign-in and role definitions remain external. |
| [Institutions and Branches](../institutions-and-branches/model.md#class-diagram) | Approved Institution and Branch concepts, locations, parent membership, and assignment scope obtained through [IB-05](../institutions-and-branches/processes.md#ib-05--obtain-institution-and-branch-records). |
| [KP-03](../knowledge-and-procedures/model.md#kp-03--supply-applicable-knowledge) and [KP-04](../knowledge-and-procedures/model.md#kp-04--maintain-revisions-and-freshness) | Reusable information, baseline procedures and checklists, sourced contact content and references, source-selection and freshness policies. |
| [Sources](../sources/model.md#class-diagrams) | Source, SourceRevision, and derived SourceAttribution from SRC-03; retained originals, source dates, and restricted/public evidence delivery. |
| [IR-02](../information-review/processes.md#ir-02--review-a-reusable-claim-or-procedure) | Authoritative outcomes for exact revisions, with reviewer and actual decision date. Review reads in the sequences represent this dependency. Knowledge and Procedures supplies the current verification status and content change markers. |
| [FR-01](../feedback-and-reputation/processes.md#fr-01--rate-a-target-and-optionally-review-a-procedure) and [FR-02](../feedback-and-reputation/processes.md#fr-02--vote-on-a-review-or-report-content) | Reviews, ratings, votes, and reports; these are outside the class views. |

Institutions and Branches and Sources have approved models and logical storage. The other four domains' detailed models are not yet specified. InformationReference preserves the exact supplied Source/SourceRevision references without owning those records. Public source attribution uses Sources' permitted representation; internal evidence is presented as the source name marked "internal file", with its file, precise citation, and URL withheld in both new answers and saved-history presentation. Stored messages/evidence are not rewritten to achieve that presentation. This diagram does not select external identifier formats or complete the integration contracts. A conceptual class does not imply a database table, service deployment, or specific persistence technology.

The [database design](./database.md) implements the approved ownership and storage requirements logically, without selecting a database product. Workflow steps 4–6 were approved together. Physical migrations, provider integration, and the owning domains' internal contracts are not implemented by these documents.
