# Running Clearify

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
| `APP_NAME` | `Clearify` | Backend application name, also displayed by the frontend. |
| `EXTERNAL_API_KEY` | empty | Reserved for a future backend API integration; currently unused and optional. |

No API key or database is required to run this scaffold. The external service
provider and database remain TODO decisions. `schema.sql` is currently an empty
placeholder; no database service or driver is configured.

When an integration is implemented, place its real key only in `.env`, for example:

```dotenv
# Example syntax only; replace with your own value in .env.
EXTERNAL_API_KEY='your-local-key'
```

Single quotes preserve literal `$` and `#` characters. Do not send keys in chat,
commit them, add them to Angular source, or supply them as Docker build arguments.
Frontend code is downloaded by the browser. Backend keys must stay in the backend.

Compose automatically reads the root `.env` for substitution and explicitly passes
`APP_NAME` and `EXTERNAL_API_KEY` to the backend at runtime. It uses the two port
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

The page should show `Backend status: UP`. There is no login or business workflow
implemented yet. Nginx serves Angular and forwards `/api/` to `backend:8080` on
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
| Node.js | `24.22.3`, pinned in `frontend/Dockerfile`, `.nvmrc`, and `package.json`. |
| npm | `11.19.0`, pinned in `frontend/Dockerfile` and `package.json`. |
| Angular / CLI / build tools | `22.3.0`, pinned in `frontend/package.json`. |
| TypeScript | `6.0.3`, pinned in `frontend/package.json`. |
| Frontend transitive dependencies | Exact resolutions and integrity hashes in `frontend/package-lock.json`. |
| Nginx | Manifest digest pinned in `frontend/Dockerfile`; the digest fixes the image even if its tag changes. |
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
Node version manager, `frontend/.nvmrc` identifies the Node version. A global
Angular CLI is unnecessary; npm scripts use the project CLI.

In a second terminal:

```sh
cd frontend
npm ci
npm start
```

Open <http://localhost:4200>. Requests to `/api/` go to the backend on port `8080`
through `frontend/proxy.conf.json`. This development server reloads frontend
changes. To build the production frontend, run `npm run build` from `frontend/`;
the output is `frontend/dist/clearify/browser/`. Use Docker Compose for the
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

## Setup decisions

- Docker Compose is the default startup path — teammates can share runtime and
  dependency versions without installing the language toolchains locally.
- Pin image digests and dependency versions — tag updates and dependency
  resolution should not silently change teammate builds.
- Keep credentials in local `.env` and pass them only at runtime — shared source
  and built images should contain configuration templates rather than real keys.
- Start with frontend and backend only — the repository does not yet identify a
  database or external API provider to configure.


## AI chat

The floating chat can use an OpenAI-compatible streaming model through the Spring backend.
See [ai-integration.md](ai-integration.md) for server-only credentials, local development,
the SSE contract, limitations and tests. Set `CLEARIFY_AI_BASE_URL`, `CLEARIFY_AI_API_KEY`
and `CLEARIFY_AI_MODEL` in the local `.env` for Docker Compose. No key is needed to
start the app, but the AI endpoint returns 503 until these values are configured.
Database and web retrieval are not connected in this increment.
