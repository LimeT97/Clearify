import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import vm from 'node:vm';
import { fileURLToPath } from 'node:url';
import ts from 'typescript';
import '@angular/compiler';
import * as angular from '@angular/core';

// Exercise the actual store and Angular signals with isolated browser storage.
const serviceRoot = path.resolve(
  path.dirname(fileURLToPath(import.meta.url)),
  '../src/app/services',
);
function harness(fetcher = async () => new Response('event: delta\ndata: {"text":"Odpoveď modelu"}\n\nevent: done\ndata: {"firstTokenMs":10,"totalMs":20}\n\n', { headers: { 'Content-Type': 'text/event-stream' } })) {
  const memory = new Map();
  const cache = new Map();
  function load(name) {
    if (cache.has(name)) return cache.get(name);
    const source = fs.readFileSync(path.join(serviceRoot, name + '.ts'), 'utf8');
    const code = ts.transpileModule(source, {
      compilerOptions: {
        target: ts.ScriptTarget.ES2022,
        module: ts.ModuleKind.CommonJS,
        experimentalDecorators: true,
      },
    }).outputText;
    const module = { exports: {} };
    cache.set(name, module.exports);
    const context = {
      exports: module.exports,
      module,
      crypto: globalThis.crypto,
      fetch: fetcher, TextDecoder, AbortController, setTimeout, clearTimeout, Error,
      localStorage: { getItem: (k) => memory.get(k) ?? null, setItem: (k, v) => memory.set(k, v) },
      require: (id) => (id === '@angular/core' ? angular : load(id.replace('./', ''))),
    };
    vm.runInNewContext(code, context, { filename: name + '.ts' });
    return module.exports;
  }
  const { MvpStore } = load('mvp.store');
  return { store: new MvpStore(), restore: () => new MvpStore(), memory };
}
const settled = async (store, id) => {
  while (store.chatBusy()[id]) await new Promise((resolve) => setImmediate(resolve));
};

test('chat uses real transport and does not return seed recommendations', async () => {
  let request;
  const { store: s } = harness(async (url, options) => {
    assert.equal(url, '/api/chat/stream');
    request = JSON.parse(options.body);
    return new Response('event: delta\ndata: {"text":"Pokračuješ v štúdiu?"}\n\nevent: done\ndata: {}\n\n', { headers: { 'Content-Type': 'text/event-stream' } });
  });
  const id = s.createConversation('Získal som bakalársky titul.');
  assert.equal(s.chatBusy()[id], true);
  await settled(s, id);
  assert.equal(request.messages[0].content, 'Získal som bakalársky titul.');
  assert.equal(s.conversation(id).messages.at(-1).text, 'Pokračuješ v štúdiu?');
  assert.equal(s.proceduresFor(s.conversation(id)).length, 0);
  assert.equal(s.chatOpen(), true);
});

test('history and branch context persist across requests', async () => {
  const { store: s, restore } = harness();
  s.login('USER');
  const id = s.createConversation('Skončil som strednú školu.');
  await settled(s, id);
  s.send(id, 'Čo mám priniesť?', 'work');
  await settled(s, id);
  assert.equal(s.conversation(id).placeId, 'work');
  assert.equal(restore().conversation(id).messages.length, 4);
  assert.equal(s.chatMetrics()[id].firstTokenMs, 10);
});

test('provider errors are visible and do not generate a canned answer', async () => {
  const { store: s } = harness(async () => new Response('', { status: 503 }));
  const id = s.createConversation('Pomôž mi');
  await settled(s, id);
  assert.ok(s.chatErrors()[id].includes('nakonfigurované'));
  assert.equal(s.conversation(id).messages.at(-1).text, '');
  assert.equal(s.conversation(id).messages.at(-1).failed, true);
});

test('duplicate sends are ignored while a response is in progress', async () => {
  const { store: s } = harness();
  const id = s.createConversation('Otázka');
  s.send(id, 'Druhá otázka');
  assert.equal(s.conversation(id).messages.length, 2);
  await settled(s, id);
});

