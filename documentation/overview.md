# Project overview

**Last reviewed:** 2026-11-29. **Phase:** MVP domain analysis complete for the approved scope. Implementation is in progress.

[Getting started](./getting-started.md) · [Change history](./changelog.md) · [Project router](../AGENTS.md)

The approved MVP scope and the domain specifications are the primary sources of truth. The MVP scope and live demonstration scenarios define what to deliver. The domain specifications define behavior, ownership, rules, acceptance scenarios, and logical storage. This overview tracks project status. [MVP scope](../specifications/decisions.md#mvp-scope) · [Live demonstrations](../application-guide.md#planned-live-demonstrations) · [Domain specifications](../specifications/domain-analysis.md)

## Goal

Clearify helps people navigate everyday life situations by turning their questions into clear guidance, relevant institutions, and practical steps. It brings information together so people can understand what to do, where to go, and what to prepare.

## Planned MVP

The first demonstration is local, in Slovak, and initially focused on Košice. It follows people leaving secondary school or completing a bachelor's degree, distinguishing whether they continue studying.

| Area | Intended behavior |
|---|---|
| Guidance | Ask for relevant circumstances and suggest institutions, steps, and checklists. |
| Information | Use available sources and show their origin and relevant dates. |
| Content review | Let institution representatives and platform administrators confirm, correct, or reject information through GrillMe. |
| Feedback | Let users review and rate procedures and institutions, with feedback informing further content review. |

These describe the intended product, not completed functionality.

## Current state

| Area | Verified position |
|---|---|
| Application | Clearify routes and named pages are connected in one frontend. Chat persists partial output, validates procedure context, separates the latest complete result and reports interruptions. Published branch data and revision-bound content reviews are implemented locally. Full retrieval and production identity remain unfinished. |
| Startup | Docker Compose builds and runs frontend and backend containers locally, using pinned runtime images and Maven Wrapper configuration. See [getting started](./getting-started.md) for prerequisites, environment variables, startup/shutdown, local development, and troubleshooting. |
| Source layout | Frontend and backend folders are under `src/main/java/tuke/sk/clearify/`. |
| Verification | Current repair checks and their results are recorded in the latest changelog entry. Earlier AI results remain historical and are not substituted for current verification. |
| Integrations | A configurable, server-only AI Chat Completions adapter is implemented. Live provider compatibility and latency remain unverified. Database retrieval, document ingestion, web search, and generated institution cards are not implemented. |
| Documentation | Project documentation is being established. Principles, standards, workflows, and the MVP and technical decision record are populated. |
| Domain specifications | Seven domains are mapped. Situation Guidance has approved [processes](../specifications/domains/situation-guidance/processes.md), [class/sequence diagrams](../specifications/domains/situation-guidance/model.md), and a [logical database design](../specifications/domains/situation-guidance/database.md), with eight reviewed diagrams and 29 checked scenarios. Institutions and Branches is done for its approved specification scope, with five approved [processes](../specifications/domains/institutions-and-branches/processes.md), a [class/sequence model](../specifications/domains/institutions-and-branches/model.md), and a [four-table logical design](../specifications/domains/institutions-and-branches/database.md), with seven reviewed diagrams and 31 checked scenarios. Sources is done for its approved specification scope, with five processes, 27 rules, 38 scenarios, a class/sequence model, and five-table logical storage. All nine diagrams, the immediate-GrillMe upload gate, and approved replacement/cross-domain changes were reviewed. Knowledge and Procedures has four approved detailed processes, 28 rules, and 32 scenarios; three class views, four sequences, and nine-table logical storage are approved; all ten diagrams and the consistency review passed, and the approved specification scope is complete; Information Review has two approved MVP processes. Its model, two sequences, and three-table logical design are approved. Consumer cross-references are complete. Information Review is done for the approved MVP specification scope. Identity and Access and Feedback and Reputation each have two approved minimum MVP processes. Both models, four sequences, and seven logical tables are approved and checked. Consumer cross-references are complete. Identity and Access and Feedback and Reputation are done for their approved minimum MVP scope. Concrete external contracts remain open. |

## Local runtime and setup

- **Use Docker Compose for shared local startup — Teammates can share runtime and dependency versions without installing language toolchains locally.** The default application port is 8080 and direct backend port is 8081, both bound to localhost. Nginx serves Angular and forwards API calls to the backend.
- **Pin runtime images and use the committed dependency lockfile — Keep teammate builds reproducible.** The [shared versions table](./getting-started.md#shared-versions) records current configuration and the Angular baseline discrepancy; no dependency versions are changed by this consolidation.
- **Keep credentials in local `.env` and pass them only at runtime — Shared source and built images must not contain real keys.** `.env.example` documents the settings, and AI credentials are supplied only to the backend.
- **Run frontend and backend only — Database integration remains unconfigured, and the AI provider and exact model still need confirmation.** The application can start without AI credentials, but chat returns 503 until they are supplied.

## AI chat behavior and boundaries

The chat uses `POST /api/chat/stream`; see [getting started](./getting-started.md) for configuration, the SSE contract, and verification commands. New AI chats do not present old seed procedures as retrieved recommendations.

- One model call per message, no autonomous loops or retries.
- Four concurrent backend calls; five-second connection timeout and a configurable overall deadline (2–90 seconds).
- Default output budget 700 tokens; configurable between 64 and 1500.
- Cancellation aborts the browser request. Server disconnect callbacks close the upstream response; an absolute deadline also bounds remaining work. UI minimization does not cancel generation.
- First content token and total time are recorded in backend logs and the frontend store. Provider reasoning time counts toward first-token latency.
- Chat history remains in existing browser local storage; no database or authentication is added.
- No current web facts are claimed: the system prompt explicitly states that retrieval is unavailable.
- This is a local hackathon integration. Existing frontend role switching is not backend authentication; do not expose the paid endpoint publicly without server-side access control and per-user limits.

### Next AI increment

Confirm provider compatibility and measure a real request with a locally configured key. Then add retrieval tools in order: database adapter (later), institution sources/documents, web search. Attach actual source metadata before allowing sourced factual recommendations. Do not treat model memory as a replacement for retrieval.

## Domain specification order and coordination

- **Specify dependencies before dependent core flows — Establish identities, representative assignments, and source contracts before the flows that use them.** The agreed order is Identity and Access → Institutions and Branches → Sources → Knowledge and Procedures → Information Review (GrillMe) → Feedback and Reputation.
- **Keep general Situation Guidance work in its existing chat — Coordinate its ongoing work separately.** This chat applies the explicitly approved cross-domain references and last-resort contact clarification.
- **Completed domain — Institutions and Branches.** Its approved processes, class/sequence diagrams, logical database design, 31 scenarios, and cross-domain corrections are done for specification scope. Implementation, Identity and Access integration, and physical enforcement remain pending.
- **Completed domain — Sources.** [SRC-01 through SRC-05](../specifications/domains/sources/processes.md), [class/sequence model](../specifications/domains/sources/model.md), and [five-table logical storage](../specifications/domains/sources/database.md) are done for approved specification scope. Nine diagrams and 38 scenarios were reviewed. Initial and replacement files are staged for immediate GrillMe; only matching accepted interpretation completes an upload. Unconfirmed files are unavailable for ordinary content use or public viewing. Replacement uploads retain Source identity and previous accepted revisions; internal information can inform public guidance while originals/precise citations remain restricted and attribution shows the name marked "internal file". Source/revision references and public history rendering are reconciled with Situation Guidance; institution scope reuses IB-05. Physical implementation, browser/session isolation, parsing, and external owner integrations remain pending.
- **Completed domain — Knowledge and Procedures.** All four [KP-01 through KP-04 detailed processes](../specifications/domains/knowledge-and-procedures/processes.md#mvp-processes) are approved, with 28 rules and 32 scenarios. Three class views, four sequences, and nine-table logical storage are approved. All ten diagrams and the 32-scenario consistency review passed. Cross-references with Sources, Institutions and Branches, and Situation Guidance are complete. Monthly initial ADMIN-configured expiry marks information not currently verified while retaining its actual last verification date/history and keeping it visible in current guidance and history. Representative authoring remains institution-scoped; Situation Guidance retains its approved situation-specific assembly and private user context.
- **Completed domain — Information Review (GrillMe).** The [MVP processes](../specifications/domains/information-review/processes.md) cover immediate clarification and confirmation of staged-file interpretations and review of reusable claims and procedures. Admin manages the default and optional institution overrides. The settings UI, feedback-driven review queue, scheduler, and reminders are deferred.
- **Approve each domain's process proposal before detailing it — Keep scope and ownership explicit.** Continue through the approvals in [Specify one MVP domain](../rules/workflows.md#specify-one-mvp-domain).

## Open work

- Connect real sourced guidance and model-generated profile/procedure drafts. Local institution details, review revisions, checklists and feedback are implemented; they are not a database-backed service.
- Agree database technology and physical persistence. Situation Guidance has a logical schema; the other domains' storage designs remain pending.
- Confirm the AI provider, exact model, protocol compatibility, and budget; validate a real request and measure latency. The streaming adapter is implemented.
- Agree internet search, scraping, document processing, and supported source formats.
- Agree the remaining API contracts between frontend and backend; the AI stream contract is documented in [getting started](./getting-started.md#endpoint).
- Agree authentication technology and external sign-in integrations.
- Specify authentication. Guest guidance is allowed; account-linked conversations are private and retained until their owner deletes them. Detailed guidance and history processes are being specified.
- Implement the approved account-owned chat storage, retention, and deletion behavior, and agree external-model data handling. The current AI increment uses browser local storage without backend authentication or database persistence.
- Agree scheduling and notification mechanisms if required by the approved scope.
- Keep Angular 21 as the current implementation baseline — it matches the manifest and lockfile; the historical Angular 22.3.0 scaffold baseline is superseded for this cleanup.
- Information items now display verification state, verification date, verifier and source publication date when known. Freshness thresholds remain undecided.
- Specify the five remaining domains and reconcile their contracts with Situation Guidance and Institutions and Branches, including account identity/provisioning, institution/branch references and membership, content/review revisions, source dates, and review-change consistency. Keep the approved cross-domain references and last-resort contact rule consistent as owner specifications are completed.
- Verify the complete demonstration scenarios once implemented.

See the getting-started guide for setup and the changelog for changes and verification details.


## Approved implementation corrections — 2026-11-29

- Keep one frontend and named Clearify pages — remove the duplicated tree and obsolete numbered screens.
- Keep partial messages and complete recommendations separately — refresh or a failed follow-up must not erase previous guidance or pass partial text off as complete.
- Retain complete user circumstances and selected procedure context — never silently substitute a prefix of the original question for decisive information.
- Publish contact data from reviewed information — rejection must affect every consumer.
- Bind approvals to content revisions and sources — content edits invalidate old approval; changes and decisions commit together locally.
- Show Overené/Neoverené with verification date, reviewer and actual source publication date — this newer user decision supersedes the old preference against binary verification labels. Unknown dates remain unknown.
- Separate organization/branch assignment scopes and content-specific reports — keep stable account IDs in review history.
- Leave database, live web retrieval and real profile-generation AI for the next increment — disabled retrieval ports do not fabricate evidence.

`generateProfile` currently prepares source-text review drafts only. No model-generated profile is claimed.
Legacy clarifications remain untouched; current repairs do not read or alter specifications.
