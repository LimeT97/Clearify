import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import vm from 'node:vm';
import { fileURLToPath } from 'node:url';
import ts from 'typescript';
import '@angular/compiler';
import * as angular from '@angular/core';

// Reuse the unchanged approved fixture; existing tests are not rewritten.
const folder=path.dirname(fileURLToPath(import.meta.url));
const fixture=fs.readFileSync(path.join(folder,'demo-store.test.mjs'),'utf8');
const definition=fixture.slice(fixture.indexOf('function harness('),fixture.indexOf('const settled'));
const harness=new Function('fs','path','vm','ts','angular','serviceRoot',definition+';return harness;')(
 fs,path,vm,ts,angular,path.resolve(folder,'../src/app/services'));
const settled=async(store,id)=>{while(store.chatBusy()[id])await new Promise((resolve)=>setImmediate(resolve));};
const stream=(text='Odpoveď')=>new Response('event: delta\ndata: '+JSON.stringify({text})+'\n\nevent: done\ndata: {}\n\n',{headers:{'Content-Type':'text/event-stream'}});

test('rejecting a published address removes it from every branch projection',()=>{
 const {store:s}=harness();s.login('REPRESENTATIVE');
 assert.equal(s.branch('work').address,'Popradská 74, Košice');
 s.decide('fact','address-work','rejected','Nesprávna adresa');
 assert.equal(s.branch('work').address,'Adresa nie je publikovaná.');
 assert.equal(s.branches().find((item)=>item.id==='work').address,'Adresa nie je publikovaná.');
});
test('editing an approved procedure invalidates approval and does not retain source claims',()=>{
 const {store:s}=harness();s.login('REPRESENTATIVE');
 const before=s.state().procedures.find((item)=>item.id==='after-secondary');
 s.editProcedureMeta(before.id,'Nový obsah','Nová položka');
 const after=s.state().procedures.find((item)=>item.id===before.id);
 assert.equal(after.decision,'pending');assert.equal(after.publication,'draft');
 assert.equal(after.revision,before.revision+1);assert.equal(after.reviewerId,undefined);
 assert.equal(after.summarySourceId,undefined);assert.equal(after.sourceIds.length,0);
 assert.ok(!s.content.procedures('work').some((item)=>item.id===before.id));
});
test('one review write stores content, evidence and reviewer against the exact revision',()=>{
 const {store:s,memory}=harness();s.login('REPRESENTATIVE');let writes=0;
 const set=memory.set.bind(memory);memory.set=(...args)=>{writes++;return set(...args);};
 assert.equal(s.reviewContent('procedure','after-secondary','approved',{text:'Prvý krok',summary:'Konkrétne riešenie',checklist:'Doklad',sourceIds:['source-work']}),true);
 assert.equal(writes,1);
 const current=s.state().procedures.find((item)=>item.id==='after-secondary');
 const entry=s.state().reviewHistory.at(-1);
 assert.equal(current.reviewedRevision,current.revision);assert.equal(current.reviewerId,s.account().id);
 assert.equal(entry.revision,current.revision);assert.equal(entry.snapshot.summary,'Konkrétne riešenie');
 assert.deepEqual(Array.from(current.checklistItems[0].sourceIds),['source-work']);
});
test('published procedure is present before rejection and absent afterwards',()=>{
 const {store:s}=harness();s.login('REPRESENTATIVE');
 assert.ok(s.content.procedures('work').some((item)=>item.id==='after-secondary'));
 s.decide('procedure','after-secondary','rejected','Nesprávny postup');
 assert.ok(!s.content.procedures('work').some((item)=>item.id==='after-secondary'));
});
test('votes accept only positive or negative one and toggle without accumulating',()=>{
 const {store:s}=harness();s.login('USER');s.vote('review-demo',100);
 assert.equal(s.state().reviews[0].votes[s.account().id],undefined);
 s.vote('review-demo',1);s.vote('review-demo',1);assert.equal(s.state().reviews[0].votes[s.account().id],0);
 s.vote('review-demo',-1);assert.equal(s.state().reviews[0].votes[s.account().id],-1);
});
test('source drafts include usable documents and ignore a newer empty URL',()=>{
 const {store:s}=harness();s.login('REPRESENTATIVE');
 const first=s.addSource('work','Prvý dokument','document','Prvý podklad');
 const second=s.addSource('work','Druhý dokument','document','Druhý podklad');
 const empty=s.addSource('work','Prázdna URL','url','','https://example.invalid');
 assert.equal(s.generateProfile('work'),true);
 assert.ok(s.state().facts.some((item)=>item.sourceId===first.id&&item.text==='Prvý podklad'));
 assert.ok(s.state().facts.some((item)=>item.sourceId===second.id&&item.text==='Druhý podklad'));
 assert.ok(!s.state().facts.some((item)=>item.sourceId===empty.id));
});
test('refresh retains partial output and records interruption instead of pending forever',async()=>{
 let output;
 const {store:s,restore}=harness(async()=>new Response(new ReadableStream({start(controller){output=controller;}}),{headers:{'Content-Type':'text/event-stream'}}));
 const id=s.createConversation('Otázka');
 output.enqueue(new TextEncoder().encode('event: delta\ndata: {"text":"Rozpracovaná odpoveď"}\n\n'));
 await new Promise((resolve)=>setImmediate(resolve));
 const restored=restore().conversation(id).messages.at(-1);
 assert.equal(restored.text,'Rozpracovaná odpoveď');assert.equal(restored.status,'interrupted');assert.equal(restored.failed,true);
 output.enqueue(new TextEncoder().encode('event: done\ndata: {}\n\n'));output.close();await settled(s,id);
});
test('a failed follow-up keeps the previous complete recommendation separate',async()=>{
 let count=0;
 const {store:s}=harness(async()=>++count===1?stream('Dokončené odporúčanie'):new Response('event: delta\ndata: {"text":"Neúplné"}\n\nevent: error\ndata: {"message":"Výpadok"}\n\n',{headers:{'Content-Type':'text/event-stream'}}));
 const id=s.createConversation('Otázka');await settled(s,id);s.send(id,'Doplnenie');await settled(s,id);
 assert.equal(s.chat.latest(id).text,'Dokončené odporúčanie');assert.equal(s.conversation(id).messages.at(-1).text,'Neúplné');
 assert.equal(s.conversation(id).messages.at(-1).failed,true);
});
test('all user circumstances survive dialogue-window compression without prefix truncation',async()=>{
 const requests=[];const {store:s}=harness(async(_url,options)=>{requests.push(JSON.parse(options.body));return stream();});
 const original='a'.repeat(2500)+' ROZHODUJÚCA OKOLNOSŤ NA KONCI';
 const id=s.createConversation(original);await settled(s,id);
 for(let n=0;n<8;n++){s.send(id,'Doplnenie '+n);await settled(s,id);}
 const context=JSON.parse(requests.at(-1).context);
 assert.equal(context.circumstances[0],original);assert.equal(context.circumstances.length,9);
 assert.ok(context.circumstances[0].endsWith('ROZHODUJÚCA OKOLNOSŤ NA KONCI'));
});
test('procedure context is validated against the branch',async()=>{
 const requests=[];const {store:s}=harness(async(_url,options)=>{requests.push(JSON.parse(options.body));return stream();});
 const id=s.createConversation('Otázka','work','after-secondary');await settled(s,id);
 assert.equal(JSON.parse(requests.at(-1).context).procedure.id,'after-secondary');
 s.send(id,'Iná pobočka','insurance','after-secondary');await settled(s,id);
 assert.equal(JSON.parse(requests.at(-1).context).procedure,undefined);
});
test('branch and institution assignments have distinct scopes',()=>{
 const {store:s}=harness();s.login('ADMIN');
 const first=s.addInstitution('Spoločná organizácia','Prvá pobočka');const second=s.addInstitution('Spoločná organizácia','Druhá pobočka');
 const a=s.state().branches.find((item)=>item.id===first),b=s.state().branches.find((item)=>item.id===second);
 assert.equal(a.institutionId,b.institutionId);
 s.addRepresentative('Miestny zástupca',first);const local=s.state().representatives.at(-1).id;s.login('REPRESENTATIVE',local);
 assert.equal(s.canManage(first),true);assert.equal(s.canManage(second),false);
 s.login('ADMIN');s.addRepresentative('Zástupca organizácie',first,true);s.login('REPRESENTATIVE',s.state().representatives.at(-1).id);
 assert.equal(s.canManage(first),true);assert.equal(s.canManage(second),true);
});
test('reports identify the exact content and revision',()=>{
 const {store:s}=harness();s.login('USER');
 assert.equal(s.feedback.report('procedure','after-secondary','Neaktuálny dokument'),true);
 const report=s.state().reports.at(-1);assert.equal(report.contentType,'procedure');assert.equal(report.contentId,'after-secondary');
 assert.equal(report.revision,s.state().procedures.find((item)=>item.id==='after-secondary').revision);
});
test('opening and contact publication use reviewed facts rather than static branch fields',()=>{
 const {store:s}=harness();s.login('REPRESENTATIVE');
 assert.equal(s.reviewContent('fact','contact-work','approved',{text:'Aktuálny kontakt',sourceIds:['source-work']}),true);
 assert.equal(s.branch('work').contact,'Aktuálny kontakt');
});


