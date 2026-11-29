import { refreshActionCopy } from './mvp.copy';
import { migrateCatalog } from './mvp.catalog';
import { Injectable, computed, signal } from '@angular/core';
import {
  Account,
  Conversation,
  Decision,
  DemoState,
  Fact,
  Procedure,
  Role,
  Source,
} from './mvp.models';
import { seedState } from './mvp.seed';
import { streamChat } from './chat.client';
const KEY = 'clearify.frontend-demo.v1';
export const uid = () => crypto.randomUUID();
@Injectable({ providedIn: 'root' })
export class MvpStore {
  private initial(): DemoState {
    try {
      const raw = localStorage.getItem(KEY);
      if (raw) {
        const value = JSON.parse(raw);
        if (
          value.version === 1 &&
          Array.isArray(value.conversations) &&
          Array.isArray(value.institutions) &&
          Array.isArray(value.procedures) &&
          Array.isArray(value.facts) &&
          Array.isArray(value.sources) &&
          Array.isArray(value.reviews) &&
          Array.isArray(value.representatives) &&
          value.account?.id
        )
          return refreshActionCopy(migrateCatalog(value, seedState()));
      }
    } catch {}
    return seedState();
  }
  readonly state = signal<DemoState>(this.initial());
  readonly account = computed(() => this.state().account);
  readonly storageError = signal('');
  readonly chatOpen = signal(false);
  private commit(next: DemoState) {
    this.state.set(next);
    try {
      localStorage.setItem(KEY, JSON.stringify(next));
    } catch {
      this.storageError.set('Históriu sa nepodarilo uložiť do tohto prehliadača.');
    }
  }
  login(role: Role, representativeId?: string) {
    const account: Account =
      role === 'REPRESENTATIVE'
        ? this.state().representatives.find((a) => a.id === representativeId) ||
          this.state().representatives[0]
        : {
            id: role === 'GUEST' ? 'guest' : role.toLowerCase() + '-demo',
            name: role === 'GUEST' ? 'Hosť' : 'Demo ' + role,
            role,
            institutionIds: [],
          };
    this.commit({ ...this.state(), account });
  }
  canManage(id: string) {
    const a = this.account();
    return a.role === 'ADMIN' || (a.role === 'REPRESENTATIVE' && a.institutionIds.includes(id));
  }
  visibleInstitutions() {
    return this.state().institutions.filter((i) => this.canManage(i.id));
  }
  chats() {
    return this.state().conversations.filter((c) => c.accountId === this.account().id);
  }
  conversation(id: string) {
    return this.chats().find((c) => c.id === id);
  }
  createConversation(text: string, placeId?: string) {
    const c: Conversation = {
      id: uid(),
      accountId: this.account().id,
      title: text.slice(0, 70),
      messages: [],
      scenario: 'general',
      continuing: null,
      updatedAt: new Date().toISOString(),
    };
    this.commit({ ...this.state(), conversations: [c, ...this.state().conversations] });
    this.send(c.id, text, placeId);
    return c.id;
  }
  readonly chatBusy = signal<Record<string, boolean>>({});
  readonly chatErrors = signal<Record<string, string>>({});
  readonly chatMetrics = signal<Record<string, { firstTokenMs: number; totalMs: number }>>({});
  private readonly requests = new Map<string, AbortController>();

