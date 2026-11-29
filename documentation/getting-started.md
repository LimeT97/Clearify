# Getting started

[Project overview](./overview.md) · [Change history](./changelog.md)

Run commands from the repository root unless indicated otherwise. Docker Compose is the shared local startup path; local development without Docker is optional.

## Requirements

- Git, and a checkout of the same commit as your teammates.
- Docker Desktop on Windows/macOS, or Docker Engine on Linux, with Docker Compose
  v2.20 or newer (Compose v5 is also supported).
- Start Docker before running the commands below. On Windows, use Linux
  containers and the WSL 2 backend.
- Internet access for the first build to download images, Maven, and dependencies.

The Docker workflow does not require Java, Maven, Node.js, npm, or Angular CLI
installed on your computer. Base image manifests are pinned by digest and include
Linux x86-64 and ARM64 variants for supported Windows, Linux, and Apple Silicon
hosts. Containers provide the shared runtimes; the host operating system can differ.

## First setup: `.env.example` and `.env`

Run commands from the repository root, where `compose.yaml` lives.

`.env.example` is the shared template. Commit variable names, comments, and dummy
values there so every teammate knows which settings exist. Never put real API
keys or passwords in it.

Copy it to your personal `.env` file once:

```powershell
# Windows PowerShell
Copy-Item .env.example .env
```

```sh
# macOS / Linux
cp .env.example .env
```

If `.env` already exists, edit it rather than copying over it. Open `.env` in your
editor and fill in any local values. `.gitignore` excludes it from Git, and both
Docker build contexts exclude environment files from images. `.env.example`
remains tracked as the template.

| Variable | Default | Purpose |
| --- | --- | --- |
| `FRONTEND_PORT` | `8080` | Host port for the web application; bound to localhost. |
| `BACKEND_PORT` | `8081` | Host port for direct backend access; bound to localhost. |
| `APP_NAME` | `Clearify` | Backend application name returned by `/api/status`. |
| `EXTERNAL_API_KEY` | empty | Reserved for a future backend API integration; currently unused and optional. |
| `CLEARIFY_AI_BASE_URL` | empty | Provider base URL ending in `/v1`; required for AI chat. |
| `CLEARIFY_AI_API_KEY` | empty | Backend-only provider key; required for AI chat. |
| `CLEARIFY_AI_MODEL` | empty | Exact provider model ID; required for AI chat. |
| `CLEARIFY_AI_TIMEOUT_SECONDS` | `45` | Overall AI deadline, bounded to 2–90 seconds. |
| `CLEARIFY_AI_MAX_TOKENS` | `700` | Output token budget, bounded to 64–1500. |

No API key or database is required to start the application. AI chat requires the provider settings below; the exact provider and model remain to be confirmed. Database selection remains open. `schema.sql` is currently an empty
placeholder; no database service or driver is configured.

Place real integration keys only in `.env`, for example:

```dotenv
# Example syntax only; replace with your own value in .env.
CLEARIFY_AI_API_KEY='your-local-key'
```

Single quotes preserve literal `$` and `#` characters. Do not send keys in chat,
commit them, add them to Angular source, or supply them as Docker build arguments.
Frontend code is downloaded by the browser. Backend keys must stay in the backend.

Compose automatically reads the root `.env` for substitution and explicitly passes
`APP_NAME`, `EXTERNAL_API_KEY`, and `CLEARIFY_AI_*` settings to the backend at runtime. It uses the two port
variables only to publish ports. Shell environment variables take precedence over
the `.env` values. Spring Boot maps the integration key to
`app.integrations.external.api-key`; no integration consumes it yet.

For every new integration variable, add a dummy entry to `.env.example`, wire the
required backend value through `compose.yaml` and application configuration, and
document it here. Teammates add that entry to their existing `.env` themselves.

## Build and run with Docker Compose

```sh
docker compose up --build --wait
```

This builds the backend using the Maven Wrapper and runs its verification phase,
installs frontend dependencies using `npm ci` and the committed lockfile, builds
Angular, and starts both containers. Compose waits for backend health before
starting the frontend. The command returns after both health checks pass.

With the default ports:

- Application: <http://localhost:8080>
- Backend status through the frontend proxy: <http://localhost:8080/api/status>
- Direct backend status: <http://localhost:8081/api/status>
- Backend health: <http://localhost:8081/actuator/health>

The status endpoint should report `UP`. Open <http://localhost:8080/user/ask> for the floating AI chat when provider credentials are configured. Backend authentication and the complete MVP workflows remain unfinished. Nginx serves Angular and forwards `/api/` to `backend:8080` on
the Compose network. No browser-side API key or CORS configuration is required.

Useful commands:

```sh
# Container state and health
docker compose ps

# Follow logs; Ctrl+C exits log viewing without stopping the containers
docker compose logs -f

# Stop and remove this project's containers and network
docker compose down

# Build images without starting containers
docker compose build

# After source changes, rebuild and start the updated application
docker compose up --build --wait
```

