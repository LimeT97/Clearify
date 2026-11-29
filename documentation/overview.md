# Project overview

**Last reviewed:** 2026-11-29. **Phase:** MVP domain specification with a local streaming AI chat increment.

[Getting started](./getting-started.md) · [Change history](./changelog.md) · [Project router](../AGENTS.md)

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
| Application | The floating chat and results view consume streamed AI answers, retain browser history and navigation context, show errors, and support cancellation. The complete MVP flows remain unfinished. |
| Startup | Docker Compose builds and runs frontend and backend containers locally, using pinned runtime images and Maven Wrapper configuration. See [getting started](./getting-started.md) for prerequisites, environment variables, startup/shutdown, local development, and troubleshooting. |
| Source layout | Frontend and backend folders are under `src/main/java/tuke/sk/clearify/`. |
| Verification | Earlier container builds and the backend smoke test were recorded as passed. The AI increment separately recorded 10 backend tests, 21 frontend tests, and a production build as passed; see the [historical results](./changelog.md#2026-11-29--streaming-chat-adapter). These checks were not rerun during documentation consolidation. |
| Integrations | A configurable, server-only AI Chat Completions adapter is implemented. Live provider compatibility and latency remain unverified. Database retrieval, document ingestion, web search, and generated institution cards are not implemented. |
| Documentation | Project documentation is being established. Principles, standards, workflows, and the MVP and technical decision record are populated. |
| Domain specifications | Seven domains are mapped. Situation Guidance has approved [processes](../specifications/domains/situation-guidance/processes.md), [class/sequence diagrams](../specifications/domains/situation-guidance/model.md), and a [logical database design](../specifications/domains/situation-guidance/database.md), with eight reviewed diagrams and 27 checked scenarios. Institutions and Branches now has five approved [processes](../specifications/domains/institutions-and-branches/processes.md), a [class/sequence model](../specifications/domains/institutions-and-branches/model.md), and a [four-table logical design](../specifications/domains/institutions-and-branches/database.md), with seven reviewed diagrams and 31 checked scenarios. The other five domains remain unspecified; concrete external contracts remain open. |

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
- **Current work in this chat — Institutions and Branches, the second domain in the agreed order.** Its approved scope is specified across [processes](../specifications/domains/institutions-and-branches/processes.md), [class and sequence diagrams](../specifications/domains/institutions-and-branches/model.md), and [logical storage](../specifications/domains/institutions-and-branches/database.md). Combined steps 7–8 checked all 31 scenarios and available domain references. Branches may temporarily be unassigned, existing Accounts are reused, and multi-branch assignment changes commit together or none. Approved cross-domain corrections now link Situation Guidance to IB-05 and the institution/branch tables. Contacts are a last resort after sources/procedures cannot answer: use relevant specified, verified contacts, or otherwise explain traceable possible contacts and clearly identify them as unconfirmed. Sourced contact content comes through Knowledge and Procedures. Identity and Access integration, structured location/distance needs, and physical database enforcement remain open. No next domain is started by this review.
- **Approve each domain's process proposal before detailing it — Keep scope and ownership explicit.** Continue through the approvals in [Specify one MVP domain](../rules/workflows.md#specify-one-mvp-domain).

## Open work

- Implement the guidance, institution details, checklists, GrillMe, and feedback flows.
- Agree database technology and physical persistence. Situation Guidance has a logical schema; the other domains' storage designs remain pending.
- Confirm the AI provider, exact model, protocol compatibility, and budget; validate a real request and measure latency. The streaming adapter is implemented.
- Agree internet search, scraping, document processing, and supported source formats.
- Agree the remaining API contracts between frontend and backend; the AI stream contract is documented in [getting started](./getting-started.md#endpoint).
- Agree authentication technology and external sign-in integrations.
- Specify authentication. Guest guidance is allowed; account-linked conversations are private and retained until their owner deletes them. Detailed guidance and history processes are being specified.
- Implement the approved account-owned chat storage, retention, and deletion behavior, and agree external-model data handling. The current AI increment uses browser local storage without backend authentication or database persistence.
- Agree scheduling and notification mechanisms if required by the approved scope.
- Reconcile the recorded Angular 22.3.0 baseline with the current frontend manifest, which declares Angular 21. The AI increment retained Angular 21 and its lockfile; this documentation consolidation changes no dependency versions.
- Agree how information freshness and uncertainty are presented.
- Specify the five remaining domains and reconcile their contracts with Situation Guidance and Institutions and Branches, including account identity/provisioning, institution/branch references and membership, content/review revisions, source dates, and review-change consistency. Keep the approved cross-domain references and last-resort contact rule consistent as owner specifications are completed.
- Verify the complete demonstration scenarios once implemented.

See the getting-started guide for setup and the changelog for changes and verification details.
