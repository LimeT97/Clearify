# Identity and Access — Model

**Status:** Done for the approved minimum MVP specification. Implementation remains pending.

[Processes](./processes.md) · [Database](./database.md)

## Responsibilities

| Concept | Responsibility |
|---|---|
| Account | Stable identity with one current role and an email/password credential. |
| Session | Authenticated access for one Account until sign-out or expiry. |
| ProvisioningRecord | Stable correlation between an authorized institution operation and the representative Account it resolved. |
| InstitutionOperation | External onboarding or delegation request. Institutions and Branches owns assignments and their scope. |

## Class diagram

```mermaid
classDiagram
    Account "1" -- "0..*" Session : authenticates
    Account "1" -- "0..*" ProvisioningRecord : resolved account
    ProvisioningRecord "0..1" --> "1" InstitutionOperation : correlates
    class InstitutionOperation {
        <<external>>
    }
```

A Guest has no authenticated session. Protected operations use the current Account role and the consuming domain's ownership or assignment check.

## Process sequences

### IA-01 — Sign in and identify the current account

```mermaid
sequenceDiagram
    actor P as Person
    participant I as Identity and Access
    participant D as Consuming domain
    alt Guest requests public guidance
        P->>D: Request public guidance
        D-->>P: Provide guest access
    else Email and password
        P->>I: Submit credentials
        alt Valid credentials
            I-->>P: Establish account session
            P->>D: Make protected request
            D->>I: Resolve session and current role
            D->>D: Check ownership or current assignment
            D-->>P: Authorized result or denial
            P->>I: Sign out
            I->>I: End session
        else Invalid credentials
            I-->>P: Sign-in failed
        end
    end
```

An invalid, expired, or ended session cannot authorize a protected operation. Saved history always requires the owning account.

### IA-02 — Provision a representative account

```mermaid
sequenceDiagram
    actor A as Admin or main representative
    participant B as Institutions and Branches
    participant I as Identity and Access
    A->>B: Request institution onboarding or branch delegation
    B->>B: Check current authority
    B->>I: Resolve representative using stable operation key
    alt Matching retry
        I-->>B: Return the same account
    else Eligible new or reusable account
        I->>I: Record account resolution atomically
        I-->>B: Return account reference
    else Conflict or unavailable
        I-->>B: Return provisioning failure
    end
    opt Eligible account returned
        B->>B: Recheck authority and attempt assignment
        alt Assignment succeeds
            B-->>A: Report completed onboarding or delegation
        else Assignment fails
            B-->>A: Report failure and retain retry reference
        end
    end
```

Identity supplies a stable Account reference. Institutions and Branches grants scoped access through the assignment.
