# Workflows

## Documentation

**Applies when** we plan or complete a meaningful project change, approve or revise a decision, or change setup and verification instructions.

**Practice**

1. **Before work:** read [the project overview](../documentation/overview.md) and relevant [decisions](../specifications/decisions.md). Agree on the change and how to verify it.
2. **After a meaningful change:** add a dated entry to [the changelog](../documentation/changelog.md) describing what changed, why, links to affected files, verification performed and its results, and recovery information. Mark the change **Uncommitted** until a Git commit reference is available. Record checks that were not performed and any rollback limitations.
3. **Refresh the overview:** keep the project goal, current phase, completed work, work in progress, blockers, and next steps accurate. Use links to the changelog and decisions for detailed history.
4. **Record approved decisions:** use `Short description — reason` in the decision record. When a decision changes, preserve the earlier decision, mark it superseded, and link to its replacement with the reason for the change.
5. **When committed:** add the Git commit reference to the corresponding changelog entry. Committing and pushing require explicit user approval. Record a rollback as a new entry, preserving the original history. Git preserves exact file versions; the changelog explains what happened and why. Include additional recovery steps when reverting files alone cannot reverse database or external changes.
6. **Maintain setup guidance:** update [getting-started.md](../documentation/getting-started.md) when navigation, setup, running, or verification instructions change. Keep conversation logs in [communication/](../../communication/); use the log-convo skill when asked to log a conversation.

## Implement one feature

**Applies when** we implement an MVP feature or change existing feature behavior.
Start here for MVP implementation. The workflow starts from completed MVP
domain specifications and uses only finished domains for the increment and
its required dependencies.

**Practice**

