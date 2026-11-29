# Workflows

## Documentation

**Applies when** we plan or complete a meaningful project change, approve or
revise a decision, or change setup and verification instructions.

**Practice**

1. **Before work:** read [the project overview](../documentation/overview.md)
   and relevant [decisions](../specifications/decisions.md). Agree on the
   change and how to verify it.
2. **After a meaningful change:** add a dated entry to
   [the changelog](../documentation/changelog.md) describing what changed,
   why, links to affected files, verification performed and its results,
   and recovery information. Mark the change **Uncommitted** until a Git
   commit reference is available. Record checks that were not performed
   and any rollback limitations.
3. **Refresh the overview:** keep the project goal, current phase, completed
   work, work in progress, blockers, and next steps accurate. Use links to
   the changelog and decisions for detailed history.
4. **Record approved decisions:** use `Short description — reason` in the
   decision record. When a decision changes, preserve the earlier decision,
   mark it superseded, and link to its replacement with the reason for
   the change.
5. **When committed:** add the Git commit reference to the corresponding
   changelog entry. Committing and pushing require explicit user approval.
   Record a rollback as a new entry, preserving the original history. Git
   preserves exact file versions; the changelog explains what happened
   and why. Include additional recovery steps when reverting files alone
   cannot reverse database or external changes.
6. **Maintain setup guidance:** update
   [getting-started.md](../documentation/getting-started.md) when navigation,
   setup, running, or verification instructions change.

## Implement one feature

**Applies when** we implement an MVP feature or change existing feature behavior.
Start here for MVP implementation. The workflow starts from completed MVP
domain specifications and uses only finished domains for the increment and
its required dependencies.

**Practice**

