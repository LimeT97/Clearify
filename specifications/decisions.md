# Decisions

This file records the approved MVP scope and technical choices. The MVP decisions and approved domain specifications are the primary sources of truth. The domain specifications define detailed behavior. Post-MVP ideas are labeled separately. [Domain specifications](./domain-analysis.md)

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

### Representative custom content

- **Provide custom steps and procedures through TXT or DOCX uploads — Keep custom content in the source-file preparation and review flow.** When a representative wants to specify a custom step or procedure, notify them that they must upload a `.txt` or `.docx` file. Do not provide a direct input field for writing that custom content. The upload is source material, not automatic approval; detailed handling belongs to [Sources](./domains/sources/processes.md), Knowledge and Procedures, and GrillMe.

### Knowledge freshness

- **Use an ADMIN-controlled global default with optional institution overrides — Resolve one effective freshness interval without copying configuration per knowledge item.** The initial interval is one calendar month; preserve policy versions and apply changes at the next evaluation.
- **Calculate expiry by calendar month with month-end clamping — Keep monthly verification predictable across unequal month lengths.** At date granularity use the actual verification date and current UTC date. Expiry marks information not currently verified while retaining its actual last verification date, approval history, and visibility. See [freshness policy](./domains/knowledge-and-procedures/database.md#freshness_policy); expiry does not alter the immediate upload GrillMe gate.

### MVP sign-in and feedback

- **Use email and password with pre-created demo user accounts — Keep sign-in small for the MVP.** Representative provisioning remains part of institution onboarding and branch delegation. Plan Google (Gmail) and Facebook sign-in for a later increment.
- **Use Recommend / Don’t recommend for ratings — Make the first feedback action quick.** Keep institution and procedure ratings separate. A procedure rating can lead into a short guided written review. Votes on written reviews measure the review separately.

## Post-MVP user engagement

Námety na prezentáciu celého projektu. Termín, presné znenie a realizácia zostávajú otvorené.

### Aktívny engagement

- **Pozvánka po plánovanej návšteve — Požiadať o spätnú väzbu v čase, keď si používateľ návštevu ešte pamätá.** Z otázok v chate odhadnúť plánovaný termín návštevy. O X dní po ňom poslať e-mail. Ak používateľ recenziu neodošle, poslať pripomienku, najviac však tri žiadosti celkovo vrátane prvej. Po odoslaní recenzie pripomienky zastaviť.
- **Odporúčam / Neodporúčam priamo v e-maile — Začať jedným kliknutím, podobne ako pri rýchlom hodnotení na Allegre.** Kliknutie otvorí stránku s predvolenou voľbou, ktorú môže používateľ zmeniť. Stránka potom spustí podrobnejšiu recenziu s krátkymi doplňujúcimi otázkami.
- **Empatická výzva — Povzbudiť človeka, aby opísal nepríjemnú skúsenosť.** Pracovný nápad „Vaša návšteva bola nanič, však?“ vychádza z odhadu pravdepodobnosti návštevy.
- **Predvyplnená recenzia — Znížiť námahu pri písaní.** Ponúknuť upraviteľný návrh a nechať používateľa potvrdiť, upraviť alebo odmietnuť jeho znenie.
- **Užitočnosť prečítanej recenzie — Získať spätnú väzbu aj od čitateľov.** Opýtať sa „Pomohla vám táto recenzia?“
- **Výzva s vysvetlením prínosu — Ukázať, komu spätná väzba pomôže.** Príklad znenia „Vaša recenzia nám veľmi pomôže.“
- **Otázky na webe pre pravidelných používateľov — Získať krátke potvrdenie o mieste alebo skúsenosti.** Napríklad „Je tento objekt ešte na mieste?“ alebo „Je tam stále dlhá čakacia doba?“ Kontext môže doplniť skutočný súhrn hodnotení, napríklad „99 % odporúča“.

### Pasívny engagement

- **Karma a hlasy pri recenziách — Ukázať, ako komunita reaguje na príspevky.** Zobraziť upvotes, downvotes a základnú karmu autora.
- **Podiel odporúčaní a počet recenzií — Dať percentu kontext.** Príklad „90 % odporúča“ spolu s počtom recenzií.
- **Rozdielne skúsenosti v komentároch — Pomôcť čitateľom všimnúť si rozpory.** Zvýrazniť, kde sa hodnotenia alebo komentáre rozchádzajú.

Základné hlasovanie a karma patria do samostatného MVP rozsahu spätnej väzby. Rozšírené výzvy, e-maily, súhrny a práca s rozpormi sú námety na neskôr.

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
