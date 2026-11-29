import { INSTITUTION_CONTACTS } from './institution-contacts';
// Explicit, local presentation flows. They do not create institutional approvals.
export interface PresentationState {
  kind: 'secondary' | 'bachelor'; phase: 'clarify' | 'ready';
  continuing?: boolean; lookingForWork?: boolean; school?: string; faculty?: string; noOtherPayer?: boolean; nextDirectory?: 'schools'|'all';
}
export interface PreparationData {
  firstName: string; lastName: string; address: string; email: string;
  phone: string; birthDate: string; school: string; programme: string; note: string;
  faculty?: string; postalCode?: string;
}
export const PROFILE_FIELDS: {key: keyof PreparationData; label: string; type?: string}[] = [
  {key:'firstName',label:'Meno'}, {key:'lastName',label:'Priezvisko'},
  {key:'address',label:'Adresa pobytu'}, {key:'email',label:'E-mail',type:'email'},
  {key:'phone',label:'Telefón',type:'tel'}, {key:'birthDate',label:'Dátum narodenia',type:'date'},
  {key:'school',label:'Škola'},
];
export const EMPTY_PREPARATION: PreparationData = {
  firstName:'',lastName:'',address:'',email:'',phone:'',birthDate:'',school:'',programme:'',note:'',
};
// Fictional profile values only; never request an ID number or upload an ID card.
export const PRESENTATION_PROFILE: PreparationData = {
  ...EMPTY_PREPARATION, firstName:'Samuel',lastName:'Novák',address:'Letná 12, Košice',
  email:'samuel.novak@example.test',phone:'',birthDate:'2005-05-14',school:'Gymnázium Poštová 9, Košice',
};
export const SECONDARY_QUESTION = 'Pokračuješ ďalej na vysokú školu? Hľadáš si prácu?';
export const BACHELOR_QUESTION = 'Skončil som bakalárske štúdium. Čo všetko musím na leto vybaviť?';
export const normalized = (text: string) => text.normalize('NFD').replace(/[\u0300-\u036f]/g,'').toLowerCase();
export function isSecondaryPrompt(text: string) {
  return /\b(skoncil|skoncila|ukoncil|ukoncila)\b/.test(normalized(text)) && /stredn/.test(normalized(text));
}
export interface PresentationEntry {
  id: string; category: string; name: string; branch: string; summary: string;
  address: string; contact: string; hours: string; locationUrl: string;
  contactPhone?: string; contactEmail?: string; contactSourceUrl?: string;
  title: string; steps: string[]; checklist: string[];
  sources: {name: string; url: string}[];
  formTitle: string; officialFormUrl: string;
}
export const PRESENTATION_CHECKED_AT = '29. 11. 2026';
const officeHours = 'Po, Ut: 8:00–12:00, 13:00–15:00\nSt: 8:00–12:00, 13:00–17:00\nŠt: nestránkový deň\nPi: 8:00–12:00';
const workSources = [
  {name:'ÚPSVaR · Evidencia uchádzačov',url:'https://www.upsvr.gov.sk/obcan/evidovanie-uoz/evidencia-uoz.html?page_id=701266'},
  {name:'ÚPSVaR · Žiadosti a tlačivá',url:'https://www.upsvr.gov.sk/vzory-ziadosti-v-slovenskom-jazyku-a-inych-jazykoch.html?page_id=282'},
];
const officeBase = {
  category:'Úrady', hours:officeHours,
  summary:'Požiadaj o zaradenie do evidencie uchádzačov o zamestnanie. Priprav si žiadosť, doklad totožnosti a doklad o ukončení školy.',
  title:'Zaradenie do evidencie uchádzačov o zamestnanie',
  steps:[
    'Vyber pracovisko podľa trvalého alebo obvyklého pobytu. Evidencia je dobrovoľná.',
    'Priprav žiadosť o zaradenie do evidencie uchádzačov o zamestnanie a podklady o skončení školy.',
    'Podaj žiadosť príslušnému úradu. Pri osobnej návšteve si skontroluj stránkové hodiny.',
  ],
  checklist:['Doklad totožnosti','Doklad o najvyššom dosiahnutom vzdelaní','Doklad o skončení štúdia','Pripravená žiadosť o zaradenie do evidencie'],
  sources:workSources,formTitle:'Žiadosť o zaradenie do evidencie uchádzačov o zamestnanie',officialFormUrl:workSources[1].url,
};
const offices: PresentationEntry[] = [
  {...officeBase,id:'work',name:'ÚPSVaR Košice',branch:'Pracovisko Popradská · Košice I–IV',address:'Popradská 74, Košice',
    ...INSTITUTION_CONTACTS['work'],
    locationUrl:'https://www.upsvr.gov.sk/ke/urad-psvr/pracoviska-uradu/detasovane-pracovisko-popradska-74-kosice.html?page_id=533005'},
  {...officeBase,id:'work-moldava',name:'ÚPSVaR Košice · Moldava nad Bodvou',branch:'Detašované pracovisko · Košice-okolie',address:'ČSA 13, Moldava nad Bodvou',
    ...INSTITUTION_CONTACTS['work-moldava'],
    summary:'Ak patríš pod pracovisko Moldava nad Bodvou, podaj tu žiadosť o evidenciu. Priniesť si treba doklad totožnosti a podklady o skončení školy.',
    locationUrl:'https://www.upsvr.gov.sk/ke/urad-psvr/pracoviska-uradu/detasovane-pracovisko-csa-13-moldava-nad-bodvou.html?page_id=533007'},
];
export function presentationEntries(state?: PresentationState): PresentationEntry[] {
  if(!state || state.phase!=='ready') return [];
  if(state.kind==='secondary') return offices;
  const continuing=state.continuing===true;
  const faculty=state.faculty?.trim();
  const fei=!!faculty&&(/elektrotechniky.*informatiky|^fei(?:\s|$)/.test(normalized(faculty)));
  const facultyLabel=faculty||'fakulta uvedená v prihláške';
  const tuke: PresentationEntry = {
    id:'university',category:'Školy',name:'Technická univerzita v Košiciach',branch:'Prijímacie konanie · II. stupeň'+(faculty?' · '+faculty:''),
    summary:continuing?`Podaj elektronickú prihlášku na II. stupeň${faculty?' – '+faculty:''}. Ak už si prijatý, dokonči zápis.`:'Ak sa rozhodneš pokračovať, podaj prihlášku na II. stupeň. Ak nepokračuješ, prihlášku nepodávaj a zabezpeč si doklady o ukončení štúdia.',
    address:'Letná 9, Košice',...INSTITUTION_CONTACTS['university'],
    hours:'Stránkové hodiny sa líšia podľa fakulty. Pred návštevou pozri kontakty svojho študijného oddelenia.',
    locationUrl:'https://tuke.sk/sk/prijimacie-konanie',title:continuing?'Prihláška na nadväzujúce štúdium':'Dokončenie štúdia a možnosť pokračovania',
    steps:continuing?[
      `Vyber program II. stupňa pre ${facultyLabel}. Skontroluj aktuálne podmienky prijatia a termín prihlášky.`,
      'Vyplň elektronickú prihlášku a nahraj prílohy, ktoré vyžaduje fakulta.',
      'Po prijatí dokonči zápis podľa pokynov fakulty.',
    ]:[
      'Prevezmi si doklady o ukončení bakalárskeho štúdia podľa pokynov školy.',
      'Ak nepokračuješ, prihlášku na II. stupeň nepotrebuješ.',
      'Ak plány zmeníš, skontroluj podmienky zvolenej fakulty a vyplň elektronickú prihlášku.',
    ],
    checklist:fei?['Doklad o ukončení bakalárskeho štúdia','Doklad o zaplatení poplatku za prijímacie konanie','Stručný životopis']:['Doklad o ukončení bakalárskeho štúdia','Potvrdenie o poplatku, ak ho fakulta vyžaduje'],
    sources:[{name:'TUKE · Prijímacie konanie',url:'https://tuke.sk/sk/prijimacie-konanie'},...(fei?[{name:'FEI TUKE · Podmienky prijatia na II. stupeň 2027/2028 – úplný zoznam príloh',url:'https://api.prod.tuke.sk/smb/medias/2026/11/02-Podmienky-prijatia-Ing-fei-2027-2028.pdf?workSpaceId=2'}]:[])],
    formTitle:'Podklad k elektronickej prihláške na II. stupeň',officialFormUrl:'https://tuke.sk/sk/prijimacie-konanie',
  };
  const insurance: PresentationEntry = {
    id:'insurance',category:'Poisťovne',name:'Všeobecná zdravotná poisťovňa',branch:'Pobočka Košice · Senný trh',
    summary:continuing?'Pri plynulom pokračovaní na II. stupeň si vo VšZP skontroluj platiteľa poistného aj počas leta. Samoplatiteľom sa automaticky nestávaš.':state.noOtherPayer!==false?'Ak za teba neplatí poistné štát ani zamestnávateľ a nie si SZČO, oznám VšZP, že budeš samoplatiteľ.':'Skontroluj vo VšZP evidovaného platiteľa poistného. Pri zamestnaní alebo inom nároku nemusíš byť samoplatiteľ.',
    address:'Senný trh 3000/1, Košice',contact:'0850 003 003 · call centrum',
    hours:'Po: 8:00–17:00\nUt: 8:00–15:00\nSt: 8:00–17:00\nŠt: 8:00–15:00\nPi: 8:00–12:00',
    locationUrl:'https://www.vszp.sk/kontaktne-miesta/kosicky-kraj/kosice.html',
    title:continuing?'Zdravotné poistenie počas prechodu na II. stupeň':'Oznámenie platiteľa poistného po skončení štúdia',
    steps:continuing?[
      'V ePobočke alebo na infolinke skontroluj evidovaného platiteľa poistného.',
      'Pri plynulom pokračovaní do 26 rokov platí štát aj cez leto; medzi 26 a 30 rokmi je podmienkou denná forma.',
      'Ak sa údaje nezhodujú alebo štúdium prerušíš, kontaktuj poisťovňu.',
    ]:[
      'Urči, kto za teba platí poistné po skončení štúdia: zamestnávateľ, štát, ty ako SZČO alebo samoplatiteľ.',
      'Ak nemáš iného platiteľa a nie si SZČO, oznám VšZP vznik samoplatiteľa.',
      'S poisťovňou si potvrď dátum zmeny a platobné údaje pre svoju situáciu.',
    ],
    checklist:['Doklad totožnosti','Údaj o skončení štúdia','Podklad o ďalšom štúdiu alebo inom platiteľovi poistného, ak je relevantný'],
    sources:[{name:'VšZP · Poradňa pre študenta',url:'https://www.vszp.sk/poistenci/pre-studentov/poradna-studenta-zdravotnom-poisteni.html'}],
    formTitle:'Podklad na oznámenie zmeny platiteľa poistného',officialFormUrl:'https://www.vszp.sk/poistenci/tlaciva/oznamenie-poistenca/platitela-poistneho/',
  };
  return [tuke,insurance];
}
export function presentationReply(state: PresentationState,text: string,placeId?: string): {state: PresentationState; text: string} {
  const input=normalized(text);
  if(state.kind==='secondary' && state.phase==='clarify') {
    if(/nepokrac|nejdem.*vysok|nestudujem/.test(input) && /hladam|prac|zamestnan/.test(input) && !/nehladam|mam pracu|nastupujem/.test(input))
      return {state:{...state,phase:'ready',continuing:false,lookingForWork:true},text:'Pripravil som dve pracoviská úradu práce. Vyber kartu podľa svojho pobytu; nájdeš tam postup, dokumenty aj podklad žiadosti.'};
    return {state,text:SECONDARY_QUESTION+' Ak nepokračuješ a hľadáš si prácu, pripravím ti pracoviská úradu práce.'};
  }
  const entries=presentationEntries(state);
  const entry=entries.find(item=>item.id===placeId);
  if(entry) {
    if(/priniest|zobrat|doklad|pripravit/.test(input)) return {state,text:entry.checklist.join('\n')};
    if(/hodin|otvor/.test(input)) return {state,text:entry.hours};
    if(/adres|kde/.test(input)) return {state,text:entry.address};
    if(/formular|tlaciv|prihlas/.test(input)) return {state,text:entry.summary+' Pod postupom otvor podklad formulára a použi „Doplniť z profilu“.'};
  }
  return {state,text:'Vyber kartu inštitúcie. V detaile nájdeš postup, kontakt, dokumenty aj formulár. Môžeš sa spýtať na adresu, hodiny alebo čo priniesť.'};
}

