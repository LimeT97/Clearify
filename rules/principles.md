# Principles

## Start with the problem

**Applies when** we define a feature or choose a solution.

**Practice** — Identify who has the problem, what they need to accomplish,
and what observable outcome would count as success. Use the existing spec
when it already answers those questions.

**Example** — A request to “add an institution dashboard” proposes a solution.
Ask what people need to accomplish. If they need to prepare for a visit,
success means they can identify the relevant branch, understand the steps,
and find what to bring.

## Discover rules through examples

**Applies when** we define or change a domain rule and a realistic case
could reveal an exception or change how the rule works.

**Practice** — Walk through the case together. Identify the event or
condition that determines the outcome. Write down the rule precisely
enough to tell what happens at the boundary.

**Example** — If a representative approves information and its source later
changes, walk through what the user should see and what needs another
review. Agree the rule before implementing it.

## Use a ubiquitous language

**Applies when** we discuss, specify, implement, or test a domain concept.

**Practice** — Use the agreed term for a concept within its context.
If two terms seem to mean the same thing, or one term seems to carry
different meanings, flag the ambiguity and suggest how to clarify it.
Use that term when naming types, methods, events, and errors that
represent the concept.

**Example** — A spec uses “institution” for both an organization and a
particular branch. Flag the ambiguity and use distinct terms where their
information or behavior differs.

## Work empirically

**Applies when** a decision depends on an assumption we can check.

**Practice** — State the assumption and suggest a check whose result
could change the decision. If a prototype is the right check, agree
on the question it should answer before building it. Use the result
to decide what to change.

**Example** — We assume people can find what to bring on the procedure
page. Ask someone to locate that information in a prototype and use
what they do to decide whether to change its placement.

## Give GenAI a feedback loop

**Applies when** the model drafts a specification, implements a change,
or produces other work that will guide project decisions.

**Practice** — Use the agreed intent and success criteria to check the
result. Give the model the relevant specification, domain terms,
examples, and repository instructions. Identify runnable checks,
such as tests, builds, type checks, or linters, that can verify the
result. For a specification, walk through relevant scenarios. Revise
based on what the checks reveal and
flag any material assumptions that remain open.

**Example** — After generating a change to GrillMe, run the agreed
scenarios for confirming, correcting, and rejecting information. If a
scenario fails, revise the implementation and rerun the checks.

## Define bounded contexts

**Applies when** a workflow crosses domains or it is unclear which
domain owns a rule or decision.

**Practice** — Agree which domain owns the rule and what information
other domains need from it. If ownership is unclear, flag the decision
we need to make before specifying the interaction.

**Example** — When user feedback raises a possible factual correction,
decide which domain owns the review, which domain owns the published
information, and what they exchange.

## Invest most in the core domain

**Applies when** we prioritize work and have agreed which workflows
are central to the current phase.

**Practice** — Prioritize the work needed to get those workflows right.
If custom work on a generic capability would delay them, check whether
an existing solution meets the current need.

**Example** — If situation-specific guidance is the phase priority,
check whether an existing sign-in solution meets the current need
before spending time building custom authentication.

## Choose architecture through trade-offs

**Applies when** we choose or change an architectural boundary,
deployment model, or integration approach.

**Practice** — Identify which qualities matter for the decision and
compare the options against them. When considering a separate service,
name the need it would meet and account for latency, network failures,
and deployment and operational effort.

**Example** — If we consider deploying source retrieval separately,
identify the need for independent deployment and check what happens
to guidance when source retrieval is unavailable.
