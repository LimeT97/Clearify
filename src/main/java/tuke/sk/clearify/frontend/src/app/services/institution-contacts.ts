import type {DemoState,Fact} from './mvp.models';
const employmentDirectory='https://www.upsvr.gov.sk/ke/kontakty/odbor-sluzieb-zamestnanosti-1.html?page_id=1280109';
export const INSTITUTION_CONTACTS = {
 work:{contact:'Júlia Puzder Toriská · vedúca oddelenia sprostredkovania práce Košice-mesto',contactPhone:'055 244 2200',contactEmail:'Julia.PuzderToriska@upsvr.gov.sk',contactSourceUrl:employmentDirectory},
 'work-moldava':{contact:'Danka Tóthová · vedúca pracoviska Moldava nad Bodvou',contactPhone:'055 244 4330',contactEmail:'Danka.Tothova2@upsvr.gov.sk',contactSourceUrl:employmentDirectory},
 university:{contact:'Študijné oddelenie FEI TUKE · kontakt pre Fakultu elektrotechniky a informatiky',contactPhone:'055 602 2200',contactEmail:'studijne.fei@tuke.sk',contactSourceUrl:'https://fei.tuke.sk/sk/studijne-oddelenie'},
} as const;
export function institutionContactText(id:keyof typeof INSTITUTION_CONTACTS){const value=INSTITUTION_CONTACTS[id];return `${value.contact}\n${value.contactPhone}\n${value.contactEmail}`;}
const legacy:Record<string,Set<string>>={
 work:new Set(['Kontakty podľa agendy na oficiálnom webe','Kontakty podľa agendy na oficiálnom webe pracoviska']),
 university:new Set(['Kontakty podľa pracoviska v telefónnom zozname TUKE','Študijné oddelenie zvolenej fakulty · kontakty na webe TUKE']),
};
/** Replace only identifiable, unreviewed initial placeholders. Never override edited/rejected facts. */
export function restoreInstitutionContacts(state:DemoState){
 for(const id of ['work','university'] as const){
  const place=state.institutions.find(item=>item.id===id);if(!place)continue;
  const existing=state.facts.filter(item=>item.institutionId===id&&(item.field==='contact'||item.id==='contact-'+id));
  const current=existing[0];
  const replace=current&&existing.length===1&&current.id==='contact-'+id&&current.decision==='pending'
    &&(current.revision??1)===1&&(!current.publication||current.publication==='published')
    &&!current.reviewerId&&!current.reviewer&&!current.reviewedAt&&!current.reviewedRevision
    &&current.sourceId==='source-'+id&&(!current.sourceIds||(current.sourceIds.length===1&&current.sourceIds[0]==='source-'+id))
    &&legacy[id].has(current.text.trim())
    &&!(state.reviewHistory??[]).some(review=>review.contentType==='fact'&&review.contentId===current.id);
  if(current&&!replace)continue;
  // An initial unnormalized catalog record must match either the old placeholder or this supplied contact.
  if(!current&&!legacy[id].has(place.contact.trim())&&place.contact!==institutionContactText(id))continue;
  const contact=INSTITUTION_CONTACTS[id];const sourceId='public-contact-'+id+'-2026-11-29';
  if(!state.sources.some(source=>source.id===sourceId))state.sources.push({id:sourceId,institutionId:id,
    name:id==='work'?'ÚPSVaR · kontakty oddelenia sprostredkovania práce':'FEI TUKE · študijné oddelenie',
    kind:'url',url:contact.contactSourceUrl,text:institutionContactText(id),addedAt:'2026-11-29T00:00:00.000Z',status:'ready'});
  const fact:Fact={id:'contact-'+id,institutionId:id,title:'Kontakt',field:'contact',text:institutionContactText(id),
    sourceId,sourceIds:[sourceId],decision:'pending',publication:'published',origin:'public',revision:current?2:1};
  if(current)state.facts[state.facts.indexOf(current)]=fact;else state.facts.push(fact);
 }
}
