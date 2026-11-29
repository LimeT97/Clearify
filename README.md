# Clearify

Clearify turns a person's question into practical guidance and relevant institution information.
The local application contains a routed Angular UI, streaming AI chat, source-based review drafts,
revision-bound approvals, published branch information and feedback. The backend now persists
accounts, server sessions, institutions, branches and representative assignments in PostgreSQL.
The backend also persists source revisions and exact upload reviews, extracts documents with Tika,
and integrates Firecrawl search/capture. The unchanged frontend still uses local role/content state.
Reusable knowledge/profile generation, chat retrieval/history and feedback persistence remain pending.

See [getting started](documentation/getting-started.md), [overview](documentation/overview.md),
and [change history](documentation/changelog.md).

## Run

Start Docker Desktop. From the repository root, copy `.env.example` to `.env` **only if `.env` does not exist**.
Add a nonempty local `CLEARIFY_DATABASE_PASSWORD`; Compose now starts PostgreSQL as well.
Set both email and password in `CLEARIFY_BOOTSTRAP_ADMIN_*` and/or `CLEARIFY_BOOTSTRAP_USER_*`
for optional first-start accounts. Existing account passwords are never reset on restart.
Set local `CLEARIFY_AI_BASE_URL`, `CLEARIFY_AI_API_KEY`, and `CLEARIFY_AI_MODEL` there for AI chat.
Never commit or send the key. Then:

```powershell
docker compose up --build --wait
```

Open http://localhost:8080/user/ask or http://localhost:8080/login. Stop with `docker compose down`.
After `.env` changes, recreate the backend; a plain restart does not apply changed environment values.
Without AI settings the UI starts, but the AI endpoint returns 503.

There is one frontend: `src/main/java/tuke/sk/clearify/frontend/`. Its named pages and
routes are documented in [its README](src/main/java/tuke/sk/clearify/frontend/README.md).
Use the Maven Wrapper for backend checks; frontend checks include unit tests, the Angular
production build and `npm run test:e2e`. Access-role selection remains local demonstration behavior.

Run `./scripts/Test-Database.ps1` in PowerShell with Java 25 and Docker available to
verify the backend against disposable PostgreSQL. It does not read `.env` or use the
application database volume. See [backend API contracts](documentation/backend-api.md)
for the implemented account and organizational endpoints.

Source ingestion contracts and limitations: [Sources API](documentation/sources-api.md).
Compose starts Tika internally. Add `CLEARIFY_FIRECRAWL_API_KEY` to your existing ignored
`.env` for web retrieval; AI settings are also needed for upload interpretation.
Run `./scripts/Test-Documents.ps1` to verify real Tika document extraction in isolation.

## Hackathon presentation flows

The two approved local school-leaving flows, their exact prompts, profile autofill and
verification commands are described in [presentation instructions](documentation/presentation-scenarios.md).
They work without model calls; ordinary questions still use the existing AI chat.
