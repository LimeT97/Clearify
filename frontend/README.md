# Clearify frontend MVP

## Run
```sh
npm install
npm start
```
http://127.0.0.1:4200/login

`npm run build` compiles all routes with strict Angular templates.

## Demo roles
Login offers explicit demo roles USER, REPRESENTATIVE and ADMIN, plus guest access. Email/password and OAuth are placeholders. Passwords are never persisted. This is not production authentication or authorization.

- USER: catalog with category filters, ask → results → institution detail, collapsible Messenger-style floating chat, checklists, procedure/institution reviews and votes.
- REPRESENTATIVE: /representative. Assigned to the work institution in the local demo. Add URL/text documents, prepare templates, edit/approve/reject in GrillMe, view review feedback.
- ADMIN: /admin. Manage all institutions, add institutions and representative assignments, review information.
- Switch accounts using Menu → Zmeniť demo účet.
- For both graduation scenarios choose examples on /user/ask. Bachelor flow asks whether the user continues studying.
- User profile contains only PLACEHOLDER personal fields.

## Data and integration
`services/mvp.models.ts`: shared frontend contracts.
`services/mvp.seed.ts`: real public catalog plus separately labeled demo scenario content.
`services/mvp.store.ts`: replaceable demo data/actions facade. Components consume its operations, not backend transport details.
Demo state is stored under `clearify.frontend-demo.v1` in browser localStorage. Conversations are partitioned by demo account. This is local browser persistence, not a database or a privacy/security boundary.
No real AI calls, internet scraping, URL fetching, geocoding or PDF/DOCX extraction are implemented in this frontend. URL attachment records metadata and optional pasted text; TXT/MD/CSV/JSON files are read locally (2 MB cap). PDF/DOCX records filenames only. The interface explains these boundaries.
Location permission is requested only on explicit location-button interaction. Demo distances stay labeled as demo; real geospatial search needs integration.
Generated management proposals use templates/source excerpts and require review. Rejected content is excluded from user views.
Procedure review votes are per demo account with toggle/reversal, no guest voting. Institution feedback is separate from procedure feedback.
Runtime API validation, server access controls, user identity, persistent database, model/provider, source freshness ranking, internet fallback and production review moderation must be implemented on the backend.
The full product contract and MVP scope are in ../clarifications.md and ../mvp.md.

Public catalog: see [CATALOG_SOURCES.md](CATALOG_SOURCES.md). Contains three public examples per requested category, plus one insurer. Original conversations and custom data are preserved by catalog migration. Institutional approval is not implied by a public-source entry.

Chat UI: components/floating-chat, mounted once in the shared role layout. The launcher is at the bottom right on user routes. Open/closed state survives user-route navigation; drafts remain per conversation while the layout is active. Enter sends; Shift+Enter adds a newline; Escape closes the non-modal dialog.
# Clearify frontend

See [the root setup guide](../setup.md) for the Docker workflow, pinned versions,
environment variables, and frontend development commands.

The current page checks the backend through `/api/status`. The other component
and page files are empty placeholders and are not wired into the application.
