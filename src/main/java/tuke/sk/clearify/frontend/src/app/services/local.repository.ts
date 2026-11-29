import { signal } from '@angular/core';
import { DemoState, Fact, Procedure } from './mvp.models';
import { seedState } from './mvp.seed';
import { migrateCatalog } from './mvp.catalog';
import { Repository } from './contracts';
import { restoreInstitutionContacts } from './institution-contacts';
const KEY = 'clearify.frontend-demo.v1';
export const uid = () => crypto.randomUUID();
export function normalizeState(input: DemoState): DemoState {
  const state = JSON.parse(JSON.stringify(input)) as DemoState;
  state.reviewHistory ??= [];
  state.reports ??= [];
  state.organizations ??= [];
  state.branches ??= [];
  restoreInstitutionContacts(state);
  for (const place of state.institutions) {
    let org = state.organizations.find((item) => item.name === place.name);
    if (!org) { org = { id: 'organization-' + place.id, name: place.name, category: place.category }; state.organizations.push(org); }
    if (!state.branches.some((branch) => branch.id === place.id))
      state.branches.push({ id: place.id, institutionId: org.id, name: place.branch });
    // Import legacy contact fields exactly once. Afterwards only facts publish these values.
    for (const name of ['address', 'contact'] as const) {
      if (!state.facts.some((fact) => fact.institutionId === place.id && (fact.field === name || fact.id === name + '-' + place.id))) {
        state.facts.push({ id: name + '-' + place.id, institutionId: place.id, title: name === 'address' ? 'Adresa' : 'Kontakt',
          field: name, text: place[name], sourceId: 'source-' + place.id, sourceIds: ['source-' + place.id],
          decision: 'pending', publication: 'published', revision: 1, origin: place.dataOrigin ?? 'public' });
      }
    }
  }
  for (const place of state.institutions) { place.address = ''; place.contact = ''; }
  for (const source of state.sources) source.status = source.text.trim() && source.kind !== 'demo' ? 'ready' : 'attached';
  for (const item of [...state.facts, ...state.procedures]) {
    item.revision ??= 1;
    item.publication ??= item.decision === 'approved' ? 'published' : item.decision === 'rejected' ? 'withdrawn' : 'draft';
    item.origin ??= state.sources.find((source) => source.id === item.sourceId)?.kind === 'demo' ? 'demo' : 'public';
    item.sourceIds ??= [item.sourceId];
    if ('text' in item) {
      if (item.id.startsWith('address-')) item.field ??= 'address';
      item.field ??= 'general';
    } else item.checklistItems ??= item.checklist.map((text) => ({ text, sourceIds: [...item.sourceIds!] }));
  }
  for (const chat of state.conversations) for (const message of chat.messages) {
    if (message.status === 'pending' || (!message.text && message.role === 'assistant' && !message.failed)) {
      message.status = 'interrupted'; message.failed = true;
      message.error = 'Generovanie prerušilo obnovenie stránky. Otázku môžeš zopakovať.';
    } else message.status ??= message.failed ? 'failed' : 'completed';
  }
  return state;
}
export class LocalRepository implements Repository {
  readonly storageError = signal('');
  readonly state = signal<DemoState>(this.restore());
  private restore(): DemoState {
    try {
      const raw = localStorage.getItem(KEY);
      if (raw) {
        const value = JSON.parse(raw);
        if (value.version === 1 && ['conversations','institutions','procedures','facts','sources','reviews','representatives'].every((name) => Array.isArray(value[name])) && value.account?.id)
          return normalizeState(migrateCatalog(value, seedState()));
      }
    } catch { this.storageError.set('Uložené údaje sa nepodarilo načítať. Používa sa počiatočný obsah.'); }
    return normalizeState(seedState());
  }
  commit(state: DemoState) {
    this.state.set(state);
    try { localStorage.setItem(KEY, JSON.stringify(state)); this.storageError.set(''); }
    catch { this.storageError.set('Správy sa nepodarilo uložiť. Skontroluj voľné miesto v prehliadači.'); }
  }
  canManage(branchId: string) {
    const account = this.state().account;
    if (!this.state().branches?.some((branch) => branch.id === branchId)) return false;
    if (account.role === 'ADMIN') return true;
    if (account.role !== 'REPRESENTATIVE') return false;
    const branch = this.state().branches?.find((item) => item.id === branchId);
    return account.assignments?.some((assignment) => assignment.institutionId === branch?.institutionId
      && (assignment.branchIds === null || assignment.branchIds.includes(branchId)))
      || account.institutionIds.includes(branchId);
  }
}
