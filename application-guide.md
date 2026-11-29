# Clearify – opis aplikácie a používateľský sprievodca

## Účel dokumentu a stav projektu

Tento dokument opisuje dohodnutú funkcionalitu, používanie aplikácie a návrh stránok pre jednotlivých aktérov. Návrh stránok je oddelený od aktuálne implementovaných backendových endpointov.

Pri kontrole aktuálneho checkoutu je projekt spustiteľná kostra aplikácie s kontrolou dostupnosti backendu. Angular súbor `frontend/src/app/app.routes.ts` je prázdny; nižšie uvedené produktové stránky preto predstavujú cieľový návrh, nie hotové routy. Prihlásenie ani ostatné obchodné API zatiaľ nie sú implementované.

## Na čo Clearify slúži

Clearify pomáha človeku zistiť, čo má urobiť pri konkrétnej životnej situácii a na ktorú inštitúciu sa obrátiť. Používateľ opíše problém vlastnými slovami. Aplikácia odporučí relevantné inštitúcie, zobrazí konkrétne ďalšie kroky a umožní pokračovať doplňujúcimi otázkami.

Príklad: používateľ skončil bakalárske štúdium a nepokračuje ďalej. Clearify zohľadní, či už pracuje, a odporučí súvisiace postupy na úrade práce a v zdravotnej poisťovni. Odporúčania musia mať zdroje a zohľadňovať jeho situáciu.

Inštitúcie spravujú svoje zdroje a schvaľujú informácie prostredníctvom svojich zástupcov. Platforma má obmedziť ručné zadávanie: model pripraví návrhy z dodaných podkladov a zodpovedná osoba ich skontroluje.

## Aktéri

| Aktér | Zodpovednosť |
| --- | --- |
| USER | Kladie otázky, vyhľadáva informácie, používa postupy a pridáva hodnotenia. |
| REPRESENTATIVE | Zastupuje pridelenú inštitúciu; spravuje jej zdroje, profil, informácie a postupy. |
| ADMIN | Spravuje platformu, inštitúcie a účty; môže tiež overovať a opravovať informácie. |
| Guest | Používa verejné vyhľadávanie bez prihlásenia; nemôže pridávať recenzie ani hlasovať. |

„Account“ je spoločné označenie účtu. Pôvodný „admin inštitúcie“ je REPRESENTATIVE. Pôvodný „overseer“ alebo „admin portálu“ je ADMIN, nie ďalšia samostatná rola.

## Základný priebeh používania

1. Používateľ opíše problém.
2. Chat si vyžiada chýbajúci kontext, ak je potrebný na odporúčanie.
3. Model hľadá v lokálnej databáze, potom v dodaných URL a dokumentoch a nakoniec na internete, ak odpoveď chýba alebo je príliš stará.
4. Výsledky zobrazia relevantné inštitúcie a stručné konkrétne riešenia.
5. Používateľ otvorí detail inštitúcie alebo postupu.
6. Chat umožní doplňujúce otázky so zachovaním pôvodného problému aj kontextu otvorenej pobočky.
7. Prihlásený používateľ môže pridať skúsenosť alebo nahlásiť nesprávnu informáciu.
8. Zástupca inštitúcie spätnú väzbu vyhodnotí a informáciu potvrdí, upraví alebo odmietne.

## Pravidlá informácií a zdrojov

- Priorita zdrojov je lokálna databáza → dodané URL a dokumenty → internet.
- Doplnené tvrdenia modelu musia mať uvedený zdroj.
- Používateľ vidí zdroj a dátum poslednej kontroly alebo schválenia. Dátum kontroly sa nesmie zamieňať s dátumom publikovania zdroja.
- Staršia kontrola automaticky neznamená nepravdivú informáciu. Zastaranosť je interná metrika, ktorá môže vyvolať kontrolu ďalšieho zdroja.
- Informácia označená ako nepravdivá alebo neaktuálna sa prestane zobrazovať.
- Už získané informácie sa majú opätovne používať a posúvať do procesu kontroly; neschvaľujú sa nanovo pri každom zobrazení.
- Pri novom internetovom postupe bez dôveryhodnejšej alternatívy musí používateľ rozpoznať jeho pôvod a neistotu. Finálne znenie označenia ešte treba dohodnúť.
- Ak nie sú známe spoľahlivé otváracie hodiny, aplikácia odporučí kontakt a vhodnú inú pobočku alebo podobnú otvorenú službu.
- Schválenie je dohľadateľné ku konkrétnej osobe. REPRESENTATIVE rozhoduje iba v rámci svojej pridelenej inštitúcie alebo domény.

