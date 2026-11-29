# Information Review (GrillMe) — Model

**Status:** Done for the approved MVP specification scope. Runtime integration remains pending.

[Processes](./processes.md) · [Database](./database.md)

## Responsibilities

| Concept | Responsibility |
|---|---|
| ReviewSession | Tracks one review of an exact current target and its authorized scope. A clarified or corrected target replaces the previous target before the session can finish. |
| ReviewDecision | Records the final action, exact target, actual reviewer and date. A later review uses a new session and retains the prior decision. |
| GrillMeSetup | Admin-managed default and optional institution override. Every effective setup requires immediate upload clarification. |
| ReviewTarget | Reference to an upload interpretation registered for a staged source revision or a reusable knowledge revision. Knowledge and Procedures owns both target types. |

## Class diagram

```mermaid
classDiagram
    ReviewSession "1" -- "0..1" ReviewDecision : records
    ReviewSession "0..*" --> "1" ReviewTarget : current target
    ReviewDecision "0..*" --> "1" ReviewTarget : exact decided target
    ReviewSession "0..*" --> "1" GrillMeSetup : effective setup
    ReviewDecision "0..*" --> "1" Account : actual reviewer
    class ReviewTarget {
        <<external>>
    }
    class Account {
        <<external>>
    }
```

The session stays pending while the reviewer clarifies or corrects the target. An abandoned or unavailable interaction has no final decision. A finalized session retains the exact target as reviewed. Sources owns availability. Knowledge and Procedures owns confirmed clarification context and reusable content. Information Review owns the decision.

## Process sequences

### IR-01 — Review a staged file interpretation

```mermaid
sequenceDiagram
    actor R as Scoped reviewer
    participant K as Knowledge and Procedures
    participant I as GrillMe
    participant S as Sources
    K->>I: Submit registered interpretation and staged revision
    I->>S: Check current registered target
    I->>I: Check current scope and resolve admin setup
    I-->>R: Present interpretation and permitted evidence
    loop Clarification needed
        R->>I: Resolve misunderstanding or contradiction
        I->>K: Apply resolutions to the interpretation
        K->>S: Register the distinct current interpretation
        K-->>I: Return exact registered target
        I-->>R: Present current interpretation
    end
    alt Confirmed and current scope and target match
        R->>I: Confirm exact interpretation
        I->>I: Record decision and pending delivery together
        I->>S: Deliver exact confirmation with stable identity
        S->>S: Recheck target scope and version before admission
    else Unconfirmed or stale or unavailable
        I-->>R: Report pending review or current-target conflict
    end
```

Check authority on access and again before recording the decision. Resolutions remain with the interpretation and can inform ordinary work within scope after admission. A retry delivers the existing decision.

### IR-02 — Review a reusable claim or procedure

```mermaid
sequenceDiagram
    actor R as Scoped reviewer
    participant K as Knowledge and Procedures
    participant I as GrillMe
    K->>I: Submit exact knowledge revision
    I->>I: Check current scope and resolve admin setup
    I-->>R: Present revision and permitted evidence
    opt Correction proposed
        R->>I: Propose correction
        I->>K: Prepare distinct corrected revision
        K-->>I: Return corrected target
        I-->>R: Present corrected revision
    end
    R->>I: Confirm exact revision or reject it
    alt Scope and target match
        I->>I: Record exact decision and pending delivery together
        I->>K: Deliver outcome with stable identity and order
        K->>K: Apply to matching revision and retain history
    else Authority lost or target stale
        I-->>R: Report conflict
    end
```

Only actual successful review provides a new verification date. Knowledge and Procedures evaluates freshness and supplies the current status to Situation Guidance.
