# Identity and Access — Database

**Status:** Done for the approved minimum MVP specification. Physical storage remains pending.

[Processes](./processes.md) · [Model](./model.md)

## Scope and conventions

Account, session, and provisioning identifiers are logical keys. Institutions and Branches owns assignment records and the external [provisioning correlation](../institutions-and-branches/database.md#institution_operation). Situation Guidance owns private conversation records.

## Focused storage view

```mermaid
erDiagram
    account ||--o{ account_session : authenticates
    account ||--o{ representative_provisioning : resolves
    account {
        id id PK
        text email_key UK
        enum role
        text password_verifier
    }
    account_session {
        id id PK
        id account_id FK
        timestamp expires_at
        timestamp ended_at
    }
    representative_provisioning {
        ref provisioning_correlation PK
        id account_id FK
        text request_fingerprint
        timestamp resolved_at
    }
```

## Table definitions

### account

| Field | Definition |
|---|---|
| id | Stable Account identity used by consuming domains. |
| email_key | Unique lookup key under one documented email normalization policy. |
| role | USER, REPRESENTATIVE, or ADMIN. Resolve the current value on protected requests. |
| password_verifier | Password hash suitable for authentication. May be absent before activation, in which case email/password sign-in fails. |

For a new representative, the authorized creator supplies the initial password under the [approved provisioning policy](../../decisions.md#implementation-boundaries). Persist only its verifier. Reusing an eligible REPRESENTATIVE during initial onboarding or branch delegation preserves the existing identity and password. Never promote a different role through email matching. Store credential verifiers separately from outward-facing account responses. Email lookup trims surrounding whitespace and lowercases. Google and Facebook sign-in require a later design.

### account_session

| Field | Definition |
|---|---|
| id | Stable internal session record identity. |
| account_id | Required reference to the authenticated Account. |
| session_verifier | Unique server-side verifier for an opaque session credential. |
| created_at | Actual successful sign-in time. |
| expires_at | Exactly 12 hours after successful creation; requests do not extend it. |
| ended_at | Optional actual sign-out or invalidation time. |

Resolve the session and current Account together. A valid session is unexpired and has no end time. Keep raw session credentials out of persisted records and logs.

### representative_provisioning

| Field | Definition |
|---|---|
| provisioning_correlation | Unique trusted key supplied by the institution operation. |
| account_id | Required reference to the resolved representative Account. |
| request_fingerprint | Identifies the same authorized provisioning intent, excluding credentials. |
| resolved_at | Actual resolution time. |

A row means Identity resolved the Account. Institutions and Branches records assignment completion separately.

## Rule-to-enforcement mapping and transactions

- **IA-R01–IA-R03:** Guest guidance uses public access. Require a valid session and read the current role for protected requests. Consuming domains enforce conversation ownership and current representative assignments.
- **IA-R04–IA-R06:** Validate the institution operation and current requester authority. Serialize provisioning per correlation and email key. Within one transaction, resolve an eligible Account or create it, then persist the provisioning record. Matching retries return the existing Account after authorization checks. Conflicting intent or ineligible email reuse returns a conflict. Independent institution assignment failure leaves the resolution available for reconciliation.
- Sign-in creates a session after successful credential validation. Sign-out sets its end time. Physical consistency between identity checks and concurrent assignment or resource writes remains an integration contract.

## Acceptance consistency review

| Cases | Coverage |
|---|---|
| IA-01-A01–A04 | Guest guidance, valid demo sign-in, invalid/ended sessions, owner-only history, and assigned scope. |
| IA-02-A01–A03 | New main representative resolution, eligible branch-account reuse, and same Account recovery after assignment failure. |

## Open policies and limitations

Session duration, email normalization, initial passwords, and existing-representative reuse are settled in the [approved technical choices](../../decisions.md#approved-technical-choices--2026-11-29). Sign-out immediately ends the server-side session. Raw opaque session credentials travel in an HttpOnly cookie and are not persisted. Concrete password hashing, cookie transport configuration, and coordinated permission enforcement remain implementation responsibilities. Self-registration, external sign-in, and account settings remain deferred.
