import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import vm from 'node:vm';
import { fileURLToPath } from 'node:url';
import ts from 'typescript';
import '@angular/compiler';
import * as angular from '@angular/core';
const root=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'../src/app/services');
function harness(){
 const memory=new Map();const cache=new Map();let network=0;
 function load(name){
  if(cache.has(name))return cache.get(name);
  const code=ts.transpileModule(fs.readFileSync(path.join(root,name+'.ts'),'utf8'),{compilerOptions:{target:ts.ScriptTarget.ES2022,module:ts.ModuleKind.CommonJS,experimentalDecorators:true}}).outputText;
  const module={exports:{}};cache.set(name,module.exports);
  vm.runInNewContext(code,{exports:module.exports,module,crypto:globalThis.crypto,fetch:()=>{network++;throw new Error('Presentation must be local');},
   TextDecoder,AbortController,setTimeout,clearTimeout,Error,
   localStorage:{getItem:k=>memory.get(k)??null,setItem:(k,v)=>memory.set(k,v)},
   require:id=>id==='@angular/core'?angular:load(id.replace('./',''))},{filename:name+'.ts'});
  return module.exports;
 }
 const {ClearifyStore}=load('clearify.store');
 return {store:new ClearifyStore(),restore:()=>new ClearifyStore(),scenarios:load('presentation-scenarios'),network:()=>network};
}
test('secondary presentation asks before showing exactly two office cards and persists the answer',()=>{
 const h=harness(),s=h.store;
 const id=s.chat.createPresentation('Skončil som strednú školu.',{kind:'secondary',phase:'clarify'});
 assert.match(s.conversation(id).messages.at(-1).text,/Pokračuješ.*Hľadáš/);
 assert.equal(h.scenarios.presentationEntries(s.conversation(id).presentation).length,0);
 s.send(id,'Nepokračujem, hľadám si prácu.');
 const restored=h.restore().conversation(id);
 assert.equal(restored.presentation.phase,'ready');
 const entries=h.scenarios.presentationEntries(restored.presentation);
 assert.equal(entries.length,2);assert.ok(entries.every(e=>e.category==='Úrady'));
 assert.equal(new Set(entries.map(e=>e.id)).size,2);
 assert.match(entries[0].summary,/žiadosť|Požiadaj/);
 assert.equal(h.network(),0);
});
test('incomplete or contradictory answers do not invent completed office results',()=>{
 const h=harness();
 for(const text of ['Neviem.','Pokračujem na vysokú.','Nepokračujem, nehľadám si prácu.','Nepokračujem, už mám prácu.']){
  const next=h.scenarios.presentationReply({kind:'secondary',phase:'clarify'},text);
  assert.equal(next.state.phase,'clarify');assert.equal(h.scenarios.presentationEntries(next.state).length,0);
 }
 assert.equal(h.scenarios.isSecondaryPrompt('Skoncil som strednu skolu.'),true);
 assert.equal(h.scenarios.isSecondaryPrompt('Testujem situáciu po škole.'),false);
});
test('bachelor cards distinguish continuing studies, self-payment and another payer',()=>{
 const {scenarios:x}=harness();
 const base={kind:'bachelor',phase:'ready',school:'TUKE'};
 const yes=x.presentationEntries({...base,continuing:true});
 assert.deepEqual(Array.from(yes,e=>e.id),['university','insurance']);
 assert.match(yes[0].summary,/elektronickú prihlášku/);
 assert.match(yes[1].summary,/automaticky nestávaš/);
 const no=x.presentationEntries({...base,continuing:false,noOtherPayer:true});
 assert.match(no[1].summary,/samoplatiteľ/);
 assert.match(no[0].summary,/prihlášku nepodávaj/);
 const employed=x.presentationEntries({...base,continuing:false,noOtherPayer:false});
 assert.match(employed[1].summary,/nemusíš byť samoplatiteľ/);
});
test('profile autofill data and edited forms remain scoped to account and conversation',()=>{
 const h=harness(),s=h.store;s.login('USER');
 const profile={...s.presentationProfile(),firstName:'Alex'};s.savePresentationProfile(profile);
 const a=s.chat.createPresentation('Po strednej',{kind:'secondary',phase:'ready'});
 const b=s.chat.createPresentation('Po bakalárovi',{kind:'bachelor',phase:'ready',continuing:true});
 s.savePresentationForm(a,'work',{...profile,lastName:'Upravené'});
 assert.equal(h.restore().conversation(a).presentationForms.work.lastName,'Upravené');
 assert.equal(s.conversation(b).presentationForms,undefined);
 assert.equal(h.restore().presentationProfile().firstName,'Alex');
 s.login('GUEST');assert.notEqual(s.presentationProfile().firstName,'Alex');
 s.savePresentationForm(a,'work',profile);assert.equal(s.conversation(a),undefined);
 s.login('USER');assert.equal(s.conversation(a).presentationForms.work.lastName,'Upravené');
});
test('presentation follow-up uses selected institution without changing current recommendation',()=>{
 const h=harness(),s=h.store;
 const id=s.chat.createPresentation('Po strednej',{kind:'secondary',phase:'ready'});
 s.send(id,'Čo si mám priniesť?','work');
 assert.match(s.conversation(id).messages.at(-1).text,/Doklad totožnosti/);
 assert.equal(s.conversation(id).presentation.phase,'ready');
 s.send(id,'Aká je adresa?','work-moldava');
 assert.match(s.conversation(id).messages.at(-1).text,/ČSA 13/);
 assert.equal(h.network(),0);
});
