export interface ChatInput {
  messages: { role: 'user' | 'assistant'; content: string }[];
  context?: string;
}
export interface ChatEvent {
  type: 'status' | 'delta' | 'done' | 'error';
  text?: string;
  message?: string;
  firstTokenMs?: number;
  totalMs?: number;
}

// POST + fetch supports a JSON body, cancellation and incremental SSE decoding.
export async function streamChat(
  input: ChatInput, onEvent: (event: ChatEvent) => void, signal: AbortSignal,
): Promise<void> {
  const response = await fetch('/api/chat/stream', {
    method: 'POST', headers: { 'Content-Type': 'application/json', Accept: 'text/event-stream' },
    body: JSON.stringify(input), signal,
  });
  if (!response.ok) {
    throw new Error(response.status === 503 ? 'AI ešte nie je nakonfigurované na backende.'
      : response.status === 429 ? 'Model je vyťažený. Skús to o chvíľu.'
      : response.status === 400 ? 'Správa alebo história je príliš dlhá. Začni nový chat.'
      : 'Nepodarilo sa spojiť s AI. Skontroluj backend.');
  }
  if (!response.body || !response.headers.get('content-type')?.includes('text/event-stream'))
    throw new Error('Backend nevrátil stream odpovede.');
  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  let buffer = '';
  let done = false;
  const consume = (frame: string) => {
    let type = '';
    const data: string[] = [];
    for (const line of frame.split('\n')) {
      if (line.startsWith('event:')) type = line.slice(6).trim();
      if (line.startsWith('data:')) data.push(line.slice(5).replace(/^ /, ''));
    }
    if (!data.length || !['status', 'delta', 'done', 'error'].includes(type)) return;
    const value = JSON.parse(data.join('\n'));
    if (type === 'error') throw new Error(value.message || 'Model neodpovedá.');
    onEvent({ ...value, type } as ChatEvent);
    if (type === 'done') done = true;
  };
  try {
    while (!done) {
      const chunk = await reader.read();
      buffer += decoder.decode(chunk.value, { stream: !chunk.done });
      // Preserve CR across chunk boundaries, normalize when a full frame arrives.
      let boundary: RegExpExecArray | null;
      while ((boundary = /\r?\n\r?\n/.exec(buffer))) {
        const frame = buffer.slice(0, boundary.index).replace(/\r\n/g, '\n');
        buffer = buffer.slice(boundary.index + boundary[0].length);
        consume(frame);
        if (done) break;
      }
      if (buffer.length > 65536) throw new Error('Neplatný stream odpovede.');
      if (chunk.done) break;
    }
    if (!done) throw new Error('Spojenie sa prerušilo pred dokončením odpovede.');
  } finally {
    await reader.cancel().catch(() => undefined);
    reader.releaseLock();
  }
}
