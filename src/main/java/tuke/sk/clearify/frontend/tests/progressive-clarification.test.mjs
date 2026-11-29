import test from 'node:test';import assert from 'node:assert/strict';import fs from 'node:fs';import path from 'node:path';import vm from 'node:vm';import {fileURLToPath} from 'node:url';import ts from 'typescript';import '@angular/compiler';import * as angular from '@angular/core';
const folder=path.dirname(fileURLToPath(import.meta.url));const fixture=fs.readFileSync(path.join(folder,'demo-store.test.mjs'),'utf8');const definition=fixture.slice(fixture.indexOf('function harness('),fixture.indexOf('const settled'));
const harness=new Function('fs','path','vm','ts','angular','serviceRoot',definition+';return harness;')(fs,path,vm,ts,angular,path.resolve(folder,'../src/app/services'));
test('short negative answer is retained and only the missing work question is asked after refresh',()=>{
 const {store:s,restore}=harness();const id=s.chat.createPresentation('Skončil som strednú školu.',{kind:'secondary',phase:'clarify'});
 s.send(id,'Nie');const saved=restore();assert.equal(saved.conversation(id).presentation.continuing,false);
 assert.equal(saved.conversation(id).messages.at(-1).text,'Hľadáš si prácu, alebo už pracuješ?');
 saved.send(id,'Hľadám si prácu');assert.equal(saved.conversation(id).presentation.phase,'ready');assert.equal(saved.conversation(id).messages.length,6);
});
test('work answer before study answer is retained without asking for work again',()=>{
 const {store:s}=harness();const id=s.chat.createPresentation('Stredná škola',{kind:'secondary',phase:'clarify'});
 s.send(id,'Hľadám si prácu');assert.equal(s.conversation(id).messages.at(-1).text,'Pokračuješ ďalej na vysokú školu?');
 s.send(id,'Nepokračujem');assert.equal(s.conversation(id).presentation.phase,'ready');
});
test('continuing and employed answers exit clarification to a useful directory instead of repeating questions',()=>{
 for(const [answer,target] of [['Pokračujem na vysokú školu','schools'],['Už pracujem','all']]){
  const {store:s}=harness();const id=s.chat.createPresentation('Stredná škola',{kind:'secondary',phase:'clarify'});s.send(id,answer);
  assert.equal(s.conversation(id).presentation.nextDirectory,target);assert.ok(!s.conversation(id).messages.at(-1).text.includes('?'));
 }
});