test('reviewed opening facts are published in the contact card and rejection removes them',()=>{
 const {store:s}=harness();s.login('REPRESENTATIVE');
 assert.equal(s.reviewContent('fact','hours-work','approved',{text:'Pondelok 08:00 – 12:00',field:'opening',sourceIds:['source-work']}),true);
 assert.equal(s.branch('work').openingText,'Pondelok 08:00 – 12:00');
 s.decide('fact','hours-work','rejected','Údaj už neplatí');assert.equal(s.branch('work').openingText,undefined);
});
test('a placeholder-only attachment cannot generate profile drafts',()=>{
 const {store:s}=harness();s.login('ADMIN');const branch=s.addInstitution('Nová inštitúcia','Pobočka');
 s.addSource(branch,'PDF názov','document','');assert.equal(s.generateProfile(branch),false);
});
test('catalog migration never relabels a real reviewed source as a demo',()=>{
 const {store:s,restore,memory}=harness();s.login('REPRESENTATIVE');
 s.reviewContent('fact','address-work','approved',{text:'Opravená adresa',sourceIds:['source-work']});
 const state=JSON.parse(memory.get('clearify.frontend-demo.v1'));delete state.catalogVersion;
 memory.set('clearify.frontend-demo.v1',JSON.stringify(state));
 const result=restore().state().facts.find((item)=>item.id==='address-work');
 assert.equal(result.sourceId,'source-work');assert.equal(result.sourceIds[0],'source-work');assert.equal(result.text,'Opravená adresa');
});


