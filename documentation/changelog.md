# Changelog

[Current position](./overview.md) · [Getting started](./getting-started.md)

Entries explain meaningful changes and their reasons. Git preserves exact file versions. This record starts with the current specification increment; it does not reconstruct earlier project history.

## 2026-11-29 — Clarify faculty and simplify TUKE directory procedures

- **Changed and reason** — Added a required editable faculty field beside the school in bachelor's clarification, prefilled with FEI for the presentation. Faculty is retained in the conversation and results, used in the TUKE card/steps and copied into the editable PDF faculty field by profile autofill. An already manually edited form faculty is preserved. Removed the vague attachments item; the FEI case shows concrete documents and links to the current official II-degree admission conditions. Default TUKE browsing now shows five empty, title-only procedure entries instead of automatically expanding one complete procedure. The selected presentation detail and explicit selected-procedure routes retain their detail behavior.
- **Verification** — `npm run verify` passed 53 unit tests, Angular production build and all five browser flows. The added faculty check covers required input, refresh persistence, recommendation context, actual exported PDF field values, absence of the vague attachments placeholder, five title-only TUKE catalog entries and mobile overflow. New test setup waits explicitly for lazy route rendering; established tests were unchanged. Faculty input updates the submit-button state immediately. Public FEI requirements were checked against the currently linked 2027/2028 conditions. After rebuilding only the frontend, an isolated browser verified the actual localhost:8080 app shows five empty TUKE procedure titles and transfers the entered faculty into the form; the directory layout was visually inspected. No backend tests or physical printing were rerun because PDF geometry and backend code were unchanged.
- **Use and recovery** — **Uncommitted.** Refresh only the local Docker frontend with `docker compose up --build --no-deps --wait frontend`, then reload the browser. Open a new bachelor's scenario to supply faculty; older saved conversations have no invented faculty. Title-only catalog entries are presentation placeholders and are not inserted as approved database procedures. No backend/database, environment file, commit or push changes.

## 2026-11-29 — Connect directory browsing and normal-detail contacts

- **Changed and reason** — Unified the verified Popradská, Moldava and FEI TUKE contacts in one frontend source. Both presentation cards and normal institution details use the concrete contacts. Normalization replaces only exact old, unreviewed initial contact placeholders with their known seed source, preserving custom edits, rejected/reviewed content, old sources, conversations and drafts. Catalog version remains unchanged; no blanket storage reset is needed. Hover on **Nájsť info** retains the current page; clicking its desktop trigger opens all institutions. Category links filter the directory with a visible selected filter and count. The Cudzinci topic lists existing relevant employment, university and insurance institutions rather than requiring a separate institution type. Mobile navigation closes after selection.
- **Verification** — `npm run verify` passed 53 unit tests, Angular production build, the prior chat/presentation/PDF browser checks and the added directory browser flow. All six categories, FAQ, all-institution browsing, real normal-detail contacts and mobile menu closure/overflow passed. Three new contact-restoration tests verify original placeholders are repaired without overwriting edited, withdrawn, approved or later-revision facts, or losing chats/forms/source evidence. The new directory test reproduced the same-pointer hover reopening defect; fixed implementation without altering tests. Existing test files and AGENTS.md remain unchanged. `git diff --check` passed. After refreshing only the frontend service, a separate isolated browser verified the actual running app on localhost:8080: all-institution listing, the Schools category and both real normal-detail contacts passed.
- **Use and recovery** — **Uncommitted.** The existing local frontend on port 8080 was identified by its Compose working-directory label; its service is refreshed with `docker compose up --build --no-deps --wait frontend`. Backend and database are not recreated. A browser refresh loads the new bundle and safely restores the known initial contact placeholders. Reverting source does not erase already saved updated contacts; no database or environment-file change is involved.

## 2026-11-29 — Make form export visible beside profile autofill

- **Changed and reason** — Added a primary **Exportovať PDF** action next to **Doplniť z profilu**, where the user requested it. It downloads the current filled official form through the existing PDF export. Bottom download/print controls remain available for the long form. No test was modified.
- **Verification** — Angular production build and the existing PDF download/print browser acceptance check passed (`npm run test:pdf`).
- **Recovery** — **Uncommitted.** Rebuild the frontend to see the new action. No backend, database or saved-form data changed.

## 2026-11-29 — Export real filled forms and replace presentation contact placeholders