After editing `.env`, run `docker compose up --build --wait` again so Compose can
recreate containers with changed settings. A plain restart does not apply new
container environment values. Source files are copied into images, so changes
require rebuilding; the Compose workflow does not provide hot reload.

If a default port is occupied, change it in `.env`, for example
`FRONTEND_PORT=8090` and `BACKEND_PORT=8091`, then run the startup command again.
Use the updated ports in your browser. Internal ports and the Nginx proxy remain
unchanged.

## Shared versions

| Tool or dependency | Version / source of truth |
| --- | --- |
| Java | 25; Dockerfiles pin Temurin `25.0.4.1_1` JDK/JRE manifests by digest. |
| Maven | `3.9.16`, pinned with a SHA-256 checksum in `.mvn/wrapper/maven-wrapper.properties`. |
| Maven Wrapper | Official Apache `3.3.4` scripts and wrapper JAR, distribution type `bin`. |
| Spring Boot | `4.2.0` parent in `pom.xml`; it also manages backend dependency and Maven plugin versions. |
| Node.js | `24.22.3`, pinned in `src/main/java/tuke/sk/clearify/frontend/Dockerfile` and `.nvmrc`; the Docker image and .nvmrc are the shared runtime pin; local package engines allow compatible newer runtimes. |
| npm | `11.19.0`, installed by `src/main/java/tuke/sk/clearify/frontend/Dockerfile`; also recorded in packageManager; local engines require a compatible npm version. |
| Angular / CLI / build tools | `^21.0.0` in `src/main/java/tuke/sk/clearify/frontend/package.json`; exact resolutions are in the lockfile. Angular 21 is the retained implementation baseline; the historical 22.3.0 scaffold baseline is superseded. |
| TypeScript | `~5.9.3` in `src/main/java/tuke/sk/clearify/frontend/package.json`; exact resolution is in the lockfile. |
| Frontend transitive dependencies | Exact resolutions and integrity hashes in `src/main/java/tuke/sk/clearify/frontend/package-lock.json`. |
| Nginx | Manifest digest pinned in `src/main/java/tuke/sk/clearify/frontend/Dockerfile`; the digest fixes the image even if its tag changes. |
| Additional services/plugins | TODO: select integrations before adding their configuration and pinned versions. |

Commit Dockerfiles, Compose configuration, Maven configuration, and
`package-lock.json` together with application changes. Use `npm ci` to reproduce
the lockfile rather than updating dependencies during teammate setup. Docker
Desktop/Engine versions can vary if they support the required Compose features;
the images and application dependencies determine the shared application stack.