test('old seed-looking timestamps never authorize deleting edited facts during migration',()=>{
 const {store:s,restore,memory}=harness();
 const state=JSON.parse(JSON.stringify(s.state()));delete state.catalogVersion;
 const fact=state.facts.find((item)=>item.id==='hours-work');
 fact.text='Používateľom opravený obsah';fact.reviewer='Demo REPRESENTATIVE';fact.reviewedAt='2026-11-28T10:00:00.000Z';
 memory.set('clearify.frontend-demo.v1',JSON.stringify(state));
 assert.equal(restore().state().facts.find((item)=>item.id==='hours-work').text,'Používateľom opravený obsah');
});


test('approval does not overwrite public origin with reviewer identity',()=>{
 const {store:s}=harness();s.login('REPRESENTATIVE');
 s.reviewContent('fact','address-work','approved',{text:'Adresa zo zdroja',sourceIds:['source-work']});
 const item=s.state().facts.find((fact)=>fact.id==='address-work');
 assert.equal(item.origin,'public');assert.equal(item.reviewerId,s.account().id);
});
test('even an admin cannot attach sources to a nonexistent branch',()=>{
 const {store:s}=harness();s.login('ADMIN');
 assert.equal(s.addSource('missing','Podklad','document','Text'),undefined);
});
