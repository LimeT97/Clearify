import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';import path from 'node:path';import vm from 'node:vm';
import {fileURLToPath} from 'node:url';import ts from 'typescript';import '@angular/compiler';import * as angular from '@angular/core';
const folder=path.dirname(fileURLToPath(import.meta.url));
const fixture=fs.readFileSync(path.join(folder,'demo-store.test.mjs'),'utf8');
const definition=fixture.slice(fixture.indexOf('function harness('),fixture.indexOf('const settled'));
const harness=new Function('fs','path','vm','ts','angular','serviceRoot',definition+';return harness;')(fs,path,vm,ts,angular,path.resolve(folder,'../src/app/services'));
test('new catalog and normal details publish actual scoped contacts with the correct public source',()=>{
 const {store:s}=harness();assert.match(s.branch('work').contact,/055 244 2200/);assert.match(s.branch('university').contact,/studijne.fei@tuke.sk/);
 const item=s.state().facts.find(f=>f.id==='contact-university');assert.equal(item.decision,'pending');assert.equal(item.reviewerId,undefined);
 assert.equal(s.state().sources.find(source=>source.id===item.sourceId).url,'https://fei.tuke.sk/sk/studijne-oddelenie');
});
test('restoring an old exact placeholder upgrades only contact content and preserves chats, forms and old source',()=>{
 const {store:s,memory,restore}=harness();const chat=s.chat.createPresentation('Škola',{kind:'secondary',phase:'ready'});
 s.savePresentationForm(chat,'work',{...s.presentationProfile(),firstName:'Alex'});
 const state=JSON.parse(memory.get('clearify.frontend-demo.v1'));const fact=state.facts.find(f=>f.id==='contact-work');
 fact.text='Kontakty podľa agendy na oficiálnom webe pracoviska';fact.revision=1;fact.sourceId='source-work';fact.sourceIds=['source-work'];
 const oldSource=JSON.stringify(state.sources.find(source=>source.id==='source-work'));
 memory.set('clearify.frontend-demo.v1',JSON.stringify(state));const result=restore();
 assert.match(result.branch('work').contact,/Julia.PuzderToriska@upsvr.gov.sk/);
 assert.equal(result.state().facts.find(f=>f.id===fact.id).revision,2);
 assert.equal(result.conversation(chat).presentationForms.work.firstName,'Alex');
 assert.equal(JSON.stringify(result.state().sources.find(source=>source.id==='source-work')),oldSource);
 assert.equal(result.state().catalogVersion,2);
});
test('contact restoration never overrides user edits, withdrawals, reviews or intentional later revisions',()=>{
 for(const patch of [{text:'Môj vlastný kontakt'},{decision:'rejected',publication:'withdrawn'},{decision:'approved',reviewerId:'rep-work',reviewedRevision:1},{revision:2}]){
  const {store:s,memory,restore}=harness();s.login('USER');
  const state=JSON.parse(memory.get('clearify.frontend-demo.v1'));const item=state.facts.find(f=>f.id==='contact-work');
  Object.assign(item,{text:'Kontakty podľa agendy na oficiálnom webe',revision:1},patch);
  const before=JSON.stringify(item);memory.set('clearify.frontend-demo.v1',JSON.stringify(state));
  assert.equal(JSON.stringify(restore().state().facts.find(f=>f.id===item.id)),before);
 }
});
