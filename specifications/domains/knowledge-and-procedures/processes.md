# Knowledge and Procedures — Processes

**Status:** Done — approved specification scope. KP-01 through KP-04, three class views, four sequences, and nine-table logical storage are approved through workflow steps 1–6. All ten diagrams and the 32-scenario consistency walkthrough are reviewed. Consumer cross-references are complete. Not implemented or verified at runtime.

[Domain map](../../domain-analysis.md) · [MVP decisions](../../decisions.md) · [Model](./model.md) · [Database](./database.md)

## Scope and ownership

Knowledge and Procedures prepares reusable institution information, profiles, procedures, baseline checklists, FAQ, and contacts from applicable sources. It owns source-selection/freshness policy. Sources owns material retrieval/staging/access/provenance; Information Review owns interpretation and claim review decisions and ADMIN-controlled GrillMe configuration; Situation Guidance owns individual adaptation and private conversations.

| Dependency | Responsibility outside this domain |
|---|---|
| [Sources](../sources/processes.md) | Stage files and complete upload admission after matching GrillMe, retrieve/process material, retain exact source/revision provenance, enforce source visibility, and deliver [source_change](../sources/database.md#source_change) events. |
| [Institutions and Branches — IB-05](../institutions-and-branches/processes.md#ib-05--obtain-institution-and-branch-records) | Institutional identities, actual branch membership, and current main/local representative scope. |
| [IA-01](../identity-and-access/processes.md#ia-01--sign-in-and-identify-the-current-account) | Current Account identity, roles, and access; detailed integration remains pending. |
| [IR-01](../information-review/processes.md#ir-01--review-a-staged-file-interpretation) and [IR-02](../information-review/processes.md#ir-02--review-a-reusable-claim-or-procedure) | Interpretation/claim/procedure review decisions, reviewer and actual review date, and ADMIN-controlled default/per-institution GrillMe settings. |
| [Situation Guidance](../situation-guidance/processes.md) | Situation-specific adaptation, context/private history, end-user source/date presentation, and last-resort contact explanations. |
| [FR-01](../feedback-and-reputation/processes.md#fr-01--rate-a-target-and-optionally-review-a-procedure) and [FR-02](../feedback-and-reputation/processes.md#fr-02--vote-on-a-review-or-report-content) | User reviews, ratings, votes, and reports; review requests do not independently approve knowledge. |

## MVP processes

| ID | Process | Actor | Observable outcome | Status |
|---|---|---|---|---|
| KP-01 | Interpret sources and prepare institution information | Authorized REPRESENTATIVE/ADMIN; Sources and Information Review participate | Exact staged-file interpretation is prepared for immediate GrillMe; eligible material supplies institution profiles, hours, contacts, and FAQ with actual review/provenance. | Approved below. |
| KP-02 | Prepare institutional procedures and baseline checklists | Authorized REPRESENTATIVE/ADMIN | The institution's own reusable steps and what-to-bring baseline are drafted from a procedure name or admitted custom file, with review handled by GrillMe. | Approved below. |
| KP-03 | Supply applicable knowledge | Situation Guidance requests; Knowledge and Procedures supplies | Applicable reusable information/procedures and source/review metadata, or an explained limitation/last-resort contact data, using the approved source-selection order. | Approved below. |
| KP-04 | Maintain revisions and freshness | Source/review owners provide changes; ADMIN controls interval; authorized managers participate | Current knowledge/revisions and change markers reflect actual outcomes; expiry retains date/history and visible information without inventing approval. | Approved below. |

## KP-01 — Interpret sources and prepare institution information

**Status:** Approved specification. Not implemented or verified at runtime.

| Field | Contract |
|---|---|
| ID and name | KP-01 — Interpret sources and prepare institution information |
| MVP feature and outcome | Source interpretation for immediate GrillMe and reusable institution profile information, hours, contacts, and FAQ from eligible material. |
| Actors and responsibilities | Authorized main/branch REPRESENTATIVE or ADMIN requests work within permitted institutional scope. Sources supplies exact material; Knowledge and Procedures prepares the interpretation/content; Information Review owns decisions; Sources finalizes upload admission. |
| Trigger and preconditions | An UPLOAD_REVIEW_REQUIRED event arrives or eligible material is selected for institutional content preparation. Current authority and source/revision identity must be resolvable. |
| Main flow | Follow the main flow below. |
| Rules and exceptions | Apply KP-R01 through KP-R07. |
| Acceptance examples | Use KP-01-A01 through KP-01-A07. |

### Main flow

1. Resolve current actor/service authority and actual institution/branch scope through the owning domains.
2. Identify the exact source revision and distinguish restricted upload-review preparation from ordinary content preparation.
3. For a staged file, read its material only for the matching review purpose. Prepare a current interpretation reference and immediately request GrillMe through Information Review.
4. Incorporate resolved misunderstandings and contradictions into a distinct interpretation when needed. Keep confirmed resolutions with the exact file revision for later use within its institution or branch after admission. Sources alone finalizes admission after matching acceptance and its current state/scope checks.
5. Once material is eligible for ordinary use, prepare reusable profile information, opening hours, contacts, and FAQ with source/revision references. Never route the earlier staged material directly into ordinary supply.
6. Preserve matching existing review outcomes for unchanged reviewed claims. Submit new or changed claims for their applicable GrillMe review without inventing approval or reapproving every display.
7. Retain the prepared interpretation/content and truthful review/preparation outcome; report limitations rather than fabricated information.

### Rules and responsibility

| ID | Rule or exception | Responsibility |
|---|---|---|
| KP-R01 | Enforce current backend identity/role and institutional scope. Main representatives author within their institution and its branches; local representatives author only within assigned branches; ADMIN operates within platform authority. No institutional authority grants another user's private conversation access. | Knowledge and Procedures uses Identity and Access and IB-05; Situation Guidance owns private history. |
| KP-R02 | UPLOAD_REVIEW_REQUIRED is review-only intake. Interpret its exact staged revision and immediately submit the current interpretation to GrillMe; before acceptance, allow no ordinary content preparation/use or public source viewing from that revision. | Knowledge and Procedures prepares; Sources enforces admission; Information Review reviews. |
| KP-R03 | A valid confirmation or corrected acceptance is bound to the exact revision/current interpretation. Unfinished, unavailable, stale, or mismatched reviews do not complete an upload. Acknowledging an event is not admission. | Information Review owns the decision; Sources owns final admission and current checks. |
| KP-R04 | Ordinary preparation uses eligible source material: uploaded files require accepted admission, while linked/internet material follows its separate approved rules. Sources owns originals, extraction, source visibility, and future-use eligibility. | Knowledge and Procedures consumes the Sources contract. |
| KP-R05 | Retain actual matching review metadata for unchanged reviewed claims; do not manufacture approval from generation/file status or demand fresh approval on every display. New/changed claims go through applicable review. | Knowledge and Procedures preserves outcomes owned by Information Review. |
| KP-R06 | Preserve exact content/source/revision provenance and real review/source dates. Public information from internal sources may appear, but public source attribution is the name marked "internal file", without precise citation, URL, file, or raw extraction. | Sources owns restricted/public provenance; Knowledge and Procedures preserves it for consumers. |
| KP-R07 | Representatives cannot disable or alter GrillMe configuration. ADMIN controls the default/per-institution setup within Information Review. Missing/unreadable material or unavailable integration yields a truthful limitation, not invented content or bypassed review. | The named domains retain ownership. |

### Participating concepts

- Institutional actor/scope and exact Source/SourceRevision are external references.
- Upload interpretation and its current identity; reusable institutional information, FAQ, hours, and contacts are prepared here.
- Review decision/admission are external outcomes, not approvals invented by this domain.

### Open policies and contracts

- Concrete interpretation-reference, authoritative review-target, corrected-interpretation, admission callback, and durable event-processing contracts must be specified with Sources and Information Review.
- [Interpretation storage](./database.md#upload_interpretation) and [T1](./database.md#t1--prepare-and-register-an-interpretation) define exact local targeting, durable handoffs, and admission boundaries. Generation/provider mechanisms, parsing, and concrete cross-domain authority/delivery protocols remain implementation contracts.
- This process does not define an entire institution profile as automatically approved merely because one upload interpretation was accepted.

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| KP-01-A01 | Sources submits a staged file for interpretation. | Prepare only the exact upload interpretation and immediately request GrillMe; ordinary preparation/supply stays blocked until Sources completes accepted admission. |
| KP-01-A02 | The reviewer corrects and accepts the current interpretation. | Preserve the corrected accepted target/decision and let Sources finalize that exact admission; do not release a previous draft. |
| KP-01-A03 | Clarification ends without confirmation or review is unavailable. | The new file/revision is not treated as an ordinary knowledge source or completed upload. |
| KP-01-A04 | An old decision targets a different revision/interpretation. | It does not complete admission or approve new claims. |
| KP-01-A05 | An unrelated or no-longer-assigned representative requests preparation. | Reject the scoped operation rather than using role alone or private conversations to establish authority. |
| KP-01-A06 | Eligible internal material supports public profile information. | Derived information may be prepared; preserve full internal provenance separately and use the permitted public name/"internal file" attribution. |
| KP-01-A07 | Unchanged reviewed information is displayed again, while another claim is newly generated. | Reuse only matching actual review metadata for unchanged content; the new claim does not inherit that approval and follows its applicable review. |

## KP-02 — Prepare institutional procedures and baseline checklists

**Status:** Approved specification. Not implemented or verified at runtime.

| Field | Contract |
|---|---|
| ID and name | KP-02 — Prepare institutional procedures and baseline checklists |
| MVP feature and outcome | The institution's reusable procedure, ordered practical steps, and baseline list of what to bring, supported by eligible information and applicable review. |
| Actors and responsibilities | An authorized REPRESENTATIVE or ADMIN names a procedure or supplies admitted custom-content material. Knowledge and Procedures drafts reusable institutional content; Information Review owns its review. |
| Trigger and preconditions | A procedure name or an admitted TXT/DOCX custom-content file is supplied within the actor's permitted institutional scope. |
| Main flow | Follow the main flow below. |
| Rules and exceptions | Apply KP-R08 through KP-R14 and applicable KP-R01/KP-R04 through KP-R07. |
| Acceptance examples | Use KP-02-A01 through KP-02-A07. |

### Main flow

1. Validate current actor scope and the institution/branch for which the reusable procedure is requested.
2. Accept a procedure name or reference to an admitted custom-content file; a name requests generation rather than bypassing file-based custom authoring.
3. Select applicable eligible information and local/institution-wide source-backed policies.
4. Draft only this institution's ordered steps and baseline what-to-bring checklist, retaining supporting references.
5. Submit the draft for GrillMe; retain the actual confirmation, correction, or rejection supplied by its owner.
6. Keep the reusable baseline distinct from the person's adapted guidance and preserve its revision/review identity.

### Rules and responsibility

| ID | Rule or exception | Responsibility |
|---|---|---|
| KP-R08 | Representatives prepare only their institution's content and permitted branches, not another institution's procedures or shared private user context. Situation Guidance owns its approved situation-specific connection/adaptation of institution-specific segments. | Knowledge and Procedures owns baselines; Situation Guidance owns personalized assembly. |
| KP-R09 | A procedure name may request generation. Representative-authored custom steps/procedures must arrive through TXT/DOCX with the explanatory notice and accepted upload admission; no direct custom-content authoring field bypasses that flow. | Knowledge and Procedures uses Sources and the approved custom-content decision. |
| KP-R10 | An approved applicable branch-specific policy takes precedence for that branch only. Mere source attachment or an unapproved draft is not precedence or approval. | Knowledge and Procedures applies scope and actual Information Review outcomes. |
| KP-R11 | Preserve ordered institutional steps and their applicability. Do not invent unsupported obligations, deadlines, eligibility, or steps from model memory alone. | Knowledge and Procedures prepares source-backed reusable content. |
| KP-R12 | Baseline checklist items describe what to bring and retain supporting references. They have no mandatory/recommended/conditional classifications or completion statuses. AI-added items require sources. | Knowledge and Procedures supplies the baseline under the approved checklist semantics. |
| KP-R13 | New/changed procedure drafts follow GrillMe; preserve the actual corrected/accepted or rejected revision rather than copying approval to another draft. Rejected content is excluded from current supply. | Information Review owns the outcome; this domain maintains the matching baseline. |
| KP-R14 | Personalized adaptations do not silently change the reusable procedure or checklist. Preserve baseline/revision identity for later guidance and historical evidence. | Knowledge and Procedures owns reusable versions; Situation Guidance owns individual output. |

### Participating concepts

- Institutional Procedure, ordered ProcedureStep, and baseline ChecklistItem.
- Institutional/branch applicability, eligible information references, and matching review outcome.
- Procedure-name request versus admitted custom file; personalized procedures remain external.

### Open policies and contracts

- Exact step/condition representation, baseline identity, revision linkage, and enforcement of review-to-revision matching require model/storage proposals.
- Cross-institution user journeys remain Situation Guidance work; this process does not introduce multi-institution representative authoring.

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| KP-02-A01 | An authorized representative supplies a procedure name. | Draft their institution's ordered steps/checklist from eligible information and submit it for review. |
| KP-02-A02 | A representative wants to enter custom steps directly. | Explain the TXT/DOCX upload route; only admitted file content may be used for ordinary preparation. |
| KP-02-A03 | The draft attempts to author another institution's procedure. | Do not grant cross-institution authoring from the actor's local institutional scope. |
| KP-02-A04 | Approved general and branch-specific policies both apply to a selected branch. | The approved local policy takes precedence there and does not replace the general policy for other branches. |
| KP-02-A05 | The model adds a what-to-bring item. | Preserve its supporting source reference and omit classification/completion statuses. |
| KP-02-A06 | GrillMe rejects or corrects a procedure draft. | Exclude the rejected revision or retain the exact corrected outcome; another version does not inherit approval. |
| KP-02-A07 | Situation Guidance adapts the baseline for a person's answers. | The reusable baseline/revision remains unchanged while personal output stays in Situation Guidance. |

## KP-03 — Supply applicable knowledge

**Status:** Approved specification. Not implemented or verified at runtime.

| Field | Contract |
|---|---|
| ID and name | KP-03 — Supply applicable knowledge |
| MVP feature and outcome | Supply applicable reusable information, procedures, and baseline checklists with exact review/provenance, or an explicit limitation/last-resort contact data. |
| Actors and responsibilities | Situation Guidance requests knowledge for relevant circumstances and institutional/branch context. Knowledge and Procedures selects reusable information and requests retrieval from Sources when needed. Situation Guidance owns final personal adaptation and contact explanations. |
| Trigger and preconditions | A domain request identifies relevant circumstances and selection context without exposing another user's private conversation or granting institutional scope from user text. |
| Main flow | Follow the main flow below. |
| Rules and exceptions | Apply KP-R15 through KP-R21 and relevant preparation/provenance rules. |
| Acceptance examples | Use KP-03-A01 through KP-03-A09. |

### Main flow

1. Resolve the request's actual institution/branch context and obtain applicable reusable database information.
2. If the answer is missing or needs further checking under freshness policy, use applicable supplied sources; request internet search/retrieval through Sources when the earlier tiers cannot provide the needed answer.
3. Apply exact source/revision eligibility, file admission, institutional/branch applicability, review outcomes, and current freshness. Do not approve material by selecting it.
4. Return relevant knowledge/baselines with stable content revision/change markers, actual review/source dates, exact source/revision references, and permitted public/restricted attribution.
5. Only after available sources/procedures cannot provide a usable answer, obtain relevant specified, currently verified contacts. If none are available, supply traceable possible contacts with relevance information and uncertainty for Situation Guidance to explain.
6. If no usable answer or traceable contact exists, return an explicit limitation rather than invented guidance/contact details.

### Rules and responsibility

| ID | Rule or exception | Responsibility |
|---|---|---|
| KP-R15 | Select in the order reusable local database information, applicable supplied URLs/documents, then internet. Missing answers or freshness checks may require the next tier; Source retrieval mechanisms remain external. | Knowledge and Procedures owns selection/freshness policy; Sources executes retrieval. |
| KP-R16 | Respect actual institutional/branch applicability and eligible sources. Exclude rejected content and unadmitted uploaded files; do not select removed sources for future source use. Awaiting-review internet material follows the approved Situation Guidance rules without invented approval. Existing reusable content remains subject to its actual evidence/review eligibility. | Knowledge and Procedures applies Sources/Information Review contracts. |
| KP-R17 | Return exact content/source/revision and review/change references. Preserve unknown dates and distinguish publication, retrieval, actual verification, and freshness; public internal attribution follows KP-R06. | Knowledge and Procedures preserves metadata meaning for Situation Guidance. |
| KP-R18 | Supply reusable baselines, not a modified global procedure based on one person's answers. Situation Guidance performs individual adaptation and cannot silently write its result back into shared baselines. | The two domains preserve ownership. |
| KP-R19 | Contacts are a last resort after sources/procedures cannot answer. Supply relevant specified, currently verified contacts first; otherwise traceable possible contacts with relevance information and explicit uncertainty. No traceable contact means a limitation, not invented details. | This domain supplies sourced contact data; Situation Guidance selects/explains it under SG-R20. |
| KP-R20 | Source/review/identity failures are not successful empty results or permission/approval. Return truthful limitations and do not fabricate missing institutions, evidence, dates, content, or contacts. | Knowledge and Procedures and its owning dependencies. |
| KP-R21 | Do not expose another user's private conversations or reuse private situation context as shared institutional knowledge. No representative/admin role overrides conversation ownership. | Situation Guidance owns private context/history; this domain consumes only the permitted request. |

### Participating concepts

- Knowledge request, applicable institutional information/procedure baseline, selection tier, and explicit limitation.
- Exact content/source/revision evidence, actual review outcome, freshness, and public/restricted attribution.
- Contact information and related-subject/relevance data; private personal output remains external.

### Open policies and contracts

- Request/response shapes, relevance matching, content/reference identifiers, and consistency of eligibility checks during concurrent changes require model/database and consumer integration design.
- Pending/unavailable authentication for a source is reported rather than bypassed; Sources owns representative-controlled login and original access.
- Verified-contact preference must use supplied review status together with this domain's current freshness; it cannot label expired information currently verified solely from a historical decision.

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| KP-03-A01 | A relevant eligible baseline already exists in reusable database knowledge. | Reuse it with current metadata rather than regenerating/reapproving it on every display. |
| KP-03-A02 | Database information is missing or needs further checking; supplied sources are insufficient. | Follow supplied-source then internet tiers through Sources, preserving truthful retrieval outcomes. |
| KP-03-A03 | A staged file contains a plausible answer but upload admission is unfinished. | Exclude it from ordinary supply; do not bypass immediate GrillMe because its text appears useful. |
| KP-03-A04 | A candidate claim/procedure has been rejected. | Exclude the rejected content from current supply. |
| KP-03-A05 | Applicable information comes from an internal source. | Supply allowed derived information and exact internal evidence references to the authorized boundary; public attribution is the name marked "internal file" without restricted evidence. |
| KP-03-A06 | Sources/procedures cannot answer, but relevant specified, currently verified contacts exist. | Supply those as last-resort contact data; do not replace them with unconfirmed possibilities. |
| KP-03-A07 | No answer/currently verified contact exists, but sourced information supports possible contacts. | Supply traceable possibilities, related subject/relevance information, and explicit uncertainty for explanation. |
| KP-03-A08 | Neither a usable answer nor a traceable relevant contact can be found. | Return an explained limitation without fabricated steps, dates, or contact details. |
| KP-03-A09 | A caller attempts to access another user's context through institutional knowledge preparation/supply. | Institutional authority grants no access to that private conversation and no conversion of it into shared knowledge. |

## KP-04 — Maintain revisions and freshness

**Status:** Approved specification. Not implemented or verified at runtime.

| Field | Contract |
|---|---|
| ID and name | KP-04 — Maintain revisions and freshness |
| MVP feature and outcome | Current knowledge/revision markers reflect actual source/review outcomes while history is retained; expired verification stays visible with its real last date and historical approval. |
| Actors and responsibilities | Sources supplies source changes; Information Review supplies authoritative review outcomes; Knowledge and Procedures identifies impacts and maintains revisions/freshness; ADMIN controls interval configuration; authorized managers participate within institutional scope. |
| Trigger and preconditions | A source/review change arrives or the configured recheck interval passes. The exact affected source/content revision and the authoritative event/decision must be identifiable. |
| Main flow | Follow the main flow below. |
| Rules and exceptions | Apply KP-R22 through KP-R28 and applicable source/provenance/scope rules. |
| Acceptance examples | Use KP-04-A01 through KP-04-A09. |

### Main flow

1. Resolve the exact affected source/content revision and distinguish upload-review preparation from ordinary eligible-material, visibility, removal, or review changes.
2. Route UPLOAD_REVIEW_REQUIRED through KP-01 only. Identify affected reusable knowledge for eligible changes and prepare needed updates/review requests without copying approval onto new material.
3. Apply the actual authoritative correction/acceptance/rejection to its matching content revision; preserve earlier content and review history and produce current change markers.
4. Evaluate the ADMIN-configured interval against the actual last verification. The initial interval is monthly; expiry marks information not currently verified while retaining its date/history and visibility.
5. Expose current content, review/freshness state, and change markers to Situation Guidance without rewriting its historical messages.
6. Acknowledge/process changes without duplicate updates; stale or wrong-target decisions cannot overwrite newer knowledge or restore rejected/removed material.

### Rules and responsibility

| ID | Rule or exception | Responsibility |
|---|---|---|
| KP-R22 | Distinguish review-preparation events from ordinary material changes, and preserve exact target revision/event identity. A source-change acknowledgement is neither upload completion nor content approval. | Knowledge and Procedures consumes the Sources event contract and routes KP-01 where appropriate. |
| KP-R23 | Apply only authoritative review outcomes to their matching revision; preserve earlier content/review history. Corrections create the appropriate current revision/change marker; rejection excludes affected content from current supply. | Information Review decides; Knowledge and Procedures maintains reusable versions. |
| KP-R24 | A staged replacement does not displace previously accepted material solely by being staged. New revisions never inherit approval automatically. Removed sources stop new source selection; existing reusable content follows its actual evidence/review eligibility rather than automatically becoming false. | Sources owns admission/availability; this domain coordinates content impact with Information Review. |
| KP-R25 | The initial recheck interval is monthly and ADMIN-configured. Passing it marks information not currently verified, keeps the actual last verification date and historical approval records, and does not alone hide information or make it false. Only actual review supplies a new verification date. | Knowledge and Procedures evaluates freshness; Information Review owns actual verification. |
| KP-R26 | Representatives cannot change/disable the ADMIN-controlled review setup or freshness interval. New/replacement uploads still require immediate GrillMe; expiry does not turn a staged file into an admitted source or require reapproval on every view. | The named domains enforce their configuration/admission responsibilities. |
| KP-R27 | Repeated change delivery must not duplicate revisions or updates. Stale/wrong-target review events or lost authority cannot overwrite newer current knowledge or approve another revision. Transaction/enforcement details follow in database.md. | Knowledge and Procedures coordinates with source/review owners. |
| KP-R28 | Supply current content/review/freshness/change markers for consumer use without rewriting stored private messages or captured historical evidence. Visibility changes preserve the internal-source public attribution restriction. | Situation Guidance owns historical presentation/change notices; Sources owns protected evidence. |

### Participating concepts

- Reusable content/revision, affected-evidence references, source-change identity, review outcome, and current change marker.
- Freshness policy/current-verification state, actual last verification date, and retained approval history.
- Upload interpretation remains distinct from ordinary publication; private historical messages remain external.

### Open policies and contracts

- [Integration events](./database.md#integration_event) and [transactions](./database.md#rule-to-enforcement-mapping-and-transactions) define local idempotency, revision transitions, and stale-update protection. Concrete external owner ordering/continuity and concurrent source/review/consumer protocols remain integration contracts.
- [Freshness policy](./database.md#freshness_policy) defines calendar-month addition with month-end clamping, ADMIN global default/institution overrides, and next-evaluation policy changes while preserving actual review history and visible expired content.
- [Situation Guidance](../situation-guidance/processes.md#sg-01--get-guidance-for-a-life-situation) applies KP-R25 in SG-R03 and SG-R04. Expired information retains its actual last verification date in current guidance and saved history.

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| KP-04-A01 | The configured interval passes without a new actual review. | Mark not currently verified, keep information visible with its actual last verification date/history, and invent no newer verification. |
| KP-04-A02 | An authoritative correction targets current reusable content. | Retain prior history, expose the matching corrected revision/change marker, and let Situation Guidance flag affected earlier guidance. |
| KP-04-A03 | An authoritative review rejects affected content. | Exclude it from current supply while retaining historical evidence and the real outcome. |
| KP-04-A04 | The same source/review change is delivered twice. | Do not create duplicate updates/revisions or treat repeat receipt as another review. |
| KP-04-A05 | A stale review targets an earlier/different revision. | Do not overwrite newer current content or approve the wrong target. |
| KP-04-A06 | A source is removed after it supported reusable content. | Stop new selection of that source and assess content under its actual evidence/review eligibility; do not silently erase history or automatically declare every derived claim false. |
| KP-04-A07 | A replacement file is staged but immediate GrillMe is unconfirmed. | Route only review preparation and do not displace the old accepted material solely by staging. |
| KP-04-A08 | A representative attempts to change the review/freshness setup. | Reject the configuration change; ADMIN controls it and the upload gate remains enforced. |
| KP-04-A09 | Expired information receives a new actual authoritative verification. | Record the actual supplied verification date/outcome and reevaluate current freshness without rewriting historical messages or inventing review metadata. |

## Approved context for the process proposal

- **Interpret every initial/replacement uploaded file for immediate GrillMe — Upload is completed only after the authorized reviewer accepts the model's understanding.** Consume [UPLOAD_REVIEW_REQUIRED](../sources/database.md#source_change) only through an authorized preparation path. Read its exact staged revision, prepare a current interpretation reference, and immediately request GrillMe through Information Review. Corrections must be bound to the interpretation actually accepted.
- **Do not use staged files as ordinary knowledge — Transfer, extraction, request receipt, and an unconfirmed review are not completed upload.** Before acceptance, material is used only for the matching interpretation/review. Ordinary profile/procedure/FAQ preparation, guidance, and public source viewing wait for accepted admission under [SRC-R06](../sources/processes.md#src-01--add-supplied-urls-and-documents). This file-only gate does not silently prohibit previously approved use of awaiting-review internet information.
- **Preserve exact identity and history — A staged replacement does not displace the prior accepted revision.** After matching review acceptance, Sources completes admission under the same Source and reports its available revision. Existing references stay tied to their original material; other old-content withdrawal/rejection rules still apply independently.
- **Separate admission from blanket future approval — Information Review owns review outcomes and their scope.** Reuse actual matching outcomes rather than inventing approval from file status or rerunning approval on every display. ADMIN controls GrillMe settings; representatives cannot disable the upload gate.
- **Keep authoring within institutional scope — Representatives prepare their own institution's content using approved assignments and inherited/local sources.** Custom step/procedure content arrives through TXT/DOCX uploads, with no direct custom-content authoring field. Personal conversation data must not be shared between users or exposed through institutional preparation.
- **Apply approved branch-specific information locally — An approved applicable branch policy takes precedence for its branch.** Source applicability and source addition alone are not review decisions.
- **Mark expired verification without hiding information — A monthly initial ADMIN-configured recheck interval marks information not currently verified when it passes.** Keep the actual last verification date visible and retain historical approval/review records. Expiry alone does not make information false or remove it from display. It neither invents a newer verification date nor changes the immediate GrillMe gate for new/replacement uploads. Information Review owns the actual new verification decision; this domain owns the interval/freshness evaluation.

## Open policies and next step

- All four detailed processes, three class views, four sequences, and nine-table logical storage are approved. Ten diagrams and all 32 scenarios were reviewed across the three files. Workflow step 8 links Sources, Institutions and Branches, and Situation Guidance to these contracts.
- The freshness policy and Situation Guidance display rules preserve the actual last verification date when current verification expires.
- Representative authoring stays within its own institutional scope. Situation Guidance continues to own its already approved assembly/adaptation of institution-specific segments for the person's situation; private user contexts are not shared through reusable knowledge.
- Concrete source-change, interpretation, admission-decision, content-revision, and ordinary supply contracts will be specified with their owning domains. This context does not declare those integrations implemented.
