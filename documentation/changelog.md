# Changelog

[Current position](./overview.md) · [Getting started](./getting-started.md)

Entries explain meaningful changes and their reasons. Git preserves exact file versions. This record starts with the current specification increment; it does not reconstruct earlier project history.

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