/** Live clarification accumulates circumstances and asks only for the missing answer. */
export function clarifySecondary(state:PresentationState,text:string):{state:PresentationState;text:string}{
 const input=normalized(text).trim().replace(/[.!?]+$/,'');
 let continuing=state.continuing,looking=state.lookingForWork;
 const employed=/uz (?:mam pracu|pracujem)|mam pracu|som zamestnan|nastupujem do prace/.test(input);
 if(/nepokrac|nestudujem|nejdem.*vysok/.test(input))continuing=false;
 else if(/pokracujem|idem.*vysok|budem studovat/.test(input))continuing=true;
 if(/nehladam/.test(input))looking=false;
 else if(/hladam.*(?:prac|zamestnan)/.test(input))looking=true;
 if(employed)looking=false;
 if(/^(nie|ne|nebudem)$/.test(input)){if(continuing===undefined)continuing=false;else looking=false;}
 if(/^(ano|hej|jasne)$/.test(input)){if(continuing===undefined)continuing=true;else looking=true;}
 const next:PresentationState={...state,continuing,lookingForWork:looking};
 if(continuing===true)return {state:{...next,nextDirectory:'schools'},text:'Pokračuješ v štúdiu. Vyber si školu a pozri jej informácie o prijatí a zápise.'};
 if(employed||looking===false)return {state:{...next,nextDirectory:'all'},text:'Evidenciu na úrade práce ti automaticky neodporúčam. Môžeš si prezrieť inštitúcie podľa toho, čo potrebuješ vybaviť.'};
 if(continuing===false&&looking===true)return {state:{...next,phase:'ready'},text:'Pripravil som dve pracoviská úradu práce. Vyber kartu podľa svojho pobytu.'};
 if(continuing===false)return {state:next,text:'Hľadáš si prácu, alebo už pracuješ?'};
 if(looking===true)return {state:next,text:'Pokračuješ ďalej na vysokú školu?'};
 return {state:next,text:'Vyber odpoveď nižšie alebo napíš, či pokračuješ v štúdiu a či hľadáš prácu.'};
}
