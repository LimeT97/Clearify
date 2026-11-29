import { Repository, ReviewPatch } from './contracts';
import { Fact, Procedure, Source, Decision } from './mvp.models';
import { uid } from './local.repository';
import { evidence, published, revision } from './content-policy';

export class ContentService {
  constructor(private readonly repo: Repository) {}
  usableSources(branchId: string) { return this.repo.state().sources.filter((source) => source.institutionId === branchId
    && source.kind !== 'demo' && source.text.trim().length > 0); }
  addSource(institutionId: string, name: string, kind: 'url' | 'document', text: string, url?: string, publishedAt?: string) {
    if (!this.repo.canManage(institutionId) || !name.trim()) return;
    const source: Source = { id: uid(), institutionId, name: name.trim(), kind, text, url,
      publishedAt: publishedAt || undefined, status: text.trim() ? 'ready' : 'attached', addedAt: new Date().toISOString() };
    this.repo.commit({ ...this.repo.state(), sources: [source, ...this.repo.state().sources] });
    return source;
  }
  prepareProfile(branchId: string) {
    if (!this.repo.canManage(branchId)) return false;
    const sources = this.usableSources(branchId);
    if (!sources.length) return false;
    // These are source-based review drafts, never fabricated profile fields or AI claims.
    const facts: Fact[] = sources.map((source) => ({ id: uid(), institutionId: branchId,
      title: source.name, field: 'general', text: source.text, sourceId: source.id, sourceIds: [source.id],
      revision: 1, decision: 'pending', publication: 'draft', origin: 'public' }));
    this.repo.commit({ ...this.repo.state(), facts: [...facts, ...this.repo.state().facts] });
    return true;
  }
  prepareProcedure(branchId: string, title: string) {
    if (!this.repo.canManage(branchId) || !title.trim()) return false;
    const sources = this.usableSources(branchId);
    if (!sources.length) return false;
    const item: Procedure = { id: uid(), institutionId: branchId, title: title.trim(),
      summary: '', steps: [], checklist: [], checklistItems: [], sourceId: sources[0].id,
      sourceIds: sources.map((source) => source.id), decision: 'pending', publication: 'draft', revision: 1, origin: 'public' };
    this.repo.commit({ ...this.repo.state(), procedures: [item, ...this.repo.state().procedures] });
    return true;
  }
  review(kind: 'fact' | 'procedure', id: string, decision: Decision, patch: ReviewPatch) {
    const state = this.repo.state();
    if (!['pending','approved','rejected'].includes(decision)) return false;
    const item = kind === 'fact' ? state.facts.find((fact) => fact.id === id) : state.procedures.find((procedure) => procedure.id === id);
    if (!item || !this.repo.canManage(item.institutionId)) return false;
    const sourceIds = [...new Set(patch.sourceIds ?? evidence(item))];
    if (decision === 'approved' && (!sourceIds.length || sourceIds.some((sourceId) => !state.sources.some((source) =>
      source.id === sourceId && source.institutionId === item.institutionId && !!source.text.trim())))) return false;
    const next = { ...item, sourceIds };
    if ('text' in next) {
      if (patch.field !== undefined) {
        if (!['address','contact','opening','general'].includes(patch.field)) return false;
        next.field = patch.field;
      }
      next.text = patch.text?.trim() ?? next.text;
      if (!next.text) return false;
    } else {
      if (patch.text !== undefined) next.steps = patch.text.split('\n').map((line) => line.trim()).filter(Boolean);
      if (patch.summary !== undefined) { next.summary = patch.summary.trim(); next.summarySourceId = undefined; }
      if (patch.checklist !== undefined) next.checklist = patch.checklist.split('\n').map((line) => line.trim()).filter(Boolean);
      next.checklistItems = next.checklist.map((text) => ({ text, sourceIds: [...sourceIds] }));
      if (decision === 'approved' && !next.steps.length) return false;
    }
    const changed = JSON.stringify({ ...item, revision: undefined }) !== JSON.stringify({ ...next, revision: undefined });
    next.revision = revision(item) + (changed ? 1 : 0);
    next.decision = decision;
    next.publication = decision === 'approved' ? 'published' : decision === 'rejected' ? 'withdrawn' : 'draft';
    next.reviewedAt = new Date().toISOString();
    next.reviewer = state.account.name;
    next.reviewerId = state.account.id;
    next.reviewedRevision = next.revision;
    const history = { id: uid(), contentType: kind, contentId: id, revision: next.revision, decision,
      reviewerId: state.account.id, reviewerName: state.account.name, reviewedAt: next.reviewedAt,
      sourceIds, snapshot: JSON.parse(JSON.stringify(next)) };
    this.repo.commit({ ...state,
      facts: kind === 'fact' ? state.facts.map((fact) => fact.id === id ? next as Fact
        : decision === 'approved' && 'field' in next && next.field !== 'general' && fact.institutionId === next.institutionId && fact.field === next.field
          ? { ...fact, publication: 'withdrawn' as const } : fact) : state.facts,
      procedures: kind === 'procedure' ? state.procedures.map((procedure) => procedure.id === id ? next as Procedure : procedure) : state.procedures,
      reviewHistory: [...(state.reviewHistory ?? []), history] });
    return true;
  }
  reviseProcedure(id: string, summary: string, checklist: string) {
    const state = this.repo.state();
    const item = state.procedures.find((procedure) => procedure.id === id);
    if (!item || !this.repo.canManage(item.institutionId)) return;
    const lines = checklist.split('\n').map((line) => line.trim()).filter(Boolean);
    const next: Procedure = { ...item, summary, summarySourceId: undefined, checklist: lines,
      checklistItems: lines.map((text) => ({ text, sourceIds: [] })), sourceIds: [], revision: revision(item) + 1,
      decision: 'pending', publication: 'draft', reviewedRevision: undefined, reviewedAt: undefined,
      reviewer: undefined, reviewerId: undefined };
    this.repo.commit({ ...state, procedures: state.procedures.map((procedure) => procedure.id === id ? next : procedure) });
  }
  procedures(branchId?: string) { return this.repo.state().procedures.filter((item) => (!branchId || item.institutionId === branchId) && published(item)); }
}
