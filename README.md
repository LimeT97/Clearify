# Clearify

Java/Spring Boot backend and Angular frontend. This repository currently provides
a runnable scaffold with a backend status endpoint; application features,
database integration, and external API integrations are still to be implemented.

See [getting started](documentation/getting-started.md) for prerequisites, `.env.example` usage, API key handling,
Docker Compose commands, local builds, version pins, and troubleshooting.

Quick start from the repository root:

```powershell
# Windows PowerShell: first setup only
Copy-Item .env.example .env
docker compose up --build --wait
```

```sh
# macOS / Linux: first setup only
cp .env.example .env
docker compose up --build --wait
```

Open <http://localhost:8080>. Stop with `docker compose down`.
