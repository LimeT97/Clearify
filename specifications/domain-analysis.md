# Domain analysis

**Status:** Complete for the approved MVP scope. All seven domains have approved processes, models, logical storage, and documented consistency and cross-domain checks. Physical storage and runtime integration remain implementation work.

The approved MVP scope and domain specifications are the primary sources of truth. Use the MVP scope and demonstration scenarios to determine what is in scope. Use each domain's files for behavior, ownership, business rules, acceptance scenarios, and logical storage. [MVP scope](./decisions.md#mvp-scope) · [Live demonstrations](../application-guide.md#planned-live-demonstrations)

## Domain map

| Domain | Role | Scope |
|---|---|---|
| [Situation Guidance](./domains/situation-guidance/) | Core | Understand the person's circumstances through conversation, recommend institutions, assemble relevant steps and personalized checklists, and preserve conversation context and history. |
| [Knowledge and Procedures](./domains/knowledge-and-procedures/) | Core | Prepare and maintain reusable information, institution-profile content, procedures, baseline checklists, and FAQ. Own source-selection and freshness policies. Done for the approved specification scope. |
| [Information Review — GrillMe](./domains/information-review/) | Core | Clarify staged-file interpretations and review reusable claims and procedures. Record decisions with the exact target, reviewer, and date. Further-review queues are deferred. |
| [Institutions and Branches](./domains/institutions-and-branches/) | Supporting | Manage institution and branch identities, relationships, locations, and representative assignments. |
| [Sources](./domains/sources/) | Supporting | Manage supplied URLs and documents, retrieve internet material, process source content, and preserve its origin and source dates. |
| [Feedback and Reputation](./domains/feedback-and-reputation/) | Supporting | Manage reviews, institution and procedure ratings, votes, reputation, reports, and feedback passed for content review. |
| [Identity and Access](./domains/identity-and-access/) | Supporting | Manage accounts, sign-in, roles, and access. Other domains enforce permissions for their own operations. Authentication is a generic capability. |

The map indexes each domain's approved scope and its three specification files. Core domains provide situation guidance, reusable knowledge, and information review. Supporting domains supply organizational context, source material, feedback, and account identity.

## Domain boundaries

- Sources retrieves material; Knowledge and Procedures turns it into reusable content.
- Information Review owns review decisions. Retrieving or generating content does not approve it.
- Situation Guidance adapts reusable procedures to a particular person without silently changing their baseline.
- Feedback and Reputation supplies review requests. Votes do not approve facts.
- USER, REPRESENTATIVE, and ADMIN participate across domains rather than becoming separate domains.

## Domain folder structure

| File | What it contains |
|---|---|
| `domains/<domain>/processes.md` | Who does what, the steps they follow, and the business rules that govern the outcome. |
| `domains/<domain>/model.md` | The domain concepts and their relationships, with Mermaid diagrams for a visual check. |
| `domains/<domain>/database.md` | The tables, keys, constraints, history, and enforcement of the agreed behavior, with ER diagrams for review. |

Each domain has these three files. Situation Guidance has approved [process specifications](./domains/situation-guidance/processes.md), [class and sequence diagrams](./domains/situation-guidance/model.md), and a [logical database design](./domains/situation-guidance/database.md) with three ER views and 13 table definitions. Its 29 acceptance examples include the last-resort contact rule: use relevant specified, verified contacts after sources/procedures cannot answer; otherwise explain traceable unconfirmed possibilities. Institutions and Branches is done for its approved specification scope, with five approved [processes](./domains/institutions-and-branches/processes.md), a [class and sequence model](./domains/institutions-and-branches/model.md), and a [four-table logical design](./domains/institutions-and-branches/database.md), covering 31 scenarios. The eight Situation Guidance and seven Institutions and Branches diagrams were rendered and reviewed. Cross-domain references reuse IB-05 and organizational identities; sourced contact content belongs to Knowledge and Procedures. Sources is done for its approved specification scope, with five [SRC-01 through SRC-05 processes](./domains/sources/processes.md#mvp-processes), 27 rules, 38 scenarios, an approved [class/sequence model](./domains/sources/model.md), and [five-table logical storage](./domains/sources/database.md). All nine Sources diagrams and approved replacement/cross-domain updates were reviewed; exact source/revision references and internal attribution restrictions are reconciled with the consuming domains. Knowledge and Procedures has four approved [KP-01 through KP-04 process specifications](./domains/knowledge-and-procedures/processes.md#mvp-processes), with 28 rules and 32 scenarios; three approved class views, four sequences, and nine-table logical storage. All ten diagrams and the 32-scenario consistency review passed. Workflow step 8 links Sources, Institutions and Branches, and Situation Guidance to the approved contracts. Knowledge and Procedures is done for its approved specification scope. Information Review has two approved [MVP processes](./domains/information-review/processes.md) for staged files and reusable revisions. Its class model, two sequences, and three-table logical design are approved. Sources, Knowledge and Procedures, and Situation Guidance reference its approved contracts. Information Review is done for the approved MVP specification scope. [Identity and Access](./domains/identity-and-access/processes.md) and [Feedback and Reputation](./domains/feedback-and-reputation/processes.md) each have two approved minimum MVP processes. Both models, four sequences, and seven logical tables are approved and checked. Consumer cross-references are complete. Identity and Access and Feedback and Reputation are done for their approved minimum MVP scope. No runtime implementation is established by this analysis.
