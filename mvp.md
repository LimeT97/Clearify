# Clearify — MVP
Aktualizované: 2026-11-28.

## 1. Krátky popis a účel
Clearify pomôže človeku opísať životnú situáciu, zistiť, ktoré inštitúcie potrebuje, a dostať postup a zoznam vecí na vybavenie. Model využíva existujúce informácie a zdroje; zástupcovia inštitúcií a správca platformy ich kontrolujú cez GrillMe. Používatelia dopĺňajú spätnú väzbu recenziami a hlasmi.

Tento dokument určuje požadovanú funkcionalitu MVP, nie hotový stav implementácie. Podrobné pravidlá produktu sú v [clarifications.md](clarifications.md).

## 2. Aktéri MVP
Spoločný názov účtu: **Account**.

| Aktér | Význam | Čo potrebuje v MVP |
|---|---|---|
| USER | Asks questions. | Chat, odporúčania a postupy, detail inštitúcie/pobočky, checklist, recenzie a hodnotenia. |
| REPRESENTATIVE | Represents the institution. | Pridávanie zdrojov, kontrola profilu a postupov cez GrillMe, opravy informácií a posudzovanie spätnej väzby. |
| ADMIN | Represents the platform. | Pridanie inštitúcie a jej zástupcu, správa priradení a možnosť informácie tiež overiť a opraviť. |

REPRESENTATIVE má oprávnenia v pridelenej inštitúcii/doméne. ADMIN má pôsobnosť na úrovni platformy.

## 3. Funkcionalita MVP

### 3.1 Chat a riešenie problému
- USER zadá problém a model sa dopytuje na okolnosti potrebné pre relevantný postup.
- Model odporučí relevantné inštitúcie/pobočky a pripraví kroky pre konkrétnu situáciu.
- Z úvodného zadania sa prejde do výsledkov a následne detailu.
- Konverzácia pokračuje v sidebare na výsledkoch aj v detaile. Otvorená pobočka a postup dopĺňajú pôvodný kontext.
- História má umožniť neskoršie pokračovanie pri konkrétnom účte; osobné polia profilu sú zatiaľ PLACEHOLDER.
- Checklist vychádza z baseline, obsahuje veci vhodné na prinesenie a AI doplnenia majú uvedené zdroje.

### 3.2 Zdroje, model a internet
- REPRESENTATIVE pridá URL a dokumenty.
- Model spracuje poskytnuté zdroje a vie vyhľadať/scrapovať internet.
- Priorita: lokálna databáza → poskytnuté URL/dokumenty → internet.
- Chýbajúca alebo podľa internej metriky zastaraná odpoveď vedie k ďalšiemu zdroju.
- Pri už získanom obsahu sa zachová jeho pôvod a stav overenia.
- Ak nový internetový postup nemá schválenú či dôveryhodnejšiu alternatívu, zobrazí sa s jasným upozornením na nepotvrdený pôvod. Pracovný názov: „internetový blud“.
- Bez dostatočne spoľahlivej odpovede sa odporučí vhodný kontakt.
- Zobrazenie obsahuje zdroj a relevantný dátum; všeobecné používateľské štítky OVERENÁ/NEOVERENÁ sa nepoužívajú.

### 3.3 Generovanie profilu inštitúcie
Model z dodaných zdrojov pripraví:
- základné informácie o inštitúcii/pobočke;
- otváracie hodiny;
- časté postupy;
- FAQ.

REPRESENTATIVE alebo ADMIN návrh posúdi cez GrillMe, opraví ho alebo doplní. Ručné vypisovanie celého profilu nemá byť hlavnou cestou.

### 3.4 GrillMe a tvorba postupov
- GrillMe ponúkne konkrétne tvrdenia a kroky na potvrdenie, úpravu alebo zamietnutie.
- Zamietnutá informácia sa nezobrazuje ako odporúčanie.
- Pri schválení zostane dohľadateľná schvaľujúca osoba a dátum.
- REPRESENTATIVE môže nový postup vytvoriť zadaním jeho názvu: model pripraví návrh a nasleduje GrillMe.
- REPRESENTATIVE aj ADMIN môžu posúdiť a pozmeniť postup a informácie v rámci svojich oprávnení.
- Podnety z recenzií sa predkladajú na ďalšie posúdenie.
- Mesačné opakovanie GrillMe s nastaviteľným intervalom je potvrdený produktový zámer; kompletný plánovač a upozornenia nie sú určenou podmienkou tejto živej ukážky.

