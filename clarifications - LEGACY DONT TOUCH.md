> **LEGACY DONT TOUCH**

# Clearify — clarifications
Aktualizované: 2026-11-28.

## 1. Účel a záväznosť dokumentov
Tento dokument je ABSOLUTE TRUTH pre potvrdené produktové požiadavky Clearify. Opisuje funkcionalitu a rozhodnutia, nie implementačný plán. Konkrétny rozsah hackathonového MVP určuje [MVP scope](specifications/decisions.md#mvp-scope). Funkcia opísaná ako dlhodobý zámer nie je automaticky súčasťou MVP. Novšie výslovné rozhodnutie používateľa má prednosť; otvorené otázky ani návrhy asistenta sa nepovažujú za schválené požiadavky.

## 2. Krátky popis projektu
Clearify je všeobecný informačný vyhľadávač, ktorý premieňa používateľov opis problému na odporúčané inštitúcie, konkrétne kroky a informácie potrebné na vybavenie životnej situácie. AI sa podľa potreby dopytuje na okolnosti a pracuje s databázou informácií, dodanými zdrojmi a internetom. Inštitúcie prostredníctvom svojich zástupcov potvrdzujú a opravujú informácie. Používatelia hodnotia postupy a inštitúcie; tieto skúsenosti pomáhajú zlepšovať obsah.

Cieľom je minimalizovať ručné zadávanie: človek dodá zdroje alebo pomenuje postup, model pripraví návrh a oprávnená osoba ho skontroluje cez GrillMe.

## 3. Aktéri a oprávnenia
Spoločný technický názov účtu je **Account**.

| Rola | Definícia | Zodpovednosť |
|---|---|---|
| USER | Asks questions. | Používa chat, vyhľadáva, prezerá postupy a inštitúcie, odosiela recenzie a hodnotí obsah. |
| REPRESENTATIVE | Represents the institution. | Spravuje pridelenú inštitúciu/doménu, zdroje, informácie a postupy; vykonáva GrillMe a rieši podnety. |
| ADMIN | Represents the platform. | Spravuje platformu, účty a inštitúcie; pridáva inštitúcie a ich zástupcov a môže tiež overovať a opravovať informácie. |

- Názvy USER, REPRESENTATIVE a ADMIN sú záväzné. Nahrádzajú staré označenia institution admin, manager a overseer.
- REPRESENTATIVE môže potvrdzovať informácie iba vo svojej pridelenej inštitúcii/doméne.
- Inštitúcia môže mať viacerých zástupcov; jeden zástupca môže spravovať viac inštitúcií.
- ADMIN schvaľuje priradenie zástupcu k inštitúcii.
- Odznak REPRESENTATIVE uvádza aj zastupovanú inštitúciu. Samotný odznak pri komentári nenahrádza schválenie faktu.
- Hosť je neprihlásený prístup. Nemôže pridávať príspevky, komentáre ani hlasy. Presný rozsah vyhľadávania bez účtu zostáva otvorený.
- REPRESENTATIVE moderuje obsah vo svojej pôsobnosti; ADMIN má pôsobnosť nad celou platformou.

## 4. Funkcionalita

### 4.1 Chat, výsledky a pokračovanie
- USER opíše problém voľným textom. Model sa dopytuje na potrebné chýbajúce okolnosti.
- Výstupom sú odporúčané inštitúcie/pobočky a relevantné informácie pre konkrétny prípad.
- Základný flow: zadanie problému (A) → výsledky (E) → detail (F).
- Po úvodnej otázke sa chat presunie do sidebaru. Sidebar je viditeľný vo výsledkoch aj v detaile.
- Pri otvorení detailu sa zachová celý kontext a do konverzácie sa zahrnie konkrétna pobočka a otvorený postup.
- História chatov patrí používateľovi a má umožniť pokračovanie aj o týždeň.
- Súkromná história je oddelená od podnetov na doplnenie znalostí. Zástupca dostáva extrahované otázky/fakty na kontrolu, nie celé súkromné konverzácie.
- Keywords vysvetľujúce výber inštitúcie slúžia najmä na vývojársky debug; nepatria do bežného používateľského rozhrania.
- Presné povinné údaje na karte výsledku sa ešte určia.

### 4.2 Vyhľadávanie a zdroje
Poradie zdrojov:
1. Lokálna databáza informácií.
2. Dodané URL a dokumenty.
3. Internetové vyhľadanie a scrapovanie.

- Ďalší zdroj sa použije, ak odpoveď chýba alebo je podľa internej metriky príliš dávno overená. Presné hodnoty a algoritmus ešte nie sú určené.
- Pri posudzovaní novosti sa berie do úvahy posledné overenie; pri verejnom obsahu dostupný dátum vydania. Dátum načítania nie je automaticky dátumom overenia alebo vydania.
- Už získaný obsah má evidovaný pôvod, skutočnosť, že bol nájdený, a stav jeho overenia. Zobrazenie nezmeneného obsahu nevyžaduje zakaždým nové schválenie.
- Samotná existencia obsahu v databáze ani jeho predchádzajúce nájdenie neznamená schválenie.
- Možno odporučiť aj inštitúciu bez vlastného účtu, ak existujú použiteľné zdroje.
- Pri nedostatku spoľahlivých informácií sa odporučí overiteľný kontakt, napr. infolinka.
- Modelom vygenerované tvrdenie samo osebe nie je zdrojom pravdy.

### 4.3 Dôveryhodnosť a aktuálnosť
Interné vlastnosti informácie sa posudzujú samostatne:
- stav overenia a osoba, ktorá ju schválila;
- pôvod a prístupnosť zdroja;
- aktuálnosť a súvisiace dátumy.

Používateľské zobrazenie:
- Uvádza zdroj, schvaľovateľa tam, kde existuje, a relevantný dátum.
- Nepoužíva všeobecné binárne označenia OVERENÁ/NEOVERENÁ. Starší dátum sám osebe neznamená nepravdivosť.
- Pri zmeškanom opätovnom overení zostáva viditeľný dátum posledného skutočného overenia; nenahrádza sa dátumom vloženia informácie.
- Ak je nový postup získaný z internetu a neexistuje schválená alebo dôveryhodnejšia alternatíva, môže sa zobraziť s jasným upozornením na nepotvrdený internetový pôvod. Pracovný názov označenia je „internetový blud“; finálny text zatiaľ nie je určený.
- Pri neistých otváracích hodinách sa neistota jasne vysvetlí inou formuláciou než všeobecným štítkom NEOVERENÉ. Ponúkne sa kontakt a iná vhodná pobočka/služba. Ak je neistá aj alternatíva, nesmie sa prezentovať ako určite otvorená.

Pri rozpore má prednosť schválenie príslušným REPRESENTATIVE v rámci jeho pôsobnosti. Obsah výslovne zamietnutý ako nepravdivý/neaktuálny sa nezobrazuje.

### 4.4 Inštitúcie, pobočky a generovanie profilu
- Rozlišuje sa inštitúcia a jej pobočky. Pobočka má vlastné základné informácie.
- REPRESENTATIVE pridá URL a dokumenty ako zdroje.
- Model z nich pripraví profil: základné informácie, otváracie hodiny, časté postupy a FAQ.
- Návrh prejde kontrolou GrillMe; REPRESENTATIVE alebo ADMIN ho môže potvrdiť, opraviť alebo zamietnuť.
- Informáciu možno schváliť aj bez verejnej URL, ak zostane dohľadateľná osoba, ktorá ju potvrdila.
- Ručné zadávanie všetkých polí nemá byť hlavnou cestou tvorby obsahu.

### 4.5 Postupy, životné situácie a checklisty
- Postup sa prispôsobuje konkrétnemu problému. Môže viesť cez viac inštitúcií v potrebnom poradí.
- Príklady: vybavenie vecí po strednej škole, situácia po bakalárskom štúdiu, narodenie dieťaťa.
- REPRESENTATIVE môže zadať názov nového postupu; model ho pripraví zo zdrojov a zástupca ho následne posúdi cez GrillMe.
- Checklist uvádza veci, ktoré je vhodné priniesť. Vychádza z baseline a podľa potreby sa upravuje.
- Položka pridaná AI musí mať uvedený zdroj.
- Položky sa nečlenia statusmi povinné/odporúčané/podmienené.
- Automatické predvyplnenie formulárov z profilu je budúci zámer, nie súčasť aktuálneho MVP.

### 4.6 GrillMe a opravy informácií
GrillMe je kontrola konkrétnych modelom pripravených tvrdení a postupov oprávnenou osobou:
- potvrdiť;
- opraviť/doplniť;
- zamietnuť ako nepravdivé alebo neaktuálne, čím sa vyradia zo zobrazovania.

Spúšťa sa po prvom nahraní zdrojov a po vytvorení nového postupu. Plánované opakovanie je raz mesačne s nastaviteľným intervalom. Ďalšie kolá zahŕňajú nedohľadané informácie, FAQ, nové dokumenty a podnety z hodnotení. Konkrétne pripomínanie zástupcovi teraz nie je podstatné.

### 4.7 Recenzie, hodnotenia a podnety
- Hodnotenie inštitúcie a hodnotenie postupu sú oddelené.
- USER môže odoslať recenziu postupu; recenzie majú upvotes a downvotes.
- Hodnotenia a skúsenosti sa zobrazujú ďalším používateľom pri príslušnom obsahu.
- Podnety z recenzií sa spracujú a predložia príslušnému REPRESENTATIVE na zváženie.
- Komunitná popularita sama osebe nemení obsah na schválený fakt.
- Reputácia autora vychádza z upvotes mínus downvotes. Počet príspevkov/komentárov je samostatná metrika.
- USER môže nahlásiť nesprávny alebo zastaraný obsah; rieši ho príslušný REPRESENTATIVE, v rozsahu platformy ADMIN.
- Presný formát hodnotenia inštitúcií, pravidlá negatívnej reputácie a prenos hodnotení medzi verziami obsahu zostávajú otvorené.

### 4.8 Fórum — širší produktový zámer
- Fórum sa člení podľa kategórie a lokality a poskytuje filtre.
- Prispievať a hlasovať môžu prihlásení aktéri; hostia nie.
- Podporiť nahlasovanie, moderovanie obsahu, blokovanie a zabránenie opakovanému hlasovaniu rovnakým účtom za tú istú položku.
- AI smie komunitnú informáciu používať ako potvrdený fakt až po samostatnom overení.
- Kompletné fórum nie je automaticky súčasťou MVP; potvrdené MVP zahŕňa recenzie a hodnotiaci systém.

### 4.9 Lokalita a filtre
- Výsledky možno filtrovať podľa vzdialenosti, relevantnosti, otvorenia a ďalších neskôr určených kritérií.
- Lokalita pochádza z polohy zariadenia alebo z ručne zadaného cieľového miesta, napr. plánovanej návštevy.
- Neisté údaje o otvorení sa nesmú prezentovať ako istota.

### 4.10 Účty a profil
- Požadované možnosti prihlásenia: e-mail/heslo, Google a Facebook. Rozsah reálneho zapojenia v MVP ešte nie je potvrdený.
- Osobné údaje v aktuálnom profile sú iba PLACEHOLDER. Databázu osobných údajov teraz neriešime.
- Plánované polia pre budúce formuláre: údaje z dokladu totožnosti, bydlisko, kontaktná adresa, škola, povolanie, telefón, e-mail a dátum narodenia. Presný rozsah nie je schválením ukladania reálnych údajov.
- Spôsob uchovávania, mazania a odosielania údajov externému modelu sa ešte dohodne.

### 4.11 Kategórie a rozšíriteľnosť
- Architektúra produktu má umožniť jednoduché pridávanie kategórií a funkcií.
- Kategórie sa pre MVP nerozpracúvajú; prioritou sú vybrané životné situácie.
- Firmy a whitelist sú výslovne mimo MVP.
- Budúci firemný obsah má byť viditeľný iba whitelistovaným účtom.
- Cudzinci sú tematická oblasť, napr. pobyt, víza a práca na Slovensku.
- Služby môžu zahŕňať MHD, kaderníctva, reštaurácie a podobne.
- Pôvodná požiadavka na tri hardcoded fiktívne ukážky na kategóriu je pre MVP nahradená prioritou demo scenárov; tri položky na každú kategóriu nie sú podmienkou MVP.

## 5. Technológie a prevádzka — potvrdené hranice
- Hackathonový projekt s rámcom 24 hodín.
- Domovský projekt: C:\Users\peto\WebstormProjects\Clearify.
- Frontend: Angular v existujúcej kostre; existujúci frontend používa Angular 21.
- Backend rieši spoluhráč. Backendový stack, databáza a API kontrakt sa tu nepredpisujú.
- Aktuálna práca v tomto chate sa sústreďuje na frontend. Požadované schopnosti modelu/backendu v MVP nie sú tvrdením, že už sú implementované.
- Prezentácia beží lokálne.
- Prvá verzia je po slovensky a pre Košice.
- AI provider, konkrétny model, rozpočet a mechanizmus scrapovania ešte nie sú vybrané.
- Testovacie profily a osobné údaje sú fiktívne/PLACEHOLDER a nesmú sa vydávať za reálne potvrdené údaje.
- Dlhodobá história chatov má byť viazaná na Account; presné úložisko a retenčné pravidlá sa doriešia s backendom.
- UI: Barlow, fullscreen, návrhy A–F, spoločné komponenty header/footer.
- Základné používateľské obrazovky sú pod /user, prihlásenie pod /login.
- Farebné kategórie sú samostatný dropdown pri hoveri na „Nájsť info“; otvorenie nemení aktuálnu stránku, navigácia nastáva až po výbere.

## 6. Otvorené rozhodnutia
- Presné polia a poradie informácií na kartách výsledkov.
- Prahy zastaranosti a porovnávanie dôveryhodnosti zdrojov.
- Finálne používateľské znenie upozornení na internetový pôvod a neisté otváracie hodiny.
- Formát recenzie inštitúcie a naviazanie recenzií na verzie postupov.
- Presný rozsah autentifikácie, hosťovského prístupu a kompletného fóra v MVP.
- Presné API, databáza, AI provider a podporované typy dokumentov.
- Pravidlá uchovávania chatov, mazania a odosielania osobných údajov modelu.
- Detailné riešenie opakovaných kontrol a upozornení po termíne.

## Vizuálne spresnenie — aktuálne
- Font Barlow; nadpisy, navigácia, označenia a hlavné ovládacie prvky sú tučné.
- Primárna farba #b8a779, svetlý základ #f5f5f5, tmavý čitateľný text.
- Farebnosť podľa typu inštitúcie sa používa na kartách výsledkov, súvisiacich krokoch aj detaile: úrady modrá, školy koralová, služby žltá, nemocnice a poisťovne zelená. Ostatné pôvodné kategóriové farby zostávajú.
- Jemné zaoblenie kariet, vstupov, tlačidiel a dropdown panelov; hlavné plochy a farebný navigačný pás zostávajú hranaté.

## Aktuálne spresnenie — reálny košický adresár
- Podľa nového zadania sú súčasťou dema 3 reálne úrady, 3 nemocnice, 3 služby, 3 školy a 3 firmy z Košíc; navyše zostáva reálna pobočka VšZP pre absolventské scenáre.
- Toto rozhodnutie nahrádza staršie požiadavky na výlučne fiktívne názvy a vylúčenie adresárových príkladov kategórií z MVP.
- Firmy majú iba verejné vizitky. Interné firemné truths a whitelist naďalej zostávajú mimo MVP.
- Každá verejná vizitka obsahuje oficiálny zdroj a dátum kontroly podkladu. Nejde o schválenie zástupcom inštitúcie.
- Ukážkové postupy, hodnotenia a účty zostávajú demo dátami a majú samostatný pôvod; verejný kontaktný web nepotvrdzuje ukážkový postup.
- Zdroje a zoznam miest: [frontend/CATALOG_SOURCES.md](frontend/CATALOG_SOURCES.md).

### Spresnenie vzhľadu kariet inštitúcií
Karty inštitúcií majú biele pozadie a tmavý text aj pri hoveri. Farba kategórie sa na karte používa iba na tagu; toto pravidlo nahrádza skoršie celoplošné farbenie kariet.

## Aktuálne spresnenie — plávajúci chat
- Chat už nie je vstavaný v sidebare. Toto pravidlo nahrádza skoršie rozloženie so sidebarom.
- Vpravo dole je ikonka správy. Kliknutie otvorí alebo minimalizuje plávajúcu konverzáciu v štýle Messenger.
- Okno má hlavičku so zatvorením, bubliny správ, vstup na správu, odoslanie a históriu rozhovorov.
- Zatvorenie nemaže konverzáciu ani rozpísanú správu. Pri prechode medzi výsledkami a detailom sa zachová otvorenie aj kontext; konkrétna pobočka dopĺňa pôvodný problém.
- Výsledky a detaily používajú celú dostupnú šírku. Pri potrebnej doplňujúcej otázke stránka upozorní na chat.

### Aktuálne zobrazenie výsledkov
Výsledky sú jeden zoznam bielych kariet. Každá karta má farebný tag kategórie, názov inštitúcie ako nadpis a stručný popis relevantnej informácie/postupu. Na karte sa nezobrazuje adresa ani číslovanie krokov. Samostatná sekcia Odporúčané pobočky sa nepoužíva. Kliknutie zachová konverzáciu aj konkrétny postup pri prechode do detailu. Filtre sa vzťahujú na tento spoločný zoznam.

### Konkrétne popisy výsledkov
Popis na výsledkovej karte musí stručne uviesť konkrétny ďalší krok a podstatnú podmienku jeho použitia. Nepoužívať prázdne formulácie typu Zisti, aký postup zodpovedá tvojim plánom. Dobrovoľný úkon nesmie byť vydávaný za zákonnú povinnosť. Podklad konkrétneho odporúčania je dohľadateľný v detaile; demo schvaľovanie sa nezamieňa so skutočným potvrdením inštitúcie.

### Prezentačné texty rozhrania
Nezobrazovať demo/frontend poznámky, vývojárske vysvetlenia ani dve scenárové tlačidlá na úvodnej stránke Opýtať sa. Zachovať skutočné zdroje a dátumy kontroly. Odstránenie prezentačných poznámok nemení interný pôvod dát ani nevytvára potvrdenie inštitúciou.

### Rozloženie detailu inštitúcie
Pod spoločným názvom inštitúcie je na širšej obrazovke rozloženie približne 60/40: vľavo prepínanie a obsah postupov, informácií/FAQ a hodnotení; vpravo samostatná kontaktná karta s adresou, kontaktom, otvorením a oficiálnym zdrojom s dátumom. Na úzkych obrazovkách sa stĺpce zobrazia pod sebou. Plávajúci chat zostáva nezávislý od týchto stĺpcov.