1. **Define the outcome and scope.** Identify the actor, the observable result,
   and where the increment ends. Link the relevant
   [MVP decision](../specifications/decisions.md) and process IDs. Use
   [Develop in small use-case increments](#develop-in-small-use-case-increments)
   to choose one connected outcome, including when it spans multiple domains.
2. **Follow the feature's dependencies.** Read the relevant sections of the
   owning domain's `processes.md`, `model.md`, and `database.md`. Follow
   references into other domains for permissions, preconditions, identifiers,
   rules, and downstream effects. Confirm that each required domain is finished
   and the relevant specifications are approved. For each material requirement,
   identify its source, owner, enforcement point, and verification scenario.
   Check affected tables, keys, constraints, transaction boundaries, and effects
   on existing data. Read the existing frontend components and approved design
   before changing the UI. Follow
   [Design and implement frontend changes](#design-and-implement-frontend-changes)
   as part of the same increment. Inspect [src/](../src/) for code and tests
   to reuse.
3. **Agree on the feature brief in chat.** Include the linked requirements,
   proposed changes, verification scenarios, and open decisions in the plan.
   Check the specifications, the user's prompt, and project rules for each
   decision. Ask the user for clarification on missing or conflicting details
   that are crucial to the system before implementing the affected behavior.
   Leave unspecified details that are not crucial to the system out of the
   increment and log each gap and the reason for deferring it in the
   [changelog](../documentation/changelog.md). Apply the same rule to gaps
   discovered during implementation. If a required domain is unfinished, defer
   the affected work
   and propose a smaller usable increment based on finished domains when one
   exists. Use
   [Split approved work into verifiable tasks](#split-approved-work-into-verifiable-tasks)
   to order tasks by dependency. Get approval before coding. If coding reveals
   a change to approved behavior, domain ownership, or UI decisions, bring that
   change back for approval.
4. **Build and verify the connected outcome.** Use the normal entry point.
   Keep domain rules in the owning backend module, enforce permissions
   server-side, and show the resulting state and reasons in the UI. Create
   and run unit tests for new or changed domain rules and regressions using the
   [Unit testing](#unit-testing) workflow.
   Use acceptance examples to guide verification and
   [match the test level to the risk](#match-the-test-level-to-the-risk) for
   integration, contract, and end-to-end checks. After the tasks come together,
   verify the complete outcome through its normal entry point. Rerun relevant
   checks after fixes. For a test failure at any level, follow the
   [workspace test rule](../AGENTS.md#general-rules).
5. **Review against the brief.** Follow
   [the review workflow](#review-against-the-specification-and-repository-standards).
   Record results and recovery details in the changelog. Refresh project status
   and setup guidance under the [Documentation workflow](#documentation).

### Feature brief

| Field | What to capture |
|---|---|
| Outcome and scope | Actor, observable result, process IDs, and where the increment ends |
| Rules and permissions | Preconditions, allowed actors, state transitions, and rejection reasons |
| Data and dependencies | Owning domains, contracts, affected tables and keys, constraints, and changes that must be atomic |
| UI | Entry point, existing components, states, actions, and exclusions |
| Implementation and checks | Code to reuse, proposed changes, and the check, expected result, and run instructions for each required scenario |
| Decisions needed | Missing or conflicting source, decision required, and work it blocks |

### Example — Reject information through GrillMe

A REPRESENTATIVE rejects information for an assigned institution and the
information no longer appears in recommendations.

- **Behavior and permissions.** Check the representative's assignment and the
  approved review rules. Verify that a representative cannot review information
  outside their assigned institution or domain.
- **Data and checks.** Use the approved review and information definitions.
  Verify that the rejection is saved and the rejected information is excluded
  from recommendations. Use the approved contract for any existing copies
  or derived results; raise missing behavior before implementing it.
- **UI.** Reuse existing components and approved design. Check the review action,
  resulting state, and failure state through the normal entry point.
- **Dependencies to confirm.** Check the approved account, assignment, review,
  and recommendation contracts. Confirm that the required domains are finished.

## Design and implement frontend changes

**Applies when** we design or change a frontend page, route, navigation, UI
behavior, or shared component.

**Practice**

1. **Load the existing design and components.** Read the relevant frontend code,
   starting with the
   [shared components](../src/main/java/tuke/sk/clearify/frontend/src/app/components/),
   layouts, pages, routes, and styles. Use the completed design and components
   as the starting point. Read relevant approved decisions and process rules
   for permissions, actions, and states the user can see. Distinguish a supplied
   design from an empty placeholder; ask for the relevant reference when needed.
2. **Map the page.** Identify the role, page name, user task, MVP features,
   owning and supporting domains, and existing components. Reuse agreed routes
   and navigation. Propose changes to page purpose or navigation in chat and
   record approved changes in [decisions.md](../specifications/decisions.md).
3. **Reuse components.** Check existing components before creating another one.
   Preserve approved structure, states, keyboard behavior, and intended uses.
   If a necessary component or state is missing, propose the addition before
   implementing it.
4. **Apply the existing visual style.** Reuse shared typography, colors, spacing,
   and status treatments through existing styles and components. Agree on any
   change to the approved design before implementing it. Request a new design
   proposal only for work that the completed design does not cover.
5. **Implement the agreed behavior.** Connect the existing design and components
   to approved application behavior and compose them within the page layouts.
6. **Verify the page in context.** Use the normal entry point and check the
   user's task and permissions, relevant loading, empty, error, and success
   states, keyboard interaction, and layout at the affected widths. Record any
   approved change to navigation or shared components with its reason.

## Develop in small use-case increments

**Applies when** we choose the scope of an increment under
[Implement one feature](#implement-one-feature).

**Practice**

1. Pick one user outcome and identify the domain rules it depends on.
2. Set the scope to the work the user needs to reach that outcome. Identify
   later outcomes that can be implemented independently.
3. Choose realistic scenarios that show whether the connected increment
   delivers that outcome. Carry them into the feature brief.

**Example** — Implement a representative's review of an existing information
item and verify confirmation, correction, and rejection before taking on
scheduled repeat reviews.

## Match model formality to the decision

**Applies when** we need a model to understand a design question or
evaluate an option.

**Practice**

1. State the question and identify whether it concerns behavior,
   structure, or data.
2. Choose a sketch for exploration, a shared diagram for design
   discussion, or a formal model when the decision needs precise
   reasoning or automated verification.
3. Walk through a relevant case and check that the model answers
   the question.

**Example** — To see how rejected information is excluded from guidance,
sketch the sequence from a GrillMe rejection to a subsequent guidance request
and walk through the affected information's path.

## Split approved work into verifiable tasks

**Applies when** an increment under [Implement one feature](#implement-one-feature)
needs multiple tasks based on approved specifications.

**Practice**

1. Check the specification against existing decisions and identify
   the behavior each task needs to deliver.
2. Split the work into tasks with a clear outcome and a way to verify
   it. Order the tasks by their dependencies.
3. Review each completed task against the specification and use what
   we learn to adjust the remaining tasks. Carry the task checks into the
   feature brief and use the connected check after integration.

**Example** — For rejecting information through GrillMe, separate the
representative-assignment check from saving and applying the review outcome.
Give each task a scenario that can verify its outcome.

## Record and verify architecture decisions

**Applies when** we make or revisit an architecture decision, or review
an implementation that depends on one.

**Practice**

1. Record the decision as a short description and reason. Include its
   status, context, and consequences.
2. During implementation review, check that the relevant boundaries,
   dependencies, or deployment setup follow the decision.
3. Revisit the decision when new evidence or requirements change
   the trade-offs. Update the record if the decision changes.

**Example** — If we decide that source retrieval and guidance will deploy
together, record why and check the deployment configuration during review.
Revisit the decision if source retrieval later needs an independent release cycle.

## Unit testing

**Applies when** we add or change a domain rule or fix a defect that can be
reproduced through a module's public interface.

**Practice**

1. **Select scenarios from the specification.** Use acceptance examples and
   rule boundaries to identify representative successes, rejections, and state
   transitions. For a defect, include the case that reproduces it. Describe
   the starting state, action, and expected outcome in domain terms.
2. **Set up only what the scenario needs.** Use independent test data and
   control time, randomness, or external dependencies where they affect the
   result. Reuse existing test fixtures and test doubles where they fit.
   Exercise real persistence, transactions, and concurrent writes in
   [integration checks](#match-the-test-level-to-the-risk).
3. **Assert observable behavior.** Call the module's public interface and
   check the returned outcome and any observable state change. On rejection,
   check the reason and verify that protected state stays unchanged. Follow
   the [standards for observable behavior](./standards.md#test-observable-behavior-through-public-interfaces).
4. **Verify and run regressions.** When the scenario can be written before
   the fix or implementation, confirm that it fails for the expected reason
   using [test-driven development](#use-test-driven-development-where-it-helps).
   Run focused tests as you work and the affected unit suites before review.
   Report any planned scenario that remains unverified.
5. **Handle failures.** Follow the [workspace test rule](../AGENTS.md#general-rules).
   Notify the user, explain the failure, and recommend a fix with its pros and
   cons. Preserve existing tests unless the user explicitly requests and
   approves the specific change.

**Example** — Give a representative an assignment to one institution and
information belonging to another. Submit a review through the review module's
public interface. Check that access is rejected and the information is unchanged.

## Use test-driven development where it helps

**Applies when** we can express a new rule or regression as a
runnable scenario before changing the implementation.

**Practice**

1. List the relevant scenarios and write a new test for the next one.
   Confirm that it fails for the expected reason and report that result as the
   expected starting point. Handle unexpected failures using
   [Unit testing](#unit-testing).
2. Implement the behavior needed to make the new test pass.
3. Refactor the implementation while the tests pass, then repeat for the
   next scenario. Follow the [workspace test rule](../AGENTS.md#general-rules)
   for any proposed change to an existing test.

**Example** — Write a test showing that explicitly rejected information
does not appear in recommendations. Confirm it fails, implement the agreed
exclusion rule, then simplify the code while keeping the test passing.

## Match the test level to the risk

**Applies when** we plan verification for a change.

**Practice**

1. Identify what could fail and which boundary is involved.
2. Choose checks that exercise that risk. Use unit tests for domain
   rules, integration tests for persistence and transactions, contract
   tests for module or service boundaries, and UI or end-to-end tests
   for connected user workflows.
3. Use exploratory testing when scripted cases leave meaningful
   uncertainty, and record what remains unverified.

**Example** — Use a unit test for representative-assignment rules, an
integration test for saving and retrieving a review outcome, and an end-to-end
test showing that information rejected through GrillMe is excluded from a
subsequent recommendation.

## Review against the specification and repository standards

**Applies when** we review an implementation before accepting it.

**Practice**

1. Read the originating task, relevant specification, and applicable
   repository standards.
2. Inspect the diff for behavior, boundary cases, and conformity to
   the standards. Run or inspect the checks that verify the change.
3. Record each required check as **passed**, **failed**, or **unverified**
   against the feature brief's expected result. Report discrepancies and
   reasons for unverified results. Resolve failed required checks and get the
   user's explicit decision on any required check that remains unverified
   before accepting the increment. When asking a model to review generated
   code, use a separate review context and provide the task, standards, and diff.

**Example** — For a change to representative permissions, compare the diff
with the approved assignment rules, check that enforcement stays in the owning
backend module, and verify access within and outside the assigned institution.

## Specify one MVP domain

**Applies when** we turn an approved MVP feature into a specification for one
domain or extend that specification with another MVP process.

**Scope** — Read the [project overview](../documentation/overview.md) and
approved [MVP decisions](../specifications/decisions.md). Use current approved
specifications as authority. Do not carry requirements, decisions, or reserved
process IDs from older drafts into the current work unless explicitly approved
for the current goal.

**Before each step** — Cross-check the relevant approved specifications of
completed domains. Reuse their processes, classes, tables, and identifiers
where they already cover the same responsibility. Link to the owning domain
and raise any conflicting or missing contract in the proposal.

**Practice**

1. **Select the domain's MVP processes.** Read the approved MVP in
   `decisions.md`. List the processes the domain owns, the MVP feature each
   serves, the actors involved, and the observable outcome. Note information
   or decisions needed from another domain.
   **Approval** — Confirm the list and ownership before detailing the processes.
   **Why** — This sets the domain's scope and gives each process a clear home.
2. **Specify one process in `processes.md`.** Use seven fields: **ID and name**,
   **MVP feature and outcome**, **actors and responsibilities**, **trigger and
   preconditions**, **main flow**, **rules and exceptions**, and **acceptance
   examples**. Walk through a successful case and any case that could change
   the outcome. Raise unresolved rules as questions. Repeat for each process.
   **Approval** — Show the process proposal in chat and get approval before writing it.
   **Why** — The process captures behavior that the diagrams and database design represent.
3. **Create or update the domain class diagram in `model.md`.** Use concepts
   needed by the approved processes. Show responsibilities, relationships,
   and cardinalities where they matter. Identify concepts owned by other domains.
   **Approval** — Get approval on the plain-text diagram outline before drawing it.
   **Why** — The class diagram provides a visual check of how the domain's concepts fit together.
4. **Create one sequence diagram per process in `model.md`.** Label each
   diagram with its process ID. Show participants, interaction order, and any
   approval or exception that changes the sequence. Review rendered class and
   sequence diagrams before moving to database design. Update a changed rule
   and its diagram together.
   **Approval** — Get approval on participants, exchanges, and branches before drawing each diagram.
   **Why** — The sequence shows who acts, in what order, and where the outcome changes.
5. **Create the domain ER diagram in `database.md`.** Use the reviewed processes
   and diagrams to identify what must persist. Show tables, keys, relationships,
   and cardinalities needed for the domain's MVP scope.
   **Approval** — Get approval on proposed tables and relationships before drawing the ER diagram.
   **Why** — The ER diagram provides a visual check of how persistent data fits together.
6. **Define the tables in `database.md`.** For each table, document its purpose,
   columns, keys, and constraints. Refer to process rules and describe changes
   that must happen in one transaction where that affects correctness. Table
   definitions may be proposed alongside the ER outline.
   **Approval** — Get approval on table definitions and enforcement choices before writing them.
   **Why** — The definitions explain how storage supports agreed behavior and preserves consistency.
7. **Check consistency across the three files.** Walk through acceptance
   examples against the class diagram, corresponding sequence, and database
   design. Check process IDs, terms, ownership, and rules across the files.
   **Approval** — Bring corrections that change an approved rule or ownership decision back to the user.
   **Why** — The check catches cases that fail when the three views are read together.
8. **Cross-reference the completed domain from existing domains.** Review
   existing process, model, and database files. Replace general references with
   proposed links to the approved process, class, table, key, or relationship
   where appropriate. Check for duplicate definitions, identify the owner,
   and report what to keep or consolidate. After applying approved updates,
   briefly summarize what was linked, added, or changed.
   **Approval** — Show affected files, proposed links or changes, and duplication findings before applying updates.
   **Why** — Concrete references share approved definitions while keeping each with its owner.

**Example** — For GrillMe, agree on representative permissions and review
outcomes in `processes.md`, show the reviewed information and its relationships
in the class diagram, and show the review interaction in the sequence diagram.
Then use the ER diagram and table definitions to show how the review outcome
and approving person and date, where applicable, are stored.