  send(id: string, text: string, placeId?: string) {
    const c = this.conversation(id);
    const clean = text.trim();
    if (!c || !clean || this.chatBusy()[id]) return;
    if (clean.length > 4000) {
      this.chatErrors.update((errors) => ({ ...errors, [id]: 'Správa môže mať najviac 4000 znakov.' }));
      return;
    }
    const assistantId = uid();
    const selectedPlaceId = placeId || c.placeId;
    const next: Conversation = {
      ...c, ai: true, placeId: selectedPlaceId, updatedAt: new Date().toISOString(),
      messages: [...c.messages,
        { id: uid(), role: 'user', text: clean },
        { id: assistantId, role: 'assistant', text: '' }],
    };
    this.commit({ ...this.state(), conversations: this.state().conversations.map((item) => item.id === id ? next : item) });
    this.chatBusy.update((busy) => ({ ...busy, [id]: true }));
    this.chatErrors.update((errors) => ({ ...errors, [id]: '' }));
    this.chatOpen.set(true);
    const controller = new AbortController();
    this.requests.set(id, controller);
    const place = this.state().institutions.find((item) => item.id === selectedPlaceId);
    // Retain the original question plus recent turns, bounded on both client and server.
    const eligible = next.messages.filter((message) => message.id !== assistantId && message.text && !message.failed);
    const history = eligible.length > 8 ? [eligible[0], ...eligible.slice(-7)] : eligible;
    const messages = history.map((message, index) => ({ role: message.role, content: message.text.slice(0, index === history.length - 1 ? 4000 : 2000) }));
    const context = place ? JSON.stringify({ name: place.name, branch: place.branch, category: place.category }).slice(0, 2000) : undefined;
    const timeout = setTimeout(() => controller.abort(), 95000);
    void streamChat({ messages, context }, (event) => {
      if (event.type === 'delta' && event.text) {
        const delta = event.text;
        this.state.update((state) => ({ ...state, conversations: state.conversations.map((chat) => chat.id !== id ? chat : {
          ...chat, messages: chat.messages.map((message) => message.id === assistantId ? { ...message, text: message.text + delta } : message),
        }) }));
      }
      if (event.type === 'done') {
        this.chatMetrics.update((metrics) => ({ ...metrics, [id]: { firstTokenMs: event.firstTokenMs ?? 0, totalMs: event.totalMs ?? 0 } }));
      }
    }, controller.signal).catch((error: unknown) => {
      const message = controller.signal.aborted ? 'Odpoveď bola zastavená.'
        : error instanceof Error ? error.message : 'AI momentálne neodpovedá.';
      this.chatErrors.update((errors) => ({ ...errors, [id]: message }));
      this.state.update((state) => ({ ...state, conversations: state.conversations.map((chat) => chat.id !== id ? chat : {
        ...chat, messages: chat.messages.map((item) => item.id === assistantId ? { ...item, failed: true } : item),
      }) }));
    }).finally(() => {
      clearTimeout(timeout);
      this.requests.delete(id);
      this.chatBusy.update((busy) => ({ ...busy, [id]: false }));
      this.commit(this.state());
    });
  }

  stopChat(id: string) { this.requests.get(id)?.abort(); }

