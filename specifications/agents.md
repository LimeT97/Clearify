\# Specification instructions



\- Before creating or editing any specification file—including processes, models and database designs—present a short content proposal in chat identifying the affected files, main sections and intended changes. Wait for explicit approval before writing. Approval covers that proposed increment; material additions require a new proposal. Diagram structures must also be approved in chat. A general request to work on a domain does not approve content that has not yet been proposed. This requirement also applies to changes to this instruction file.

\- Follow the repository AGENTS.md and read DESIGN.md to identify current authority and document status.

\- When a request concerns specifying or extending one domain for the MVP, use \*\*Specify one MVP domain\*\* in `../rules/workflows.md`. In the chat plan, name the workflow and the step you’ll start from. If the request gives no step, use the first incomplete step supported by the approved specifications. Ask if the current step is unclear.

\- Before creating or substantially changing a domain's processes, model or database design, review the other domains' available specifications, including unfinished domains' analysis where needed. Identify shared concepts, dependencies, ownership boundaries, overlapping responsibilities and cross-domain effects. Use those findings to keep terminology, relationships and contracts consistent across the system. Present material conflicts or missing contracts in the chat proposal before writing; do not silently redefine another domain's responsibilities.

\- Preserve domains/, shared/ and domain-analysis.md. Treat domain-analysis.md as retained background analysis and reconcile it with reviewed specifications rather than copying assumptions blindly.

\- Use Markdown with embedded Mermaid diagrams. Keep diagrams focused and readable; split crowded views.

\- Before creating or substantially restructuring any diagram, obtain approval of a plain-text outline describing its purpose, elements, relationships, cardinalities or branches as appropriate, and boundaries. The approved work plan and diagram outline may be reviewed together.

\- processes.md owns actors, flows, business rules, process diagrams and acceptance scenarios; model.md owns concepts, responsibilities, class relationships and lifecycles; database.md owns storage, constraints, history and rule enforcement.

\- Preserve stable IDs and reference business rules rather than redefining them. Use shared/glossary.md for terminology and shared contracts for cross-domain behavior.

\- Distinguish conceptual class relationships from relational storage. Make cardinalities, optionality, lifecycle and ownership explicit where relevant.

\- Review success, failure, correction, retry and concurrency behavior where relevant. Distinguish database constraints, application checks and transaction responsibilities.

\- Mark incomplete models, proposed decisions, unresolved policies and planned documents explicitly. Update DESIGN.md when authority, status or navigation changes.

\- Check links, terminology, IDs and consistency across affected process, class and database views; report any diagram checks that could not be performed.



\## Consistent domain document structure

\- Use the filenames processes.md, model.md and database.md in every domain.

\- Keep the same section order, heading conventions, navigation and table schemas for each document type across domains. Use ENR as the initial structural template, excluding legacy source/migration sections. Vary domain content and the number of processes or focused views, not the document format.

\- processes.md: title and status; navigation; scope and ownership; each process with the same contract table fields, main flow, rules and responsibility, participating concepts, open policies and scenario walkthroughs; process-diagram structures for approval (or approved diagrams); open policies.

\- Keep all scenarios under their corresponding process; do not introduce a separate additional-scenarios section. Record proposal status within relevant content rather than adding domain-specific provenance sections.

\- model.md: title and status; navigation; responsibilities; class diagram or pending text structure; coverage and boundaries. Add lifecycle views consistently when approved and needed; do not copy ENR's partial-coverage limitation to complete models.

\- database.md: title and status; navigation; scope/conventions; focused storage views; rule-to-enforcement mapping and transaction requirements; open policies/limitations. Match existing domain formatting and apply structural changes consistently within the authorized scope.

\- Source material is working context for the assistant and user. Do not include source lists, bibliographies, legacy source links, migration references or narratives comparing earlier drafts in domain processes.md, model.md or database.md. Provide requested source explanations in chat only.

\- Keep useful navigation and links to current specifications, glossary, business rule IDs and shared contracts; those are part of the design, not source citations.



\## Model and database diagram approval in chat

\- Present proposed model/class/lifecycle and database/ER diagram descriptions and structures in chat for the user's review. Do not write pending diagram outlines, relationship sketches or approval proposals into model.md or database.md.

\- Wait for approval of the chat proposal before generating the corresponding diagram. After approval, put the approved diagram in the appropriate document alongside its normal responsibilities, storage definitions, enforcement and limitations.

\- Until diagram approval, omit pending diagram-outline sections from those files; a short status note that diagrams await approval is sufficient. This overrides earlier instructions suggesting pending text structures inside model.md or database.md. The process-diagram workflow is unchanged unless the user requests otherwise.



