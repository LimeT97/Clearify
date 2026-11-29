# Clearify

Clearify turns a person's question into practical guidance and relevant institution information.
The local application contains a routed Angular UI, streaming AI chat, source-based review drafts,
revision-bound approvals, published branch information and feedback. Database persistence,
real authentication, document extraction and live web retrieval are not connected yet.

See [getting started](documentation/getting-started.md), [overview](documentation/overview.md),
and [change history](documentation/changelog.md).

## Run

Start Docker Desktop. From the repository root, copy `.env.example` to `.env` **only if `.env` does not exist**.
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
