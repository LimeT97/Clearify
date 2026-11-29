# Situation Guidance — Processes

**Status:** Done for the approved MVP specification. SG-01 through SG-03, the diagrams, logical storage, and cross-domain references are approved and checked. Runtime integration remains pending.

[Domain map](../../domain-analysis.md) · [MVP decisions](../../decisions.md) · [Model](./model.md) · [Database](./database.md)

## Scope and ownership

Situation Guidance understands a person's circumstances through conversation, recommends institutions and branches, adapts reusable guidance into relevant steps and checklists, and preserves private conversation context and history.

| Dependency | Responsibility outside this domain |
|---|---|
| [KP-03](../knowledge-and-procedures/model.md#kp-03--supply-applicable-knowledge) and [KP-04](../knowledge-and-procedures/model.md#kp-04--maintain-revisions-and-freshness) | Reusable content, baseline procedures and checklists, sourced contact content and references, source-selection and freshness policies. |
| [IR-02](../information-review/processes.md#ir-02--review-a-reusable-claim-or-procedure) | Authoritative exact-revision outcomes reach guidance through Knowledge and Procedures, which evaluates current verification. |
| [Institutions and Branches — IB-05](../institutions-and-branches/processes.md#ib-05--obtain-institution-and-branch-records) | Institution and branch identities, parent membership, organizational locations, and authorized assignment-scope results. Sourced contacts belong to Knowledge and Procedures. |
| [Sources — SRC-02/SRC-03](../sources/processes.md#src-03--process-and-supply-source-material) | Retrieval, retained source revisions, processing, source dates, and public/restricted source attribution. Content is requested through Knowledge and Procedures. |
| [IA-01](../identity-and-access/processes.md#ia-01--sign-in-and-identify-the-current-account) | Account identity, sign-in, roles, and access rules. |
| [FR-01](../feedback-and-reputation/processes.md#fr-01--rate-a-target-and-optionally-review-a-procedure) and [FR-02](../feedback-and-reputation/processes.md#fr-02--vote-on-a-review-or-report-content) | Reviews, ratings, votes, reports, and reputation. |

Institutions and Branches and Sources have approved processes, class/sequence models, and logical storage. The other four dependency domains have no detailed specifications yet. Physical identity, content, retrieval, and review integration contracts remain open with their owners.

## MVP processes

| ID | Process | Actor | Observable outcome | Status |
|---|---|---|---|---|
| SG-01 | Get guidance for a life situation | USER or Guest | Relevant institution or branch recommendations and practical next steps, or an explained limitation and suitable contact. | Approved below. |
| SG-02 | Explore and adapt guidance in context | USER or Guest | Understand the selected procedure and what to bring while retaining the original situation and selected branch/procedure context. | Approved below. |
| SG-03 | Resume a saved conversation | USER | Continue the account owner's saved conversation with its retained context. | Approved below. |

Guest access to guidance and details is approved. Saving conversations for later requires an Account.

## SG-01 — Get guidance for a life situation

**Status:** Approved specification. Not implemented or verified at runtime.

| Field | Contract |
|---|---|
| ID and name | SG-01 — Get guidance for a life situation |
| MVP feature and outcome | Situation-specific chat and recommendations. The person receives relevant institutions or branches and practical next steps based on their circumstances. |
| Actors and responsibilities | USER or Guest describes the situation and answers clarification questions. The system gathers the relevant context and prepares guidance using information supplied by the other domains. |
| Trigger and preconditions | The person submits a description of their situation. Signing in is optional. Saving the conversation for a later visit requires an Account. |
| Main flow | Follow the main flow below. |
| Rules and exceptions | Apply SG-R01 through SG-R09 below. |
| Acceptance examples | Use SG-01-A01 through SG-01-A08 below. |

### Main flow

1. Receive the situation description.
2. Ask for missing circumstances that affect the answer.
3. Obtain relevant information and institution or branch details.
4. Prepare recommendations suited to the answers and applicable location or filters.
5. Present practical guidance with sources and clearly identified dates.
6. Allow the person to continue asking questions or open a recommendation.

### Rules and responsibility

| ID | Rule or exception | Responsibility |
|---|---|---|
| SG-R01 | Ask for circumstances needed to distinguish relevant paths; do not assume the person's answers. | Situation Guidance. |
| SG-R02 | Information awaiting verification may appear under its owning contracts; this does not permit use of staged/unadmitted uploaded files. Files must complete immediate GrillMe admission under SRC-R06 before their information is used for ordinary guidance. Explicitly rejected information is excluded. | Situation Guidance applies Sources admission eligibility and Information Review outcomes; existing linked/internet retrieval rules are not replaced by the file-only gate. |
| SG-R03 | Show the actual last verification date when known. If verification has expired, keep that date visible and label the information not currently verified. Use the publication date when there is no known verification date. Clearly label the date type in current guidance and history. | Situation Guidance displays supplied dates and the current verification status evaluated by Knowledge and Procedures under its [freshness policy](../knowledge-and-procedures/database.md#freshness_policy). |
| SG-R04 | If neither date is known, show an unknown-date notice. If the information is not currently verified, show that status separately. | Situation Guidance. |
| SG-R05 | Preserve source/review meaning and exact supplied source/revision references; generating an answer does not approve its contents. Apply Sources' public/restricted attribution boundary: information from an internal source may appear, but public source attribution shows its name marked "internal file" without the file, precise citation, or URL. Apply the restriction to current answers and history presentation while preserving stored evidence/messages. | Situation Guidance consumes owning-domain metadata; Sources owns source/revision identity and source-access restrictions. |
| SG-R06 | Explain uncertain opening hours and offer a suitable alternative where available without claiming uncertain opening status as fact. If sources and procedures cannot resolve the question, apply the last-resort contact rule SG-R20. | Situation Guidance uses information and uncertainty supplied by the owning domains. |
| SG-R07 | When sufficiently reliable guidance is unavailable after using available sources and procedures, explain the limitation and apply the last-resort contact rule SG-R20. | Situation Guidance; source-selection and freshness policies belong to Knowledge and Procedures. |
| SG-R08 | Account-linked conversations remain private and are saved until their owner deletes them. Guest access does not provide account-linked history. USER, REPRESENTATIVE, and ADMIN roles do not grant access to another account's conversations. Any extracted review request must exclude private conversation data. The AI provider may receive the context needed to answer. | Situation Guidance enforces conversation ownership using account identity supplied by Identity and Access. |
| SG-R09 | Source-selection and freshness policies remain owned by Knowledge and Procedures; review decisions remain owned by Information Review. | The named domains own their policies and decisions; Situation Guidance applies their contracts. |

### Participating concepts

- USER or Guest: the person requesting guidance; Account identifies the owner when signed in.
- Conversation and situation context: the description, clarification questions, and answers used for guidance.
- Recommendation: relevant institutions or branches and practical next steps for the situation.
- Institution and branch: referenced records owned by Institutions and Branches.
- Reusable information and procedures: content supplied by Knowledge and Procedures.
- Source and review information: origin, relevant dates, and review outcomes supplied by the owning domains.

These name participants in the process, not an approved class model or database design.

### Open policies and contracts

- Concrete contracts for obtaining institution records, reusable information, source dates, and review outcomes remain to be specified with their owning domains.
- Source-selection and freshness thresholds remain with Knowledge and Procedures; this process introduces no threshold.
- Final user-facing wording for unknown dates and verification warnings is not specified beyond SG-R03 and SG-R04.
- Final result-card fields and chat placement belong in the relevant frontend design work.

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| SG-01-A01 | A person says they finished a bachelor's degree without stating whether they will continue studying. | The system asks before producing guidance that depends on that distinction. |
| SG-01-A02 | The person's answers distinguish continuing studies from not continuing. | Each path produces appropriate guidance based on the available information. |
| SG-01-A03 | Guidance displays currently verified information, information with expired verification, and information with only a known publication date. | Show the actual last verification date for the first two, with expired information labeled not currently verified. Show the labeled publication date for the third. Apply the same rules in history without rewriting stored messages. |
| SG-01-A04 | Unverified information has neither a verification date nor a publication date. | Show the unknown-date notice and indicate that the information is not currently verified. |
| SG-01-A05 | A claim has been explicitly rejected. | It does not appear in recommendations. |
| SG-01-A06 | Sufficiently reliable guidance is unavailable. | The system explains the limitation and offers an available verifiable contact. |
| SG-01-A07 | A guest requests guidance without signing in. | The guest can obtain guidance. |
| SG-01-A08 | Another account attempts to access the conversation, including through REPRESENTATIVE or ADMIN privileges. | Access to the private conversation is denied. |

## SG-02 — Explore and adapt guidance in context

**Status:** Approved specification. Not implemented or verified at runtime.

| Field | Contract |
|---|---|
| ID and name | SG-02 — Explore and adapt guidance in context |
| MVP feature and outcome | Institution and procedure details, contextual follow-up questions, practical steps, and personalized checklists. The person understands the selected guidance and what to bring. |
| Actors and responsibilities | USER or Guest selects an institution, branch, or procedure and asks follow-up questions. The system presents relevant information and adapts guidance to the person's circumstances. |
| Trigger and preconditions | The person opens an institution, branch, or procedure. An existing conversation supplies context where available; personal guidance requires the relevant circumstances. |
| Main flow | Follow the main flow and missing-baseline fallback below. |
| Rules and exceptions | Apply SG-R10 through SG-R21 below and the relevant SG-01 rules for information dates, review status, uncertainty, and privacy. |
| Acceptance examples | Use SG-02-A01 through SG-02-A15 below. |

### Main flow

1. Identify the selected institution, branch, or procedure.
2. Present its available information and procedures.
3. Include the selection in the conversation context while preserving the original situation.
4. Ask for missing circumstances needed for personal guidance.
5. Present applicable steps and a checklist derived from the reusable baseline. If no suitable baseline exists, follow the fallback below.
6. Answer follow-up questions using the situation and selected context.

### Missing-baseline fallback

1. If no suitable baseline exists, request internet search and scraping through the Sources and Knowledge and Procedures domains.
2. If relevant information is found, prepare guidance and a checklist with sources, dates, and review information under SG-R02 through SG-R05.
3. Only if available sources and procedures still cannot provide a usable answer, request relevant contact information through Knowledge and Procedures as a last resort.
4. If relevant specified, verified contacts exist, use those. Preserve their source and review information; merely finding or adding a contact does not approve it.
5. Otherwise, suggest possible contacts with a traceable basis in the closest relevant information or subject group. Explain why each could help and clearly identify the suggestions as unconfirmed.
6. Do not invent contact details or guarantee resolution. If no traceable contact can be found, explain the limitation instead of fabricating a suggestion.

### Rules and responsibility

| ID | Rule or exception | Responsibility |
|---|---|---|
| SG-R10 | Distinguish the institution from the selected branch; use branch-specific information where applicable. | Situation Guidance uses records supplied by Institutions and Branches and information supplied by Knowledge and Procedures. |
| SG-R11 | Opening a detail preserves the original problem and conversation. | Situation Guidance. |
| SG-R12 | Follow-up answers consider both the original situation and the selected institution, branch, or procedure. | Situation Guidance. |
| SG-R13 | Personalized guidance may involve several institutions in the necessary order. | Situation Guidance adapts reusable guidance supplied by Knowledge and Procedures. |
| SG-R14 | Adapt the baseline procedure and checklist without silently changing their reusable versions. | Situation Guidance owns the personalized output; Knowledge and Procedures owns the reusable baseline. |
| SG-R15 | AI-added checklist items must have sources. | Situation Guidance preserves source references supplied by the owning domains. |
| SG-R16 | The checklist describes what to bring. It has no mandatory/recommended/conditional classifications or completion statuses. | Situation Guidance. |
| SG-R17 | Closing the chat does not erase the conversation or draft message. | Situation Guidance. |
| SG-R18 | Opening a detail directly does not establish the person's circumstances; ask when those circumstances affect the answer. | Situation Guidance. |
| SG-R19 | If no suitable baseline exists, request internet search and scraping before giving up on the answer. Use relevant results to prepare sourced guidance and a checklist under the approved information-display rules. | Situation Guidance requests content through Knowledge and Procedures; Sources owns internet retrieval and processing. |
| SG-R20 | Contacts are a last resort only when available sources and procedures cannot provide a usable answer. Use relevant specified, verified contacts if available. Otherwise suggest possible contacts with a traceable basis, explain why each could be relevant, and clearly identify them as unconfirmed. Do not invent contact details or guarantee resolution; if no traceable contact exists, explain the limitation. Finding or adding a contact is not itself approval. | Situation Guidance selects and explains contacts; Knowledge and Procedures supplies contact content and supporting references, Sources owns retrieval, and Information Review owns verification outcomes. Institutions and Branches supplies organizational identities and membership. |
| SG-R21 | Reviews and voting remain owned by Feedback and Reputation. | Situation Guidance does not redefine or implement those domain rules. |

### Participating concepts

- USER or Guest: the person exploring the guidance.
- Conversation and situation context: original circumstances, follow-up questions, and answers.
- Selected institution, branch, and procedure: the context used for the current guidance.
- Baseline procedure and checklist: reusable content owned by Knowledge and Procedures.
- Personalized steps and checklist: guidance adapted to the person's situation without modifying the baseline.
- Source and review information: information dates, origin, and review outcomes used under SG-R02 through SG-R05.
- Suggested contact and related subject group: last-resort specified, verified contacts, or otherwise unconfirmed possible contacts with a traceable basis and relevance explanation.

These name participants in the process, not an approved class model or database design.

### Open policies and contracts

- Organizational identity and membership follow [IB-05](../institutions-and-branches/processes.md#ib-05--obtain-institution-and-branch-records). Contracts for source retrieval, reusable baselines, branch-specific content, and sourced contact information remain to be specified with their owning domains.
- Contact-matching implementation and final explanatory wording are not selected here; the required outcome is relevance to the question and an explanation of why the contact may help.
- Information dates, uncertainty, and privacy follow the approved SG-01 rules rather than introducing separate policies.

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| SG-02-A01 | A person opens an employment-office branch from their results. | Follow-up answers retain the original situation and use that branch's information. |
| SG-02-A02 | The person's answers distinguish continuing studies from not continuing. | The procedure and checklist reflect the applicable path. |
| SG-02-A03 | Guidance involves employment-office and health-insurance steps where applicable. | The guidance connects those steps in the required order. |
| SG-02-A04 | The model adds an item to the personalized checklist. | The item has a source and the reusable baseline remains unchanged. |
| SG-02-A05 | The person closes and reopens the chat. | The conversation and draft message are preserved. |
| SG-02-A06 | Someone opens a procedure without an existing conversation. | General information is available and missing circumstances are requested before personalized guidance. |
| SG-02-A07 | Guidance includes information with review outcomes, dates, or uncertainty. | Rejected information is excluded; dates and uncertainty follow the approved SG-01 rules. |
| SG-02-A08 | No suitable baseline exists and internet search and scraping find relevant information. | The system prepares sourced guidance and a checklist, displaying dates and review information under SG-R02 through SG-R05. |
| SG-02-A09 | No suitable baseline exists and internet search and scraping still find no answer. | The system suggests available contacts associated with the closest relevant information or subject group and explains why each may help, without guaranteeing resolution. |
| SG-02-A10 | No usable answer is found and relevant specified, verified contacts are available. | Those contacts are used as the last resort, preserving their source and review information; unconfirmed alternatives do not replace them. |
| SG-02-A11 | No usable answer or relevant verified contact is available, but related information supports possible contacts. | Suggest those possible contacts with supporting references, explain each one's relevance, and clearly identify them as unconfirmed. |
| SG-02-A12 | Available sources or a procedure provide a usable answer. | Give the sourced guidance; do not invoke the last-resort contact fallback. |
| SG-02-A13 | Neither a usable answer nor any traceable relevant contact is available. | Explain the limitation without inventing contact details. |
| SG-02-A14 | Current guidance or a saved answer cites an internal source. | Public presentation shows the source name marked "internal file" and permitted derived information, without the source URL, precise citation, file, or raw extraction. Stored messages/evidence remain intact. |
| SG-02-A15 | Captured evidence includes a Sources source/revision pair, or a revision from a different Source is supplied. | Preserve the exact supplied matching pair; reject a mismatched pair. Do not substitute the Source's latest revision for the historical one. |

## SG-03 — Resume a saved conversation

**Status:** Approved specification. Not implemented or verified at runtime.

| Field | Contract |
|---|---|
| ID and name | SG-03 — Resume a saved conversation |
| MVP feature and outcome | Account-linked conversation history. The owner returns to a previous conversation and continues with its retained context and current information. |
| Actors and responsibilities | The signed-in conversation owner selects a saved conversation. The system checks ownership, restores its history and context, and supports continuation or deletion. |
| Trigger and preconditions | A signed-in person opens a conversation saved to their Account. Guest conversations do not provide account-linked history. |
| Main flow | Follow the main flow below. |
| Rules and exceptions | Apply SG-R22 through SG-R28 below and the approved privacy and information-display rules. |
| Acceptance examples | Use SG-03-A01 through SG-03-A06 below. |

### Main flow

1. Identify the signed-in Account.
2. Show its saved conversations.
3. Check ownership of the selected conversation.
4. Restore its history and situation, branch, and procedure context.
5. Flag earlier guidance that has since been corrected or rejected.
6. Answer new questions using current information and retain the continued conversation.

### Rules and responsibility

| ID | Rule or exception | Responsibility |
|---|---|---|
| SG-R22 | Saved conversations belong to their Account and remain saved until their owner deletes them. | Situation Guidance owns conversation history; Identity and Access supplies account identity. |
| SG-R23 | Other accounts cannot access saved conversations. REPRESENTATIVE and ADMIN privileges do not override ownership. | Situation Guidance enforces ownership using the identity supplied by Identity and Access. |
| SG-R24 | Preserve historical messages. New answers use current information. | Situation Guidance retains history and obtains current information through the owning domains. |
| SG-R25 | Flag earlier guidance that has since been corrected or rejected; do not present rejected historical guidance as a current recommendation. | Situation Guidance uses content and review outcomes supplied by Knowledge and Procedures and Information Review. |
| SG-R26 | The owner can delete a conversation. It disappears from their saved history and cannot subsequently be opened or continued. | Situation Guidance. |
| SG-R27 | Representatives receive no private conversations or private data through extracted review requests. | Situation Guidance protects private conversation data at the domain boundary. |
| SG-R28 | The AI provider may receive the conversation context needed to answer. | Situation Guidance supplies the needed context through the integration; provider retention remains a technical integration concern. |

### Participating concepts

- Account owner: the signed-in identity that owns the saved conversation.
- Saved conversation and historical messages: private history retained until owner deletion.
- Situation, branch, and procedure context: context restored for continuation.
- Current information and review outcomes: information obtained from the owning domains for new answers and change notices.
- Change notice: an indication that earlier guidance has been corrected or rejected without rewriting historical messages.

These name participants in the process, not an approved class model or database design.

### Open policies and contracts

- Storage cleanup, backups, and external-provider retention require technical treatment during database and integration design. SG-R26 defines user-visible deletion.
- Concrete identity, content-reference, and review contracts must be specified with their owning domains so access checks and change notices can be implemented consistently.

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| SG-03-A01 | The owner returns a week later and opens a saved conversation. | The owner can continue with the saved history and relevant context. |
| SG-03-A02 | A different account tries to open the conversation, including with REPRESENTATIVE or ADMIN privileges. | Access is denied. |
| SG-03-A03 | Earlier guidance has been corrected since the conversation was saved. | Original messages remain visible, a change is flagged, and new answers use the corrected information. |
| SG-03-A04 | Earlier guidance has been rejected since the conversation was saved. | It is flagged as rejected and excluded from current recommendations. |
| SG-03-A05 | The owner deletes a conversation. | It disappears from saved history and cannot be resumed. |
| SG-03-A06 | A saved conversation has not been deleted by its owner. | It remains available without an automatic expiry. |

## Open policies

The three MVP processes, diagrams, and logical storage are approved. The consistency review records coverage of all 29 acceptance examples, including the last-resort contact rule. The cross-domain review links the approved owner contracts. Physical integration and retention details remain open. [Consistency review](./database.md#specification-consistency-review) · [Cross-domain review](./database.md#open-policies-and-limitations)