  proceduresFor(c?: Conversation) {
    if (!c || c.ai || c.scenario === 'general' || (c.scenario === 'bachelor' && c.continuing === null))
      return [];
    const scenario =
      c.scenario === 'secondary'
        ? 'secondary'
        : c.continuing
          ? 'bachelor-continue'
          : 'bachelor-stop';
    return this.state().procedures.filter(
      (p) => p.decision === 'approved' && (p.scenario === scenario || p.id === 'insurance-check'),
    );
  }
  addReview(
    subjectType: 'procedure' | 'institution',
    subjectId: string,
    text: string,
    helpful: boolean,
  ) {
    if (this.account().role === 'GUEST' || !text.trim()) return false;
    const exists =
      subjectType === 'procedure'
        ? this.state().procedures.some((p) => p.id === subjectId && p.decision === 'approved')
        : this.state().institutions.some((i) => i.id === subjectId);
    if (!exists) return false;
    this.commit({
      ...this.state(),
      reviews: [
        {
          id: uid(),
          accountId: this.account().id,
          author: this.account().name,
          subjectType,
          subjectId,
          text: text.trim(),
          helpful,
          createdAt: new Date().toISOString(),
          votes: {},
        },
        ...this.state().reviews,
      ],
    });
    return true;
  }
  vote(id: string, value: number) {
    if (this.account().role === 'GUEST') return;
    this.commit({
      ...this.state(),
      reviews: this.state().reviews.map((r) =>
        r.id !== id
          ? r
          : {
              ...r,
              votes: {
                ...r.votes,
                [this.account().id]: r.votes[this.account().id] === value ? 0 : value,
              },
            },
      ),
    });
  }
  report(id: string) {
    if (this.account().role === 'GUEST') return;
    this.commit({
      ...this.state(),
      reviews: this.state().reviews.map((r) => (r.id === id ? { ...r, reported: true } : r)),
    });
  }
  handleReview(id: string) {
    const r = this.state().reviews.find((r) => r.id === id);
    if (!r) return;
    const institutionId =
      r.subjectType === 'institution'
        ? r.subjectId
        : this.state().procedures.find((p) => p.id === r.subjectId)?.institutionId;
    if (!institutionId || !this.canManage(institutionId)) return;
    this.commit({
      ...this.state(),
      reviews: this.state().reviews.map((item) =>
        item.id === id ? { ...item, handled: true } : item,
      ),
    });
  }
  addSource(
    institutionId: string,
    name: string,
    kind: 'url' | 'document',
    text: string,
    url?: string,
  ) {
    if (!this.canManage(institutionId) || !name.trim()) return;
    const source: Source = {
      id: uid(),
      institutionId,
      name: name.trim(),
      kind,
      text,
      url,
      addedAt: new Date().toISOString(),
    };
    this.commit({ ...this.state(), sources: [source, ...this.state().sources] });
    return source;
  }
  generateProfile(id: string) {
    if (!this.canManage(id)) return false;
    const source = this.state().sources.find((s) => s.institutionId === id);
    if (!source) return false;
    const excerpt = source.text.trim().slice(0, 500);
    const facts: Fact[] = [
      {
        id: uid(),
        institutionId: id,
        title: 'Profil · návrh na kontrolu',
        text: excerpt || 'Zdroj je priložený. Doplň obsah informácie pri kontrole.',
        sourceId: source.id,
        decision: 'pending',
      },
      {
        id: uid(),
        institutionId: id,
        title: 'Otváracie hodiny · návrh',
        text: 'Doplň otváracie hodiny podľa priloženého zdroja.',
        sourceId: source.id,
        decision: 'pending',
      },
      {
        id: uid(),
        institutionId: id,
        title: 'FAQ · návrh',
        text: 'Ako kontaktovať pobočku? Doplň odpoveď podľa priložených zdrojov.',
        sourceId: source.id,
        decision: 'pending',
      },
    ];
    this.commit({ ...this.state(), facts: [...facts, ...this.state().facts] });
    this.generateProcedure(id, 'Prvá návšteva pobočky');
    return true;
  }
  generateProcedure(id: string, title: string) {
    if (!this.canManage(id) || !title.trim()) return false;
    const source = this.state().sources.find((s) => s.institutionId === id);
    if (!source) return false;
    const p: Procedure = {
      id: uid(),
      institutionId: id,
      title: title.trim(),
      scenario: 'custom',
      summary: source.text.slice(0, 300) || 'Návrh postupu čaká na doplnenie zo zdroja.',
      steps: [
        'Potvrď si podmienky pre svoju konkrétnu situáciu s pobočkou.',
        'Doplň jednotlivé kroky podľa priloženého zdroja.',
      ],
      checklist: ['Doplň podklady podľa zdroja.'],
      sourceId: source.id,
      decision: 'pending',
    };
    this.commit({ ...this.state(), procedures: [p, ...this.state().procedures] });
    return true;
  }
  decide(kind: 'fact' | 'procedure', id: string, decision: Decision, text: string) {
    const item =
      kind === 'fact'
        ? this.state().facts.find((x) => x.id === id)
        : this.state().procedures.find((x) => x.id === id);
    if (!item || !this.canManage(item.institutionId) || !text.trim()) return;
    const stamp = { decision, reviewedAt: new Date().toISOString(), reviewer: this.account().name };
    if (kind === 'fact')
      this.commit({
        ...this.state(),
        facts: this.state().facts.map((f) =>
          f.id === id ? { ...f, text: text.trim(), ...stamp } : f,
        ),
      });
    else {
      const parts = text
        .split('\n')
        .map((s) => s.trim())
        .filter(Boolean);
      this.commit({
        ...this.state(),
        procedures: this.state().procedures.map((p) =>
          p.id === id ? { ...p, steps: parts, ...stamp } : p,
        ),
      });
    }
  }
  editProcedureMeta(id: string, summary: string, checklist: string) {
    const p = this.state().procedures.find((p) => p.id === id);
    if (!p || !this.canManage(p.institutionId)) return;
    this.commit({
      ...this.state(),
      procedures: this.state().procedures.map((p) =>
        p.id === id
          ? {
              ...p,
              summary,
              checklist: checklist
                .split('\n')
                .map((v) => v.trim())
                .filter(Boolean),
            }
          : p,
      ),
    });
  }
  addInstitution(name: string, branch: string) {
    if (this.account().role !== 'ADMIN' || !name.trim() || !branch.trim()) return;
    const id = uid();
    this.commit({
      ...this.state(),
      institutions: [
        ...this.state().institutions,
        {
          id,
          name: name.trim(),
          branch: branch.trim(),
          category: 'Inštitúcia',
          address: 'PLACEHOLDER',
          contact: 'PLACEHOLDER',
          distance: null,
          opening: 'unknown',
        },
      ],
    });
    return id;
  }
  addRepresentative(name: string, institutionId: string) {
    if (
      this.account().role !== 'ADMIN' ||
      !name.trim() ||
      !this.state().institutions.some((i) => i.id === institutionId)
    )
      return false;
    this.commit({
      ...this.state(),
      representatives: [
        ...this.state().representatives,
        { id: uid(), name: name.trim(), role: 'REPRESENTATIVE', institutionIds: [institutionId] },
      ],
    });
    return true;
  }
}
