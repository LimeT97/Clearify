# Information Review (GrillMe) — Processes

**Status:** Two MVP processes, class model, sequences, and logical storage approved. Done for the approved specification scope. The consistency check and consumer cross-references are complete. Runtime integration remains pending.

[Domain map](../../domain-analysis.md) · [MVP decisions](../../decisions.md) · [Model](./model.md) · [Database](./database.md)

## Scope and ownership

Information Review presents the exact target to an authorized reviewer and records the decision, reviewer, and actual decision date. [Sources](../sources/processes.md) owns file admission and access. [Knowledge and Procedures](../knowledge-and-procedures/processes.md) prepares interpretations and content revisions, applies content decisions, and evaluates freshness. [Institutions and Branches](../institutions-and-branches/processes.md#ib-05--obtain-institution-and-branch-records) supplies current assignment and scope.

An admin manages the default GrillMe setup and optional institution overrides. Representatives use the effective setup. Every setup requires immediate review of initial and replacement files. The MVP defers a settings UI, a feedback-driven review queue, scheduling, and reminders.

Use [IA-01](../identity-and-access/processes.md#ia-01--sign-in-and-identify-the-current-account) for the current Account and role and IB-05 for representative scope. Reports under [FR-02](../feedback-and-reputation/processes.md#fr-02--vote-on-a-review-or-report-content) may lead to manual IR-02 review by an authorized representative or admin.

## MVP processes

| ID | Process | Actor | Observable outcome |
|---|---|---|---|
| IR-01 | Review a staged file interpretation | Authorized representative or admin | Sources receives the decision on the exact interpretation and determines whether to complete the upload. |
| IR-02 | Review a reusable claim or procedure | Authorized representative or admin | Knowledge and Procedures receives the exact revision outcome and applies its eligibility and freshness rules. |

## IR-01 — Review a staged file interpretation

| Contract field | Specification |
|---|---|
| ID and name | IR-01 — Review a staged file interpretation |
| MVP feature and outcome | Immediate GrillMe verifies the model's interpretation before Sources makes an initial or replacement upload available. |
| Actors and responsibilities | Knowledge and Procedures supplies the registered interpretation. The authorized representative or admin reviews it. Information Review records the outcome. Sources completes admission when its checks pass. |
| Trigger and preconditions | Knowledge and Procedures submits the exact current interpretation for a staged file revision under KP-01 and SRC-R06. The reviewer has current authority for the target scope. |
| Main flow | Present the interpretation, collect the reviewer action, and send the authoritative outcome to Sources. |
| Rules and exceptions | Apply IR-R01 through IR-R04. |
| Acceptance examples | IR-01-A01 through IR-01-A05 below. |

### Main flow

1. Check current reviewer authority and validate the exact staged source revision and registered interpretation.
2. Present the interpretation and any evidence the reviewer is authorized to inspect. The reviewer confirms a clear interpretation or discusses misunderstandings, disagreements, and contradictions with the model.
3. Knowledge and Procedures incorporates the resolved points into a distinct interpretation and registers it as the current target with Sources. Continue clarification until the reviewer confirms the exact current interpretation. Save the resolutions with the file revision for later use within its institution or branch, subject to admission and source access.
4. Record the final decision with its exact target, reviewer, and actual decision date. Supply it to Sources. Sources rechecks the current target, source state and version, and authority before completing admission.

### Rules and responsibility

| ID | Rule |
|---|---|
| IR-R01 | Check current authority for review access and decision submission. A main representative acts within their institution, a local representative within assigned branches, and an admin within platform authority. Evidence access follows Sources restrictions. |
| IR-R02 | Every initial and replacement file goes through immediate GrillMe with its exact staged revision and current interpretation. A correction has a distinct target that must be accepted. |
| IR-R03 | Sources completes admission only after matching confirmation or corrected acceptance. Unresolved differences or an ended session without confirmation leave the staged revision pending and unavailable for ordinary use. Unavailable review, stale confirmation, or target mismatch also prevent admission. The prior accepted revision retains its independent eligibility. |
| IR-R04 | Keep the actual reviewer, date, and exact decision target. Retries preserve the identity and meaning of a recorded decision. Upload interpretation acceptance applies only to that target. |

### Participating concepts

Staged source revision, registered upload interpretation, reviewer authority, review decision, and source admission.

### Open policies and contracts

The [logical design](./database.md#rule-to-enforcement-mapping-and-transactions) defines decision identity, target matching, and retries. Physical delivery and coordination remain implementation contracts.

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| IR-01-A01 | An authorized reviewer confirms the current interpretation of a new file. | Sources completes the upload after its current checks pass. |
| IR-01-A02 | The reviewer corrects the interpretation and accepts the corrected target. | Only that registered interpretation can complete admission. Its confirmed resolutions are reusable as scoped context after admission. |
| IR-01-A03 | A replacement session ends before a contradiction is resolved and confirmed, or review is unavailable. | The staged revision stays unavailable for ordinary use. The previous accepted revision retains its independent eligibility. |
| IR-01-A04 | A reviewer loses assignment or a delayed decision targets an obsolete interpretation. | The unauthorized action is refused or the stale decision fails admission checks. |
| IR-01-A05 | A recorded decision is delivered again. | Retry uses the original decision identity and date. Sources handles it without another admission. |

## IR-02 — Review a reusable claim or procedure

| Contract field | Specification |
|---|---|
| ID and name | IR-02 — Review a reusable claim or procedure |
| MVP feature and outcome | An authorized reviewer decides whether the exact reusable revision is accurate. Knowledge and Procedures applies the authoritative outcome. |
| Actors and responsibilities | Knowledge and Procedures supplies the revision and permitted evidence. The representative or admin reviews it. Information Review owns the decision history. |
| Trigger and preconditions | A claim or procedure revision is submitted for review under KP-01 or KP-02, or a previously reviewed revision is submitted for another actual review. Check the reviewer's current scope. |
| Main flow | Present the exact revision, obtain the action, and record and supply the corresponding outcome. |
| Rules and exceptions | Apply IR-R01 and IR-R05 through IR-R07. |
| Acceptance examples | IR-02-A01 through IR-02-A05 below. |

### Main flow

1. Check scope and present the exact claim or procedure revision and permitted evidence. Reusable review operates on eligible source material under Knowledge and Procedures rules.
2. The reviewer confirms a clear interpretation or discusses misunderstandings, disagreements, and contradictions with the model. For corrections, Knowledge and Procedures prepares a distinct revision and the reviewer accepts that revision explicitly.
3. Record the actual outcome, reviewer, date, and target. Supply the outcome to Knowledge and Procedures for version-checked application and preserve earlier decisions.

### Rules and responsibility

| ID | Rule |
|---|---|
| IR-R05 | An outcome applies to the exact reviewed revision. Confirmation can be retained for unchanged content. Changed content needs its own outcome and cannot inherit approval. |
| IR-R06 | Knowledge and Procedures excludes rejected content from current supply and preserves history. Pending claims follow their existing eligibility rules. An unaccepted procedure draft is unavailable as a usable baseline. Stale outcomes cannot overwrite a newer current revision. |
| IR-R07 | Only actual successful re-verification provides a new verification date. Knowledge and Procedures evaluates expiry and keeps eligible expired information visible with its last actual verification date and not currently verified status. |

### Participating concepts

Reusable knowledge revision, evidence reference, reviewer authority, review decision, and review history.

### Open policies and contracts

The [decision table](./database.md#review_decision) defines ordering and delivery to Knowledge and Procedures. Freshness calculation is defined in the [existing freshness policy](../knowledge-and-procedures/database.md#freshness_policy).

### Scenario walkthroughs

| ID | Starting state and action | Expected outcome |
|---|---|---|
| IR-02-A01 | An authorized reviewer confirms a supported procedure draft. | The exact accepted revision and actual reviewer/date are supplied to Knowledge and Procedures for selection. |
| IR-02-A02 | The reviewer corrects a claim and accepts the new revision. | The corrected revision receives the decision. Earlier content and decisions are preserved. |
| IR-02-A03 | The reviewer rejects a claim used in earlier guidance. | Knowledge and Procedures excludes the rejected claim from current supply. Situation Guidance can flag earlier guidance while retaining its history. |
| IR-02-A04 | A late decision refers to an older revision. | The decision stays bound to its target and cannot overwrite the current revision. |
| IR-02-A05 | Verification expires and the content is later reviewed successfully. | The prior verification date remains visible after expiry. The actual successful re-review supplies the new date. |

## Open policies

The exact settings available to admins and the physical review interfaces are deferred. Admin-managed setup, institutional review scope, and immediate file review remain requirements.