test('conversations remain partitioned by account', () => {
  const { store: s } = harness();
  s.login('USER');
  const id = s.createConversation('Stredná škola');
  s.login('REPRESENTATIVE');
  assert.equal(s.conversation(id), undefined);
  s.send(id, 'Do not append');
  s.login('USER');
  assert.equal(s.conversation(id).messages.length, 2);
});
test('guest cannot submit reviews or vote', () => {
  const { store: s } = harness();
  assert.equal(s.addReview('procedure', 'after-secondary', 'Test', true), false);
  s.vote('review-demo', 1);
  assert.equal(Object.keys(s.state().reviews[0].votes).length, 0);
});
test('votes toggle and reverse rather than accumulate', () => {
  const { store: s } = harness();
  s.login('USER');
  s.vote('review-demo', 1);
  s.vote('review-demo', 1);
  assert.equal(s.state().reviews[0].votes[s.account().id], 0);
  s.vote('review-demo', -1);
  assert.equal(s.state().reviews[0].votes[s.account().id], -1);
});
test('institution and procedure reviews stay separate', () => {
  const { store: s } = harness();
  s.login('USER');
  assert.equal(s.addReview('institution', 'work', 'Institution review', true), true);
  assert.equal(s.addReview('procedure', 'after-secondary', 'Procedure review', false), true);
  assert.equal(s.state().reviews[0].subjectType, 'procedure');
  assert.equal(s.state().reviews[1].subjectType, 'institution');
  assert.equal(s.addReview('institution', 'missing', 'Bad target', true), false);
});
test('representative cannot change another institution', () => {
  const { store: s } = harness();
  s.login('REPRESENTATIVE');
  assert.equal(s.canManage('insurance'), false);
  assert.equal(s.addSource('insurance', 'test', 'document', 'text'), undefined);
  const before = s.state().facts.find((f) => f.id === 'hours-insurance').text;
  s.decide('fact', 'hours-insurance', 'approved', 'Unauthorized change');
  assert.equal(s.state().facts.find((f) => f.id === 'hours-insurance').text, before);
});
test('new proposals need review and rejected procedures leave results', () => {
  const { store: s } = harness();
  s.login('REPRESENTATIVE');
  s.addSource('work', 'Demo text', 'document', 'Podklad pre kontrolu');
  assert.equal(s.generateProcedure('work', 'Nový postup'), true);
  assert.equal(s.state().procedures[0].decision, 'pending');
  s.decide('procedure', 'after-secondary', 'rejected', 'Zamietnutý postup');
  s.login('USER');
  const id = s.createConversation('Skončil som strednú školu');
  assert.ok(!s.proceduresFor(s.conversation(id)).some((p) => p.id === 'after-secondary'));
});
test('approval preserves attribution and edited content', () => {
  const { store: s } = harness();
  s.login('REPRESENTATIVE');
  s.generateProfile('work');
  const f = s.state().facts[0];
  s.decide('fact', f.id, 'approved', 'Upravená informácia');
  const approved = s.state().facts.find((x) => x.id === f.id);
  assert.equal(approved.text, 'Upravená informácia');
  assert.equal(approved.reviewer, s.account().name);
  assert.ok(approved.reviewedAt);
});
test('only platform admin can create institutions and representative assignments', () => {
  const { store: s } = harness();
  s.login('USER');
  assert.equal(s.addInstitution('Nová', 'Pobočka'), undefined);
  s.login('ADMIN');
  const id = s.addInstitution('Nová', 'Pobočka');
  assert.ok(id);
  assert.equal(s.addRepresentative('Nový zástupca', id), true);
  assert.ok(s.state().representatives.at(-1).institutionIds.includes(id));
});
test('feedback processing is scoped to managed institutions', () => {
  const { store: s } = harness();
  s.login('USER');
  s.addReview('institution', 'insurance', 'Podnet', false);
  const r = s.state().reviews[0];
  s.login('REPRESENTATIVE');
  s.handleReview(r.id);
  assert.ok(!s.state().reviews.find((x) => x.id === r.id).handled);
  s.login('ADMIN');
  s.handleReview(r.id);
  assert.equal(s.state().reviews.find((x) => x.id === r.id).handled, true);
});
test('damaged browser state falls back to demo seed', () => {
  const { store: s, restore, memory } = harness();
  s.login('USER');
  memory.set('clearify.frontend-demo.v1', 'broken json');
  assert.equal(restore().account().role, 'GUEST');
});

