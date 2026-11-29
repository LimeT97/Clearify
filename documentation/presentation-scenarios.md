# Presentation scenarios

User-approved frontend exception, 2026-11-29. These two local, deterministic flows
are available without an AI provider or database request. Normal questions retain
the existing streaming chat path. This does not replace the backend source/review work.

## Run and present

For the existing Docker stack, rebuild the changed frontend:

```powershell
docker compose up --build --wait frontend
```

With defaults open `http://localhost:8080/login`. Choose **Používateľ** or
**Pokračovať ako hosť**. Local development also works through `npm start` in
`src/main/java/tuke/sk/clearify/frontend/`.

### 1. Secondary school → employment office

1. In **Opýtať sa**, enter `Skončil som strednú školu.` and submit.
2. Clearify asks `Pokračuješ ďalej na vysokú školu? Hľadáš si prácu?`.
3. Enter `Nepokračujem, hľadám si prácu.` and submit.
4. Results show exactly two white office cards with blue category tags: Popradská
   in Košice and the Moldava nad Bodvou workplace. These are two workplaces of
   ÚPSVaR Košice, not invented independent organizations. Choose by residence.
5. Open the first card. The left side shows steps, documents and an editable
   application preparation form; the right side shows address, contact and hours.
6. Click **Doplniť z profilu**, edit a value and refresh: the draft is retained.

Unclear answers stay in clarification. The supported presentation branch is leaving
secondary school without continuing and looking for work; other situations are not
silently treated as that branch. A new ordinary question can use the normal chat.

### 2. Bachelor's degree → TUKE and VšZP

1. Open **Časté problémy** at `/user/faq`.
2. Click `Skončil som bakalárske štúdium. Čo všetko musím na leto vybaviť?`.
3. In the dialog enter the school and faculty (TUKE and FEI are prefilled and editable) and choose whether
   to continue. For the non-continuing branch, explicitly confirm whether there is
   no other payer and no self-employment.
4. Results contain TUKE and VšZP. TUKE contains application preparation and a link
   to official admissions. When not continuing, it makes applying conditional.
5. VšZP explains the continuing-studies case separately from self-payment without
   another payer. It does not recommend self-payment automatically for continuing students.
6. Open either card and use its form preparation and profile autofill.

## Profile and storage

`/user/profile` contains editable fictional initial values for the presentation.
They are stored only in browser local storage, scoped to the selected local account.
No ID-card number is requested. Preparation drafts belong to their conversation and
institution card; refreshing retains them. Deleting the conversation deletes its drafts.
For bachelor's forms, the school supplied during clarification takes precedence.
PDF export now fills real official templates and offers download and print. It never
submits to an institution or fills an external website. Missing values/signatures remain
blank. The general second-degree template does not replace TUKE electronic submission.
See [official PDF export and contacts](./pdf-forms.md).

## Edit the scenario templates

The texts, institution cards, public-source links, checked date, clarification rules,
form field definitions and fictional defaults are in
[`presentation-scenarios.ts`](../src/main/java/tuke/sk/clearify/frontend/src/app/services/presentation-scenarios.ts).
Only the explicit UI scenario entry points create presentation conversations.
`ChatService.create()` and ordinary model prompts remain unchanged. Existing conversations
are not automatically converted to the presentation mode.

Public website information is distinguished from institutional approval; no representative
name or verification is fabricated. TUKE hours are left dependent on the actual faculty.
The sources checked for this increment are linked directly from each detail page.

## Verification

From the frontend directory run `npm run verify`: 53 unit tests, Angular production
build, the unchanged ordinary chat browser regression, and the added presentation
browser acceptance flow. `npm run test:presentation` independently rebuilds and runs
the new browser checks. The additional `npm run test:pdf` checks actual filled downloads and print preview. The tests cover clarification refresh, card-only results,
both bachelor branches, profile autofill, edited draft persistence, scoped local data,
selected-institution follow-up, cancellation and mobile overflow. Both presentation
flows are asserted to make zero API calls. Existing test files were not modified.

## Browse institutions without a scenario

Hover **Nájsť info** to inspect categories while staying on the current page. Click
the desktop **Nájsť info** title to open all institutions, or select a category to
open a filtered directory. **Všetky** removes the filter. FAQ opens common problems.
On mobile use **Menu → Nájsť info → category**. Cudzinci is a cross-category topic
showing the existing employment, university and insurance institutions. The normal
office/TUKE details now use the same verified contacts as the presentation flows.
No local-storage deletion is needed to replace known original contact placeholders.
`npm run test:directory` independently verifies these navigation paths.

Faculty is required in the bachelor's dialog, stored in the conversation and results,
and used when autofilling the PDF's faculty field. Manual edits to a saved form take
precedence. Start a new scenario to answer the added question for older conversations.
Under **Nájsť info → Školy → TUKE**, the procedures tab shows five title-only entries
with no automatic full procedure or form. The bachelor's results link still opens
the full presentation procedure and application export. `npm run test:faculty` checks both.
