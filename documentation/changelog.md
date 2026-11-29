# Changelog

[Current position](./overview.md) · [Getting started](./getting-started.md)

Entries explain meaningful changes and their reasons. Git preserves exact file versions. This record starts with the current specification increment; it does not reconstruct earlier project history.

## 2026-11-29 — Ignore generated and local artifacts

- **Changed and reason** — Consolidated root ignore rules for build output, dependency/tool caches, browser reports, coverage, credentials, local database binaries, logs and editor state. Removed the AGENTS.md ignore pattern so shared project rules remain versioned. Source, documentation, lockfiles, SQL and Maven Wrapper remain included.
- **Verification** — Git check-ignore confirmed 10 generated/private sample paths are ignored and 11 required paths remain included. No already tracked files match the ignore rules. Diff whitespace check passed. No index removal, commit or push was performed.
- **Recovery** — **Uncommitted.** Reverse only this ignore update and its changelog entry; no application or external state changed.

## 2026-11-29 — Repair Clearify flows, content revisions and project structure

**Status:** Uncommitted.

- **Approved scope and reason** — Applied the user's audit corrections before database work: one frontend, named Clearify routes/pages, replacement feedback component, durable streaming messages, latest complete result, selected-procedure context, truthful source metadata, revision-bound reviews, branch contact projections, bounded votes, content reports and organization/branch assignment scopes.
- **Structure** — Removed the obsolete root frontend after recovering its useful design; stopped only the old dev-server process holding that tree. Removed obsolete numbered page folders, empty app.routes/reviews placeholders, unused source data, dead CSS/configuration and the content-rewriting pipe. Preserved original tests and their compatibility store export. The empty historical Clownphish test remains because changes to existing tests require separate approval.
- **Content** — Source drafts use all usable texts, not the first attachment; empty URL/PDF metadata does not count as ready. `generateProfile` prepares review drafts and does not call AI or fabricate hours/FAQ. Content changes and review decisions commit once, carrying source references, revision, reviewer account ID and history. Public origin and verification are separate; unknown source publication dates remain unknown. The user's newer verification-tag instruction supersedes the older UI preference.
- **Backend** — Separated model adapter, orchestration, preparation, SSE transport and injected infrastructure. Added ordered retrieval ports for database, supplied sources and web; all real adapters remain disabled. No database, scraping or external source processing was implemented. Aligned Java paths/packages while preserving root component scanning.
- **Documentation** — Refreshed root/frontend READMEs, overview, guide and getting-started. Retained Angular 21 as the current implementation baseline. AGENTS.md was explicitly left unchanged at the user's request. Specifications and legacy clarifications were not edited. `.env` was not read or modified.
- **Verification** — 14 backend tests and 40 frontend tests passed. Production Angular build passed without warnings. The repeatable headless Edge flow passed: guest → question → results → refresh → institution → selected procedure → follow-up; incomplete results stayed separate, and desktop/mobile overflow checks passed. Desktop/mobile screenshots were inspected. Docker Compose rebuilt successfully using the pinned runtimes, reran backend verification, and both containers became healthy. Frontend /user/ask and proxied /api/status returned HTTP 200. Git diff whitespace checks passed. Original tests, AGENTS.md, specifications and legacy clarifications are unchanged. Browser/provider tests use simulated SSE; real model compatibility/latency was not retested.
- **Recovery** — Reverse only this uncommitted increment's diff, preserving unrelated work and local `.env`. Browser storage migration retains the old localStorage key and original chats; export local data before downgrading to older clients because new revision/history fields are not understood there. No database or external-state rollback is required. Local dev server now uses the single frontend directory.

## 2026-11-29 — Document frontend structure and current wiring gaps

- **Changed and reason** — Replaced duplicate and outdated frontend README sections with the actual folder structure, linked implementation entry files, setup/test commands, integration boundaries, and catalog provenance explanation. Corrected the frontend path in the root project router. Explicitly documented the empty route definitions, login, and layout files so existing components are not mistaken for working routes. No application files or catalog sources were changed.
- **Verification** — Checked README links and documented paths against the checkout, scripts against package.json, bootstrap/router wiring, and diff whitespace. No runtime tests, build, browser checks, or external source revalidation were performed. The empty route file imported by app.config.ts remains an unresolved application issue.
- **Recovery** — **Uncommitted.** Reverse only this README rewrite, approved project-router path correction, and changelog entry; preserve earlier cleanup and unrelated specification work. No application or external state changed.

## 2026-11-29 — Clarify last-resort contacts and reconcile domain references

