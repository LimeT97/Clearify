import { DemoState, Institution, Source, Fact } from './mvp.models';

export const CATALOG_REVISION = 2;
export const CATALOG_CHECKED_AT = '2026-11-28';
const entries = [
  {
    id: 'work',
    name: 'Úrad práce, sociálnych vecí a rodiny Košice',
    branch: 'Pracovisko pre Košice I–IV · Popradská',
    category: 'Úrady',
    address: 'Popradská 74, Košice',
    contact: 'Kontakty podľa agendy na oficiálnom webe',
    sourceUrl:
      'https://www.upsvr.gov.sk/ke/sprostredkovanie-prace/pracovisko-oso.html?page_id=531657',
  },
  {
    id: 'magistrat',
    name: 'Magistrát mesta Košice',
    branch: 'Magistrát · Trieda SNP',
    category: 'Úrady',
    address: 'Trieda SNP 48/A, Košice',
    contact: '055 6419 111',
    sourceUrl: 'https://www.kosice.sk/mesto/urady-a-institucie',
  },
  {
    id: 'ksk',
    name: 'Úrad Košického samosprávneho kraja',
    branch: 'Úrad kraja · centrum Košíc',
    category: 'Úrady',
    address: 'Námestie Maratónu mieru 1, Košice',
    contact: '055 7268 111',
    sourceUrl: 'https://www.kosice.sk/mesto/urady-a-institucie',
  },
  {
    id: 'unlp',
    name: 'Univerzitná nemocnica L. Pasteura Košice',
    branch: 'Pracovisko Rastislavova',
    category: 'Nemocnice',
    address: 'Rastislavova 43, Košice',
    contact: '055 615 3111 · ústredňa',
    sourceUrl: 'https://unlp.sk/kontakty/',
  },
  {
    id: 'agel-saca',
    name: 'Fakultná nemocnica AGEL Košice-Šaca',
    branch: 'Nemocnica · Šaca',
    category: 'Nemocnice',
    address: 'Lúčna 57, Košice-Šaca',
    contact: '055 7234 111 · recepcia',
    sourceUrl: 'https://nemocnicakosicesaca.agel.sk/kontakty.html',
  },
  {
    id: 'dfn',
    name: 'Detská fakultná nemocnica Košice',
    branch: 'Detská nemocnica · Trieda SNP',
    category: 'Nemocnice',
    address: 'Trieda SNP 1, Košice',
    contact: 'Kontakty na oficiálnom webe nemocnice',
    sourceUrl: 'https://www.dfnkosice.sk/',
  },
  {
    id: 'dpmk',
    name: 'Dopravný podnik mesta Košice',
    branch: 'Zákaznícke centrum · Bardejovská',
    category: 'Služby',
    address: 'Bardejovská 6, Košice',
    contact: '055 6407 407 · infolinka MHD',
    sourceUrl: 'https://www.dpmk.sk/kontakty',
  },
  {
    id: 'svkk',
    name: 'Štátna vedecká knižnica v Košiciach',
    branch: 'Hala služieb · Hlavná',
    category: 'Služby',
    address: 'Hlavná 10, Košice',
    contact: 'konzultanti@svkk.sk',
    sourceUrl: 'https://www.svkk.sk/hala-sluzieb.html',
  },
  {
    id: 'kulturpark',
    name: 'Kasárne/Kulturpark',
    branch: 'K13 · kultúrne priestory',
    category: 'Služby',
    address: 'Kukučínova 2, Košice',
    contact: 'office@k13.sk',
    sourceUrl: 'https://k13.sk/technicke-specifikacie-objektov/kulturpark/',
  },
  {
    id: 'university',
    name: 'Technická univerzita v Košiciach',
    branch: 'Hlavný areál · Letná',
    category: 'Školy',
    address: 'Letná 9, Košice',
    contact: 'Kontakty podľa pracoviska v telefónnom zozname TUKE',
    sourceUrl: 'https://zoznam.tuke.sk/vratnice.php',
  },
  {
    id: 'upjs',
    name: 'Univerzita Pavla Jozefa Šafárika v Košiciach',
    branch: 'Rektorát · Šrobárova',
    category: 'Školy',
    address: 'Šrobárova 2, Košice',
    contact: '+421 55 234 1100',
    sourceUrl: 'https://www.upjs.sk/univerzita/kontakt-upjs-v-kosiciach/',
  },
  {
    id: 'uvlf',
    name: 'Univerzita veterinárskeho lekárstva a farmácie v Košiciach',
    branch: 'Univerzitný areál · Komenského',
    category: 'Školy',
    address: 'Komenského 73, Košice',
    contact: 'Kontakty podľa pracoviska na oficiálnom webe UVLF',
    sourceUrl: 'https://www.uvlf.sk/',
  },
  {
    id: 'antik',
    name: 'ANTIK Telecom',
    branch: 'Sídlo spoločnosti · Čárskeho',
    category: 'Firmy',
    address: 'Čárskeho 10, Košice',
    contact: 'Kontaktný formulár na oficiálnom webe',
    sourceUrl: 'https://www.antik.sk/pages/kontakt',
  },
  {
    id: 'dtit',
    name: 'Deutsche Telekom IT Solutions Slovakia',
    branch: 'Košická kancelária · Moldavská cesta',
    category: 'Firmy',
    address: 'Moldavská cesta 8B, Košice',
    contact: 'Kontakty na oficiálnom webe spoločnosti',
    sourceUrl: 'https://www.deutschetelekomitsolutions.sk/sk/kontakt',
  },
  {
    id: 'bart',
    name: 'bart.sk',
    branch: 'Kancelária DUETT 1 · 2. poschodie',
    category: 'Firmy',
    address: 'Námestie osloboditeľov 3A, Košice',
    contact: 'Kontaktný formulár na oficiálnom webe',
    sourceUrl: 'https://www.bart.sk/kontakt',
  },
  {
    id: 'insurance',
    name: 'Všeobecná zdravotná poisťovňa',
    branch: 'Pobočka Košice · Senný trh',
    category: 'Poisťovne',
    address: 'Senný trh 3000/1, Košice',
    contact: '0850 003 003 · call centrum',
    sourceUrl: 'https://www.vszp.sk/kontaktne-miesta/kosicky-kraj/kosice.html',
  },
] as const;

