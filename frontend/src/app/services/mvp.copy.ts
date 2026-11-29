import { DemoState, Source } from './mvp.models';
export const ACTION_COPY = {
  'after-secondary': {
    old: 'Zisti, aký postup zodpovedá tvojim ďalším plánom.',
    text: 'Ak ďalej neštuduješ a nemáš prácu, požiadaj o evidenciu uchádzačov o zamestnanie. Evidencia je dobrovoľná.',
    source: 'action-source-work',
  },
  'bachelor-stop': {
    old: 'Zohľadni zamestnanie, možnosti evidencie a svoju poisťovňu.',
    text: 'Ak po bakalárovi ďalej neštuduješ a nemáš prácu, požiadaj o evidenciu uchádzačov o zamestnanie. Evidencia je dobrovoľná.',
    source: 'action-source-work',
  },
  'bachelor-continue': {
    old: 'Zameraj sa na nadväzujúce štúdium a potvrdenie svojho statusu.',
    text: 'Podaj elektronickú prihlášku na II. stupeň štúdia. Ak už si prijatý, dokonči zápis podľa pokynov fakulty.',
    source: 'action-source-university',
  },
  'insurance-check': {
    old: 'Individuálny postup závisí od tvojho ďalšieho štúdia alebo práce.',
    text: 'Ak za teba poistné neplatí štát ani zamestnávateľ a nepodnikáš, prihlás sa v poisťovni ako samoplatiteľ.',
    source: 'action-source-insurance',
  },
};
export const ACTION_SOURCES: Source[] = [
  {
    id: 'action-source-work',
    institutionId: 'work',
    name: 'ÚPSVaR · Som absolvent školy, čo ďalej?',
    kind: 'url',
    url: 'https://www.upsvr.gov.sk/obcan/som-absolvent-skoly-co-dalej.html?page_id=13136',
    text: 'Evidencia absolventa na úrade práce je dobrovoľná. Žiadosť o zaradenie sa podáva na úrade podľa trvalého alebo obvyklého pobytu.',
    addedAt: '2026-11-29T00:00:00.000Z',
  },
  {
    id: 'action-source-university',
    institutionId: 'university',
    name: 'TUKE · Prijímacie konanie',
    kind: 'url',
    url: 'https://tuke.sk/sk/prijimacie-konanie',
    text: 'TUKE prijíma elektronické prihlášky. Podmienky prijatia a následného zápisu určuje príslušná fakulta.',
    addedAt: '2026-11-29T00:00:00.000Z',
  },
  {
    id: 'action-source-insurance',
    institutionId: 'insurance',
    name: 'VšZP · Povinnosti po skončení školy',
    kind: 'url',
    url: 'https://www.vszp.sk/o-nas/informacie-media/tlacove-spravy/poznate-svoje-povinnosti-voci-zdravotnej-poistovni-po-skonceni-skoly-vseobecna-zdravotna-poistovna-pripomina-absolventom-c.html',
    text: 'Po skončení školy treba rozlíšiť pokračovanie v štúdiu, zamestnanie, podnikanie a evidenciu na úrade práce. Ak človek nemá iného platiteľa poistného a nie je SZČO, prihlási sa ako samoplatiteľ.',
    addedAt: '2026-11-29T00:00:00.000Z',
  },
];
export function refreshActionCopy(state: DemoState): DemoState {
  return {
    ...state,
    sources: [
      ...state.sources,
      ...ACTION_SOURCES.filter((source) => !state.sources.some((s) => s.id === source.id)),
    ],
    procedures: state.procedures.map((p) => {
      const copy = ACTION_COPY[p.id as keyof typeof ACTION_COPY];
      return copy && p.summary === copy.old
        ? { ...p, summary: copy.text, summarySourceId: copy.source }
        : p;
    }),
  };
}
