# Sources — Processes

**Status:** Done — approved specification scope. SRC-01 through SRC-05, two class views, five sequences, and the five-table logical storage design are approved. All nine diagrams were rendered and reviewed; all 38 scenarios and approved cross-domain updates were checked. Replacement uploads preserve Source identity and previous revisions. Physical implementation and external integrations remain pending; no runtime verification is established.

[Domain map](../../domain-analysis.md) · [MVP decisions](../../decisions.md) · [Model](./model.md) · [Database](./database.md)

## Scope and ownership

Sources registers supplied URLs and documents, retrieves internet material, processes material for consumption by Knowledge and Procedures, and preserves provenance and available source dates. It owns source refresh/removal, not content approval or the creation of reusable procedures.

ADMIN has platform-wide source-management authority. The main representative manages institution-wide sources and all branches' sources. Branch representatives manage sources attached to their assigned branches only, using current authority from Institutions and Branches and identity/roles from Identity and Access.

Institution-wide sources are automatically available to every branch. A branch representative can add sources stating branch-specific policies; adding them does not approve their claims or establish precedence over general information. Institution and branch identities and scope reuse [IB-05](../institutions-and-branches/processes.md#ib-05--obtain-institution-and-branch-records), without defining duplicate assignments here.

Sources distinguish public-viewable material from internal material. A source requiring login for setup is flagged internal. The representative signs in manually through their own controlled session; the source content/context and original URL are captured for storage, but login credentials are not supplied to the model, stored as source data, or exposed to other people. Internal source originals and raw extracted material are viewable only by representatives authorized for the source's institutional scope, not USER or Guest. Information derived from an internal source may be used in public guidance under the normal content/review rules. Public source attribution shows the file/source name marked "internal file", without revealing the precise citation, original URL, or file access. The complete provenance remains stored internally and accessible to authorized representatives.

Non-internal documents are presented for viewing in their original form so users can inspect the source visually. The primary function is viewing rather than a dedicated download action; this does not claim that viewed material cannot be saved.

| Dependency | Responsibility outside this domain |
|---|---|
| [Institutions and Branches](../institutions-and-branches/model.md) | Institution and branch identities, parent membership, and main/local representative assignments. |
| [IA-01](../identity-and-access/processes.md#ia-01--sign-in-and-identify-the-current-account) | Authenticated Account and current role. Sources checks operation and evidence permissions. |
| [KP-01](../knowledge-and-procedures/model.md#kp-01--interpret-sources-and-prepare-institution-information), [KP-03](../knowledge-and-procedures/model.md#kp-03--supply-applicable-knowledge), and [KP-04](../knowledge-and-procedures/model.md#kp-04--maintain-revisions-and-freshness) | Source-selection/freshness policy; reusable information, profiles, contacts, procedures, baseline checklists, and FAQ. It consumes source material and determines content applicability. |
| [IR-01](../information-review/processes.md#ir-01--review-a-staged-file-interpretation) and [IR-02](../information-review/processes.md#ir-02--review-a-reusable-claim-or-procedure) | Content confirmation/correction/rejection, reviewer, and actual verification date. Source addition, retrieval, or processing does not approve a claim. |
| [Situation Guidance](../situation-guidance/processes.md) | Personalized answers, conversation privacy, and last-resort contacts under SG-R20. It requests sourced content through Knowledge and Procedures. |

## MVP processes

| ID | Process | Actor | Observable outcome | Status |
|---|---|---|---|---|
| SRC-01 | Add supplied URLs and documents | ADMIN; authorized main or branch REPRESENTATIVE | Material is registered against an institution or branch; institution-wide sources are available to every branch. | Approved below. |
| SRC-02 | Retrieve internet material | Knowledge and Procedures requests; Sources executes; representative signs in when needed | Retrieved material or an explicit failure/no-result outcome is returned. Retrieval does not register an institution or branch. | Approved below. |
| SRC-03 | Process and supply source material | Sources; Knowledge and Procedures; authorized representatives; USER/Guest for non-internal viewing | Extracted material preserves provenance; permitted viewers can inspect original documents without disclosure of internal material. | Approved below. |
| SRC-04 | Refresh source material | Authorized source manager; Knowledge and Procedures requests as needed | Changes or retrieval failures are recorded without silently overwriting historical evidence or carrying approval onto new material. | Approved below. |
| SRC-05 | Remove a supplied source | ADMIN; authorized main or branch REPRESENTATIVE | Future retrieval/use is stopped while previously used material is retained for provenance; existing derived content effects require the content/review contracts. | Approved below. |

## SRC-01 — Add supplied URLs and documents

**Status:** Approved specification. Not implemented or verified at runtime.

| Field | Contract |
|---|---|
| ID and name | SRC-01 — Add supplied URLs and documents |
| MVP feature and outcome | Source setup for generated profiles, procedures, and FAQ. Files become completed uploads available within their scope only after immediate GrillMe accepts the model's interpretation. Links retain their separate retrieval/classification flow. |
| Actors and responsibilities | ADMIN manages sources platform-wide; the main representative manages institution-wide and all branch sources; branch representatives manage only their assigned branches' sources. Sources checks scope and records the supplied material. |
| Trigger and preconditions | An authorized actor supplies a supported file or link for an existing institution or branch. Identity/role and institutional scope must be resolvable. |
| Main flow | Follow the main flow below. |
| Rules and exceptions | Apply SRC-R01 through SRC-R06. |
| Acceptance examples | Use SRC-01-A01 through SRC-01-A10. |

### Main flow

1. Resolve current Account/role authority and institutional scope through the owning domains.
2. Select an institution-wide or branch-specific source target and validate actual parent membership.
3. Receive a URL, TXT, DOCX, or PDF with a text layer. Legacy DOC, scanned PDFs, and OCR are outside this increment and produce an explicit limitation. For custom step/procedure content, show the required TXT/DOCX upload notice rather than a direct custom-content field.
4. For a file, stage the original privately with its origin, institutional scope, and visibility. Temporary receipt/storage is not a completed upload. Process it only to prepare the model's interpretation for immediate GrillMe.
5. Knowledge and Procedures prepares that interpretation; Information Review conducts immediate GrillMe. The reviewer resolves misunderstandings or contradictions with the model and confirms the clarified interpretation. The resolutions are saved with the exact file revision as scoped context. Unconfirmed material is unavailable for ordinary content use, guidance, or public source viewing. Authorized preparation/review access is the sole pre-completion use.
6. Complete the upload only after matching acceptance of the current interpretation. Make accepted material available in its institutional/branch scope under normal internal/public restrictions. Institution-wide inheritance starts here, not at file transfer.
7. For a link, register the source and continue through SRC-02/SRC-03. This file admission gate does not silently require representative review of every internet result.

### Rules and responsibility

| ID | Rule or exception | Responsibility |
|---|---|---|
| SRC-R01 | Source-management permissions are enforced in the backend using current identity and assignments. ADMIN has platform-wide management; the main representative manages institution-wide/all branch sources; a branch representative manages only their assigned branches' sources. | Sources enforces operations using Identity and Access and [IB-05](../institutions-and-branches/processes.md#ib-05--obtain-institution-and-branch-records). |
| SRC-R02 | Eligible institution-wide sources are automatically available to every branch without repeated manual addition; files first require accepted admission under SRC-R06. A branch assignment does not permit editing/removing inherited institution-wide sources. | Sources owns availability; Institutions and Branches owns membership and authority. |
| SRC-R03 | Branch representatives may add sources stating their branch's specific policies. Addition alone neither approves claims nor establishes precedence over institution-wide claims. | Sources records applicability; Knowledge and Procedures and Information Review own content applicability and review. |
| SRC-R04 | Initial supported inputs are links, TXT, DOCX, and PDF with a text layer. Legacy DOC, scanned material, and OCR are outside this increment. Unsupported or unreadable input must be identified rather than reported as successfully processed. | Sources; exact parsing support and limits require technical design. |
| SRC-R05 | Custom steps/procedures are supplied through TXT or DOCX uploads. Notify the representative of this requirement instead of providing a direct custom-content authoring field. Naming a requested procedure is a separate Knowledge and Procedures operation. | Sources follows the [custom-content decision](../../decisions.md#representative-custom-content). |
| SRC-R06 | Every initial/replacement file is staged for interpretation and immediate GrillMe. Only matching confirmation or corrected-and-accepted interpretation completes the upload; unconfirmed material is unavailable for ordinary use/public viewing. Temporary processing/reviewer access is solely for that review. Upload admission is not blanket approval of unrelated/future claims. Representatives cannot alter/disable ADMIN-controlled GrillMe settings. | Sources enforces admission; Knowledge and Procedures prepares the interpretation; Information Review owns the decision/configuration. |

### Participating concepts

- Account, role, Institution, Branch, and representative assignment are externally owned identities/scope.
- Supplied source, original link/file, source visibility, and institution-wide or branch-specific applicability are owned here.
- Custom content is source-file material, not an approved procedure or new review configuration.

### Open policies and contracts

- Identity/role resolution and representative-controlled browser access require Identity and Access/integration contracts; institutional scope reuses approved IB definitions.
- DOCX is the supported Word variant. Apache Tika extracts supported document content behind a replaceable adapter; Firecrawl supplies web search/capture. Legacy DOC, scans, and OCR are excluded. File limits, URL handling, and duplicate-source identity remain implementation details; the format list does not relax admission or disclosure rules.
- Resolving conflicting branch/institution claims belongs to Knowledge and Procedures and Information Review, not automatic source registration.

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| SRC-01-A01 | The main representative supplies an institution-wide file and immediate GrillMe accepts its interpretation. | The upload completes and all branches have the accepted material available under normal visibility; repeated per-branch uploads are unnecessary. |
| SRC-01-A02 | An assigned branch representative supplies a local-policy document. | Privately stage it for immediate GrillMe against that branch; only acceptance completes the upload, without approving unrelated claims or applying it to other branches. |
| SRC-01-A03 | A representative attempts to add/edit sources for an unrelated branch. | The operation is rejected without applying the requested change. |
| SRC-01-A04 | A branch representative attempts to edit an inherited institution-wide source. | Management is denied; inherited availability does not grant institution-wide editing authority. |
| SRC-01-A05 | A representative wants to write a custom step or procedure. | Show the TXT/DOCX upload requirement; no direct custom-content authoring field is offered and the file does not bypass review. |
| SRC-01-A06 | A supplied link requires authentication. | Mark the source internal and request representative-controlled authentication through SRC-02; registration alone is not reported as successful retrieval. |
| SRC-01-A07 | Input is unsupported or cannot be read. | Explain the limitation; do not report successful processing or invent extracted content. |
| SRC-01-A08 | A file has been transferred/interpreted but GrillMe is unfinished. | Report review pending rather than upload complete; only preparation/review access is allowed, with no ordinary content use, guidance, or public original viewing. |
| SRC-01-A09 | Immediate GrillMe ends without confirmation or a contradiction remains unresolved. | Do not complete the upload or make that file/revision available. |
| SRC-01-A10 | The reviewer corrects and accepts the current interpretation. | Complete that exact revision's upload with the matching interpretation/decision; an earlier mismatched acceptance cannot release it. |

## SRC-02 — Retrieve internet material

**Status:** Approved specification. Not implemented or verified at runtime.

| Field | Contract |
|---|---|
| ID and name | SRC-02 — Retrieve internet material |
| MVP feature and outcome | Source-backed guidance and missing-baseline lookup. Knowledge and Procedures receives captured material with provenance or an explicit access/no-result/failure outcome. |
| Actors and responsibilities | Knowledge and Procedures requests retrieval under its selection policy. Sources retrieves and captures material. An authorized representative signs in manually when a source requires login. |
| Trigger and preconditions | Knowledge and Procedures requests source retrieval, including a supplied URL or internet search/scraping. Required source access must be available or explicitly pending representative action. |
| Main flow | Follow the main flow below. |
| Rules and exceptions | Apply SRC-R07 through SRC-R11 and applicable SRC-R01/SRC-R06. |
| Acceptance examples | Use SRC-02-A01 through SRC-02-A06. |

### Main flow

1. Receive the retrieval request from Knowledge and Procedures; do not independently replace its source-selection/freshness policy.
2. Access the supplied or discovered material and identify its original URL and origin.
3. If login is required, flag the source internal and open representative-controlled authentication. Wait for the representative to sign in rather than asking the model to handle credentials.
4. Capture the accessed content/context, original URL, retrieval date, and available publication metadata without collecting login credentials as source material.
5. Return captured material and provenance, or distinguish authentication pending, unavailable access, retrieval failure, and no relevant result.
6. Continue successful material through SRC-03. Retrieval does not establish claim approval or organizational registration.

### Rules and responsibility

| ID | Rule or exception | Responsibility |
|---|---|---|
| SRC-R07 | Knowledge and Procedures owns source-selection order and freshness policy; Sources executes retrieval requests and preserves origin. | The named domains keep their approved boundaries. |
| SRC-R08 | When login is required, an authorized representative signs in manually through their controlled session. Credentials must not reach the model, source database, logs, or other people. Store source content/context and its URL, not login information. | Sources and its browser/authentication integration; mechanisms remain to be designed. |
| SRC-R09 | A source requiring login for setup is internal. Authentication pending or unavailable access is not a successful empty retrieval and does not authorize public source access. | Sources. |
| SRC-R10 | Distinguish captured material, no relevant result, unavailable access, authentication pending, and retrieval failure. Do not invent material to turn a failed retrieval into success. | Sources returns truthful outcomes to Knowledge and Procedures. |
| SRC-R11 | Retrieval, discovery, and model-generated extraction do not approve claims or register institutions/branches. | Information Review owns approval; Institutions and Branches owns organizational registration. |

### Participating concepts

- Retrieval request from Knowledge and Procedures.
- Supplied/discovered URL, captured material, provenance, and retrieval outcome.
- Representative-controlled authenticated access and internal source classification; credentials are not model/source concepts.

### Open policies and contracts

- Browser/session isolation, how representative action resumes retrieval, cancellation, timeouts, and exact failure representations require integration design.
- Authenticated capture must exclude credentials and login-page secrets. A technical mechanism must support source-content capture without disclosing authentication material to the model.
- Firecrawl is selected for internet search/web capture and Apache Tika for document extraction through a replaceable adapter. Authenticated capture with manual representative-controlled sign-in is required in the MVP. No autonomous search/refresh schedule or AI tool loop is specified by this process.

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| SRC-02-A01 | A requested public page is accessible. | Capture content and original URL with available source metadata and a distinct retrieval date. |
| SRC-02-A02 | A requested page requires login and the representative signs in manually. | Capture the source content/context and URL as internal material without model/database/log exposure of credentials. |
| SRC-02-A03 | Authentication is required but the representative has not signed in. | Return authentication pending; do not claim successful retrieval or substitute invented content. |
| SRC-02-A04 | Retrieval fails or source access is unavailable. | Return the corresponding limitation rather than a successful empty result. |
| SRC-02-A05 | Internet search returns no relevant material. | Return no relevant result; Knowledge and Procedures and Situation Guidance decide the next permitted outcome. |
| SRC-02-A06 | Retrieved material mentions an unregistered institution or a new claim. | Preserve its origin; do not register the institution or approve the claim through retrieval. |

## SRC-03 — Process and supply source material

**Status:** Approved specification. Not implemented or verified at runtime.

| Field | Contract |
|---|---|
| ID and name | SRC-03 — Process and supply source material |
| MVP feature and outcome | Source-backed reusable content and source inspection. Knowledge and Procedures receives usable extracted material with provenance; permitted viewers can inspect original documents within visibility restrictions. |
| Actors and responsibilities | Sources processes and supplies material. Knowledge and Procedures consumes it. Scoped representatives inspect internal sources. USER/Guest may inspect non-internal originals. |
| Trigger and preconditions | A supported file/material has been uploaded or captured, or someone requests to view a registered source. Source visibility and applicable viewer authority must be resolvable. |
| Main flow | Follow the processing and viewing flows below. |
| Rules and exceptions | Apply SRC-R12 through SRC-R17 and applicable SRC-R01/SRC-R04/SRC-R06. |
| Acceptance examples | Use SRC-03-A01 through SRC-03-A08. |

### Main flow

1. Identify the uploaded/captured source, its institutional applicability, visibility, and original material.
2. Process the supported format into usable material while retaining its origin and source dates. If processing fails, return a clear limitation rather than fabricated extracted text.
3. Supply staged-file material only to its authorized upload-interpretation/GrillMe preparation path. Ordinary content preparation/supply waits for accepted admission under SRC-R06. Other source types retain their retrieval behavior; extraction is not blanket approval.
4. On an original-view request, evaluate visibility and current representative scope where required.
5. Deny ordinary viewing/use of unconfirmed file revisions regardless of PUBLIC visibility. For admitted material, show non-internal originals for inspection and internal originals/raw extraction only to scoped representatives. Deny USER/Guest internal originals, raw extraction, precise citations, and URLs.
6. For public use of information derived from internal sources, supply a public attribution containing the file/source name marked "internal file", preserving complete provenance separately for authorized representative inspection.

### Rules and responsibility

| ID | Rule or exception | Responsibility |
|---|---|---|
| SRC-R12 | Preserve original source identity/origin, known publication date, and actual retrieval date as distinct metadata. A missing publication date stays unknown. Retrieval does not create a verification date; Information Review supplies actual review information. | Sources owns origin/retrieval/source dates; Information Review owns verification. |
| SRC-R13 | Supported-format processing produces material with provenance or a limitation, not fabricated content/automatic approval. Staged-file material is available only for its immediate interpretation/review; ordinary supply requires accepted upload admission under SRC-R06. | Sources; Knowledge and Procedures prepares the upload interpretation and later reusable content. |
| SRC-R14 | Admitted non-internal documents support original-form viewing for USER/Guest and permitted representatives. Unconfirmed files are not ordinary viewable sources. Viewing is primary rather than downloading; viewable material is not claimed impossible to save. | Sources checks admission before ordinary original viewing. |
| SRC-R15 | Internal originals and raw extraction are representative-only within authorized institutional scope. USER/Guest must not receive the file, precise citation, source URL, or access through the representative's authenticated session. Authority is checked at the backend boundary, not only by hiding viewer controls. | Sources uses current identity/scope from its owning domains. |
| SRC-R16 | Derived information from internal sources may inform public guidance under normal content/review rules. Public attribution exposes only the file/source name marked "internal file" for that source, keeping its URL, precise citation, and file access hidden. Full provenance remains available to authorized representatives. | Sources supplies restricted/public provenance representations; Knowledge and Procedures and Situation Guidance preserve them when composing content. |
| SRC-R17 | Source visibility is not verification. Preserve source/review/date meaning; extraction or a source being internal does not approve its claims. | Sources respects Information Review decisions and owning display rules. |

### Participating concepts

- Original source material, extracted material, source metadata, and processing outcome.
- Internal/non-internal visibility, public source attribution, and authorized full provenance.
- Original-document view and scope check; reusable information/procedures remain owned by Knowledge and Procedures.

### Open policies and contracts

- Exact viewer/file delivery, document rendering, parsing limitations, and storage mechanisms remain for model/database/integration design. Do not expose internal files through an otherwise public file-serving route.
- The Knowledge and Procedures/Situation Guidance contracts must preserve the distinction between public derived information and restricted underlying evidence; how full provenance is carried internally remains to be specified.
- Representative scope reuses institution/branch assignments and source applicability. A representative role alone does not grant access to unrelated institutions' internal material.

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| SRC-03-A01 | A USER opens a non-internal PDF with accepted upload admission. | The original is available for visual inspection without a download-first flow. |
| SRC-03-A02 | An authorized representative opens an internal source. | Its original/full provenance is available within their institutional scope. |
| SRC-03-A03 | A USER or Guest requests an internal original, raw extraction, precise citation, or URL. | The request is denied; hiding a UI link alone is insufficient. |
| SRC-03-A04 | A representative from an unrelated institutional scope requests internal material. | Access is rejected rather than granted solely by the REPRESENTATIVE role. |
| SRC-03-A05 | Public guidance uses information derived from an internal source. | The information may appear under content/review rules; attribution shows the source name marked "internal file" without exposing restricted evidence or source access. |
| SRC-03-A06 | A source has a known retrieval date but no publication date. | Publication remains unknown; retrieval is not presented as publication or verification. |
| SRC-03-A07 | A supported document cannot be extracted successfully. | Return an explicit processing limitation; do not invent material or claim successful extraction. |
| SRC-03-A08 | Extracted material has not been reviewed. | Processing/internal visibility does not create approval or a verification date; review outcomes remain externally owned. |

## SRC-04 — Refresh source material

**Status:** Approved specification. Not implemented or verified at runtime.

| Field | Contract |
|---|---|
| ID and name | SRC-04 — Refresh source material |
| MVP feature and outcome | Maintain usable source material without rewriting provenance. Changed material becomes a new retrieval revision; unchanged material or failure is reported truthfully. |
| Actors and responsibilities | Authorized source managers select refresh or upload a replacement for an existing supplied-file Source; Knowledge and Procedures requests linked-source refresh under its freshness policy. Sources retains the resulting material/revision and outcome. A representative provides manual login when needed. |
| Trigger and preconditions | An active source is selected for refresh or an authorized manager supplies a replacement upload under that same Source. The source must remain eligible for retrieval/use. |
| Main flow | Follow the main flow below. |
| Rules and exceptions | Apply SRC-R18 through SRC-R22 and relevant SRC-02/SRC-03 rules. |
| Acceptance examples | Use SRC-04-A01 through SRC-04-A09. |

### Main flow

1. Check the source's active state and current authority for a manager request, or the consuming-domain request under its source-selection policy.
2. For a linked source, retrieve again through SRC-02; if authentication is needed/expired, require representative-controlled login rather than model-held credentials. For a supplied-file source, receive the authorized replacement upload under the existing Source and validate its format, including the TXT/DOCX custom-content rule where applicable.
3. For linked retrieval, compare captured material with previous material. For a replacement file, stage a revision of the same Source, prepare its interpretation, and immediately run GrillMe. Do not displace the available accepted revision or complete the new upload while review is pending.
4. Only after matching acceptance, complete the replacement and make that revision eligible, preserving Source identity, old evidence/references, and internal restrictions. Linked captures retain their existing changed/unchanged rules. Neither operation grants blanket approval to unrelated/future content.
5. Report changes, unchanged material, authentication pending, or failure to Knowledge and Procedures. Approval effects and derived-content updates follow the content/review owners.

### Rules and responsibility

| ID | Rule or exception | Responsibility |
|---|---|---|
| SRC-R18 | Refresh timing/selection policy belongs to Knowledge and Procedures. Authorized managers may request refresh only within their source-management scope. No scheduler or thresholds are selected here. | Sources executes; Knowledge and Procedures owns freshness policy. |
| SRC-R19 | Preserve changed material without overwriting history. A replacement file stages a revision under the same Source and completes only after its own immediate GrillMe under SRC-R06. Pending replacements do not displace the old accepted revision; independent withdrawal/rejection rules still apply to old content. Preserve identity, references, and internal restrictions. | Sources preserves admission/material history; Information Review owns decisions. |
| SRC-R20 | New material does not automatically inherit approval. Unchanged retrieval is not a new verification. Sources reports changes to Knowledge and Procedures for coordination with Information Review. | Content and review decisions stay with their owners. |
| SRC-R21 | A failed refresh, unavailable access, or expired login does not prove previously captured information false. Preserve earlier evidence and report the actual failure/pending outcome. | Sources. |
| SRC-R22 | Refresh must not make a removed source available for future retrieval/use again. Processing/publication of the result must respect the source's current eligibility. | Sources applies current source-state/version checks in the approved database design. |

### Participating concepts

- Active source, previous material, changed retrieval revision, and retained provenance.
- Refresh request/outcome and representative-controlled authenticated access.
- Content/review owners consume change information without Sources approving the result.

### Open policies and contracts

- Approved [retrieval/replacement transactions](./database.md#t2--begin-classify-and-finalize-retrieval-or-refresh) define immutable revisions, source-version coordination, and atomic material/change publication. Physical comparison/retry/locking mechanics remain unimplemented. Uploaded files change through explicit replacement uploads, not automatic freshness detection from retained bytes.
- Exact downstream change notifications and content/reference handling require Knowledge and Procedures and Information Review contracts.

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| SRC-04-A01 | Refresh finds changed policy text. | Retain a new retrieval revision, preserve old evidence, and report the change without copying approval to new material. |
| SRC-04-A02 | Refresh finds unchanged material. | Preserve the truthful retrieval outcome; no new verification date or approval is created. |
| SRC-04-A03 | A source session has expired. | Require representative-controlled authentication and report pending access; the model receives no login credentials. |
| SRC-04-A04 | Refresh fails. | Preserve earlier material and record the limitation without declaring its information false. |
| SRC-04-A05 | A source is removed before a refresh result becomes available for future use. | Refresh does not reactivate the source or reintroduce it into future use; historical provenance remains retained. |
| SRC-04-A06 | An authorized manager supplies a replacement file under an existing supplied-file Source. | Stage a revision and immediately run GrillMe; only matching acceptance completes the replacement. Preserve Source identity, old evidence/references, and internal restrictions. |
| SRC-04-A07 | A replacement upload is unsupported, unauthorized, or loses its valid source version before saving. | Reject the replacement without changing the Source's accepted revision set or restoring removed-source availability. |
| SRC-04-A08 | A replacement's GrillMe ends without confirmation or has unresolved differences. | Keep that revision unavailable for ordinary use/viewing and do not displace the old accepted revision solely because a replacement was staged. |
| SRC-04-A09 | Old review acceptance arrives after the current interpretation changed, source removal, or authority loss. | Do not complete/publish from a stale/mismatched decision; validate exact revision, interpretation, current scope, and source eligibility. |

## SRC-05 — Remove a supplied source

**Status:** Approved specification. Not implemented or verified at runtime.

| Field | Contract |
|---|---|
| ID and name | SRC-05 — Remove a supplied source |
| MVP feature and outcome | Source administration. Future retrieval/use is stopped while previous material remains traceable and derived-content treatment is coordinated with its owners. |
| Actors and responsibilities | ADMIN or the source's authorized main/branch representative requests removal. Sources enforces scope and deactivates availability. Knowledge and Procedures and Information Review own effects on existing derived content. |
| Trigger and preconditions | An authorized actor requests removal of an institution-wide or branch-specific supplied source. |
| Main flow | Follow the main flow below. |
| Rules and exceptions | Apply SRC-R23 through SRC-R27 and SRC-R01/SRC-R02/SRC-R15. |
| Acceptance examples | Use SRC-05-A01 through SRC-05-A05. |

### Main flow

1. Resolve the acting Account and current source-management authority; validate actual institutional scope.
2. Deactivate the supplied source for future retrieval/use rather than erasing previously used material.
3. For an institution-wide source, stop inherited availability across branches; for a local source, stop its branch-specific availability.
4. Retain historical material and provenance under their visibility restrictions.
5. Inform Knowledge and Procedures/Information Review of removal for treatment of existing derived content, and report the removal outcome.

### Rules and responsibility

| ID | Rule or exception | Responsibility |
|---|---|---|
| SRC-R23 | Only a currently authorized source manager may remove a source. Branch representatives cannot remove inherited institution-wide sources or another branch's sources. | Sources applies SRC-R01 and current IB scope. |
| SRC-R24 | Removal stops future retrieval/use. Removing an institution-wide source stops inherited availability across branches; removing a local source affects that branch-specific source. | Sources. |
| SRC-R25 | Previously used material/provenance remains traceable; removal is not silent rewriting or erasure of historical evidence. Internal material does not become public because it was removed. | Sources retains protected provenance; storage/retention mechanisms remain to be designed. |
| SRC-R26 | Removing a source does not independently determine whether already derived information is false, approved, corrected, or withdrawn. Coordinate existing-content treatment with Knowledge and Procedures and Information Review. | The content and review owners determine derived-content effects. |
| SRC-R27 | Source removal does not silently rewrite saved conversation messages. Situation Guidance owns historical guidance and applicable change notices; existing downstream references require the owning contracts. | Sources supplies the removal outcome; Situation Guidance owns conversation behavior. |

### Participating concepts

- Supplied source and its active/inactive availability.
- Inherited institution-wide or local branch availability.
- Historical source material/provenance and downstream reusable-content references; private conversation history is external.

### Open policies and contracts

- Delivery/consumption of the removal outcome, future-use exclusion of source-backed material, and treatment of already derived content need Knowledge and Procedures/Information Review contracts. No automatic rejection of all derived claims is invented here.
- Physical retention duration, recovery/reactivation policy, file cleanup, and repeated-removal mechanics remain for storage/lifecycle proposals; the approved behavior requires historical traceability, not an arbitrary retention period.

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| SRC-05-A01 | The main representative removes an institution-wide source. | Future retrieval/use and inherited availability stop across its branches; historical evidence remains traceable. |
| SRC-05-A02 | A branch representative removes their branch's local source. | That local source stops being available; other branch/institution sources are unaffected. |
| SRC-05-A03 | A branch representative attempts removal of an inherited institution-wide source. | The operation is rejected and its availability is not changed by that request. |
| SRC-05-A04 | Removed source material was previously used in guidance/content. | Preserve historical provenance and coordinate existing-content effects with its owners; do not silently rewrite saved messages or automatically declare every derived claim false. |
| SRC-05-A05 | A USER attempts to inspect previously used internal material after removal. | Internal originals/precise citations remain restricted; removal does not grant file or raw-material access. |

## Approved decisions and open policies

- **Inherit institution-wide sources automatically — Every branch needs the common institutional material without repeated manual addition.** Branch representatives can add sources for branch-specific policies; they cannot manage institution-wide sources through a local assignment.
- **Accept TXT, DOCX, text-layer PDF, and links for the MVP — Limit ingestion to the approved formats.** Apache Tika handles extraction behind a replaceable adapter. Legacy DOC, scans, and OCR remain outside this increment; unsupported or unreadable input returns an explicit limitation.
- **Use TXT or DOCX uploads for representative custom steps and procedures — Keep custom content in the source-file preparation and review flow.** Notify the representative to upload `.txt` or `.docx` content instead of offering a direct custom-content input field, as recorded in [the approved decision](../../decisions.md#representative-custom-content). This restriction concerns authoring custom step/procedure content; naming a requested procedure is a separate operation owned by Knowledge and Procedures. Uploading a custom policy does not bypass GrillMe.
- **Flag authenticated sources as internal — Users must not gain access to the original or extracted source through a representative's login.** Only scoped representatives view internal sources. Detailed browser/session isolation and authenticated refresh mechanics remain to be specified; no credentials are handled by the model.
- **Offer original-document viewing — Users can inspect non-internal material visually.** Viewing is the primary action, rather than downloading; internal material remains subject to representative-only access.
- **Keep GrillMe settings under ADMIN control — Representatives cannot disable or alter their review setup.** A default main setup applies per institution and ADMIN can customize institution settings when a representative asks. Information Review owns that configuration; this domain does not introduce representative-editable review settings or an in-app customization-request process.
- **Preserve previously used material and provenance — Refresh or removal must not silently rewrite historical evidence.** Changed material is a new retrieval revision and does not automatically inherit approval. Removal stops future retrieval/use; impact on already derived content is coordinated with Knowledge and Procedures and Information Review.
- **Complete file uploads only after immediate GrillMe — The reviewer must confirm the model understood the exact staged file/replacement.** Temporary receipt/processing is review-only, not uploaded/available material. Confirmation or corrected acceptance of the current interpretation completes admission; unfinished or stale review cannot release ordinary use or public viewing. The linked/internet path is not silently subjected to this file-only gate.
- Publication, retrieval, and verification are distinct. Sources preserves known publication/retrieval dates and explicit missing dates; Information Review owns actual verification.
- All five processes are approved, including access/processing outcomes, source inheritance, internal/public viewing, refresh revisions, and removal scope. Branch-policy conflict resolution and derived-content effects require Knowledge and Procedures/Information Review contracts; source selection and freshness thresholds remain with Knowledge and Procedures.
- **Allow public guidance from internal information while restricting source access — Users can benefit from the information without seeing the underlying internal material.** Show the file/source name with the label "internal file" in the public source list; hide the precise citation, source URL, and file access. Keep complete provenance for authorized representative inspection. Internal visibility does not approve information or change its actual review/date metadata.

The [class/sequence model](./model.md) and [logical storage](./database.md) are approved, rendered, and reviewed. The completed combined steps 7–8 review checked all 38 scenarios, rule/ER/table agreement, replacement uploads, internal/public delivery, refresh/removal races, and current owner boundaries. Situation Guidance and Institutions and Branches now link concrete Sources definitions; Situation Guidance preserves exact source/revision references and applies internal-evidence restrictions to public answer/history presentation without rewriting stored originals. No duplicate source, organization, or conversation tables were introduced. Remaining browser/session isolation, physical storage, parsing, identity/revocation consistency, and consuming-domain integrations are implementation contracts, not completed runtime behavior.