- **Changed and reason** — Added actual phone/email contacts for the Popradská and Moldava employment workplaces and the explicitly named FEI TUKE study department, with clickable links and official directories. Added browser-only download and print of real official employment, VšZP and ministry II-degree university forms. Preserved original templates/pages; converted the unmodified current employment DOCX to PDF. Added Unicode font embedding, canonical editable fields, safe field fitting, validation and visible errors. Missing fields, signatures and declarations are not invented. TUKE's electronic-submission requirement is shown next to the general official PDF template. Pinned PDF dependencies and bundled source/hash/license metadata keep the presentation independent of outside downloads. No backend or external form submission is involved.
- **Verification** — `npm run verify` passed all 50 unit tests, Angular production build, unchanged ordinary chat and presentation browser flows, and the new real-PDF browser acceptance flow. Downloaded three actual filled PDFs, reopened them to check all original pages, canonical values and diacritics, and verified a print preview window with zero backend calls. Pypdf independently checked canonical fields against page widgets and appearance streams (7 employment, 16 university and 13 insurance populated widgets). Rendered all ten pages and visually inspected the layout. Fixed VšZP's inherited appearance settings and university field/date-cell geometry without weakening tests. Earlier test files and AGENTS.md remain unchanged. The fontkit/pako CommonJS build warning is documented; physical printing and backend tests were not run for this frontend-only change.
- **Use and recovery** — [PDF export instructions](./pdf-forms.md). **Uncommitted.** Rebuild the frontend to deploy. No real application was submitted, no root environment file was read or changed, no database was migrated and no commit/push was made. Public blank templates are versioned; test PDFs containing fictional values remain ignored artifacts. Reverting the export UI does not require clearing existing conversations or form drafts.

## 2026-11-29 — Add the two approved presentation flows

- **Changed and reason** — Added explicit local frontend scenarios for leaving secondary school and the summer after a bachelor's degree, as approved to make the hackathon presentation independent of model availability. Secondary school asks for clarification before showing two employment-office workplaces. The bachelor's entry opens an accessible native dialog for school and continuing studies, then shows TUKE and VšZP with conditional content. Results use white institution cards and existing category colors. Details preserve the 60/40 layout and add editable form preparation, official source/form links and profile autofill. Fictional profile values and per-conversation form drafts survive refresh. Ordinary streaming chat remains unchanged outside these explicit entry points.
- **Approved scope exception** — The user approved changes to the previously frozen frontend and local form autofill for these scenarios. This narrowly supersedes the earlier no-custom-scenarios / deferred-autofill instruction for presentation purposes; no backend approval, real identity or external form submission is claimed. Institution cards represent actual workplaces. Public facts have source links and the check date; representative approval is not fabricated.
- **Verification** — `npm run verify` passed 45 unit tests (40 unchanged plus five new), the Angular production build, the unchanged ordinary question/results/detail/follow-up browser test and the added presentation acceptance flow. Both bachelor branches, clarification refresh, office details, profile autofill, edited forms after refresh, follow-up and mobile overflow passed with zero API calls. Visual inspection of result/detail screenshots passed. The new browser test exposed delayed form rendering and an ambiguous select label; implementation fixes resolved both without changing assertions. Original test files and package lock remain unchanged. `git diff --check` passed. Backend code was untouched in this frontend increment; backend and live-provider checks were not rerun.
- **Use and recovery** — See [presentation instructions](./presentation-scenarios.md). Rebuild the frontend image to use it in an existing Docker stack. **Uncommitted.** No commit, push, database migration or root environment edit was made. Local presentation fields are additive; undoing this change does not require deleting existing chat/review storage. Existing application containers were not restarted by this increment.

## 2026-11-29 — Implement source ingestion and exact upload confirmation

