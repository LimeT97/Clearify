# Domain analysis

## Domain map

| Domain | Role | Scope |
|---|---|---|
| [Situation Guidance](./domains/situation-guidance/) | Core | Understand the person's circumstances through conversation, recommend institutions, assemble relevant steps and personalized checklists, and preserve conversation context and history. |
| [Knowledge and Procedures](./domains/knowledge-and-procedures/) | Core | Prepare and maintain reusable information, institution-profile content, procedures, baseline checklists, and FAQ. Own source-selection and freshness policies. |
| [Information Review — GrillMe](./domains/information-review/) | Core | Present drafts for confirmation, correction, or rejection; record review outcomes, reviewer, and date; handle requests for further review. |
| [Institutions and Branches](./domains/institutions-and-branches/) | Supporting | Manage institution and branch identities, relationships, locations, and representative assignments. |
| [Sources](./domains/sources/) | Supporting | Manage supplied URLs and documents, retrieve internet material, process source content, and preserve its origin and source dates. |
| [Feedback and Reputation](./domains/feedback-and-reputation/) | Supporting | Manage reviews, institution and procedure ratings, votes, reputation, reports, and feedback passed for content review. |
| [Identity and Access](./domains/identity-and-access/) | Supporting | Manage accounts, sign-in, roles, and access. Other domains enforce permissions for their own operations. Authentication is a generic capability. |

The map gives each domain a starting scope. Details can grow in its three files as we specify individual processes. Core domains provide Clearify's situation-specific guidance, reusable knowledge, and accountable information review. Supporting domains supply the organizational context, source material, feedback, and account foundation.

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

Each domain has these three files. Situation Guidance has approved [process specifications](./domains/situation-guidance/processes.md), [class and sequence diagrams](./domains/situation-guidance/model.md), and a [logical database design](./domains/situation-guidance/database.md) with three ER views and 13 table definitions. Its 27 acceptance examples include the last-resort contact rule: use relevant specified, verified contacts after sources/procedures cannot answer; otherwise explain traceable unconfirmed possibilities. Institutions and Branches has five approved [processes](./domains/institutions-and-branches/processes.md), a [class and sequence model](./domains/institutions-and-branches/model.md), and a [four-table logical design](./domains/institutions-and-branches/database.md), covering 31 scenarios. The eight Situation Guidance and seven Institutions and Branches diagrams were rendered and reviewed. Cross-domain references reuse IB-05 and organizational identities; sourced contact content belongs to Knowledge and Procedures. The other five domains' specification files remain empty, and their concrete contracts are pending. No runtime implementation is established by this analysis.