### 3.5 Recenzie a hodnotiaci systém
- USER vie odoslať recenziu postupu.
- Inštitúcie a postupy majú oddelené hodnotenie.
- Recenzie postupov majú upvotes/downvotes a ich hodnotenie vidia ďalší používatelia.
- Z recenzií sa získavajú podnety pre REPRESENTATIVE na opravu alebo doplnenie informácií.
- Popularita recenzie nenahrádza schválenie faktu.
- Reputácia autora vychádza z hlasov; počet príspevkov/komentárov je samostatný údaj.
- Presný formát hodnotenia inštitúcií ešte nie je určený.

### 3.6 Správa platformy
ADMIN vie:
- pridať inštitúciu;
- pridať/priradiť REPRESENTATIVE;
- overiť informácie;
- opraviť informácie a postupy.

### 3.7 Lokalita, alternatívy a rozšíriteľnosť
- Počíta sa s polohou zariadenia aj ručne zadanou cieľovou lokalitou a filtrami vzdialenosti, relevantnosti a otvorenia.
- Pri neistých hodinách sa vysvetlí neistota, odporučí kontakt a ponúkne alternatívna pobočka alebo podobná služba. Aj pri alternatíve sa uvedie neistota, ak otvorenie nie je podložené.
- Riešenie musí byť modulárne, aby sa dali neskôr jednoducho pridať kategórie a ďalšie životné situácie.

## 4. Živá ukážka

### Scenár A — po skončení strednej školy
USER rieši zápis/evidenciu na úrade práce po strednej škole.
Ukážka má demonštrovať:
- zadanie problému v chate a potrebné doplňujúce otázky;
- relevantnú inštitúciu/pobočku a postup podľa podkladov;
- relevantné informácie, zdroje a dátumy;
- checklist vecí, ktoré je vhodné priniesť;
- pokračovanie konverzácie v detaile;
- odoslanie recenzie a hodnotenie.

### Scenár B — po bakalárskom štúdiu
USER rieši situáciu po získaní bakalárskeho titulu.
Ukážka musí rozlíšiť:
1. pokračuje v ďalšom štúdiu;
2. nepokračuje v ďalšom štúdiu.

Podľa okolností a zdrojov sa zobrazí postup naprieč relevantnými inštitúciami, napr. úrad práce a zdravotná poisťovňa, vrátane nadväzujúcich krokov a checklistu. Model musí zohľadniť odpovede používateľa, aby nevytvoril jeden rovnaký postup pre obe vetvy.

Tento dokument neurčuje právne povinnosti, lehoty ani nároky absolventov. Konkrétne tvrdenia pre demo sa musia odvodiť zo zdrojov a príslušného schvaľovania; žiadne sa tu nevymýšľajú.

### Súvisiaca ukážka správy obsahu
- ADMIN pridá inštitúciu a REPRESENTATIVE.
- REPRESENTATIVE dodá zdroje.
- Model pripraví profil, hodiny, postupy a FAQ.
- Oprávnený aktér ich cez GrillMe potvrdí alebo opraví.
- REPRESENTATIVE zadá názov ďalšieho postupu, model pripraví návrh a opäť prebehne GrillMe.
- Spätná väzba používateľa sa dá predložiť na posúdenie a následnú opravu.

## 5. Technológie a prevádzka
- Lokálna prezentácia; slovenské rozhranie a počiatočné zameranie na Košice.
- Frontend: Angular; existujúci frontend je Angular 21.
- Vizuál: Barlow, fullscreen, návrhy A–F, opakovane použiteľný header, footer a dropdown kategórií.
- Backend zabezpečuje spoluhráč. Toto zadanie nepredpisuje backendovú implementáciu ani databázovú schému.
- AI provider/model a konkrétne napojenia sa ešte dohodnú.
- Schopnosť modelu pracovať so zdrojmi a scrapovať internet je požiadavka na výsledné MVP, hoci aktuálna práca v tomto chate je frontendová.
- Fiktívne testovacie profily a PLACEHOLDER údaje sa nesmú vydávať za reálne potvrdené údaje.

## 6. Mimo aktuálneho MVP
- Firemná sekcia, firemné truths a whitelist.
- Rozpracovanie všetkých kategórií a povinné tri testovacie inštitúcie na každú kategóriu.
- Automatické vypĺňanie formulárov a fakturačných údajov.
- Ukladanie reálnych osobných údajov z používateľského profilu.
- Kompletné diskusné fórum nie je potvrdenou podmienkou MVP; recenzie a hodnotiaci systém do MVP patria.
- Verejné nasadenie a viacjazyčnosť.

## 7. Zatiaľ neurčené detaily
- Finálne znenie označenia internetového postupu a neistých otváracích hodín.
- Prahy aktuálnosti a algoritmus výberu ďalšieho zdroja.
- Detaily autentifikácie a prístupu hostí.
- Formát hodnotenia inštitúcií a správanie recenzií po zmene postupu.
- API kontrakt a poskytovateľ AI.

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