1. **Define the outcome and scope.** Identify the actor, the observable result,
   and where the increment ends. Link the relevant [MVP decision](../specifications/decisions.md)
   and process IDs. Use [Develop in small use-case increments](#develop-in-small-use-case-increments)
   to choose one connected outcome, including when it spans multiple domains.
2. **Follow the feature's dependencies.** Read the relevant sections of the
   owning domain's `processes.md`, `model.md`, and `database.md`. Follow
   references into other domains for permissions, preconditions, identifiers,
   rules, and downstream effects. Confirm that each required domain is finished
   and the relevant specifications are approved. For each
   material requirement, identify its source, owner, enforcement point, and
   verification scenario. Check affected tables, keys, constraints, transaction
   boundaries, and effects on existing data. [UI-UX-design/](../UI-UX-design/)
   is the source of truth for UI design. When the feature changes frontend
   behavior or presentation, follow [Design and implement frontend changes](#design-and-implement-frontend-changes)
   as part of the same increment. Inspect [src/](../src/) for relevant code and
   tests to reuse.
3. **Agree on the feature brief in chat.** Include the linked requirements,
   proposed changes, verification scenarios, and open decisions in the plan.
   Check the specifications, the user's prompt, and project rules for each
   decision. If a crucial detail is missing or conflicting, use the
   `grill-me` skill to resolve it with the user before implementing the
   affected behavior. Leave unspecified, nonessential details out of the
   increment. Apply the same rule to gaps discovered during implementation.
   If a required domain is unfinished, defer the
   affected work. Propose a smaller usable increment based on finished domains
   when one exists. Use [Split approved work into verifiable tasks](#split-approved-work-into-verifiable-tasks)
   to order tasks by dependency. Get approval before coding. If coding reveals
   a change to approved behavior,
   domain ownership, or UI decisions, bring that change back for approval.
4. **Build and verify the connected outcome.** Use the normal entry point.
   Keep academic rules in the owning backend module, enforce permissions
   server-side, and show the resulting state and reasons in the UI. Follow
   [Unit testing](#unit-testing) for new or changed domain rules and regressions.
   Use acceptance examples to guide verification and
   [match the test level to the risk](#match-the-test-level-to-the-risk) for
   integration, contract, and end-to-end checks. After the tasks come together,
   verify the complete outcome through its normal entry point. Rerun relevant
   checks after fixes. For a test failure at any level, follow the
   [workspace test rule](../../AGENTS.md#general-rules).
5. **Review against the brief.** Follow [the review workflow](#review-against-the-specification-and-repository-standards).
   Record the results and recovery details in the changelog. Refresh project
   status and setup guidance as applicable under the
   [Documentation workflow](#documentation).

### Feature brief

| Field | What to capture |
|---|---|
| Outcome and scope | Actor, observable result, process IDs, and where the increment ends |
| Rules and permissions | Preconditions, allowed actors, state transitions, and rejection reasons |
| Data and dependencies | Owning domains, contracts, affected tables and keys, constraints, and changes that must be atomic |
| UI | Entry point, approved component IDs, states, actions, and exclusions |
| Implementation and checks | Code to reuse, proposed changes, and the check, expected result, and run instructions for each required scenario |
| Decisions needed | Missing or conflicting source, decision required, and work it blocks |

### Example — Submit group choices

A student submits group choices for approved courses and sees that they await
approval. Admin approval and confirmed timetable display are later increments.

- **Behavior and permissions.** Require approved course enrollment and group
  times. Check IAM access, capacity, and overlaps. Identify the conflicting
  class when rejecting an overlap. [ENR-02](../specifications/domains/ENR/processes.md#enr-02--select-and-approve-groups)
  · [IAM-01](../specifications/domains/IAM/processes.md#iam-01--sign-in-and-access-permitted-functions)
- **Data and checks.** Use `group_selection` and `group_capacity`. A submitted
  choice occupies a place. Verify that concurrent requests cannot both reserve
  the last place and a failed revision preserves the prior choices and
  reservations. [ENR transaction rules](../specifications/domains/ENR/database.md#transaction-rules)
- **UI.** Use the **Rozvrh** entry defined by **NAV-001**. Check pending status,
  full capacity, and the conflicting class. Resolve detailed layout decisions
  that affect this increment. [NAV-001](../UI-UX-design/ui-components.md#nav-001--left-navigation)
- **Dependency to confirm.** Check the SCH contract for group IDs,
  course-offering membership, and usable times before implementing the
  connected submission. Confirm that ENR and SCH are finished and that the
  relevant rules and contracts are approved.
  [ENR sequence](../specifications/domains/ENR/model.md#enr-02--select-and-approve-groups)
  · [SCH processes](../specifications/domains/SCH/processes.md)

## Design and implement frontend changes

**Applies when** we design or change a frontend page, route, navigation, UI
behavior, or shared component.

**Practice**

1. **Load the design context.** Read the [UI/UX instructions](../UI-UX-design/AGENTS.md),
   [design decisions](../UI-UX-design/design-decisions.md), and
   [component definitions](../UI-UX-design/ui-components.md). Load the page's
   visual reference if one is agreed. Read the relevant process rules for
   permissions, actions, and states the user can see.
2. **Map the page.** For a new page or a change to its purpose, propose the
   role, page name, user task, MVP features, owning and supporting domains, and
   component IDs. Identify landing pages and add routes once agreed. Record
   approved entries under **MVP pages and navigation** in
   [decisions.md](../specifications/decisions.md).
3. **Reuse or define components.** Check the component inventory and existing
   frontend code. If a new reusable component is needed, propose its purpose,
   structure, states, keyboard behavior, and intended uses. After approval,
   record it in [ui-components.md](../UI-UX-design/ui-components.md).
4. **Apply the visual style.** Keep approved shared visual rules such as palette,
   typography, spacing, and status treatments in
   [design-decisions.md](../UI-UX-design/design-decisions.md). Apply them through
   shared styles and reusable components. Agree on new shared visual rules before
   implementing them.
5. **Approve a rough design image before implementation.** Create a rough
   design image for each screen or component being implemented or changed.
   Show it to the user and wait for explicit approval of the design before
   writing implementation code. Then implement the approved design and
   compose shared components within page layouts.
6. **Verify the page in context.** Use the normal entry point and check the
   user's task and permissions, relevant loading, empty, error, and success
   states, keyboard interaction, and layout at the affected widths. Update
   the page map or component definitions when review results in an approved
   change.

## Develop in small use-case increments

**Applies when** we choose the scope of an increment under
[Implement one feature](#implement-one-feature).

**Practice**

1. Pick one user outcome and identify the domain rules it depends on.
2. Set the scope to the work the user needs to reach that outcome. Identify
   later outcomes that can be implemented independently.
3. Choose realistic scenarios that show whether the connected increment
   delivers that outcome. Carry them into the feature brief.

**Example** — Implement registration for an open course and verify
the success and rejection scenarios before taking on waitlisting.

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

**Example** — To see where a registration attempt can fail, sketch the
sequence from submission to confirmation and walk through a case where
the last seat is taken during submission.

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

**Example** — For course registration, separate the enrollment-window
check from seat allocation. Give each task a scenario that can verify
its outcome.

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

**Example** — If we decide that enrollment and scheduling will deploy
together, record why and check the deployment configuration during
review. Revisit the decision if scheduling later needs an independent
release cycle.

## Unit testing

**Applies when** we add or change a domain rule or fix a defect that can be
reproduced through a module's public interface.

**Practice**

1. **Select scenarios from the specification.** Use the acceptance examples and
   rule boundaries to identify representative successes, rejections, and state
   transitions. For a defect, include the case that reproduces it. Describe the
   starting state, action, and expected outcome in domain terms.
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
   Run the focused tests as you work and the affected unit suites before
   review. Report any planned scenario that remains unverified.
5. **Handle failures.** Follow the [workspace test rule](../../AGENTS.md#general-rules).
   Notify the user, explain the failure, and recommend a fix with its pros and
   cons. Preserve existing tests unless the user explicitly requests and
   approves the specific change.

**Example** — For [ENR-02](../specifications/domains/ENR/processes.md#enr-02--select-and-approve-groups),
give a student an approved course and two overlapping groups. Submit through
the enrollment module's public interface. Check that it identifies the
conflicting class and preserves the student's previous choices.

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
   next scenario. Follow the [workspace test rule](../../AGENTS.md#general-rules)
   for any proposed change to an existing test.

**Example** — Write a test for a registration submitted at the exact
closing time. Confirm it fails, implement the agreed boundary rule,
then simplify the code while keeping the test passing.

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

**Example** — Use a unit test to check the registration deadline, an
integration test to check that two concurrent requests cannot both
claim the last seat, and an end-to-end test to check that the student
sees confirmation after a successful registration.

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

**Example** — For an enrollment deadline change, compare the diff
with the specified cutoff, check that the academic rule stays in
the enrollment module, and verify the boundary scenarios.

## Specify one MVP domain

**Applies when** we turn an approved MVP feature into a specification for one domain or extend that specification with another MVP process.

**Scope** — Read the current goal in ../AGENTS.md and follow its approved scope. Use current approved specifications as authority. Do not carry requirements, decisions, or reserved process IDs from older drafts into the current work unless explicitly approved for the current goal.

**Before each step** — Cross-check the relevant approved specifications of completed domains. Reuse their processes, classes, tables, and identifiers where they already cover the same responsibility. Link to the owning domain and raise any conflicting or missing contract in the proposal.

**Practice**

1. **Select the domain’s MVP processes.** Read the approved MVP in `decisions.md`. List the processes the domain owns, the MVP feature each serves, the actors involved, and the observable outcome. Note any information or decisions the process needs from another domain.  
   **Approval** — Confirm the list and ownership before detailing the processes.  
   **Why** — This sets the domain’s scope and gives each process a clear home.

2. **Specify one process in `processes.md`.** Use the seven agreed fields: **ID and name**, **MVP feature and outcome**, **actors and responsibilities**, **trigger and preconditions**, **main flow**, **rules and exceptions**, and **acceptance examples**. Walk through a successful case and any case that could change the outcome. Raise unresolved rules as questions. Repeat for each selected process.  
   **Approval** — Show the process proposal in chat and get approval before writing it.  
   **Why** — The process captures the behavior that the diagrams and database design will represent.

3. **Create or update the domain class diagram in `model.md`.** Use the concepts needed by the approved processes. Show their responsibilities, relationships, and cardinalities where they matter. Identify concepts owned by other domains at the boundary.  
   **Approval** — Get approval on the plain-text diagram outline before drawing it.  
   **Why** — The class diagram gives you one visual check of how the domain’s concepts fit together.

4. **Create one sequence diagram per process in `model.md`.** Label each diagram with its process ID. Show the participants, the order of their interactions, and any approval or exception that changes the sequence.  
   **Approval** — Get approval on the participants, exchanges, and branches before drawing each diagram. Review the rendered class and sequence diagrams before moving to database design. If the review changes a rule, update the process and its diagram together.  
   **Why** — The sequence gives you a visual check of who acts, in what order, and where the outcome changes.

5. **Create the domain ER diagram in `database.md`.** Use the reviewed processes and diagrams to identify what must persist. Show the tables, keys, relationships, and cardinalities needed for the domain’s MVP scope.  
   **Approval** — Get approval on the proposed tables and relationships before drawing the ER diagram.  
   **Why** — The ER diagram gives you a visual check of how the persistent data fits together.

6. **Define the tables in `database.md`.** For each table, document its purpose, columns, keys, and constraints. Refer to the relevant process rules and describe which changes must happen in one transaction where that affects correctness. The table definitions can be proposed alongside the ER outline.  
   **Approval** — Get approval on the table definitions and enforcement choices before writing them.  
   **Why** — The definitions explain how the database supports the agreed behavior, including cases such as two students trying to claim the last place.

7. **Check consistency across the three files.** Walk through the acceptance examples against the class diagram, the corresponding sequence, and the database design. Check that process IDs, terms, ownership, and rules agree across the files.  
   **Approval** — Bring any correction that changes an approved rule or ownership decision back to you.  
   **Why** — The check catches cases that look right in one view but fail when the three views are read together.

8. **Cross-reference the completed domain from existing domains.** Review the current process, model, and database files for every existing domain. Where a reference names only the newly completed domain, propose a link to the approved process ID, class, table, key, or relationship that now defines it. Check both sides for duplicate or redundant definitions, identify the owner, and report what to keep or consolidate.  
   **Approval** — Show the affected files, proposed links or changes, and any duplication findings. Get approval before applying those updates.  
   **Why** — Concrete references let domains share approved definitions while keeping each definition with its owner. After applying the updates, give a brief summary of what was linked, added, or changed.

**Example** — For ENR group selection, agree on the capacity rule in `processes.md`, show the selection and its relationships in the class diagram, and show submission and admin approval in the sequence diagram. Then use the ER diagram and table definitions to show how selections are stored and how capacity is enforced.
