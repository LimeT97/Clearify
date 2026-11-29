import { ACTION_COPY, ACTION_SOURCES } from './mvp.copy';
import { CATALOG_REVISION, publicCatalog } from './mvp.catalog';
import { DemoState } from './mvp.models';
export const DEMO_DATE = '2026-11-28T10:00:00.000Z';
export function seedState(): DemoState {
  const catalog = publicCatalog();
  const institutions = catalog.institutions;
  const sources = [
    ...catalog.sources,
    ...ACTION_SOURCES,
    ...institutions
      .filter((i) => ['work', 'insurance', 'university'].includes(i.id))
      .map((i) => ({
        id: 'demo-source-' + i.id,
        institutionId: i.id,
        name: 'Ukážkový postup · bez potvrdenia inštitúciou',
        kind: 'demo' as const,
        text: 'Pripravený vzor pre frontend. Nie je prevzatý z oficiálneho webu a nepotvrdil ho zástupca inštitúcie. Neurčuje právne povinnosti ani lehoty.',
        addedAt: DEMO_DATE,
      })),
  ];
  const approved = {
    decision: 'approved' as const,
    reviewedAt: DEMO_DATE,
    reviewer: 'Demo REPRESENTATIVE',
  };
  const procedures = [
    {
      id: 'after-secondary',
      institutionId: 'work',
      title: 'Po strednej škole: možnosti evidencie',
      scenario: 'secondary' as const,
      summary: ACTION_COPY['after-secondary'].text,
      summarySourceId: ACTION_COPY['after-secondary'].source,
      steps: [
        'Ujasni si, či pokračuješ v štúdiu, nastupuješ do práce alebo hľadáš zamestnanie.',
        'Kontaktuj príslušnú pobočku a potvrď si podmienky evidencie pre svoju situáciu.',
        'Podľa pokynov pobočky si priprav podklady a dohodni ďalší krok.',
      ],
      checklist: ['Doklad totožnosti – ukážka', 'Doklad o ukončení školy – ukážka'],
      sourceId: 'demo-source-work',
      ...approved,
    },
    {
      id: 'bachelor-continue',
      institutionId: 'university',
      title: 'Po bakalárovi: pokračujem v štúdiu',
      scenario: 'bachelor-continue' as const,
      summary: ACTION_COPY['bachelor-continue'].text,
      summarySourceId: ACTION_COPY['bachelor-continue'].source,
      steps: [
        'Over si zápis a požadované dokumenty na nadväzujúce štúdium.',
        'So študijným oddelením si potvrď, aký doklad o štúdiu môžeš získať.',
        'S poisťovňou si over svoju konkrétnu situáciu počas prechodu medzi štúdiami.',
      ],
      checklist: [
        'Doklad o ukončení bakalárskeho štúdia – ukážka',
        'Podklady k nadväzujúcemu štúdiu – ukážka',
      ],
      sourceId: 'demo-source-university',
      ...approved,
    },
    {
      id: 'bachelor-stop',
      institutionId: 'work',
      title: 'Po bakalárovi: nepokračujem v štúdiu',
      scenario: 'bachelor-stop' as const,
      summary: ACTION_COPY['bachelor-stop'].text,
      summarySourceId: ACTION_COPY['bachelor-stop'].source,
      steps: [
        'Ujasni si, či nastupuješ do zamestnania alebo zatiaľ prácu hľadáš.',
        'Ak zvažuješ evidenciu, over si podmienky na príslušnej pobočke.',
        'S poisťovňou si potvrď, čo zmena tvojej situácie znamená pre poistenie.',
      ],
      checklist: ['Doklad totožnosti – ukážka', 'Doklad o ukončení štúdia – ukážka'],
      sourceId: 'demo-source-work',
      ...approved,
    },
    {
      id: 'insurance-check',
      institutionId: 'insurance',
      title: 'Po škole: kontakt s poisťovňou',
      scenario: 'custom' as const,
      summary: ACTION_COPY['insurance-check'].text,
      summarySourceId: ACTION_COPY['insurance-check'].source,
      steps: [
        'Priprav si stručný opis svojej situácie po škole.',
        'Kontaktuj poisťovňu a over si, aké údaje a dokumenty potrebuje.',
      ],
      checklist: ['Podklad k aktuálnej študijnej alebo pracovnej situácii – ukážka'],
      sourceId: 'demo-source-insurance',
      ...approved,
    },
  ];
  return {
    version: 1,
    catalogVersion: CATALOG_REVISION,
    account: { id: 'guest', name: 'Hosť', role: 'GUEST', institutionIds: [] },
    institutions,
    sources,
    procedures,
    facts: catalog.facts,
    conversations: [],
    reviews: [
      {
        id: 'review-demo',
        accountId: 'demo-other',
        author: 'Demo návštevník',
        subjectType: 'procedure',
        subjectId: 'after-secondary',
        text: 'Pomohlo mi rozdeliť si návštevu pobočky a otázky pre poisťovňu.',
        helpful: true,
        createdAt: DEMO_DATE,
        votes: {},
      },
    ],
    representatives: [
      {
        id: 'representative-demo',
        name: 'Demo REPRESENTATIVE',
        role: 'REPRESENTATIVE',
        institutionIds: ['work'],
      },
    ],
  };
}
