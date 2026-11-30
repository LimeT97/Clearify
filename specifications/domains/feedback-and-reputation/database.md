# Feedback and Reputation — Database

**Status:** Done for the approved minimum MVP specification. Physical storage remains pending.

[Processes](./processes.md) · [Model](./model.md)

## Scope and conventions

Feedback owns ratings, written procedure reviews, current review votes, and reports. Account, institution, procedure, and affected content references resolve through their owners. A reusable procedure reference identifies a procedure from Knowledge and Procedures. Data used to authorize report handling comes from current organizational scope.

## Focused storage view

```mermaid
erDiagram
    procedure_review ||--o{ review_vote : receives
    rating {
        id id PK
        ref account_ref
        enum target_kind
        ref target_ref
        enum recommendation
    }
    procedure_review {
        id id PK
        ref author_account_ref
        ref procedure_ref
        text body
    }
    review_vote {
        id review_id PK,FK
        ref voter_account_ref PK
        enum direction
    }
    content_report {
        id id PK
        ref reporter_account_ref
        enum target_kind
        ref target_ref
        text reason
    }
```

## Table definitions

### rating

| Field | Definition |
|---|---|
| id | Stable logical rating identifier. |
| account_ref | Required reference to the submitting Account. |
| target_kind | INSTITUTION or PROCEDURE. |
| target_ref | Required exact target identifier of the corresponding kind. |
| recommendation | RECOMMEND or DO_NOT_RECOMMEND. |
| submitted_at | Actual submission time. |

Resolve the target by its kind and identifier. Institution and procedure feedback are separate even when the procedure belongs to that institution.

### procedure_review

| Field | Definition |
|---|---|
| id | Stable written review id. |
| author_account_ref | Required reference to the submitting Account. |
| procedure_ref | Required reference to the reusable procedure being reviewed. |
| procedure_revision_ref | Required exact revision of that procedure at submission; immutable together with the submitted body. |
| body | Explicitly submitted written experience from the guided questions. |
| submitted_at | Actual publication submission time. |

A written review can follow a procedure rating. It has its own submission and does not require or imply any vote. Edited or new procedure versions keep their identity boundaries. Submitted reviews remain immutable. When a different revision becomes current, mark the review as referring to an earlier revision without changing its target.

### review_vote

| Field | Definition |
|---|---|
| review_id | Required reference to one written review and part of the primary key. |
| voter_account_ref | Required signed-in Account reference and part of the primary key. |
| direction | UP or DOWN. |
| updated_at | Actual time the current vote was set. |

The composite key permits one current vote per account per review. Derive an author's karma as the number of current UP votes minus the number of current DOWN votes on reviews they authored.

### content_report

| Field | Definition |
|---|---|
| id | Stable report identifier. |
| reporter_account_ref | Required submitting Account reference. |
| target_kind | Kind of affected content resolved under the owning contract. |
| target_ref | Required affected content reference. Use its exact revision when the owner supplies one. |
| reason | Submitted reason the content appears incorrect or outdated. |
| submitted_at | Actual receipt time. |

Manual handling uses the report and the current authority for its target under [IB-05](../institutions-and-branches/processes.md#ib-05--obtain-institution-and-branch-records). Keep private conversation data out of the handoff. [IR-02](../information-review/processes.md#ir-02--review-a-reusable-claim-or-procedure) defines any later authoritative decision.

## Rule-to-enforcement mapping and transactions

- **FR-R01–FR-R03:** Validate current sign-in and the target before accepting each submission. Persist the rating first. If the optional written review is submitted, validate the procedure again and persist the review independently.
- **FR-R04:** Atomically set the current vote using the composite key. A repeated value leaves the vote count unchanged. A new direction replaces the old one. Compute karma from committed votes.
- **FR-R05–FR-R06:** Save the affected content and reason before acknowledging receipt. Recheck current target scope when supplying a report to a representative or admin. Review outcomes follow Information Review. Ratings, votes, and reports leave verification unchanged.

## Acceptance consistency review

| Cases | Coverage |
|---|---|
| FR-01-A01–A03 | Separate rating targets, optional explicit review, account and target errors. |
| FR-02-A01–A03 | Idempotent vote changes, derived karma, scoped report handoff, and denial outside assignment. |

## Open policies and limitations

One current rating per account and target can be replaced. Written reviews cannot be edited after submission and retain their exact procedure revision with an earlier-revision label when applicable. Report retention remains open. Email outreach, reminders, and an automated review queue are outside this MVP design.