export function publicCatalog() {
  const institutions: Institution[] = entries.map((i) => ({
    ...i,
    distance: null,
    opening: 'unknown',
    dataOrigin: 'public',
    sourceCheckedAt: CATALOG_CHECKED_AT,
  }));
  const sources: Source[] = institutions.map((i) => ({
    id: 'source-' + i.id,
    institutionId: i.id,
    name: 'Oficiálny web · ' + i.name,
    kind: 'url',
    url: i.sourceUrl,
    text:
      i.name + '\nPracovisko: ' + i.branch + '\nAdresa: ' + i.address + '\nKontakt: ' + i.contact,
    addedAt: CATALOG_CHECKED_AT + 'T12:00:00.000Z',
  }));
  // Publication from a public source is not an endorsement by an institution representative.
  const facts: Fact[] = institutions.flatMap((i) => [
    {
      id: 'address-' + i.id,
      institutionId: i.id,
      title: 'Adresa pracoviska',
      text: i.address,
      sourceId: 'source-' + i.id,
      decision: 'approved',
    },
    {
      id: 'hours-' + i.id,
      institutionId: i.id,
      title: 'Pred návštevou',
      text: 'Aktuálne hodiny a dostupnosť konkrétnej agendy si pozri na oficiálnom webe alebo potvrď kontaktom pracoviska.',
      sourceId: 'source-' + i.id,
      decision: 'approved',
    },
  ]);
  return { institutions, sources, facts };
}

/** Add the researched catalog without deleting saved chats, edits, votes or custom records. */
export function migrateCatalog(state: DemoState, fresh: DemoState): DemoState {
  if (state.catalogVersion === CATALOG_REVISION) return state;
  const oldNames = ['Centrum pracovných možností', 'Zdravie Plus', 'Akadémia budúcnosti'];
  const institutions = [...state.institutions];
  for (const next of fresh.institutions) {
    const index = institutions.findIndex((i) => i.id === next.id);
    if (index < 0) institutions.push(next);
    else if (oldNames.includes(institutions[index].name))
      institutions[index] = { ...institutions[index], ...next };
  }
  const sources = state.sources.filter(
    (s) =>
      !['work', 'insurance', 'university'].includes(s.institutionId) ||
      s.id !== 'source-' + s.institutionId,
  );
  for (const source of fresh.sources)
    if (!sources.some((s) => s.id === source.id)) sources.push(source);
  const isOldSeed = (f: Fact) =>
    /^(hours|faq)-(work|insurance|university)$/.test(f.id) &&
    f.reviewer === 'Demo REPRESENTATIVE' &&
    f.reviewedAt === '2026-11-28T10:00:00.000Z';
  const facts = state.facts
    .filter((f) => !isOldSeed(f))
    .map((f) =>
      ['work', 'insurance', 'university'].includes(f.institutionId) &&
      f.sourceId === 'source-' + f.institutionId &&
      f.reviewer
        ? { ...f, sourceId: 'demo-source-' + f.institutionId }
        : f,
    );
  for (const fact of fresh.facts) if (!facts.some((f) => f.id === fact.id)) facts.push(fact);
  const demoProcedureIds = [
    'after-secondary',
    'bachelor-continue',
    'bachelor-stop',
    'insurance-check',
  ];
  const procedures = state.procedures.map((p) =>
    demoProcedureIds.includes(p.id) && p.sourceId === 'source-' + p.institutionId
      ? { ...p, sourceId: 'demo-source-' + p.institutionId }
      : p,
  );
  return { ...state, catalogVersion: CATALOG_REVISION, institutions, sources, facts, procedures };
}
