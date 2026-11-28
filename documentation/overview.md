# Project overview

**Last reviewed:** 2026-11-29. **Phase:** MVP domain specification.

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
| Application | A basic page requests and displays the backend status. Product screens remain placeholders. |
| Startup | Configuration exists to build and run the frontend and backend together locally. |
| Source layout | Frontend and backend folders are under `src/main/java/tuke/sk/clearify/`. |
| Verification | Both container builds passed after the folder move. The backend smoke test passed. |
| Integrations | Database and AI integrations are not implemented. |
| Documentation | Project documentation is being established. Principles, standards, workflows, and the MVP and technical decision record are populated. |
| Domain specifications | Seven domains are mapped. Situation Guidance has approved [processes](../specifications/domains/situation-guidance/processes.md), [class/sequence diagrams](../specifications/domains/situation-guidance/model.md), and a [logical database design](../specifications/domains/situation-guidance/database.md). Eight diagrams were rendered and reviewed; 23 acceptance examples and current cross-domain references were checked. Contracts with the six other domains remain pending their detailed specifications. |

## Domain specification order and coordination

- **Specify dependencies before dependent core flows — Establish identities, representative assignments, and source contracts before the flows that use them.** The agreed order is Identity and Access → Institutions and Branches → Sources → Knowledge and Procedures → Information Review (GrillMe) → Feedback and Reputation.
- **Keep Situation Guidance work in its existing chat — Its current specification increment is already being worked on separately.** This chat does not resume or change that domain's specifications.
- **Current work in this chat — Institutions and Branches, the second domain in the agreed order.** All five [IB-01 through IB-05 process specifications](../specifications/domains/institutions-and-branches/processes.md#mvp-processes) are approved, including 28 rules and 31 acceptance examples. Branches may temporarily be unassigned, existing representative Accounts are reused, and direct organizational edits remain separate from sourced content and review. The next step is the class-model proposal; diagrams and database design remain pending approval. Identity and Access has no detailed specification yet, so account creation, identity, and role contracts remain open dependencies.
- **Approve each domain's process proposal before detailing it — Keep scope and ownership explicit.** Continue through the approvals in [Specify one MVP domain](../rules/workflows.md#specify-one-mvp-domain).

## Open work

- Implement the guidance, institution details, checklists, GrillMe, and feedback flows.
- Agree database technology and physical persistence. Situation Guidance has a logical schema; the other domains' storage designs remain pending.
- Agree the AI provider, model, budget, and integration.
- Agree internet search, scraping, document processing, and supported source formats.
- Agree API contracts between frontend and backend.
- Agree authentication technology and external sign-in integrations.
- Specify authentication. Guest guidance is allowed; account-linked conversations are private and retained until their owner deletes them. Detailed guidance and history processes are being specified.
- Agree technical mechanisms for chat storage, retention, deletion, and external-model data handling after the relevant behavior is agreed.
- Agree scheduling and notification mechanisms if required by the approved scope.
- Resolve the Angular version discrepancy before changing versions: the current scaffold uses 22.3.0, while the supplied project summary mentions Angular 21.
- Agree how information freshness and uncertainty are presented.
- Specify the six other domains and reconcile their contracts with Situation Guidance, including account identity, institution/branch references, content/review revisions, source dates, and review-change consistency.
- Verify the complete demonstration scenarios once implemented.

See the getting-started guide for setup and the changelog for changes and verification details.
