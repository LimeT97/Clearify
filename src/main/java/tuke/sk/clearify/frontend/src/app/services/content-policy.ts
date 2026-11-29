import { DemoState, Fact, Procedure } from './mvp.models';
export const revision = (item: Fact | Procedure) => item.revision ?? 1;
export const published = (item: Fact | Procedure) => item.decision !== 'rejected'
  && (item.publication ? item.publication === 'published' : item.decision === 'approved');
export const verified = (item: Fact | Procedure) => published(item) && item.decision === 'approved'
  && !!item.reviewerId && item.reviewedRevision === revision(item);
export const evidence = (item: Fact | Procedure) => item.sourceIds ?? [item.sourceId];
export function publishedBranch(state: DemoState, id: string) {
  const base = state.institutions.find((item) => item.id === id);
  if (!base) return undefined;
  const field = (name: 'address' | 'contact' | 'opening') => state.facts.find((fact) => fact.institutionId === id
    && fact.field === name && !!fact.text.trim() && published(fact));
  const address = field('address');
  const contact = field('contact');
  const opening = field('opening');
  return { ...base, address: address?.text ?? 'Adresa nie je publikovaná.',
    contact: contact?.text ?? 'Kontakt nie je publikovaný.', openingText: opening?.text,
    addressFact: address, contactFact: contact, openingFact: opening };
}
