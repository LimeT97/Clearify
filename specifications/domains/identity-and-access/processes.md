# Identity and Access — Processes

**Status:** Done for the approved minimum MVP specification. Processes, diagrams, logical storage, and consumer cross-references are complete. Implementation remains pending.

[Domain map](../../domain-analysis.md) · [Decisions](../../decisions.md) · [Model](./model.md) · [Database](./database.md)

## Scope and ownership

Identity and Access owns Account identity, authentication, and account roles. Institutions and Branches owns representative assignments and their organizational scope. Situation Guidance owns conversation history and enforces ownership using the authenticated Account. Sources, Knowledge and Procedures, and Information Review enforce their own operation and evidence permissions.

## MVP processes

| ID | Process | Actor | Observable outcome |
|---|---|---|---|
| IA-01 | Sign in and identify the current account | Guest or account holder | Guest guidance remains available. Successful email/password sign-in identifies the Account and its current role for protected operations. |
| IA-02 | Provision a representative account | ADMIN or main REPRESENTATIVE through Institutions and Branches | The approved institution workflow receives a stable eligible Account reference for the intended assignment. |

## IA-01 — Sign in and identify the current account

| Contract field | Specification |
|---|---|
| ID and name | IA-01 — Sign in and identify the current account |
| MVP feature and outcome | Sign in using pre-created demo accounts with email/password. |
| Actors and responsibilities | The account holder supplies credentials. Identity and Access validates them and supplies the current Account and role. Each consuming domain checks its operation permissions. |
| Trigger and preconditions | An account holder signs in or a protected operation needs the current identity. Guest guidance requires no credentials. |
| Main flow | Validate sign-in, establish an authenticated session, resolve the current account for protected requests, and end the session on sign-out. |
| Rules and exceptions | IA-R01 through IA-R03. |
| Acceptance examples | IA-01-A01 through IA-01-A04 below. |

### Main flow

1. On successful email/password authentication, establish a session bound to a stable Account identity. Failed sign-in grants no authenticated session.
2. For a protected request, resolve the Account and current role from trusted server-side state. The consuming domain checks ownership or current assignment as applicable.
3. End the authenticated session on sign-out. Guest guidance remains available.

### Rules and responsibility

| ID | Rule |
|---|---|
| IA-R01 | Guest is an unauthenticated state. Guests can access guidance and public details. Account-linked history and user feedback submission require sign-in. |
| IA-R02 | Verify credentials and resolve the current Account and role server-side. Missing, invalid, or ended authentication grants no protected access. |
| IA-R03 | USER, REPRESENTATIVE, and ADMIN are the account roles. Main and local representatives are assignments within REPRESENTATIVE. Saved conversations are owner-only for every role. |

### Participating concepts

Account, authenticated session, role, and external representative assignment.

### Open policies and contracts

Use the [approved technical choices](../../decisions.md#approved-technical-choices--2026-11-29): server-side opaque sessions carried by an HttpOnly cookie have a fixed 12-hour lifetime without sliding extension and end immediately on sign-out. Email lookup trims surrounding whitespace and lowercases. Store password verifiers and session verifiers, never raw credentials. Self-registration and account settings are deferred. Google and Facebook sign-in are planned beyond the minimum MVP.

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| IA-01-A01 | A guest opens guidance and later requests account-linked history. | Guidance is available. Saved history requires sign-in. |
| IA-01-A02 | A demo user signs in with valid credentials and opens their history. | Situation Guidance receives the Account identity and permits its owner to open it. |
| IA-01-A03 | Sign-in credentials are invalid or a protected request uses an ended session. | The operation grants no protected access. |
| IA-01-A04 | An authenticated admin requests another account's private history, or a representative acts outside their assigned scope. | The consuming domain denies the request. |

## IA-02 — Provision a representative account

| Contract field | Specification |
|---|---|
| ID and name | IA-02 — Provision a representative account |
| MVP feature and outcome | Supply the Account needed for authorized institution or branch onboarding. |
| Actors and responsibilities | ADMIN requests the main representative through IB-01. The main REPRESENTATIVE requests branch representative provisioning through IB-04. Identity and Access resolves the Account. Institutions and Branches owns assignment. |
| Trigger and preconditions | An authorized institution operation requests provisioning with its stable operation reference and the representative's email. |
| Main flow | Validate intent, resolve or create the eligible Account within the calling process rules, and return its stable reference. |
| Rules and exceptions | IA-R04 through IA-R06. |
| Acceptance examples | IA-02-A01 through IA-02-A03 below. |

### Main flow

1. Accept the request from the authorized institution workflow. Resolve repeat delivery using the operation reference.
2. Create the intended representative account, or return an existing eligible representative where the calling process permits reuse. Return a conflict when the email belongs to an account whose eligibility or reuse cannot be established.
3. Return the Account reference to Institutions and Branches. Its assignment gives the representative their permitted scope.

### Rules and responsibility

| ID | Rule |
|---|---|
| IA-R04 | Provisioning reuses the calling workflow's authorization. The caller cannot choose an arbitrary role or organizational scope. |
| IA-R05 | A representative identity matched to an existing eligible Account can be reused under IB-R20. A retried provisioning operation must not create duplicate Accounts or silently elevate an existing unrelated Account. |
| IA-R06 | Account provisioning alone grants no institution or branch access. If the assignment fails, reconcile or retry the operation using the same Account reference. |

### Participating concepts

Account, representative role, external institution operation, and external assignment.

### Open policies and contracts

ADMIN may create a new REPRESENTATIVE or select an existing eligible REPRESENTATIVE during initial institution creation. A main representative may likewise create or reuse an eligible branch representative under IB-R20. Existing accounts retain their identity and credentials; do not promote unrelated roles. The authorized creator supplies an initial password only for a new account: ADMIN for main onboarding, main representative for branch delegation. Retries resolve the same account through the provisioning correlation and do not reset its password. See [approved technical choices](../../decisions.md#approved-technical-choices--2026-11-29).

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| IA-02-A01 | An admin creates an institution for a new main representative. | Provision one Account and return its reference for IB-01 to complete the assignment. |
| IA-02-A02 | The main representative assigns an eligible existing representative to another branch within scope. | IB-04 reuses the Account and controls the assignment. |
| IA-02-A03 | The Account is created but assignment fails, and the request is retried. | The retry reconciles the same Account. Branch or institution permissions require a valid assignment. |
