# Decisions

This file records MVP scope and technical choices. Detailed system behavior belongs in domain analysis. Existing configuration is distinguished from choices that still need agreement.

## MVP scope

- **Focus on selected life situations — Demonstrate useful guidance within a manageable scope.** Cover leaving secondary school and completing a bachelor's degree, including whether the person continues studying.
- **Include guidance, content review, and feedback — Demonstrate the main product flow.** The scope includes chat, institution and branch information, procedures, checklists, GrillMe, reviews, and ratings. Detailed rules belong in domain specifications.
- **Local demonstration in Slovak, initially focused on Košice — Keep the first presentation focused.** Public deployment and multilingual support are outside the current MVP.
- **Defer broader product features — Prioritize the selected demonstration scenarios.** Company content and whitelisting, a complete forum, automatic form filling, and storage of real personal-profile data are outside the current MVP.

### MVP actors

`Account` is the shared term for an account. The MVP uses three account roles:

| Actor | Purpose |
|---|---|
| USER | Asks questions, finds institutions and procedures, and contributes reviews and ratings. |
| REPRESENTATIVE | Represents an assigned institution and manages its sources, profile, information, and procedures. |
| ADMIN | Manages the platform, accounts, and institutions, and can also review and correct information. |

Guest describes access without signing in, rather than a fourth account role. Detailed permissions belong in domain analysis.

### Required presentation outcomes

- **Implement the live demonstration flows — Present working functionality to the product owner.** Deliver the complete secondary-school and bachelor's-degree scenarios described in [Planned live demonstrations](../application-guide.md#planned-live-demonstrations), including the distinct paths for continuing and not continuing studies.

## Technical decisions

### Existing implementation baseline

These versions describe the current scaffold; they are not newly selected by this document.

| Area | Current configuration |
|---|---|
| Backend | Java 25 and Spring Boot 4.2.0 |
| Backend build | Maven 3.9.16 through Maven Wrapper |
| Frontend | Angular 22.3.0 and TypeScript 6.0.3 |
| Frontend tooling | Node.js 24.22.3 and npm 11.19.0 |
| Local runtime | Docker Compose, with separate frontend and backend containers |
| Frontend serving | Nginx serves the built frontend and forwards `/api/` requests to the backend |

Exact dependencies and versions belong in the build configuration and lockfile. See [getting started](../documentation/getting-started.md) for setup and development instructions.

### Project layout

- **Keep frontend and backend under the Clearify source folder — Follow the approved project layout.** Use `src/main/java/tuke/sk/clearify/frontend/` and `src/main/java/tuke/sk/clearify/backend/`. Configuration and tests remain in their existing locations.

### Setup and configuration

- **Use Docker Compose for shared local startup — Provide a repeatable setup without requiring local language toolchains.**
- **Pin runtime images and dependency versions — Reduce differences between teammates' environments.** Use the Maven Wrapper and committed frontend lockfile.
- **Keep secrets in local environment configuration — Prevent credentials from entering tracked files or browser code.** Document variable names and dummy values in `.env.example`; keep local `.env` files out of version control.
- **Reuse existing frontend design and components — Build on the completed design work.** Check the supplied components and design before adding or changing UI structure. An empty placeholder does not establish a completed implementation.
- **Keep the solution modular — Allow additional categories and life situations without rewriting unrelated functionality.** Domain boundaries will be defined during domain analysis.

## Technical choices to complete

| Area | Decision |
|---|---|
| Database and persistence | TODO |
| AI integration | TODO |
| Source retrieval and document processing | TODO |
| API contracts | TODO |
| Authentication | TODO |
