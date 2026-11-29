# Standards

## Separate concerns

**Applies when** we implement or review domain rules that interact
with the UI, persistence, or an external system.

**Practice** — Keep the domain rule in the domain code. Give
presentation, storage, and integration code responsibility for how
they display, persist, or exchange information.

**Example** — The content-review logic determines whether information
has been rejected. The frontend displays eligible information, and
persistence code stores the review outcome.

## Hide changeable design decisions

**Applies when** we design or change an interface used by another module.

**Practice** — Expose the operations and information callers need.
Keep storage choices, algorithms, and third-party details inside
the module that owns them.

**Example** — Let callers request an institution's procedures without
exposing the database tables or queries used to retrieve them.

## Keep cohesion high

**Applies when** we decide where a responsibility belongs or review
changes that span several modules.

**Practice** — Group responsibilities that change for the same reason.
Use the domain rule or responsibility to decide where they belong.
If a module changes for unrelated reasons on behalf of different
groups, split those responsibilities so each has a clear owner.

**Example** — Keep the rules for confirming, correcting, and rejecting
information together. Keep changes to how source documents are
retrieved with the source-retrieval responsibility.

## Keep coupling purposeful

**Applies when** we add or review a dependency between modules.

**Practice** — Make the reason for the dependency clear. Give callers
access to the operations and data they need without requiring them
to depend on unrelated capabilities.

**Example** — If guidance needs an institution's opening hours, give
it access to those hours and their uncertainty. Editing the
institution's profile belongs outside that interface.

## Extend behavior at known points of variation

**Applies when** we implement multiple variants of the same domain rule.

**Practice** — Keep shared behavior in one place and give each variant
a defined place to implement its rule. Introduce an extension point
when the variation is known.

**Example** — If supported source types need different extraction
methods, let the shared source-processing flow call the extractor
for that type.

## Preserve contracts across implementations

**Applies when** callers can use more than one implementation of
the same interface.

**Practice** — Each implementation must preserve the inputs, results,
error behavior, and guarantees that callers rely on.

**Example** — If the procedure-list interface promises an empty list
when an institution has no procedures, both the database implementation
and the test implementation return an empty list for that case.

## Invert and inject infrastructure dependencies

**Applies when** a domain rule depends on time, storage, or an
external service.

**Practice** — Define the interface the use case needs. Have the
application supply an implementation through that interface when
it wires the use case.

**Example** — The content-review use case receives a clock. The
application supplies the system clock, and tests supply a fixed
clock to check the recorded approval date.

## Test observable behavior through public interfaces

**Applies when** we write or review tests for a rule, feature, or
acceptance scenario.

**Practice** — Exercise the behavior through a public interface and
assert the outcome callers can observe. Write acceptance scenarios
in domain terms so they describe the user's goal and expected result.

**Example** — When an authorized representative rejects information
through GrillMe, submit the review through the public review interface
and verify that the information no longer appears in recommendations.
The scenario can stay the same if the internal filtering logic moves.

## Keep tests fast, isolated, and repeatable

**Applies when** we write or review automated tests.

**Practice** — Use the lightest setup that exercises the intended
behavior. Control time, randomness, shared state, and external
services when they affect the result. Coordinate concurrent actions
when their order matters to the scenario.

**Example** — Test the recorded approval date with a fixed clock
and isolated review data so the result stays the same when the
suite runs later or in parallel.