Official references:
[Angular compatibility](https://angular.dev/reference/versions),
[Spring Boot requirements](https://docs.spring.io/spring-boot/system-requirements.html),
and [Apache Maven Wrapper](https://maven.apache.org/tools/wrapper/).

## Optional: builds and development without Docker

Use Java 25 and set `JAVA_HOME` to its installation. The Maven Wrapper downloads
the pinned Maven version, so do not install a separate Maven version. Its first
run needs internet access. On macOS/Linux, use `sh ./mvnw` (or make it executable
with `chmod +x mvnw` and use `./mvnw`).

Backend build and verification:

```powershell
# Windows PowerShell
.\mvnw.cmd --batch-mode --no-transfer-progress clean verify
```

```sh
# macOS / Linux
sh ./mvnw --batch-mode --no-transfer-progress clean verify
```

The output is `target/clearify.jar`. Start the backend with:

```sh
java -jar target/clearify.jar
```

For direct runs, Spring Boot reads shell environment variables, not the root
`.env` file. The backend defaults to port `8080`; the frontend development proxy
targets that port. To override a setting before starting Java:

```powershell
# Windows PowerShell
$env:APP_NAME = 'Clearify local'
# Set EXTERNAL_API_KEY in your terminal/IDE environment only when needed.
java -jar target/clearify.jar
```

```sh
# macOS / Linux
APP_NAME='Clearify local' java -jar target/clearify.jar
```

For frontend development, install Node `24.22.3` and npm `11.19.0`. If using a
Node version manager, `src/main/java/tuke/sk/clearify/frontend/.nvmrc` identifies the Node version. A global
Angular CLI is unnecessary; npm scripts use the project CLI.

In a second terminal:

```sh
cd src/main/java/tuke/sk/clearify/frontend
npm ci
npm start
```

Open <http://localhost:4200>. Requests to `/api/` go to the backend on port `8080`
through `src/main/java/tuke/sk/clearify/frontend/proxy.conf.json`. This development server reloads frontend
changes. To build the production frontend, run `npm run build` from `src/main/java/tuke/sk/clearify/frontend/`;
the output is `src/main/java/tuke/sk/clearify/frontend/dist/clearify/browser/`. Use Docker Compose for the
complete production-style local stack. Stop direct runs with Ctrl+C.

## Troubleshooting

- Docker connection or named-pipe error: start Docker Desktop and wait until
  `docker info` reports a running server. On Windows, verify Linux containers and
  the WSL 2 backend are enabled.
- A container is unhealthy: inspect `docker compose logs backend` or
  `docker compose logs frontend`. `docker compose up --build --wait` reports
  startup failures rather than leaving you guessing about readiness.
- Port already allocated: choose different host ports in `.env`.
- npm engine mismatch: use the pinned Node/npm versions or build with Docker.
- Wrong Java version: check `java -version` and `JAVA_HOME`, or build with Docker.
- Download errors: check access to Docker Hub, Maven Central, and the npm registry
  from your machine and Docker's network.

## AI chat setup

The floating chat calls the Spring backend through an OpenAI-compatible streaming adapter. See the [overview](./overview.md#ai-chat-behavior-and-boundaries) for its scope, limits, and remaining work.

The provider base URL, model ID, and API compatibility must be confirmed from the hackathon portal. No request with a real hackathon key or provider latency benchmark has been recorded. The app starts without AI credentials, but the chat endpoint returns 503 until they are configured.

### Provider configuration

After the first setup above, set these values only in the ignored local `.env` file:

```dotenv
CLEARIFY_AI_BASE_URL=https://YOUR-PROVIDER/v1
CLEARIFY_AI_API_KEY=YOUR-KEY
CLEARIFY_AI_MODEL=EXACT-MODEL-ID-FROM-PORTAL
CLEARIFY_AI_TIMEOUT_SECONDS=45
CLEARIFY_AI_MAX_TOKENS=700
```

Do not append `/chat/completions` to the base URL: the backend appends it. The provider must accept Bearer authentication, `messages`, `stream: true`, `max_tokens`, and SSE Chat Completions chunks. Reasoning tokens are not displayed. The adapter is not a guarantee that every provider implements this protocol.

### Run and try the chat

Use the [Docker Compose commands above](#build-and-run-with-docker-compose), then open <http://localhost:8080/user/ask> (or your configured frontend port), submit a question, and watch the floating chat. Compose injects provider settings into the backend only. Nginx buffering is disabled for API streams. After credential changes, recreate the backend with `docker compose up -d --force-recreate backend`.

For [development without Docker](#optional-builds-and-development-without-docker), set `CLEARIFY_AI_*` in your backend IDE run configuration or process environment; Maven/Spring does not automatically read the root `.env`. You can start the backend with `.\mvnw.cmd spring-boot:run` instead of running the built JAR. Start the frontend as described above and open <http://localhost:4200/user/ask>. The proxy targets a local backend on port 8080; if using the Compose backend on host port 8081, adjust the dev proxy target accordingly.

## Endpoint

`POST /api/chat/stream`, JSON body:

```json
{
  "messages": [
    {"role": "user", "content": "Skončil som bakalárske štúdium. Čo ďalej?"}
  ],
  "context": "Optional name/category of the currently opened institution"
}
```

Only `user` and `assistant` roles are accepted from the client. Maximum 12 messages, 4000 characters per message, 16000 characters of context and 40000 characters overall. The frontend sends all user circumstances and important details separately from the six recent dialogue messages, without prefix truncation. If the explicit budget is exceeded, it reports the limit without deleting history. Context is treated as untrusted navigation data, not an approved source.

Successful responses are `text/event-stream` with JSON data:

| Event | Data |
| --- | --- |
| `status` | `{"message":"Pripravujem odpoveď…"}` |
| `delta` | `{"text":"Next part of the answer"}` |
| `done` | `{"firstTokenMs":120,"totalMs":1400}` |
| `error` | `{"code":"timeout","message":"Safe user-facing description"}` |

Before a stream starts: 400 for invalid input, 503 for missing provider configuration, 429 when all four backend slots are occupied. After streaming starts, failures arrive as `error` events even though the HTTP status is 200. EOF alone is not completion. Truncated output is visibly marked incomplete.

## Verification

```powershell
.\mvnw.cmd test
cd src/main/java/tuke/sk/clearify/frontend
npm test
npm run build
```

Integration tests use a local HTTP provider with a fake key. They exercise streaming, hidden reasoning, credentials isolation, input validation, upstream errors, truncated output and a stalled-body deadline. Frontend tests exercise UTF-8 chunk boundaries, terminal events, persistence, errors and duplicate-send prevention. They do not contact the hackathon service.


## Current application and verification

The previous empty-route and missing-feedback blockers are repaired. Clearify routing lives in
`src/main/java/tuke/sk/clearify/frontend/src/app/clearify.routes.ts`. The obsolete root frontend is removed.
Use the named pages documented in the frontend README. Guest access works without backend identity;
role selection remains local demonstration access, not authentication.

From the only frontend directory, `npm run test:e2e` builds the application and checks
guest → question → results → refresh → institution → selected procedure → follow-up,
plus incomplete-output isolation and mobile overflow. It uses Playwright with headless Edge on Windows
(or Chromium elsewhere) and a simulated SSE provider; no real key is required. On systems without a
browser, run `npx playwright install chromium`. Choose an installed channel with `CLEARIFY_BROWSER_CHANNEL`.

The frontend Docker build now copies public assets as well as application source. Database and
real retrieval remain disabled. No secrets are changed by this cleanup.

The complete frontend verification command is `npm run verify` (tests + production build + browser flow).