- **Changed and reason** — Added the replaceable Tika extractor and Firecrawl search/scrape/manual-browser adapters. Implemented private file staging, bounded extraction, model interpretation and correction, immutable GrillMe upload decisions, exact-target admission, historical replacements, scoped metadata/originals and safe attribution. Added source capture/removal history and durable owner handoff receipts. Flyway V3 preserves the approved domain ownership. Manual browser handles belong to one account and server session and expire within five minutes. Accepted upload interpretations do not approve reusable claims.
- **Verification** — The final PostgreSQL runner passed 82 tests with five real-parser tests explicitly skipped. A separate pinned Tika 4.2.0 container passed those five TXT/DOCX/PDF/limit tests: 87 distinct backend tests passed across the two runs. New expectations derive from source/review specifications and include exact-target correction, retries, authority loss, races, private originals, and production adapters against isolated HTTP providers. Existing tests were not edited. Initial Tika startup/metadata and Spring wiring defects were fixed in implementation. All 40 existing frontend tests, Angular production build and the guest question/results/refresh/detail/follow-up browser flow passed again.
- **Deployment verification** — An isolated four-service Compose project built and became healthy. Bootstrap ADMIN login, institution/representative creation, representative login, a 70 KB multipart upload through Nginx and real Tika extraction passed. Missing AI configuration returned an explicit pending preparation failure; the staged original was denied anonymously. Frontend loading passed. Only this temporary project's containers, images and volume were removed. The original frontend tree and AGENTS.md are unchanged.
- **Boundaries** — Real hackathon-model calls, live Firecrawl and human login were not exercised. The frontend remains unchanged and is not wired to the new APIs. Ordinary knowledge/profile/procedure generation, claim review (IR-02), sourced chat retrieval/history and feedback persistence remain pending. Durable handoffs are reconciled by retrying preparation; no background scheduler is claimed. See [Sources API](./sources-api.md) and [setup](./getting-started.md#tika-firecrawl-and-source-upload-review).
- **Recovery** — **Uncommitted.** Preserve application data and use forward corrective migrations rather than changing an applied migration or deleting the volume. Root `.env` and real provider credentials were not read or changed. Integration keys belong only in the ignored local environment. No commits or pushes were made.

## 2026-11-29 — Persist identity and organizational onboarding

- **Changed and reason** — Added PostgreSQL 18.7 to Compose with a retained local volume, Spring JDBC and explicit Flyway initialization. Implemented IA sessions/authentication and IB onboarding, branches, assignment scope, optimistic revisions, recoverable account provisioning, atomic delegation, and safe API errors. The seven core tables follow the approved domain designs; a second migration adds claim leases/tokens for crash recovery. Database-disabled isolated chat runs preserve their prior behavior. Added optional first-start accounts without resetting existing credentials. Frontend files, AGENTS.md, and existing tests remain unchanged.
- **Verification** — `scripts/Test-Database.ps1` passed Maven Wrapper verify with 45 tests, no failures/skips, against disposable PostgreSQL 18.7. Both Flyway migrations executed. New tests derive expectations from IA/IB rules and acceptance cases, including full HTTP onboarding/delegation, fixed expiry, current roles, concurrent edit conflicts, all-or-none assignment batches, completed retries after later changes, and account reuse after forced registration failure. The initial guest error-dispatch defect was fixed without weakening assertions. `npm run verify` passed all 40 existing frontend tests, Angular build, and the simulated guest question/results/detail/follow-up flow with mobile overflow checks.
- **Deployment verification** — A separate temporary Compose project built and started PostgreSQL, backend and unchanged frontend on ephemeral ports. Health checks, both migrations, bootstrap ADMIN sign-in through Nginx, public directory and frontend loading passed. Only that temporary project and its volume/images were removed; the existing application and root `.env` were untouched. Checked 141 local documentation links and diff whitespace.
- **Boundaries** — This is the first connected persistence increment, not the complete MVP. No live hackathon or Firecrawl request was made. Tika/web capture, source/knowledge/GrillMe persistence, private saved guidance, and feedback remain pending. The unchanged frontend is not wired to the new identity/organizational APIs.
- **Recovery** — **Uncommitted.** Reverting source does not roll back a retained PostgreSQL schema or accounts. Keep the named application volume; use forward corrective migrations or restore a separately made backup for data recovery. Test containers used independent tmpfs storage and were removed by the test runner. Local `.env` and secrets were not read or changed by implementation scripts.

## 2026-11-29 — Record approved backend technology and account policies

- **Changed and reason** — Replaced the five technical TODO entries in decisions.md with the approved PostgreSQL/JDBC/Flyway, hackathon-model, replaceable Tika, Firecrawl, API, and session choices. Settled main-representative account reuse, initial passwords, and exact document-format support in the owning identity/source specifications. Authenticated web sources remain required. Preserved domain ownership, logical tables, diagrams, and frontend files.
- **Verification** — Cross-checked the decisions against IA-01/IA-02, IB-R20, SRC-01/SRC-02, and the user's confirmations. The earlier database foundation compiles and all 14 existing backend tests pass; no existing test was edited. Live PostgreSQL migrations and the new domain flows remain unverified. Documentation links and diff whitespace are checked separately.
- **Open work** — Implement the approved backend flows incrementally. Actual integration, private browser-session isolation, parser limits, and source/review consistency are not supplied by this documentation change. Feedback edit policies remain open and are not silently selected here.
- **Recovery** — **Uncommitted.** Reverse this decision/identity/source clarification and associated status entry together. Earlier PostgreSQL foundation files remain a separate in-progress increment; no database was created or migrated by this change. No secrets or external accounts were changed.

## 2026-11-29 — Close the approved MVP domain analysis

- **Changed and reason** — Marked the approved MVP analysis complete in the overview and domain map. Recorded the MVP scope and domain specifications as the primary sources of truth. Updated stale owner and completion references in Situation Guidance and Institutions and Branches.
- **Verification** — Checked all 21 domain files across seven domains. They contain 23 processes, 153 acceptance scenarios, and 46 diagrams. Rechecked local links and diff whitespace. Runtime integration and physical persistence remain open.
- **Recovery** — **Uncommitted.** Reverse the status, authority wording, and stale-reference corrections together.

## 2026-11-29 — Complete the minimum identity and feedback specifications

- **Changed and reason** — Linked institution onboarding and branch delegation to the account provisioning and retry contracts. Linked Situation Guidance, Sources, Knowledge and Procedures, and GrillMe to current account and role checks. Linked manual feedback reports to scoped handling and IR-02. Marked both domains done for their approved minimum MVP scope.
- **Verification** — Checked cross-domain links and anchors, ownership boundaries, and diff whitespace. Physical storage and runtime integration remain pending.
- **Recovery** — **Uncommitted.** Reverse the consumer links and status updates together, preserving the approved process, model, and storage specifications.

## 2026-11-29 — Model and define storage for identity and feedback

- **Changed and reason** — Added one class view, two sequences, and one ER view per domain. Identity and Access uses three logical tables for Accounts, sessions, and retryable representative provisioning. Feedback and Reputation uses four logical tables for ratings, written reviews, current votes, and manual reports. Updated the overview and domain map.
- **Verification** — Rendered and inspected all eight diagrams. Checked four processes, 12 rules, 13 scenarios, seven table definitions, local links and anchors, and diff whitespace. Consumer cross-references remain for workflow step 8. Physical storage and runtime integration remain pending.
- **Recovery** — **Uncommitted.** Reverse the model and storage additions and related status entries together.

## 2026-11-29 — Specify minimum identity and feedback processes

- **Changed and reason** — Added two [Identity and Access processes](../specifications/domains/identity-and-access/processes.md) for demo email/password sign-in and representative provisioning, and two [Feedback and Reputation processes](../specifications/domains/feedback-and-reputation/processes.md) for binary ratings, guided procedure reviews, review votes, and manual report handling. Recorded planned Google and Facebook sign-in and the Slovak [post-MVP engagement ideas](../specifications/decisions.md#post-mvp-user-engagement), including the email rating that opens a guided review with the choice preselected. Updated the overview and domain map.
- **Verification** — Checked the four process contracts, 12 rules, 13 acceptance scenarios, links, and diff whitespace. The models, logical storage, and runtime integration remain pending.
- **Recovery** — **Uncommitted.** Reverse the two process additions, the decisions entries, and their progress updates together.

## 2026-11-29 — Complete the GrillMe MVP specification

- **Changed and reason** — Linked Sources to IR-01 and exact upload confirmation, Knowledge and Procedures to IR-02 decision ordering and retry identity, and Situation Guidance to review outcomes and the current verification status supplied by Knowledge and Procedures. Updated the overview and domain map to mark the approved MVP scope done.
- **Verification** — Checked cross-domain links, ownership, and diff whitespace. Runtime integration remains pending.
- **Recovery** — **Uncommitted.** Reverse the consumer links and status updates together while retaining the approved GrillMe processes, diagrams, and logical design.

## 2026-11-29 — Specify the minimum GrillMe model and storage

- **Changed and reason** — Added the approved [model and two sequences](../specifications/domains/information-review/model.md) and [three-table logical design](../specifications/domains/information-review/database.md). Sessions track exact current targets and setup versions. Decisions retain reviewer, time, and target and support repeat delivery with a stable identity. The design specifies per-target ordering for competing decisions.
- **Verification** — Rendered and inspected four diagrams. Checked seven rules, ten acceptance cases, three storage definitions, local links, and diff whitespace. Consumer cross-references remain for workflow step 8. Runtime integration and physical persistence remain pending.
- **Recovery** — **Uncommitted.** Reverse the model and storage additions and their status updates together.

## 2026-11-29 — Clarify the upload GrillMe outcome

- **Changed and reason** — Aligned IR-01, Sources, and Knowledge and Procedures with the approved clarification flow. The reviewer works through misunderstandings and contradictions with the model. Knowledge and Procedures saves the confirmed resolutions with the exact file revision for reuse within its institution or branch after admission. Unconfirmed reviews stay pending. Sources retains the exact-target admission check, and IR-02 continues to handle rejection of reusable claims and procedures.
- **Verification** — Rendered the four updated sequence diagrams and checked rules, scenarios, admission states, and diff whitespace. Runtime integration remains pending.
- **Recovery** — **Uncommitted.** Reverse the clarification edits and corresponding overview entry together.

## 2026-11-29 — Specify the minimum GrillMe scope

- **Changed and reason** — Specified [two MVP processes](../specifications/domains/information-review/processes.md) for immediate staged-file review and reusable claim or procedure review. Both bind decisions to exact targets and retain the reviewer and actual date. Updated the overview and domain map. Admin-managed setup applies to both processes. The settings UI, feedback queue, scheduler, and reminders are deferred.
- **Verification** — Checked both process contracts, seven rules, ten acceptance scenarios, links, and diff whitespace. Runtime integration and storage remain pending.
- **Recovery** — **Uncommitted.** Reverse the GrillMe processes and corresponding progress entries together.

## 2026-11-29 — Complete the Knowledge and Procedures specification

- **Changed and reason** — Linked Sources to the approved upload interpretation and event contracts, Institutions and Branches to sourced profile and contact ownership, and Situation Guidance to reusable revisions, freshness, and change markers. Aligned SG-R03, SG-R04, and their acceptance examples so current guidance and history keep the actual last verification date after expiry and show current status separately. Marked the approved [Knowledge and Procedures specification](../specifications/domains/knowledge-and-procedures/processes.md) done in the overview and domain map.
- **Verification** — Checked 37 cross-domain anchor references and reviewed date precedence, expiry, and unknown-date cases across the Guidance documents. Checked that source admission, organizational records, review decisions, and private messages retain their existing owners. This increment changed documentation text and links. Runtime integration remains pending.
- **Recovery** — **Uncommitted.** Reverse this cross-reference and status increment together, preserving the earlier approved processes, diagrams, and logical designs.

## 2026-11-29 — Specify Knowledge sequences and logical storage

- **Changed and reason** — Added the approved four [process sequences](../specifications/domains/knowledge-and-procedures/model.md#process-sequences) and [nine-table logical design](../specifications/domains/knowledge-and-procedures/database.md), with three ER views, constraints, rule-enforcement mapping, and five transaction paths. Covered exact staged interpretations/current registration, immutable content/evidence, source-owned admission, authoritative review projections, recoverable event delivery/deduplication, current selection, and protected consumer metadata. Recorded the approved ADMIN global freshness default/institution overrides and calendar-month/end-of-month expiry in the decision record. Updated domain/project progress; consumer edits remain for separately approved step 8.
- **Verification** — Rendered and visually reviewed all seven new diagrams; corrected Mermaid label punctuation and rerendered final sequence exception branches. Walked all 32 approved scenarios against processes/classes/sequences/storage, plus stale/wrong-target review, authority loss, pending replacements, source removal, event replay/crash recovery, cross-revision evidence, internal disclosure, and month-end policy evaluation. Automated documentation checks passed for 28 unique rules, 32 scenarios, all nine ER/table definitions and selected columns, 39 local links/anchors, and whitespace. The month-end example was checked with calendar-month arithmetic. All ten domain diagrams are reviewed. No application tests, physical database checks, or owner integrations were executed; specifications only.
- **Open integration contracts** — Information Review decision/order/date precision and history, identity/assignment revocation consistency, Sources registration/admission delivery, and physical persistence/transport remain with their owners. Existing Situation Guidance SG-R03/SG-R04 wording needs the settled expiry-date alignment; Sources/Guidance stale pending-owner descriptions need concrete KP references. These are the proposed final cross-domain increment, not silently applied consumer edits.
- **Recovery** — **Uncommitted.** Reverse the sequence/database additions, related process/model status edits, two freshness decision entries, and corresponding overview/domain-map/changelog changes together. Preserve the approved class/process increment and unrelated work. No runtime/database or external application data changed; diagram artifacts are local and ignored.

## 2026-11-29 — Model Knowledge and Procedures concepts

- **Changed and reason** — Added the approved [class model](../specifications/domains/knowledge-and-procedures/model.md) in three focused views: reusable knowledge and procedural content, institutional scope/freshness, and staged interpretations with external source/review ownership. Updated process, overview, and domain-map status. Four sequences and database design await the grouped steps 4–6 proposal.
- **Verification** — Rendered and visually inspected all three Mermaid views. Checked process/rule references, cardinalities, internal-source restrictions, exact upload targets, freshness/history separation, institutional boundaries, and local links. The four approved processes retain 28 rules and 32 scenarios. No runtime tests or database checks were needed or performed for this documentation increment.
- **Recovery** — **Uncommitted.** Reverse this class-model increment and its related status edits together, preserving approved process content and unrelated work. Only specifications/documentation and ignored local diagram artifacts changed; no application or external data changed.

## 2026-11-29 — Specify all Knowledge and Procedures processes

- **Changed and reason** — Added the four approved [KP-01 through KP-04 specifications](../specifications/domains/knowledge-and-procedures/processes.md) with seven-field contracts, main flows, 28 rules, and 32 acceptance scenarios. Covered exact staged-file interpretation/immediate GrillMe, eligible institution information, own-institution procedures and sourced baseline checklists, source-selection tiers, branch-local precedence, last-resort contacts, review/source revisions, and visible expired verification with its actual last date/history. Refreshed overview/domain-map status.
- **Verification** — Checked process/rule/scenario IDs, all four contract structures, ownership reuse against Sources/Institutions/Situation Guidance, exact upload-versus-ordinary-use distinctions, and local links/anchors. Identified SG-R03/SG-R04 consumer display alignment as a required later cross-domain update rather than reopening the already settled expiry rule. Model/database remain unspecified. No runtime, database, diagram, source retrieval, or provider tests were performed.
- **Open contracts** — Interpretation/review target and callback identities, source-change idempotency, content/review revision markers, exact monthly expiry calculation, transaction boundaries, and consumer metadata delivery await the approved model/storage proposals and owning-domain integrations. Neither file admission nor historical approval is copied onto unrelated/new content.
- **Recovery** — **Uncommitted.** Reverse this detailed-process addition and its related overview/domain-map/changelog updates together, preserving the earlier approved process scope/context and unrelated work. No application database or external application data changed.

## 2026-11-29 — Select Knowledge and Procedures MVP processes

- **Changed and reason** — Recorded the approved [KP-01 through KP-04 scope](../specifications/domains/knowledge-and-procedures/processes.md#mvp-processes) for source interpretation/institution information, institutional procedures/checklists, applicable knowledge supply, and revision/freshness maintenance. Linked existing source/event, organizational scope, review, guidance, and feedback ownership rather than duplicating those definitions. Detailed processes will be proposed together.
- **Verification** — Checked process IDs, scope/outcome coverage, current upload gate, source-selection order, institutional authoring, freshness behavior, dependency ownership, and local link targets. No runtime, diagram, or database checks were performed; model/database remain unspecified.
- **Recovery** — **Uncommitted.** Reverse this scope/dependency addition and its associated overview/domain-map/changelog status updates together, preserving earlier approved context and unrelated work. No application database or external application state changed.

## 2026-11-29 — Record settled Knowledge freshness behavior

- **Changed and reason** — Recorded the already agreed [Knowledge and Procedures freshness context](../specifications/domains/knowledge-and-procedures/processes.md#approved-context-for-the-process-proposal): monthly initial ADMIN-configured expiry marks information not currently verified, retains the actual last verification date and approval history, and does not itself hide information or make it false. Kept new/replacement upload admission distinct and marked the corresponding consumer display alignment for cross-domain review. Removed obsolete uncertainty about this behavior from current status.
- **Verification** — Checked consistency with the user's confirmed expiry/upload-gate distinction and document links. No runtime, diagram, or database checks were performed; the domain's process scope is still being proposed.
- **Recovery** — **Uncommitted.** Reverse this freshness-context/status entry and associated overview wording together, preserving the approved upload-gate correction and unrelated work. No application database or external application data changed.

## 2026-11-29 — Clarify feature gaps and unit testing

- **Changed and reason** — Updated [Implement one feature](../rules/workflows.md#implement-one-feature) to omit unspecified details that are not crucial to the system and log each gap and deferral reason here. Crucial missing or conflicting details require user clarification before affected behavior is implemented. Explicitly require creating and running unit tests through the existing [Unit testing workflow](../rules/workflows.md#unit-testing).
- **Verification** — Checked the workflow diff, linked file and section targets, and whitespace. No runtime tests or builds were run for this documentation-only change.
- **Recovery** — **Uncommitted.** Reverse only this workflow clarification and changelog entry; preserve existing unrelated changes. No application or external state changed.

## 2026-11-29 — Gate completed file uploads on immediate GrillMe

- **Changed and reason** — Applied the approved correction to [Sources upload/replacement processes](../specifications/domains/sources/processes.md): file transfer is private staging; Knowledge and Procedures interprets the exact revision for immediate GrillMe, and only matching confirmation or corrected acceptance completes the upload. Pending/rejected/stale material has no ordinary content-use/public-view path. Replacements do not displace old accepted material solely by staging. Added admission state, interpretation/decision references, source-version binding, completion timestamp, and a purpose-restricted review-preparation event to the existing five-table design. Preserved separate linked/internet retrieval behavior and normal claim-review ownership.
- **Knowledge context and consistency** — Recorded the approved upload gate in [Knowledge and Procedures](../specifications/domains/knowledge-and-procedures/processes.md) without marking its process proposal or detailed specifications approved. Aligned SG-R02 with upload admission while preserving permitted awaiting-review internet information. Kept expiry terminology and any broader cross-institution restriction explicitly unresolved rather than silently changing approved behavior.
- **Verification** — Rendered all nine Sources diagrams and visually reviewed the changed class/admission, upload, processing/viewing, replacement, and ER views. Checked 38 Sources scenarios and stable rule IDs across processes/model/storage, five ER/table column definitions, pending/rejected/corrected/stale gate cases, and affected local links/anchors. No runtime, real login, extraction/viewer, database concurrency, SQL migration, or model-provider tests were run; the correction is a logical specification.
- **Recovery** — **Uncommitted.** Reverse this file-admission correction, five scenario additions, related Knowledge context, SG dependency clarification, and status/changelog updates together, retaining prior approved specifications and unrelated work. Original material stays conceptual: no real files, credentials, application database, or external application data were uploaded or changed. Ignored diagram previews are disposable.

## 2026-11-29 — Complete Sources replacement and cross-domain reconciliation

- **Changed and reason** — Added the approved replacement-upload flow under [SRC-04](../specifications/domains/sources/processes.md#src-04--refresh-source-material): retain Source identity, prior revisions, evidence references, and internal restrictions while adding a new unapproved material revision. Added two scenarios, bringing Sources to 33. Linked Situation Guidance and Institutions and Branches to the completed Sources definitions. Added optional source_revision_ref to [guidance evidence](../specifications/domains/situation-guidance/database.md#information_reference), same-source validation, and public internal-attribution restrictions on new answers and history presentation without rewriting stored originals. Added two guidance scenarios, bringing its total to 29. Marked Sources done for approved specification scope and refreshed the overview/domain map.
- **Verification** — Rendered and visually reviewed the updated replacement sequence and two affected guidance ER views; shortened a diagram branch label to remove overlap. Checked exact scenario-map coverage for Sources (33), Situation Guidance (29), and Institutions and Branches (31), stable rule IDs, source table/ER agreement, guidance revision-reference field/diagram agreement, ownership reuse, and affected links/anchors. Existing diagrams retain their earlier reviewed structures. No runtime, browser authentication, extraction/viewer, SQL, database concurrency, or provider tests were run.
- **Cross-domain result** — Sources owns retained material/revisions and full provenance; Knowledge and Procedures still owns reusable content and future handoff consumption; Information Review owns approval/configuration; institutional identities/assignments and private conversation records remain with their original owners. Four domain specifications and concrete external integrations remain pending; no further domain is started by this increment.
- **Recovery** — **Uncommitted.** Reverse this replacement/source-revision-reference and cross-domain presentation increment together with its scenario and overview/domain-map/status changes, preserving prior approved specifications and unrelated work. This changes logical documentation only; no physical schema migration, credential handling, or external application mutation occurred. Rendering previews are ignored and disposable.

## 2026-11-29 — Specify Sources sequences and logical storage

- **Changed and reason** — Added five approved [Sources sequences](../specifications/domains/sources/model.md#sequence-diagrams) and [logical storage](../specifications/domains/sources/database.md) with two ER views and five tables. Defined inherited applicability, classification before public viewing, content-only authentication boundaries, protected original serving, immutable revisions, source-version checks, and durable changes committed with refresh/removal mutations. Updated process, overview, and domain-map status.
- **Verification** — Rendered and visually reviewed all nine Sources diagrams. Checked five seven-field contracts, 27 unique rules, all 31 scenario mappings, all five ER/table column definitions, and document links/anchors. Walked source-free no-result searches, wrong-scope requests, unavailable originals, pending manual login, competing refreshes, late results after removal, and repeated/out-of-order handoff. No actual login, parsing/viewer, API, SQL, database concurrency, provider, or runtime tests were performed; physical implementation remains unverified.
- **Cross-domain findings** — Reused IB-05, external organization identities, and Situation Guidance evidence ownership. Four owner domains remain unspecified. Existing consumer references still describe Sources as empty and need concrete source/revision/attribution links; public history rendering must apply the approved internal-evidence restrictions without rewriting stored evidence. Those edits require their content proposal before applying and are not included here. Uploaded-file replacement input remains an explicit question, since stored bytes alone provide no external freshness signal.
- **Recovery** — **Uncommitted.** Reverse this increment's sequences/storage and related process-status and overview/domain-map/changelog edits together, retaining the approved class views, earlier processes, and unrelated work. The Sources database file was previously empty. Rendering previews are disposable and ignored; no credentials, application database, or external application data changed.

## 2026-11-29 — Model Sources material and access boundaries

- **Changed and reason** — Added the approved [Sources class model](../specifications/domains/sources/model.md) in two focused views: source material/attempts/results/attribution, and organizational scope/external identity. Recorded revision reuse, source-free no-result searches, supplied-source scope requirements, internal/public provenance boundaries, and lifecycle ownership. Refreshed process, overview, and domain-map status.
- **Verification** — Rendered and visually reviewed both class views using the existing Mermaid tools and an isolated profile in ignored `.cache/`. Checked cardinalities against the approved retrieval/processing outcomes, concept coverage across all five processes, rule references, local links/anchors, and current external owner specifications. Confirmed the Sources database file remains empty. No runtime, database, document-parsing, or authentication checks were performed.
- **Recovery** — **Uncommitted.** Reverse this class-model addition and its related process-status and overview/domain-map/changelog updates together, preserving approved processes and unrelated work. The model file was empty before this increment. Rendering artifacts are disposable and ignored; no credentials, application database, or external application data changed.

## 2026-11-29 — Specify all Sources processes

- **Changed and reason** — Added the approved [SRC-01 through SRC-05 specifications](../specifications/domains/sources/processes.md) with five seven-field contracts, 27 rules, and 31 acceptance scenarios. Defined source-manager scope and inheritance, file-based custom content, manual authenticated setup without model-held credentials, internal/public viewing and attribution, distinct source dates, changed-material revisions, and removal with retained provenance. Updated overview and domain-map status.
- **Verification** — Checked process/rule/scenario IDs and contract structure, ownership against approved institution/situation specifications, scope consistency, and affected document links/anchors. Source selection remains with Knowledge and Procedures, review/configuration with Information Review, and organization identities with Institutions and Branches. Model/database files remain empty. No runtime, browser login, document extraction/viewer, database, or diagram checks were performed; this increment records approved behavior only.
- **Open contracts** — Browser/session isolation, safe content-only capture, exact document parsing support, source identity/revision and concurrency design, restricted/full versus public attribution delivery, and derived-content treatment after source changes/removal remain explicit design dependencies. These open contracts are not claimed as implemented integrations.
- **Recovery** — **Uncommitted.** Reverse the detailed process additions and their corresponding overview/domain-map/changelog status edits together, retaining the previously approved Sources scope/decisions and unrelated work. No credentials, application database, or external application data changed.

## 2026-11-29 — Define public attribution for internal sources

- **Changed and reason** — Recorded the approved [internal-source disclosure rule](../specifications/domains/sources/processes.md#scope-and-ownership): derived information may inform public guidance, while original material, raw extraction, precise citations, and source URL/file access remain restricted. Public attribution shows the source name marked "internal file"; complete provenance remains available to scoped representatives. Updated the overview and resolved the earlier disclosure question without treating internal status as content approval.
- **Verification** — Checked the source visibility wording against the approved attribution requirement and confirmed the unresolved public-use wording was removed. No runtime, access-control, model-provider, or diagram checks were performed; detailed Sources processes remain pending proposal/approval.
- **Recovery** — **Uncommitted.** Reverse this disclosure clarification and its related overview/changelog update together, preserving unrelated work. No source files, credentials, database, or external application data changed.

## 2026-11-29 — Record file-based custom content and source visibility

- **Changed and reason** — Added the requested [custom-content decision](../specifications/decisions.md#representative-custom-content): representatives are notified to upload TXT or DOCX for custom steps/procedures, with no direct custom-content authoring field. Extended the approved Sources scope with representative-controlled authenticated setup, internal source flags and scoped representative-only viewing, original-document viewing for non-internal material, and ADMIN-controlled institution GrillMe settings as an external requirement.
- **Verification** — Checked consistency with source permissions, custom-policy preparation/review ownership, current formats, and local document links. Explicitly left public use of internal-derived information unresolved; source access alone does not decide it. No runtime, authentication, document-viewer, or diagram checks were performed; detailed process specifications remain pending proposal/approval.
- **Recovery** — **Uncommitted.** Reverse this decision/scope addition and associated overview/changelog updates together, preserving unrelated work and the prior approved process list. No credentials, application database, or external application data changed.

## 2026-11-29 — Complete institution specification scope and select Sources processes

- **Changed and reason** — Marked Institutions and Branches done for its approved specification scope across processes/model/database, without claiming implementation or completed external integrations. Recorded the approved [SRC-01 through SRC-05 scope](../specifications/domains/sources/processes.md), source-manager permissions, automatic institution-source availability for branches, branch-specific policy sources, initial PDF/Word/TXT/link formats, and historical provenance preservation. Detailed Sources processes remain pending approval.
- **Verification** — Checked current institution/situation specifications, ownership boundaries, source process IDs, and local links. No runtime or diagram checks were performed; this increment changes status and process scope only.
- **Recovery** — **Uncommitted.** Reverse this status/scope addition and associated overview/domain-map/changelog updates together, preserving the completed institution specification content and unrelated work. The Sources process file was empty. No application database or external application data changed.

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
