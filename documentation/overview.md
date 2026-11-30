# Project overview

**Last reviewed:** 2026-11-30. **Phase:** MVP domain analysis complete for the approved scope. Implementation is in progress.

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
| Application | Clearify routes and named pages are connected in one frontend. Chat persists partial output, validates procedure context, separates the latest complete result and reports interruptions. Published branch data and revision-bound content reviews are implemented locally. Backend identity and source ingestion are implemented; frontend API wiring and full guidance retrieval remain unfinished. |
| Startup | Docker Compose builds and runs frontend and backend containers locally, using pinned runtime images and Maven Wrapper configuration. See [getting started](./getting-started.md) for prerequisites, environment variables, startup/shutdown, local development, and troubleshooting. |
| Source layout | Frontend and backend folders are under `src/main/java/tuke/sk/clearify/`. |
| Verification | Current repair checks and their results are recorded in the latest changelog entry. Earlier AI results remain historical and are not substituted for current verification. |
| Integrations | A configurable, server-only AI Chat Completions adapter is implemented. Live provider compatibility and latency remain unverified. Tika document ingestion, Firecrawl search/capture and exact upload confirmation are implemented through backend APIs. Live provider latency, generated institution profiles and chat retrieval remain unverified or unfinished. |
| Documentation | Project documentation is being established. Principles, standards, workflows, and the MVP and technical decision record are populated. |
| Domain specifications | Seven domains are mapped. Situation Guidance has approved [processes](../specifications/domains/situation-guidance/processes.md), [class/sequence diagrams](../specifications/domains/situation-guidance/model.md), and a [logical database design](../specifications/domains/situation-guidance/database.md), with eight reviewed diagrams and 29 checked scenarios. Institutions and Branches is done for its approved specification scope, with five approved [processes](../specifications/domains/institutions-and-branches/processes.md), a [class/sequence model](../specifications/domains/institutions-and-branches/model.md), and a [four-table logical design](../specifications/domains/institutions-and-branches/database.md), with seven reviewed diagrams and 31 checked scenarios. Sources is done for its approved specification scope, with five processes, 27 rules, 38 scenarios, a class/sequence model, and five-table logical storage. All nine diagrams, the immediate-GrillMe upload gate, and approved replacement/cross-domain changes were reviewed. Knowledge and Procedures has four approved detailed processes, 28 rules, and 32 scenarios; three class views, four sequences, and nine-table logical storage are approved; all ten diagrams and the consistency review passed, and the approved specification scope is complete; Information Review has two approved MVP processes. Its model, two sequences, and three-table logical design are approved. Consumer cross-references are complete. Information Review is done for the approved MVP specification scope. Identity and Access and Feedback and Reputation each have two approved minimum MVP processes. Both models, four sequences, and seven logical tables are approved and checked. Consumer cross-references are complete. Identity and Access and Feedback and Reputation are done for their approved minimum MVP scope. Concrete external contracts remain open. |

## Local runtime and setup

