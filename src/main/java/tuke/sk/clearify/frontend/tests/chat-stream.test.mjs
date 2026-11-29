import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import ts from 'typescript';

const source = fs.readFileSync(new URL('../src/app/services/chat.client.ts', import.meta.url), 'utf8');
const js = ts.transpileModule(source, { compilerOptions: { target: ts.ScriptTarget.ES2022, module: ts.ModuleKind.ESNext } }).outputText;
const { streamChat } = await import('data:text/javascript;base64,' + Buffer.from(js).toString('base64'));
const input = { messages: [{ role: 'user', content: 'Ahoj' }] };

async function usingStream(text, action) {
  const original = globalThis.fetch;
  const bytes = new TextEncoder().encode(text);
  globalThis.fetch = async () => new Response(new ReadableStream({
    start(controller) {
      // Deliberately split every UTF-8 character, CRLF and JSON frame across chunks.
      for (const byte of bytes) controller.enqueue(new Uint8Array([byte]));
      controller.close();
    },
  }), { headers: { 'Content-Type': 'text/event-stream' } });
  try { await action(); } finally { globalThis.fetch = original; }
}

test('handles fragmented UTF-8 and CRLF event boundaries', async () => {
  await usingStream('event: delta\r\ndata: {"text":"Žiadosť"}\r\n\r\nevent: done\r\ndata: {"firstTokenMs":12,"totalMs":30}\r\n\r\n', async () => {
    const events = [];
    await streamChat(input, (event) => events.push(event), new AbortController().signal);
    assert.equal(events[0].text, 'Žiadosť');
    assert.equal(events[1].type, 'done');
    assert.equal(events[1].firstTokenMs, 12);
  });
});

test('EOF without a done event rejects incomplete output', async () => {
  await usingStream('event: delta\ndata: {"text":"Časť"}\n\n', async () => {
    await assert.rejects(streamChat(input, () => {}, new AbortController().signal), /prerušilo/);
  });
});

test('provider error becomes a user-visible error', async () => {
  await usingStream('event: error\ndata: {"message":"Model je vyťažený."}\n\n', async () => {
    await assert.rejects(streamChat(input, () => {}, new AbortController().signal), /vyťažený/);
  });
});
