# Clearify frontend

Angular application at `src/main/java/tuke/sk/clearify/frontend/`, relative to the repository root. Paths below are relative to this frontend folder.

[Getting started](../../../../../../../documentation/getting-started.md) · [Project overview](../../../../../../../documentation/overview.md) · [MVP scope and technical decisions](../../../../../../../specifications/decisions.md) · [Domain specifications](../../../../../../../specifications/domains/)

## Current checkout

The frontend contains implemented demo services, streaming chat transport, floating chat, results, institution detail, reviews, and management components. They do not establish a working application by themselves: [app.routes.ts](src/app/app.routes.ts) is currently empty even though [app.config.ts](src/app/app.config.ts) imports its `routes` export. Login, role layout, and the role-specific section TypeScript files are also empty placeholders. Restore route definitions and the required screens/layout before treating `/login`, `/user/ask`, `/representative`, or `/admin` as available demo routes.

Earlier build/test results in the project changelog describe earlier checks; they do not verify this checkout. This documentation update does not repair or run the application.

## Run and verify

Use the root [getting-started guide](../../../../../../../documentation/getting-started.md) for tool versions, backend startup, Docker Compose, environment variables, AI credentials, and troubleshooting. For local frontend development, run from the repository root:

```powershell
cd src/main/java/tuke/sk/clearify/frontend
npm ci
npm start
```

The configured development address is <http://127.0.0.1:4200>. [proxy.conf.json](proxy.conf.json) forwards `/api/**` to a local backend on port 8080. A backend running through Compose uses host port 8081 by default; adjust the development proxy when combining those modes. The routing issue above must be resolved before the frontend can be used.

From this frontend folder:

```powershell
npm test
npm run build
```

`npm test` runs the Node test files under [tests/](tests/); it does not verify browser routing. `npm run build` performs the Angular production build and template checks. The [Dockerfile](Dockerfile) installs dependencies with `npm ci`, builds Angular, and serves the output with [nginx.conf](nginx.conf).

## Folder structure

```text
frontend/
  public/                 Static assets copied by the Angular build
  src/
    main.ts               Angular bootstrap
    styles.css            Shared styles
    app/
      app.ts              Root component
      app.config.ts       Angular providers and router configuration
      app.routes.ts       Route definitions (currently empty)
      components/         Shared UI, floating chat, reviews, and helpers
      layouts/            Role layout (currently an empty scaffold)
      pages/              User, management, login, and role section files
      services/           Models, demo state, catalog, seed data, AI transport
  tests/                  Node tests for transport and demo store behavior
  CATALOG_SOURCES.md      Public catalog provenance and demo boundaries
  angular.json            Angular build and development-server configuration
  package.json            Scripts and direct dependency ranges
  package-lock.json       Resolved dependency versions
  proxy.conf.json         Local API proxy
  Dockerfile              Frontend build and runtime images
  nginx.conf              Static serving and API forwarding for Compose
```

## Find the relevant files

| Work area | Entry files |
|---|---|
| Bootstrap and routing | [main.ts](src/main.ts), [root component](src/app/app.ts), [app configuration](src/app/app.config.ts), [routes](src/app/app.routes.ts) |
| Shared layout and styling | [role layout](src/app/layouts/role-layout/), [global styles](src/styles.css), [shared components](src/app/components/) |
| User results and institution details | [results](src/app/pages/user/results/), [place](src/app/pages/user/place/) |
| Management UI | [management component](src/app/pages/management/management.ts), [template](src/app/pages/management/management.html) |
| Chat UI and streaming | [floating chat](src/app/components/floating-chat/), [chat.client.ts](src/app/services/chat.client.ts), [mvp.store.ts](src/app/services/mvp.store.ts) |
| Frontend models and state | [mvp.models.ts](src/app/services/mvp.models.ts), [mvp.store.ts](src/app/services/mvp.store.ts) |
| Catalog and demo content | [mvp.catalog.ts](src/app/services/mvp.catalog.ts), [mvp.seed.ts](src/app/services/mvp.seed.ts), [mvp.copy.ts](src/app/services/mvp.copy.ts) |
| Other directory data | [directory.ts](src/app/services/directory.ts); inspect its consumers before using it as the catalog source |
| Reviews | [reviews component](src/app/components/reviews/), [store actions](src/app/services/mvp.store.ts) |
| Transport and store tests | [chat-stream.test.mjs](tests/chat-stream.test.mjs), [demo-store.test.mjs](tests/demo-store.test.mjs) |
| Backend streaming implementation | [ChatController.java](../chat/ChatController.java), [AiChatService.java](../chat/AiChatService.java) |

## Data and integration boundaries

The [store](src/app/services/mvp.store.ts) exposes demo actions to components and calls the [chat transport](src/app/services/chat.client.ts), which sends `POST /api/chat/stream` and decodes SSE events. The Spring backend holds provider credentials; no provider key belongs in frontend code. See the [AI setup and stream contract](../../../../../../../documentation/getting-started.md#ai-chat-setup).

State uses the browser localStorage key `clearify.frontend-demo.v1`. Conversations are filtered by demo account. This is local demo persistence, not backend identity, database storage, or a security boundary. Demo roles are USER, REPRESENTATIVE, ADMIN, and guest access; email/password and OAuth authentication are not implemented.

Catalog migration in [mvp.catalog.ts](src/app/services/mvp.catalog.ts) preserves saved chats, edits, votes, and custom records. New AI conversations do not use seed procedures as retrieved recommendations. The floating chat code supports streamed responses, cancellation, errors, drafts, and history; mounting and navigation still depend on the unfinished routing/layout.

Source attachment and management are demo behavior: URL attachment records metadata and optional pasted text; TXT/MD/CSV/JSON files are read locally with a 2 MB cap, while PDF/DOCX attachment records filenames. Management proposals use templates/source excerpts and require review. Live URL fetching, scraping, document extraction, database retrieval, and real geospatial search remain unconnected. Personal profile fields remain placeholders. Backend access control, persistent identity, production moderation, and source freshness handling remain unfinished.

## Catalog sources

[CATALOG_SOURCES.md](CATALOG_SOURCES.md) records the public sources used for names, addresses, and contacts in the Košice demo catalog: three offices, three hospitals, three services, three schools, three companies, and one additional insurer. The recorded source review date is 2026-11-28; this documentation update does not revalidate those external facts.

The executable catalog entries live in [mvp.catalog.ts](src/app/services/mvp.catalog.ts). The Markdown file documents their provenance, not a runtime data feed. Public source links do not imply institutional approval or establish the accuracy of demo procedures, reviews, or checklists. Demo scenario content remains separate in [mvp.seed.ts](src/app/services/mvp.seed.ts).