- **Changed and reason** — Applied the approved last-resort contact rule in [SG-R20 and its fallback](../specifications/domains/situation-guidance/processes.md#sg-02--explore-and-adapt-guidance-in-context): exhaust usable answers from sources/procedures first; use relevant specified, verified contacts when available, otherwise explain traceable possible contacts and identify them as unconfirmed. Contact details must not be invented. Aligned SG-R06/SG-R07, the SG-02 sequence, existing contact/evidence enforcement, and four additional acceptance scenarios. No tables or Account roles were added.
- **Cross-domain reconciliation** — Routed sourced contact content through Knowledge and Procedures and review outcomes through Information Review. Linked Situation Guidance to IB-05, the organizational class model, and institution/branch table definitions. Refreshed stale empty-domain statements, the retained domain map, Institutions and Branches review status, and the overview. External contracts with the five unspecified domains remain pending.
- **Verification** — Rendered and visually reviewed the changed SG-02 sequence. Checked all 27 Situation Guidance and 31 Institutions and Branches scenario IDs against their database coverage maps, preserved rule IDs, local links/anchors, and consistency of the verified/possible/no-contact branches. The existing contact evidence relationship supports the rule without an ER structure change. No application, database, live retrieval, or model-provider tests were run; this is a specification change.
- **Recovery** — **Uncommitted.** Reverse this increment's rule/sequence/enforcement and scenario additions together with the related references and status updates, preserving unrelated work and prior approved specifications. Diagram previews are ignored and disposable. No application database or external application data changed.

## 2026-11-29 — Rename legacy clarifications and correct requirements navigation

- **Changed and reason** — Added the legacy warning to the clarifications filename and changed the frontend README to route current requirements to MVP decisions and domain specifications instead of the legacy document.
- **Verification** — Confirmed the rename preserves file contents, both replacement links resolve, no references to the old filename remain, and diff whitespace passes. No runtime tests or builds were performed.
- **Recovery** — **Uncommitted.** Reverse only this rename, README correction, and changelog entry; preserve earlier cleanup and unrelated work.

## 2026-11-29 — Specify institution sequences and logical storage

- **Changed and reason** — Added five approved [IB-01 through IB-05 sequences](../specifications/domains/institutions-and-branches/model.md#sequence-diagrams) and a [logical database design](../specifications/domains/institutions-and-branches/database.md) with one ER view and four tables. Defined required institution-wide authority, optional local assignments, Account-provisioning recovery, retry correlation, version/lock coordination, and all-or-none local assignment batches. Reconciled process open-policy/status text with the approved design and refreshed overview status.
- **Verification** — Rendered and visually reviewed all seven class/sequence/ER diagrams, wrapping participant labels for readability. Walked all 31 acceptance scenarios across processes, model, and storage; checked five seven-field contracts, 28 unique rule IDs, exact scenario-map coverage, all ER/table columns, local links/anchors, and current ownership boundaries. Additionally reviewed completed-request replay after later reassignment, conflicting request payloads, lost commit acknowledgements, account creation followed by local failure, and assignment removal during edits. No application, SQL, database concurrency, or live Account integration tests were run; this is a logical specification.
- **Cross-domain findings** — The other five owners still have empty specifications. No duplicate detailed definitions need consolidation. Situation Guidance keeps its conversation tables and external organization references; proposed follow-ups link its references to IB-05 and institution/branch storage and route sourced contacts to Knowledge and Procedures under IB-R07. Those separately coordinated files and the retained domain-map status are not changed by this increment; reference updates require their content proposal/approval. Identity and Access provisioning/role freshness, structured geographic lookup, and physical storage decisions remain explicit open contracts.
- **Recovery** — **Uncommitted.** Reverse this increment's sequence/storage additions and related process-status and overview/changelog edits together, retaining the approved class model, earlier process specifications, and unrelated work. The database document was empty before this increment. Rendering artifacts are disposable and ignored. No application database or external application data changed.

## 2026-11-29 — Mark legacy clarifications and simplify approval prompts

- **Changed and reason** — Marked the root clarifications document **LEGACY DONT TOUCH**, preserving its remaining content. Added the approved chat preference to the root project router so approval requests do not restate or list its approval rules.
- **Verification** — Confirmed the legacy document's content after the marker is unchanged and checked diff whitespace. No runtime tests or builds were performed for this documentation-only change.
- **Recovery** — **Uncommitted.** Reverse only this marker, preference, and changelog entry; preserve earlier documentation cleanup and unrelated work. No application or external state changed.

## 2026-11-29 — Remove duplicate MVP document

- **Changed and reason** — Removed the root MVP duplicate and redirected its references to [MVP decisions](../specifications/decisions.md#mvp-scope), the existing location for MVP scope. Added that location to the root [project router](../AGENTS.md). The decisions and domain specifications remain unchanged by this increment.
- **Verification** — Checked the affected local Markdown links, remaining references to the removed document, and diff whitespace. No runtime tests or builds were performed for this documentation-only change.
- **Recovery** — **Uncommitted.** Reverse only this cleanup's diff to restore the root MVP document, its references, and the router's previous wording. Preserve earlier documentation consolidation and unrelated work. No application or external state changed.

## 2026-11-29 — Consolidate setup and remove duplicate workflows

- **Changed and reason** — Merged environment setup, requirements, runtime versions, Docker commands, local development, and troubleshooting into [getting started](./getting-started.md). Moved setup rationale and a runtime summary into the [overview](./overview.md#local-runtime-and-setup). Combined duplicate AI startup instructions, corrected version descriptions against current configuration, and redirected setup links. Removed the root setup document and root workflow duplicate; [rules/workflows.md](../rules/workflows.md) remains unchanged.
- **Verification** — Checked documentation links, removed-file references, migrated sections, current runtime configuration, and diff whitespace. Confirmed the rules workflow file is byte-for-byte unchanged. No runtime tests, builds, live provider requests, or browser checks were performed for this documentation-only change.
- **Recovery** — **Uncommitted.** Reverse only this consolidation's diff to restore the root documents and their previous links; preserve the earlier AI documentation consolidation and unrelated specification work. No application, database, or external state changed.

## 2026-11-29 — Consolidate AI documentation

- **Changed and reason** — Merged AI behavior, boundaries, and next steps into the [overview](./overview.md#ai-chat-behavior-and-boundaries), setup/API/verification instructions into [getting started](./getting-started.md), and the original AI history into this changelog so these documents share the existing project documentation structure. Corrected moved frontend paths, used Maven Wrapper commands, refreshed outdated AI status, and redirected the setup reference. Removed the two standalone AI documents after migrating their content.
- **Verification** — Checked migrated content, local Markdown file links, remaining references to the removed guides, and diff whitespace. Inspected Compose configuration, the frontend manifest/proxy, and the backend request/stream contract for setup consistency. No runtime tests, builds, live provider requests, or browser checks were performed for this documentation-only change. Original AI test/build results remain historical below.
- **Recovery** — **Uncommitted.** Reverse only this consolidation's diff, restoring both standalone AI guides and their previous setup reference together. Preserve pre-existing overview/changelog edits and unrelated domain specification work. No application, database, or external state changed.

## 2026-11-29 — Streaming chat adapter

**Status:** Uncommitted in the original AI record. The verification below is historical and was not rerun during documentation consolidation.

### Change and reason

Replaced fixed responses in `MvpStore.send` with the backend's `POST /api/chat/stream`.
The current floating chat and results view consume model output incrementally, retain
browser history and branch navigation context, show errors, and support cancellation.
New AI conversations do not reuse keyword-selected seed procedures as search results.

Added the server-only provider adapter, bounded history/output, four concurrent slots,
overall timeout, sanitized errors and time-to-first-content metrics. Disabled Nginx
stream buffering and wired Compose environment variables. The provider is configurable
because the hackathon's exact model ID and protocol are not yet confirmed.

Removed concatenated scaffold variants from frontend entry points and JSON configuration.
Kept the existing Angular 21 application and dependency lockfile. Without this repair,
duplicate JSON documents and component declarations prevented a valid build.

### Boundaries

No database, live web retrieval, business authentication or external changes were added.
No real API key was read or saved. No live provider request or real latency benchmark
was performed. Full retrieval and institution recommendations remain a later increment.

### Verification

Backend integration tests exercise a local provider, content streaming, private reasoning
filtering, safe provider errors, request validation, truncation and a stalled-body timeout.
Frontend tests cover chunked UTF-8/SSE, termination, persistence, errors, duplicate sends,
cancellation and the existing reviews/catalog functionality. The original final check results are retained below.

### Recovery

The original record described these changes as uncommitted. Restore only this increment's files or reverse its diff, preserving
unrelated work. Do not revert the entire checkout. Remove `CLEARIFY_AI_*` from the backend
environment to disable AI access; recreate the backend container after changes. This does
not delete browser chats. No database migration or external rollback is needed.

### Related files

- [Integration/setup guide](./getting-started.md)
- [Backend adapter](../src/main/java/tuke/sk/clearify/chat/AiChatService.java)
- [Frontend transport](../src/main/java/tuke/sk/clearify/frontend/src/app/services/chat.client.ts)
- [Frontend store](../src/main/java/tuke/sk/clearify/frontend/src/app/services/mvp.store.ts)

### Originally recorded final check results

- Maven: 10 tests passed (8 chat integration cases and 2 application smoke cases).
- Frontend: 21 tests passed.
- Angular production build passed without warnings.
- Git diff whitespace check passed.
- Live hackathon API and browser visual inspection were not performed.

## 2026-11-29 — Model institution hierarchy and representative authority

- **Changed and reason** — Added the approved [Institutions and Branches class model](../specifications/domains/institutions-and-branches/model.md), covering Institution, Branch, main and branch assignments, and external Account identity. Documented cardinalities, scope inheritance, assignment removal, and external ownership. Refreshed process and overview status to reflect the approved grouping of workflow steps 4–6 and 7–8.
- **Verification** — Rendered and visually reviewed the class diagram using the existing local Mermaid tooling and a separate browser profile in ignored `.cache/`. Checked concept coverage and cardinalities against IB-01 through IB-05, rule references, local links and anchors, and the current states of the other domains. Confirmed database.md remains empty. No runtime, sequence, ER, or database execution checks were performed; those views await the combined proposal and approval.
- **Recovery** — **Uncommitted.** Reverse this model addition and its associated process-status and overview/changelog updates together, preserving approved processes and unrelated work. The model file was previously empty; ignored rendering files are disposable. No application database or external application data changed.

## 2026-11-29 — Specify all institution and branch processes

- **Changed and reason** — Added the five approved [IB-01 through IB-05 specifications](../specifications/domains/institutions-and-branches/processes.md), with seven-field contracts, main flows, 28 rules, ownership boundaries, open contracts, and 31 acceptance examples. Recorded temporary unassigned branches under main representative control, reuse of existing Accounts, and the boundary between direct organizational edits and sourced/reviewed content. Updated the overview to identify the class-model proposal as the next step.
- **Verification** — Checked the five process contracts, unique process/rule/scenario IDs, referenced rule ranges, scenario counts, local links and anchors, and consistency with the approved hierarchy and Situation Guidance's branch-membership/privacy requirements. Read the available Identity and Access state; account integration remains an open contract. No runtime, database, or diagram checks were performed; model and database documents remain unchanged.
- **Recovery** — **Uncommitted.** Reverse the detailed process additions and their related overview/changelog updates together, retaining the previously approved scope and unrelated work. No database or external application state changed.

## 2026-11-29 — Select institution and branch processes

- **Changed and reason** — Recorded the approved [IB-01 through IB-05 process scope](../specifications/domains/institutions-and-branches/processes.md) and representative hierarchy. ADMIN creates institutions and their main representatives; main representatives manage their institutions and branches, create branch representatives, and control assignments. Updated the overview to identify the combined detailed-process proposal as the next increment. External submissions are outside scope.
- **Verification** — Cross-checked the approved chat scope against the MVP, domain map, and Situation Guidance's institution/branch references and membership-validation requirement. Checked the process list, status wording, and local links. Identity and Access remains unspecified; account creation is explicitly a pending dependency. No runtime or diagram checks were performed; detailed processes and diagrams are not yet approved.
- **Recovery** — **Uncommitted.** Reverse this process-scope addition and its associated overview/changelog update together, preserving unrelated and separately coordinated work. The institution process document was previously empty. No database or external application state changed.

## 2026-11-29 — Agree domain specification order

- **Changed and reason** — Updated the [overview](./overview.md#domain-specification-order-and-coordination) with the approved domain order, the separate Situation Guidance work, and this chat's focus on the Institutions and Branches process proposal. Recorded the missing Identity and Access contract as a dependency rather than assuming it is complete.
- **Verification** — Read the domain map, workflow, MVP decisions, available Situation Guidance specifications, and the other domains' specification files. Confirmed the Institutions and Branches and Identity and Access files are empty and checked the added local links. No runtime or diagram checks were performed; this change records planning and coordination only.
- **Recovery** — **Uncommitted.** Remove this overview section and its corresponding changelog entry to reverse this documentation increment. Preserve unrelated changes and the separate Situation Guidance work. No database or external application state changed.

## 2026-11-29 — Specify guidance sequences and logical storage

- **Changed and reason** — Applied the approved combined workflow steps 4–6: added three [process sequences](../specifications/domains/situation-guidance/model.md#sequence-diagrams) and a [logical storage design](../specifications/domains/situation-guidance/database.md) with three ER views, 13 tables, constraints, and transaction rules. Covered retries, owner/version checks, source evidence, changed historical guidance, and deletion during external generation. Refreshed process, domain-map, and overview status.
- **Verification** — Rendered and visually reviewed the three sequences and three ER views, preserving the two reviewed class views. Corrected a Mermaid label separator and shortened an overlapping branch label. Checked all 23 acceptance examples across process/model/storage, all 28 rule references, table/ER correspondence, local links, and the six other domains' 18 currently empty specification files. Verified that retry deduplication precedes version-conflict rejection for an already completed request. No executable SQL, runtime, or database concurrency tests were run; this is a logical specification.
- **Cross-domain findings** — No existing detailed definitions to consolidate or concrete external process/class/table IDs to link yet. Required owner contracts are recorded as pending, including stable identity/content references, source/review dates and revision markers, and consistency when review changes race with guidance. No other domain's specification was changed.
- **Recovery** — **Uncommitted.** Review and reverse the sequence/storage addition and its related status updates together, preserving the earlier approved process and class specifications and unrelated work. The database document was empty before this increment. No application database or external application data changed.

## 2026-11-29 — Model conversations and personalized guidance

- **Changed and reason** — Added the approved [Situation Guidance class model](../specifications/domains/situation-guidance/model.md) in two views: conversations/context/privacy and guidance/procedures/supporting information. Documented responsibilities, cardinalities, lifecycle, and external ownership. Recorded the user's instruction to combine workflow steps 4–6 into one proposal and approval for sequences, the ER diagram, and table definitions with enforcement and transaction rules. Refreshed process, domain-map, and overview status.
- **Verification** — Rendered and visually reviewed both Mermaid diagrams, shortened diagram notes for readability, and checked coverage against SG-01 through SG-03 and local links. Rendering tools and previews are in ignored `.cache/`; project dependencies were not changed. No runtime or database checks were performed.
- **Recovery** — **Uncommitted.** Review and reverse this model addition and its related status updates together, preserving the approved process specifications and unrelated work. No database or external application data changed.

## 2026-11-29 — Specify saved conversation continuation

- **Changed and reason** — Added the approved [SG-03 specification](../specifications/domains/situation-guidance/processes.md#sg-03--resume-a-saved-conversation) for account-owned history, continuation with current information, change notices, privacy, and owner deletion. Marked all three Situation Guidance process specifications approved and refreshed domain-map and overview status. Model, diagrams, and database design remain pending approval.
- **Verification** — Checked local links, process/rule/scenario identifiers, and consistency with the approved retention, privacy, and historical-guidance rules. No runtime or diagram checks were performed; this increment changes specifications only.
- **Recovery** — **Uncommitted.** Review and reverse the SG-03 addition and its related status updates together; preserve SG-01, SG-02, and unrelated work. No database or external application state changed.

## 2026-11-29 — Specify contextual guidance and contact fallback

- **Changed and reason** — Added the approved [SG-02 specification](../specifications/domains/situation-guidance/processes.md#sg-02--explore-and-adapt-guidance-in-context) for institution and procedure details, contextual follow-up, and personalized checklists. When a suitable baseline is missing, require internet search and scraping before suggesting contacts associated with the closest relevant information or subject group, with an explanation of why each may help. Refreshed domain-map and overview status. SG-03 remains pending detailed approval.
- **Verification** — Checked local links, process/rule/scenario identifiers, and consistency with SG-01 and the approved domain boundaries. No runtime or diagram checks were performed; this increment changes specifications only.
- **Recovery** — **Uncommitted.** Review and reverse the SG-02 addition and its related status updates together; preserve the earlier SG-01 specification and unrelated work. No database or external application state changed.

## 2026-11-29 — Specify initial situation guidance

- **Changed and reason** — Added the approved Situation Guidance process list and [SG-01 specification](../specifications/domains/situation-guidance/processes.md#sg-01--get-guidance-for-a-life-situation) to define the initial guidance outcome, clarification behavior, information dates, guest access, and conversation privacy. Refreshed domain-map status and the project overview. SG-02 and SG-03 remain pending detailed approval.
- **Verification** — Checked process and rule identifiers, local links, and consistency with the approved scope and chat clarifications. No implementation, runtime, or diagram checks were performed; those artifacts are not part of this increment.
- **Recovery** — **Uncommitted.** Review and reverse this specification increment and its related status updates together. The process file and changelog were empty before this increment. No database or external application state changed.