## Navrhnuté frontendové stránky

Tieto cesty predstavujú návrh navigácie. Aktuálna Angular kostra ich ešte nemá zapojené.

| Cesta | Obsah |
| --- | --- |
| `/login` | Prihlásenie a pokračovanie ako hosť. |
| `/user` | Vstup do používateľskej časti. |
| `/user/ask` | Úvodné zadanie problému. |
| `/user/results?chat=:chatId` | Výsledky odporúčaní v kontexte konkrétnej konverzácie. |
| `/user/place/:institutionId` | Detail inštitúcie alebo pobočky. |
| `/user/place/:institutionId?chat=:chatId&procedure=:procedureId` | Detail s vybraným postupom a kontextom konverzácie. |
| `/user/info` | Adresár inštitúcií. |
| `/user/info?category=:category` | Adresár filtrovaný podľa kategórie. |
| `/user/faq` | Časté problémy a životné situácie. |
| `/user/profile` | Profil, reputácia a aktivita používateľa. |
| `/representative` | Správa pridelenej inštitúcie. |
| `/admin` | Správa platformy; pôvodná časť overseera. |

Navrhnuté identifikátory kategórií: `offices`, `hospitals`, `services`, `schools`, `companies`, `insurance`. Kategórie majú byť rozšíriteľné; ich konečný rozsah nie je podmienkou MVP. Súkromné firemné informácie a whitelist nie sú súčasťou MVP.

## Prihlásenie

Stránka `/login` má ponúknuť e-mail a heslo, možnosť prihlásenia cez Google a Facebook a pokračovanie ako hosť.

Po prihlásení sa sprístupnia funkcie podľa oprávnení účtu. Hosť môže vyhľadávať verejné informácie, ale nepridáva recenzie ani hlasy. Reálne oprávnenia musí kontrolovať backend; samotné skrytie tlačidiel vo frontende nestačí.

## Sprievodca pre USER

### Zadanie problému

Na stránke `/user/ask` používateľ napíše svoju situáciu. Po odoslaní sa zobrazia výsledky a automaticky sa otvorí chat. Ak chýbajú rozhodujúce údaje, chat sa na ne dopýta.

### Výsledky

Každá karta má biele pozadie, farebný tag kategórie, názov inštitúcie a stručné konkrétne riešenie. Text má povedať, čo má používateľ urobiť, napríklad „Ak nepokračuješ v štúdiu a nemáš prácu, môžeš požiadať o zaradenie do evidencie uchádzačov o zamestnanie.“ Podmienky a zdroje sa doplnia podľa konkrétneho prípadu.

Výsledky majú umožniť filtrovanie podľa relevantnosti, vzdialenosti a otvorenia. Poloha sa získa zo zariadenia alebo sa zadá ručne.

### Detail inštitúcie

Horná časť obsahuje názov, tag kategórie a označenie pobočky. Pod navigáciou a jej deliacou čiarou nasledujú dva stĺpce:

- Ľavých približne 60 %: postupy a checklisty, informácie a FAQ, hodnotenie inštitúcie.
- Pravých približne 40 %: adresa, kontakt, otvorenie, odkazy na zdroje a dátum kontroly.

Postup obsahuje konkrétne kroky a rozbaľovaciu časť „Čo je dobré priniesť“. Checklist uvádza potrebné alebo odporúčané dokumenty a veci bez stavov vybavenia.

### Pokračovanie v chate

Chat je plávajúce okno vpravo dole pod ikonou správy. Dá sa otvoriť a zatvoriť. Zatvorenie nemá zmazať konverzáciu ani rozpísanú správu.

Pri otvorení pobočky alebo postupu sa tento kontext pridá k pôvodnému problému. Používateľ má vedieť pokračovať v uloženej konverzácii aj neskôr. Konkrétne súkromné chaty sa neposkytujú zástupcom inštitúcií; na kontrolu sa odovzdávajú relevantné podnety a návrhy informácií.

### Recenzie a hodnotenie

Hodnotenie inštitúcie a hodnotenie postupu sú oddelené. Používateľ odošle skúsenosť s postupom a ostatní ju môžu hodnotiť kladne alebo záporne. Reputácia používateľa vychádza z hlasov; počet príspevkov a komentárov je samostatná metrika aktivity.

Recenzia sama osebe nenahrádza potvrdený zdroj. Spätná väzba slúži aj ako podklad na kontrolu zástupcom inštitúcie.

### Profil

Profil obsahuje účet, reputáciu a aktivitu. Osobné údaje sú v aktuálnom rozsahu iba položky označené `PLACEHOLDER`. Automatické dopĺňanie formulárov je odložené.

