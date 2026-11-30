# Feedback and Reputation — Model

**Status:** Done for the approved minimum MVP specification. Implementation remains pending.

[Processes](./processes.md) · [Database](./database.md)

## Responsibilities

| Concept | Responsibility |
|---|---|
| Rating | Binary recommendation from one account for one institution or procedure. |
| ProcedureReview | Written experience submitted by one account for one procedure. |
| ReviewVote | One account's current upvote or downvote on a written review. Received votes determine the author's karma. |
| ContentReport | A report by one account about identifiable content, with a reason and restricted manual handoff. |

## Class diagram

```mermaid
classDiagram
    Account "1" -- "0..*" Rating : submits
    Account "1" -- "0..*" ProcedureReview : authors
    Account "1" -- "0..*" ReviewVote : casts
    Account "1" -- "0..*" ContentReport : files
    FeedbackTarget "1" -- "0..*" Rating : receives
    Procedure "1" -- "0..*" ProcedureReview : receives
    ProcedureReview "1" -- "0..*" ReviewVote : receives
    ReportTarget "1" -- "0..*" ContentReport : concerns
    class Account {
        <<external>>
    }
    class FeedbackTarget {
        <<external>>
    }
    class Procedure {
        <<external>>
    }
    class ReportTarget {
        <<external>>
    }
```

FeedbackTarget identifies either one institution or one procedure. ReportTarget identifies the affected content. Their owning domains supply identity and scope. Ratings and votes are separate. A submitted written review is immutable and retains the exact procedure revision. Display an earlier-revision label when a newer revision becomes current. A USER can replace their current binary rating. Scope and decisions for content correction come from the existing organizational and review contracts.

## Process sequences

### FR-01 — Rate a target and optionally review a procedure

```mermaid
sequenceDiagram
    actor U as User
    participant F as Feedback and Reputation
    participant O as Identity and target owners
    U->>F: Submit recommendation for selected target
    F->>O: Validate account and target
    alt Account and target valid
        F->>F: Record institution or procedure rating
        F-->>U: Confirm submitted rating
        opt User chooses to review the procedure
            F-->>U: Ask short follow-up questions
            U->>F: Submit written review
            F->>O: Recheck account and procedure
            F-->>U: Publish review on success or return failure
        end
    else Sign-in required or target unavailable
        F-->>U: Explain failure
    end
```

The recommendation remains submitted if the user skips or leaves the optional questions. The written review requires its own submission.

### FR-02 — Vote on a review or report content

```mermaid
sequenceDiagram
    actor U as User
    participant F as Feedback and Reputation
    participant O as Identity and target owners
    actor R as Scoped representative or admin
    U->>F: Vote on review or submit content report
    F->>O: Validate account and exact target
    alt Invalid account or target
        F-->>U: Explain failure
    else Review vote
        F->>F: Save current vote per account and review
        F-->>U: Return vote result and derived karma
    else Content report
        F->>F: Record affected content and reason
        F-->>U: Acknowledge report
        R->>F: Request report for manual handling
        F->>O: Check current report scope
        F-->>R: Supply permitted report or deny access
    end
```

Reports carry the permitted content reference and reason. Situation Guidance private conversations stay within their own boundary. If an authoritative correction is needed, the responsible actor follows Information Review.