- **Use Docker Compose for shared local startup — Teammates can share runtime and dependency versions without installing language toolchains locally.** The default application port is 8080 and direct backend port is 8081, both bound to localhost. Nginx serves Angular and forwards API calls to the backend.
- **Pin runtime images and use the committed dependency lockfile — Keep teammate builds reproducible.** The [shared versions table](./getting-started.md#shared-versions) records current configuration and the Angular baseline discrepancy; no dependency versions are changed by this consolidation.
- **Keep credentials in local `.env` and pass them only at runtime — Shared source and built images must not contain real keys.** `.env.example` documents the settings, and AI credentials are supplied only to the backend.
- **Run the four-service Compose stack — PostgreSQL and Tika are configured; live AI/Firecrawl credentials remain local settings.** The application can start without AI credentials, but chat returns 503 until they are supplied.

## AI chat behavior and boundaries

The chat uses `POST /api/chat/stream`; see [getting started](./getting-started.md) for configuration, the SSE contract, and verification commands. New AI chats do not present old seed procedures as retrieved recommendations.

- One model call per message, no autonomous loops or retries.
- Four concurrent backend calls; five-second connection timeout and a configurable overall deadline (2–90 seconds).
- Default output budget 700 tokens; configurable between 64 and 1500.
- Cancellation aborts the browser request. Server disconnect callbacks close the upstream response; an absolute deadline also bounds remaining work. UI minimization does not cancel generation.
- First content token and total time are recorded in backend logs and the frontend store. Provider reasoning time counts toward first-token latency.
- Chat history remains in existing browser local storage; backend identity exists but account-owned chat storage is not connected.
- No current web facts are claimed: the system prompt explicitly states that retrieval is unavailable.
- This is a local hackathon integration. Existing frontend role switching is not backend authentication; do not expose the paid endpoint publicly without server-side access control and per-user limits.

### Next AI increment

Confirm provider compatibility and measure a real request with a locally configured key. Then add retrieval tools in order: database adapter (later), institution sources/documents, web search. Attach actual source metadata before allowing sourced factual recommendations. Do not treat model memory as a replacement for retrieval.

## Domain specification order and coordination

- **Specify dependencies before dependent core flows — Establish identities, representative assignments, and source contracts before the flows that use them.** The agreed order is Identity and Access → Institutions and Branches → Sources → Knowledge and Procedures → Information Review (GrillMe) → Feedback and Reputation.
- **Keep general Situation Guidance work in its existing chat — Coordinate its ongoing work separately.** This chat applies the explicitly approved cross-domain references and last-resort contact clarification.
- **Completed domain — Institutions and Branches.** Its approved processes, class/sequence diagrams, logical database design, 31 scenarios, and cross-domain corrections are done for specification scope. Backend identity integration, persistence and scope enforcement are implemented; frontend wiring remains pending.
- **Completed domain — Sources.** [SRC-01 through SRC-05](../specifications/domains/sources/processes.md), [class/sequence model](../specifications/domains/sources/model.md), and [five-table logical storage](../specifications/domains/sources/database.md) are done for approved specification scope. Nine diagrams and 38 scenarios were reviewed. Initial and replacement files are staged for immediate GrillMe; only matching accepted interpretation completes an upload. Unconfirmed files are unavailable for ordinary content use or public viewing. Replacement uploads retain Source identity and previous accepted revisions; internal information can inform public guidance while originals/precise citations remain restricted and attribution shows the name marked "internal file". Source/revision references and public history rendering are reconciled with Situation Guidance; institution scope reuses IB-05. Source persistence, isolated manual sessions, parsing and upload-review handoffs are implemented. Reusable content consumers, live provider validation and full guidance integration remain pending.
- **Completed domain — Knowledge and Procedures.** All four [KP-01 through KP-04 detailed processes](../specifications/domains/knowledge-and-procedures/processes.md#mvp-processes) are approved, with 28 rules and 32 scenarios. Three class views, four sequences, and nine-table logical storage are approved. All ten diagrams and the 32-scenario consistency review passed. Cross-references with Sources, Institutions and Branches, and Situation Guidance are complete. Monthly initial ADMIN-configured expiry marks information not currently verified while retaining its actual last verification date/history and keeping it visible in current guidance and history. Representative authoring remains institution-scoped; Situation Guidance retains its approved situation-specific assembly and private user context.
- **Completed domain — Information Review (GrillMe).** The [MVP processes](../specifications/domains/information-review/processes.md) cover immediate clarification and confirmation of staged-file interpretations and review of reusable claims and procedures. Admin manages the default and optional institution overrides. The settings UI, feedback-driven review queue, scheduler, and reminders are deferred.
- **Approve each domain's process proposal before detailing it — Keep scope and ownership explicit.** Continue through the approvals in [Specify one MVP domain](../rules/workflows.md#specify-one-mvp-domain).

## Approved presentation exception — 2026-11-29

Two deterministic frontend paths now support the presentation without provider calls:
secondary school → clarification → office cards → form, and bachelor's problem →
school/continuation dialog → TUKE/VšZP → form. Fictional profile autofill and editable
drafts persist locally. Real official PDF download/printing and verified presentation
contacts are now implemented; see [PDF export](./pdf-forms.md). The frontend freeze is lifted for this approved increment;
backend API wiring remains separate. See [how to present and edit templates](./presentation-scenarios.md).

The institution directory now supports direct all-institution browsing, all category links,
selected filters and mobile navigation. Verified contacts are shared with normal details;
exact old saved placeholders are repaired without resetting chats or edited content.

Bachelor's clarification now includes faculty and carries it through to results and
PDF autofill. TUKE catalog browsing presents multiple title-only procedure placeholders;
the presentation scenario retains its complete detail and export.

## Backend knowledge and feedback increment — 2026-11-30

Reusable source-backed profile/procedure preparation, exact-revision GrillMe,
accepted publication, calendar-month freshness policies and persistent feedback now
have backend APIs. Written reviews are immutable and keep their procedure revision;
recommendations can be replaced. Votes are idempotent and reports are scoped to
current institutional authority. [Knowledge and feedback API](./knowledge-feedback-api.md).

The local backend has been refreshed and migrations V4/V5 applied without a database reset. These APIs are still protected by real authentication and are not connected to the
local frontend. The broad usable-MVP task remains in progress: account API wiring,
source-backed structured guidance, private saved history and removal of presentation
shortcuts are not complete. Existing presentation work below remains historical.

## Open work

- Connect implemented knowledge/profile/procedure generation and claim-level review (IR-02) APIs to the frontend; complete KP-03 guidance selection.
- Connect sourced Situation Guidance retrieval and private account-owned chat history/deletion.
- Connect implemented feedback persistence and scoped manual report handoffs to the frontend.
- Validate the configured live model, Firecrawl and manual authenticated capture with real credentials; measure latency.
- Wire backend APIs into the frontend under the approved usable-MVP integration. Replace local role selection and presentation shortcuts with the real domain flows; the current frontend still uses local data.
- Add later scheduler/settings/reminder features only within the approved scope.

## Implemented source increment — 2026-11-29

The backend implements private staging, Tika extraction, model interpretation, corrections,
exact GrillMe upload confirmation, historical replacements, Firecrawl discovery/refresh,
short-lived manual authenticated capture and scoped originals. PostgreSQL stores immutable
revisions, decisions and durable handoff receipts. This does not approve reusable claims
or generate institution profiles. See [Sources API](./sources-api.md) and the latest changelog.
