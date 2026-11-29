# Official form PDF export

Implemented 2026-11-29 for the two presentation scenarios. Personal values are filled
inside the browser; no backend, provider, external account or external form submission
is involved. Use **Doplniť z profilu**, correct the values, then choose
**Stiahnuť vyplnené PDF** or **Vytlačiť PDF**. Printing opens the filled PDF in a new
window and requests printing through its PDF frame; the native PDF toolbar is available
as a fallback. Allow the new window for printing.

## Templates and provenance

| Institution | Actual template used | Preservation |
|---|---|---|
| ÚPSVaR Košice / Moldava workplace | Current official `Ziadost_o_zaradenie_UoZ_od_01.01.2026.docx`, converted without content edits to PDF using Microsoft Word. | All three pages retained; original DOCX is also bundled. |
| VšZP | PDF linked from the current official Oznámenie poistenca/platiteľa page (`v062026-2-stranove`). | Both pages and existing AcroForm fields retained. |
| TUKE preparation | Official ministry/Portál VŠ application for the second university degree, edition 09/2024. | All five pages, instructions and privacy pages retained. |

TUKE's FEI requires an electronic application. The PDF is an official general second-degree
template filled with the person's data and TUKE as the destination; it is not an invented
TUKE-issued form, proof of submission or replacement for completing the faculty's electronic
application. The same distinction is visible beside its export controls.

Original public assets, source URLs, retrieval date, conversion record and SHA-256 hashes
are retained in [`public/forms/provenance.json`](../src/main/java/tuke/sk/clearify/frontend/public/forms/provenance.json).
The bundled Barlow font includes its SIL Open Font License. PDF filling adds editable
fields to the official employment/university backgrounds and fills VšZP's original fields.
Full font embedding and appearance streams preserve Slovak diacritics when viewing,
editing and printing. Templates are versioned assets, not fetched anew during a presentation.

Only available name, birth date, address, contact, school, programme/faculty and optional
postal code are filled into matching fields. Original signatures, declarations, ID numbers,
payment details and unknown values stay blank. No signature or factual declaration is
inferred from a profile. A missing/incomplete address, invalid date/postal code or text
too long for its field produces a visible error rather than truncation. Enter addresses
as `Ulica číslo, Mesto`; postal code has a separate optional input. Free conversation
notes are retained locally and are not put into unrelated official fields.

## Verified presentation contacts

The details now show clickable telephone and email links, the actual contact's role,
and a direct official directory link. The office contacts are heads of the relevant
employment department/workplace, rather than a fabricated universal reception number:

- Popradská: Júlia Puzder Toriská, department head; 055 244 2200;
  Julia.PuzderToriska@upsvr.gov.sk.
- Moldava: Danka Tóthová, workplace head; 055 244 4330;
  Danka.Tothova2@upsvr.gov.sk.
- TUKE: actual FEI study department contact, explicitly scoped to FEI;
  055 602 2200; studijne.fei@tuke.sk. Other faculties have their own contacts.

Sources checked 2026-11-29:
[ÚPSVaR employment departments](https://www.upsvr.gov.sk/ke/kontakty/odbor-sluzieb-zamestnanosti-1.html?page_id=1280109),
[FEI study department](https://fei.tuke.sk/sk/studijne-oddelenie),
[ÚPSVaR application](https://www.upsvr.gov.sk/vzory-ziadosti-v-slovenskom-jazyku-a-inych-jazykoch/vzory-ziadosti-pre-oblast-sluzieb-zamestnanosti.html?lang=sk&page_id=13141),
[VšZP form](https://www.vszp.sk/poistenci/tlaciva/oznamenie-poistenca/platitela-poistneho/),
[ministry university forms](https://www.portalvs.sk/sk/dokumenty-na-stiahnutie/21),
[FEI application rules](https://www.fei.tuke.sk/sk/prihlasky-a-rozhodnutia).

## Implementation and checks

[`application-pdf.ts`](../src/main/java/tuke/sk/clearify/frontend/src/app/services/application-pdf.ts)
owns field mapping and validation. It is loaded on demand when exporting, keeping
the PDF libraries out of the initial application bundle. Pinned `pdf-lib` 1.17.1 and
`@pdf-lib/fontkit` 1.1.1 plus the lockfile reproduce the browser filling code.

`npm run verify` passes 50 unit tests, the Angular build and three browser checks:
ordinary chat, presentation flows and PDF download/print preview. `npm run test:pdf`
rebuilds and runs the focused browser check. Five new unit tests verify real template
page counts, canonical field values, Unicode appearances, blank unknown data and failures.
The browser downloads all three filled documents and reopens them to check values/pages.
Pypdf additionally checked canonical fields against page-widget values and normal
appearance streams in those actual downloads. All ten rendered pages were inspected;
the university date cells and original table borders were corrected during visual QA.
No existing test file was modified. Physical printer output was not exercised; the
PDF print window and rendered print content were verified. Angular reports the known
fontkit/pako CommonJS optimization warning; the build succeeds and PDF code stays lazy.

Rebuild the frontend image for an existing Docker stack:

```powershell
docker compose up --build --wait frontend
```
