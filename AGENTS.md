# Rules for this file

- All agents must follow these rules when editing any `AGENTS.md` in the workspace.
- Do not create, rewrite, or edit an `AGENTS.md` without my explicit approval in chat.
- Before any edit, quote the exact text to add, remove, or replace. For replacements, show both current and proposed wording. Wait for my approval before editing.
- Make changes in small increments. Keep this file concise and use it to route work to relevant files.

## Project summary

Clearify helps people navigate everyday life situations by turning their questions into clear guidance, relevant institutions, and practical steps. It brings information together in one place so people can understand what to do, where to go, and what to prepare.

Institutions contribute and review information, while people share their experiences to help improve the guidance.

## Project structure

- `./src/main/java/` — Java application source.
- `./src/main/resources/` — Application configuration and database schema.
- `./src/test/` — Backend tests.
- `./src/main/java/tuke/sk/clearify/frontend/` — Angular frontend; see its `README.md` for structure and entry files.
- `./pom.xml` — Maven build configuration.
- `./.mvn/`, `./mvnw`, and `./mvnw.cmd` — Maven Wrapper configuration and launchers.
- `./README.md` — Project setup and usage documentation.
- `./specifications/decisions.md` — MVP scope and technical decisions.

Read a folder's `AGENTS.md`, if present, before working there.

## Chat workflow

- Keep chat concise. If a request is unclear or conflicts with a previous decision, state the specific ambiguity or conflict and ask me to resolve it.
- Before starting a task, post a short numbered list of steps and wait for my approval. Read-only checks needed to prepare the plan are allowed.
- When requesting plan approval, ask “Approve this plan?”
- Do not restate or list the AGENTS.md approval rules when asking for approval.
- After the task, briefly report what changed, what was verified, and any open decision needing my attention.

## Development and setup

- Runtime and tool versions: [TODO: Java, Maven, Node.js, and package manager versions].
- Required services: [TODO: database and other dependencies].
- Build and test commands: [TODO: verified commands].
- Local startup command: [TODO: verified Docker Compose command].
- Keep API keys and secrets out of tracked files. Use environment variables and provide documented placeholders in `.env.example`.
- Keep local `.env` files out of version control.
- Pin runtime and dependency versions where supported so teammates use the same setup.
- Document required environment variables and build, startup, and shutdown commands in `README.md`.
- Use the Maven Wrapper once configured and verified.

## General rules

- Record decisions as `Short description — reason`.
- Record explicit bans and approved corrections for recurring mistakes here.
- Never change or remove an existing test unless I explicitly request the specific change and approve it in chat.
- If a test fails, notify me, explain the failure, and recommend a fix with its pros and cons.
