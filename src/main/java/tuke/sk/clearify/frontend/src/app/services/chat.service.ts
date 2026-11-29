import { signal } from '@angular/core';
import { Repository } from './contracts';
import { Conversation, Message } from './mvp.models';
import { uid } from './local.repository';
import { published } from './content-policy';
import { streamChat } from './chat.client';
import { PresentationState, presentationReply, clarifySecondary, SECONDARY_QUESTION } from './presentation-scenarios';
export class ChatService {
  readonly open = signal(false);
  readonly busy = signal<Record<string, boolean>>({});
  readonly errors = signal<Record<string, string>>({});
  readonly metrics = signal<Record<string, { firstTokenMs: number; totalMs: number }>>({});
  private readonly requests = new Map<string, AbortController>();
  constructor(private readonly repo: Repository) {}
  chats() { return this.repo.state().conversations.filter((chat) => chat.accountId === this.repo.state().account.id); }
  conversation(id: string) { return this.chats().find((chat) => chat.id === id); }
  create(text: string, placeId?: string, procedureId?: string) {
    const chat: Conversation = { id: uid(), accountId: this.repo.state().account.id, title: text.slice(0, 70),
      messages: [], updatedAt: new Date().toISOString() };
    this.repo.commit({ ...this.repo.state(), conversations: [chat, ...this.repo.state().conversations] });
    this.send(chat.id, text, placeId, procedureId);
    return chat.id;
  }
  createPresentation(text: string, state: PresentationState) {
    const chat: Conversation = {id:uid(),accountId:this.repo.state().account.id,title:text,
      presentation:state,updatedAt:new Date().toISOString(),messages:[
        {id:uid(),role:'user',text,status:'completed'},
        {id:uid(),role:'assistant',text:state.phase==='clarify'?SECONDARY_QUESTION:'Pripravil som inštitúcie a kroky podľa tvojich odpovedí.',status:'completed'},
      ]};
    this.repo.commit({...this.repo.state(),conversations:[chat,...this.repo.state().conversations]});
    return chat.id;
  }
  private update(id: string, transform: (chat: Conversation) => Conversation) {
    this.repo.commit({ ...this.repo.state(), conversations: this.repo.state().conversations.map((chat) => chat.id === id ? transform(chat) : chat) });
  }
  setDetails(id: string, value: string) { if (this.conversation(id)) this.update(id, (chat) => ({ ...chat, importantDetails: value })); }
  send(id: string, text: string, placeId?: string, procedureId?: string, retry = false) {
    const chat = this.conversation(id);
    if (!chat || !text.trim() || this.busy()[id]) return;
    if (text.trim().length > 4000) { this.errors.update((errors) => ({ ...errors, [id]: 'Správa môže mať najviac 4000 znakov.' })); return; }
    if(chat.presentation) {
      const reply=chat.presentation.kind==='secondary'&&chat.presentation.phase==='clarify'
        ?clarifySecondary(chat.presentation,text):presentationReply(chat.presentation,text,placeId??chat.placeId);
      this.update(id,current=>({...current,presentation:reply.state,placeId:placeId??current.placeId,
        updatedAt:new Date().toISOString(),messages:[...current.messages,
          ...(retry?[]:[{id:uid(),role:'user' as const,text:text.trim(),status:'completed' as const}]),
          {id:uid(),role:'assistant',text:reply.text,status:'completed'}]}));
      return;
    }
    const branchId = placeId ?? chat.placeId;
    const candidate = procedureId ?? (branchId === chat.placeId ? chat.procedureId : undefined);
    const procedure = this.repo.state().procedures.find((item) => item.id === candidate && item.institutionId === branchId && published(item));
    const assistant: Message = { id: uid(), role: 'assistant', text: '', status: 'pending' };
    const next: Conversation = { ...chat, ai: true, placeId: branchId, procedureId: procedure?.id,
      updatedAt: new Date().toISOString(), messages: [...chat.messages,
        ...(retry ? [] : [{ id: uid(), role: 'user' as const, text: text.trim(), status: 'completed' as const }]), assistant] };
    this.update(id, () => next);
    this.busy.update((busy) => ({ ...busy, [id]: true }));
    this.errors.update((errors) => ({ ...errors, [id]: '' }));
    this.open.set(true);
    const controller = new AbortController();
    this.requests.set(id, controller);
    const branch = this.repo.state().institutions.find((item) => item.id === branchId);
    // All original user circumstances are retained verbatim, separately from recent dialogue.
    // If the explicit limit is reached, fail visibly instead of silently losing decisive facts.
    const circumstances = next.messages.filter((message) => message.role === 'user').map((message) => message.text);
    const context = JSON.stringify({ circumstances, importantDetails: next.importantDetails || '',
      branch: branch ? { id: branch.id, name: branch.name, branch: branch.branch } : undefined,
      procedure: procedure ? { id: procedure.id, title: procedure.title, revision: procedure.revision } : undefined });
    const history = next.messages.filter((message) => message.id !== assistant.id && message.text && !message.failed).slice(-6);
    const outgoing = history.map((message) => ({ role: message.role, content: message.text }));
    let timeout: ReturnType<typeof setTimeout> | undefined;
    const updateMessage = (patch: Partial<Message>) => this.update(id, (current) => ({ ...current,
      messages: current.messages.map((message) => message.id === assistant.id ? { ...message, ...patch } : message) }));
    const run = async () => {
      if (context.length > 16000 || outgoing.some((message) => message.content.length > 4000))
        throw new Error('Konverzácia prekročila veľkosť kontextu. Zachovaj podstatné okolnosti v novom chate; pôvodná história zostáva uložená.');
      timeout = setTimeout(() => controller.abort(), 95000);
      await streamChat({ messages: outgoing, context }, (event) => {
        if (event.type === 'delta' && event.text) {
          const current = this.repo.state().conversations.find((item) => item.id === id)?.messages.find((item) => item.id === assistant.id);
          updateMessage({ text: (current?.text ?? '') + event.text });
        }
        if (event.type === 'done') {
          updateMessage({ status: 'completed' });
          this.metrics.update((metrics) => ({ ...metrics, [id]: { firstTokenMs: event.firstTokenMs ?? 0, totalMs: event.totalMs ?? 0 } }));
        }
      }, controller.signal);
    };
    void run().catch((error: unknown) => {
      const message = controller.signal.aborted ? 'Odpoveď bola zastavená.' : error instanceof Error ? error.message : 'AI momentálne neodpovedá.';
      this.errors.update((errors) => ({ ...errors, [id]: message }));
      updateMessage({ failed: true, status: controller.signal.aborted ? 'cancelled' : 'failed', error: message });
    }).finally(() => {
      clearTimeout(timeout); this.requests.delete(id);
      this.busy.update((busy) => ({ ...busy, [id]: false }));
    });
  }
  retry(id: string) {
    const chat = this.conversation(id);
    const lastUser = chat?.messages.filter((message) => message.role === 'user').at(-1);
    if (lastUser) this.send(id, lastUser.text, chat?.placeId, chat?.procedureId, true);
  }
  stop(id: string) { this.requests.get(id)?.abort(); }
  latest(id: string) { return this.conversation(id)?.messages.filter((message) => message.role === 'assistant'
    && !message.failed && message.status === 'completed').at(-1); }
  delete(id: string) { if (this.conversation(id)) { this.stop(id); this.repo.commit({ ...this.repo.state(), conversations: this.repo.state().conversations.filter((chat) => chat.id !== id) }); } }
}