## Sprievodca pre REPRESENTATIVE

Navrhnutý vstup je `/representative`. Nasledujúce položky sú funkčné sekcie alebo záložky; samostatné URL pre ne zatiaľ nie sú dohodnuté.

### Zdroje

Zástupca pridá URL a dokumenty patriace k pridelenej inštitúcii. Model z nich pripraví profil pobočky, kontakty, otváracie hodiny, FAQ a časté postupy.

### GrillMe – kontrola návrhov

Platforma predloží krátke kontrolné otázky a návrhy. Zástupca ich schváli, opraví alebo odmietne. Systém uchová, kto informáciu schválil a kedy.

Tok spracovania je:

`Zdroje → návrh modelu → GrillMe → schválenie alebo úprava → publikovanie`

Odmietnuté informácie sa nezobrazujú ako platné odporúčania. Následné pravidelné kontroly majú zohľadňovať nové dokumenty, FAQ a informácie, ktoré používatelia nevedeli nájsť. Plánovaný interval je nastaviteľný, predvolene mesačný.

### Vytvorenie postupu

Zástupca pomenuje postup. Model pripraví návrh z dostupných zdrojov a následne prebehne GrillMe. Cieľom je obmedziť potrebu ručne vypisovať celý postup.

### Spätná väzba

Zástupca vyhodnocuje recenzie, hlásenia a návrhy opráv vo svojej doméne. Podľa výsledku upraví informáciu, potvrdí ju alebo ju vyradí.

## Sprievodca pre ADMIN – pôvodný overseer

Navrhnutý vstup je `/admin`. ADMIN spravuje platformu a zároveň môže kontrolovať obsah.

Má vedieť:

- pridať inštitúciu a jej pobočky;
- vytvoriť alebo priradiť účet REPRESENTATIVE;
- schváliť zastupovanie inštitúcie;
- spravovať účty a inštitúcie;
- overovať a opravovať informácie a postupy;
- riešiť moderovanie a hlásenia podľa pridelených oprávnení.

Konkrétne URL podsekcií ešte nie sú dohodnuté. Táto časť nesie rolu ADMIN; názov overseer sa ďalej nepoužíva ako samostatný aktér.

## Rozsah MVP a ukážky

MVP má obsahovať chat, odporúčanie inštitúcií, prácu so zdrojmi vrátane internetu, generovanie profilu a postupov, GrillMe, recenzie a hodnotenie. ADMIN musí vedieť pridať inštitúciu a jej zástupcu a tiež overovať informácie.

Plánované živé ukážky:

1. Situácia po strednej škole: postup pri evidencii na úrade práce a súvisiace povinnosti.
2. Situácia po bakalárskom štúdiu: odlišný postup pri pokračovaní a nepokračovaní v štúdiu vrátane úradu práce a poistenia.

Tieto scenáre slúžia na prezentáciu a overenie toku aplikácie; nemusia byť samostatnými tlačidlami na úvodnej stránke.

## Aktuálne implementované backendové endpointy

| Metóda | Endpoint | Význam |
| --- | --- | --- |
| GET | `/api/status` | Vracia názov aplikácie a stav `UP`. |
| GET | `/actuator/health` | Technická kontrola zdravia backendu. |

Implementáciu a konfiguráciu nájdeš v [StatusController.java](src/main/java/tuke/sk/clearify/StatusController.java) a [application.properties](src/main/resources/application.properties).

### Lokálne adresy pri predvolenom Docker Compose nastavení

| Adresa | Význam |
| --- | --- |
| [http://localhost:8080](http://localhost:8080) | Frontend aplikácie. |
| [http://localhost:8080/api/status](http://localhost:8080/api/status) | Kontrola backendu cez frontendový proxy server. |
| [http://localhost:8081/api/status](http://localhost:8081/api/status) | Priamy prístup na stav backendu. |
| [http://localhost:8081/actuator/health](http://localhost:8081/actuator/health) | Priama technická kontrola backendu. |

Porty sa dajú zmeniť konfiguráciou. Pri samostatnom spustení backendu je predvolený port 8080; vyššie uvedené mapovanie platí pre Docker Compose. Pokyny na spustenie sú v [setup.md](setup.md).

### API, ktoré ešte nie sú implementované

Aktuálny checkout nemá obchodné endpointy pre prihlásenie, chaty, vyhľadávanie, inštitúcie, zdroje, GrillMe, recenzie ani hlasovanie. Ich URL a dátové kontrakty treba dohodnúť s backendom.

Frontendové cesty uvedené v tomto dokumente nie sú backendové endpointy. Dokument im nepriraďuje vymyslené API kontrakty.
