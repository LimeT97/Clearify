# Feedback and Reputation — Processes

**Status:** Done for the approved minimum MVP specification. Processes, diagrams, logical storage, and consumer cross-references are complete. Implementation remains pending.

[Domain map](../../domain-analysis.md) · [Decisions](../../decisions.md) · [Model](./model.md) · [Database](./database.md)

## Scope and ownership

Feedback and Reputation owns recommendations, written procedure reviews, review votes, author karma, and content reports. [IA-01](../identity-and-access/processes.md#ia-01--sign-in-and-identify-the-current-account) supplies the Account. Institutions and Branches and Knowledge and Procedures supply valid feedback targets. Information Review owns authoritative content decisions.

## MVP processes

| ID | Process | Actor | Observable outcome |
|---|---|---|---|
| FR-01 | Rate a target and optionally review a procedure | Signed-in USER | A recommendation is recorded against the institution or procedure. A procedure rating can continue into a short guided written review. |
| FR-02 | Vote on a review or report content | Signed-in USER | A review vote contributes to author karma, or a content report reaches the appropriate reviewer for manual handling. |

## FR-01 — Rate a target and optionally review a procedure

| Contract field | Specification |
|---|---|
| ID and name | FR-01 — Rate a target and optionally review a procedure |
| MVP feature and outcome | Collect on-site Recommend / Don’t recommend ratings and optional written procedure experiences. |
| Actors and responsibilities | The signed-in USER chooses and submits feedback. Feedback and Reputation validates the selected target and records the rating or review. |
| Trigger and preconditions | The user opens feedback for an existing institution or procedure. |
| Main flow | Select and submit a binary rating. For a procedure, optionally answer short follow-up questions and submit the written review. |
| Rules and exceptions | FR-R01 through FR-R03. |
| Acceptance examples | FR-01-A01 through FR-01-A03 below. |

### Main flow

1. Select an institution or procedure and show Recommend / Don’t recommend.
2. Validate the signed-in Account and target when the user submits their choice. Store the rating for that target type.
3. After a procedure rating, offer short follow-up questions about the user's experience. Publish the written review when the user submits it. Display submitted feedback with the applicable target.

### Rules and responsibility

| ID | Rule |
|---|---|
| FR-R01 | Signed-in users submit feedback. Institution and procedure recommendations are separate and use the same binary choice. |
| FR-R02 | A procedure rating stands on its own. The optional guided review is submitted explicitly and records the user's own experience. |
| FR-R03 | Validate target identity and the account at submission. A missing or unsupported target produces a clear failure. Recommendations and reviews do not verify information. |

### Participating concepts

Account, institution, procedure, recommendation, and written procedure review.

### Open policies and contracts

A USER may replace their current binary rating. Submitted written reviews are immutable and identify the exact procedure revision. When a newer revision becomes current, display an earlier-revision label without moving the review. These rules were approved on 2026-11-30; exact question wording remains open. Email outreach and reminders are recorded separately as [post-MVP engagement ideas](../../decisions.md#post-mvp-user-engagement).

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| FR-01-A01 | A user recommends an institution and does not recommend a procedure it offers. | Store and display the ratings separately for their respective targets. |
| FR-01-A02 | A user rates a procedure and completes the optional questions. | Keep the rating and publish the written procedure review after submission. |
| FR-01-A03 | A guest attempts to submit feedback or a signed-in user submits against an unavailable target. | Require sign-in or return an explained target failure. |

## FR-02 — Vote on a review or report content

| Contract field | Specification |
|---|---|
| ID and name | FR-02 — Vote on a review or report content |
| MVP feature and outcome | Collect basic review votes and report incorrect or outdated content for manual handling. |
| Actors and responsibilities | The signed-in USER votes or reports. Feedback and Reputation records the action. The responsible representative or admin handles a report within scope. |
| Trigger and preconditions | The user opens a written review to vote or selects identifiable content to report. |
| Main flow | Record an upvote or downvote on a review, or submit a report tied to the affected content and make it available to the responsible actor. |
| Rules and exceptions | FR-R04 through FR-R06. |
| Acceptance examples | FR-02-A01 through FR-02-A03 below. |

### Main flow

1. Validate the Account and selected review or report target.
2. For a vote, record the account's current upvote or downvote. Calculate review author karma from received upvotes minus downvotes.
3. For a report, record the affected content reference and reason. Route it for manual handling by the responsible representative or an admin within their authority. If a correction requires a content decision, the authorized actor follows [IR-02](../information-review/processes.md#ir-02--review-a-reusable-claim-or-procedure).

### Rules and responsibility

| ID | Rule |
|---|---|
| FR-R04 | Each account contributes at most one current vote per review. A repeat has no additional effect and a changed vote replaces the previous one. Keep review votes separate from institution and procedure recommendations. |
| FR-R05 | Reports identify the affected content and why it appears incorrect or outdated. Representatives handle reports within current institutional scope. Keep private conversation content out of the report handoff. |
| FR-R06 | Votes and reports leave verification unchanged. Authoritative confirmation, correction, or rejection follows Information Review. |

### Participating concepts

Review vote, author karma, content report, scoped representative, and authoritative review decision.

### Open policies and contracts

Report triage screens, escalation rules, and automatic review queues are deferred. The MVP needs a scoped manual handoff. The physical delivery method and report retention remain open.

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| FR-02-A01 | A user repeats an upvote and later switches it to a downvote. | Karma counts the final vote once. The institution or procedure rating is unchanged. |
| FR-02-A02 | A user reports an outdated procedure. | The report reaches the scoped representative or admin. Any authoritative correction follows IR-02. |
| FR-02-A03 | An unrelated representative attempts to read a restricted report. | Access is denied. |
