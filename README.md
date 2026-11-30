# Clearify

**AI sprievodca životnými situáciami.** Opíš svoj problém a získaj prehľad o tom, čo vybaviť, na ktorú inštitúciu sa obrátiť a čo si pripraviť.

## Ako aplikácia funguje

Používateľ opíše situáciu v chate. AI si vyžiada chýbajúce okolnosti a pripraví odporúčania inštitúcií, konkrétne kroky a zoznam vecí, ktoré je dobré priniesť. Prvý rozsah projektu sa sústreďuje na Košice a situácie po skončení strednej školy alebo bakalárskeho štúdia.

Zástupcovia inštitúcií pridávajú webové zdroje a dokumenty. Model z nich pripravuje informácie a postupy, ktoré zástupca alebo správca skontroluje, opraví a potvrdí cez **GrillMe**. Schválenie sa viaže na konkrétnu revíziu obsahu. Používatelia môžu pridávať hodnotenia a skúsenosti.

Navrhnuté poradie vyhľadávania je **databáza → dodané weby a dokumenty → internet**. Informácie majú zachovať svoj zdroj a skutočný dátum overenia alebo publikovania.

## Použité technológie

| Oblasť | Technológie | Úloha v projekte |
|---|---|---|
| Frontend | Angular 21, TypeScript 5.9, RxJS | Používateľské rozhranie, navigácia, formuláre a chat. |
| Backend | Java 25, Spring Boot 4.2 | Doménová logika, REST/JSON API a streamovanie odpovedí cez Server-Sent Events (SSE). |
| Databáza | PostgreSQL 18 | Účty, inštitúcie, pobočky, zdroje, revízie, rozhodnutia a spätná väzba. |
| Prístup k dátam | Spring JDBC, Flyway | Explicitné SQL a transakcie; verziované migrácie databázovej schémy. |
| Prihlásenie | Spring Security, PBKDF2, serverové sessions | Heslá uložené ako overovacie hodnoty, 12-hodinové sessions v HttpOnly cookie a CSRF ochrana. |
| AI | Hackathonové modely PERUN cez OpenAI-kompatibilné API | Chat, interpretácia dokumentov a príprava profilov či postupov. Model sa nastavuje konfiguráciou; API kľúč zostáva na backende. |
| Webové zdroje | Firecrawl | Vyhľadávanie a získavanie obsahu webových stránok. |
| Dokumenty | Apache Tika 4.2 | Extrakcia textu z TXT, DOCX a PDF s textovou vrstvou; bez OCR. Adaptér je vymeniteľný. |
| PDF export | pdf-lib, fontkit | Vyplnenie PDF šablón a príprava dokumentov na stiahnutie alebo tlač. |
| Lokálne spustenie | Docker Compose, Nginx | Spoločný beh frontendu, backendu, PostgreSQL a Tiky. Nginx obsluhuje frontend a smeruje `/api` na backend. |
| Build | Maven Wrapper 3.9.16, Node.js 24.22.3, npm 11.19.0 | Zostavenie backendu a frontendu s definovanými verziami nástrojov. |
| Testovanie | JUnit, Spring Boot Test, node:test, Playwright | Doménové a API testy, integračné testy nad izolovaným PostgreSQL a Tikou, frontendové a prehliadačové testy. |

## Rýchle spustenie

Potrebuješ **Docker Desktop s Linux kontajnermi** alebo Docker Engine s Docker Compose. Pri spustení cez Docker nemusíš lokálne inštalovať Java ani Node.js.

1. V koreňovom priečinku vytvor `.env` podľa `.env.example`, ak ho ešte nemáš. Existujúci `.env` neprepisuj.
2. Nastav `CLEARIFY_DATABASE_PASSWORD`. Pre AI funkcie doplň `CLEARIFY_AI_BASE_URL`, `CLEARIFY_AI_API_KEY` a `CLEARIFY_AI_MODEL`; pre webové vyhľadávanie `CLEARIFY_FIRECRAWL_API_KEY`.
3. Prvé účty môžeš vytvoriť nastavením dvojíc e-mail/heslo `CLEARIFY_BOOTSTRAP_ADMIN_*` a `CLEARIFY_BOOTSTRAP_USER_*`. Reštart existujúce heslá nemení.
4. Z koreňa repozitára spusti:

```sh
docker compose up --build --wait
```

Aplikácia: [localhost:8080](http://localhost:8080). Backend: [localhost:8081](http://localhost:8081/actuator/health).

Ak nemôžeš použiť databázový port 5432, nastav napríklad `DATABASE_PORT=55432` v `.env`. Bez AI konfigurácie sa aplikácia spustí, ale AI odpovede nebudú dostupné. `.env` s lokálnymi heslami a kľúčmi nepatrí do Gitu.

Zastavenie služieb so zachovaním databázového volume:

```sh
docker compose down
```

## Štruktúra repozitára

```text
src/main/java/tuke/sk/clearify/
├── backend/                     Backendové domény a API
└── frontend/                    Angular aplikácia
src/main/resources/db/migration/ Flyway migrácie
src/test/                        Backendové testy
specifications/                  MVP, rozhodnutia a doménové špecifikácie
documentation/                   Návody, API kontrakty a história zmien
scripts/                         Izolované integračné testy
docker/                          Konfigurácia lokálnych služieb
```

## Aktuálny stav

**MVP je vo vývoji.** Backend implementuje účty a sessions, inštitúcie a pobočky, spracovanie zdrojov, generovanie a revízie obsahu, GrillMe a spätnú väzbu. Frontend ešte používa aj lokálne dáta a prezentačné scenáre. Kompletné napojenie obrazoviek, vyhľadávanie v uvedenom poradí a súkromná serverová história chatov zostávajú rozpracované. Kompatibilita a odozva živého AI providera ešte neboli overené.

## Dokumentácia

- [Podrobný návod na spustenie a testovanie](documentation/getting-started.md)
- [MVP a schválené rozhodnutia](specifications/decisions.md)
- [Aktuálny stav projektu](documentation/overview.md)
- [Účty a inštitúcie — API](documentation/backend-api.md)
- [Zdroje a dokumenty — API](documentation/sources-api.md)
- [Obsah, GrillMe a hodnotenia — API](documentation/knowledge-feedback-api.md)
- [História zmien](documentation/changelog.md)