test('public catalog has exactly three places in each requested category', () => {
  const { store: s } = harness();
  for (const category of ['Úrady', 'Nemocnice', 'Služby', 'Školy', 'Firmy']) {
    assert.equal(s.state().institutions.filter((i) => i.category === category).length, 3, category);
  }
  assert.equal(s.state().institutions.filter((i) => i.category === 'Poisťovne').length, 1);
  for (const i of s.state().institutions) {
    assert.equal(i.dataOrigin, 'public');
    assert.ok(i.sourceUrl.startsWith('https://'));
    assert.equal(i.distance, null);
    assert.equal(i.opening, 'unknown');
    const source = s.state().sources.find((x) => x.id === 'source-' + i.id);
    assert.equal(source.kind, 'url');
    assert.equal(source.url, i.sourceUrl);
  }
});

test('public facts do not invent a representative approval; demo procedures retain demo provenance', () => {
  const { store: s } = harness();
  for (const f of s.state().facts) {
    assert.equal(f.reviewer, undefined);
    assert.equal(f.reviewedAt, undefined);
  }
  for (const p of s.state().procedures) {
    assert.equal(s.state().sources.find((x) => x.id === p.sourceId).kind, 'demo');
  }
});

test('catalog update preserves custom data, rejected edits, chats and review votes', () => {
  const { store: s, restore, memory } = harness();
  s.login('USER');
  const chat = s.createConversation('Skončil som strednú školu');
  s.vote('review-demo', 1);
  s.login('ADMIN');
  const custom = s.addInstitution('Moja vlastná inštitúcia', 'Moja pobočka');
  s.decide('fact', 'hours-work', 'rejected', 'Zamietnutá upravená hodnota');
  s.login('USER');
  const old = JSON.parse(memory.get('clearify.frontend-demo.v1'));
  delete old.catalogVersion;
  old.institutions = old.institutions.filter((i) =>
    ['work', 'insurance', 'university', custom].includes(i.id),
  );
  old.institutions.find((i) => i.id === 'work').name = 'Centrum pracovných možností';
  old.institutions.find((i) => i.id === 'university').name = 'Akadémia budúcnosti';
  memory.set('clearify.frontend-demo.v1', JSON.stringify(old));
  const upgraded = restore();
  assert.equal(
    upgraded.state().institutions.find((i) => i.id === 'work').name,
    'Úrad práce, sociálnych vecí a rodiny Košice',
  );
  assert.ok(upgraded.state().institutions.some((i) => i.id === custom));
  assert.ok(upgraded.conversation(chat));
  assert.equal(upgraded.state().facts.find((f) => f.id === 'hours-work').decision, 'rejected');
  assert.equal(upgraded.state().reviews.find((r) => r.id === 'review-demo').votes['user-demo'], 1);
  assert.equal(upgraded.state().institutions.filter((i) => i.category === 'Školy').length, 3);
  assert.equal(upgraded.state().catalogVersion, 2);
});


test('stop cancels the request and marks the reply incomplete', async () => {
  const { store: s } = harness((_url, { signal }) => new Promise((_resolve, reject) => {
    signal.addEventListener('abort', () => reject(new Error('aborted')), { once: true });
  }));
  const id = s.createConversation('Otázka');
  s.stopChat(id);
  await settled(s, id);
  assert.equal(s.chatBusy()[id], false);
  assert.equal(s.chatErrors()[id], 'Odpoveď bola zastavená.');
  assert.equal(s.conversation(id).messages.at(-1).failed, true);
});
