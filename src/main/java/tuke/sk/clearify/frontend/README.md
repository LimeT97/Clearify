# Clearify frontend

The only frontend is `src/main/java/tuke/sk/clearify/frontend/` relative to the repository root.
The obsolete root `frontend/` tree and Clownphish screen placeholders have been removed.

## Entry points

- `src/main.ts` bootstraps the app; `src/app/clearify.routes.ts` defines Clearify navigation.
- `layouts/app-shell` composes header, footer, route content and the floating chat.
- `/login`: local guest/user/representative/admin access selector, not backend authentication.
- `/user/ask`, `/user/results`, `/user/place/:id`, `/user/info`, `/user/faq`, `/user/profile`.
- `/representative` and `/admin`: management, protected by local role guards.
- Named pages are under `pages/access`, `ask`, `directory`, `common-problems`, `profile`,
  `user/results`, `user/place`, and `management`; there are no numbered section folders.
- `components/feedback-panel` implements Clearify reviews; no old `reviews.ts` is required.

## Responsibilities

- `services/clearify.store.ts`: small component-facing facade.
- `services/chat.service.ts`: message lifecycle, persistence on each delta, retry, cancellation,
  complete latest recommendation and navigation context. Full user circumstances are retained
  separately from the six recent dialogue messages; context overflow fails visibly without truncation.
- `services/content.service.ts`: evidence selection, draft preparation, atomic decisions and revision history.
- `services/feedback.service.ts`: reviews, bounded votes and revision-specific reports.
- `services/local.repository.ts`: browser storage, migration and organization/branch scope checks.
- `services/content-policy.ts`: publication, verification and branch contact projections.
- `services/mvp.store.ts`: compatibility export for existing approved tests; new components do not use it.

## Data rules

Institutions and branches have separate records and representative assignment scopes. The legacy
`institutions` array remains a compatibility/catalog projection. Published address/contact/opening
values are read only through content-policy from current published facts, never from those legacy fields.
Editing content invalidates approval; approving changes and their evidence is one local storage write.
Decisions retain reviewer account ID, name, revision, timestamp, evidence and a content snapshot.
Checklist items carry source references. Public origin does not mean representative approval.

Each displayed information item carries Overené/Neoverené, verification date, reviewer and source
publication date when known. Unknown dates remain unknown; upload dates are not publication dates.
AI text without retrieved evidence is Neoverené. Demo provenance stays internal without content-rewriting pipes.

`generateProfile` is a compatibility name for preparing review drafts from all usable attached texts.
It does not call AI, infer opening hours/FAQ or publish anything. Empty URL/PDF metadata is not a usable
source. Procedure creation prepares an empty review draft with evidence; it does not generate a fictional scenario.

## Commands

```powershell
npm ci
npm start
npm test
npm run build
npm run test:e2e
```

The dev server runs on http://127.0.0.1:4200; `/api` proxies to localhost:8080.
Browser checks use headless Edge on Windows. Elsewhere run `npx playwright install chromium` first.
Set `CLEARIFY_BROWSER_CHANNEL` to choose another installed Chromium channel.
Browser tests serve the production bundle with a temporary local server and a simulated SSE endpoint;
they do not read API keys or contact the real model. Screenshots are in ignored `test-results/`.

See [getting started](../../../../../../../documentation/getting-started.md) for backend/Compose setup.
Database, web retrieval and production identity remain later work. Personal profile values are PLACEHOLDER.

The complete frontend verification command is `npm run verify` (tests + production build + browser flow).
