import { DisplayText } from '../../components/display-text/display-text';
import { Component, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MvpStore } from '../../services/mvp.store';
import { Fact, Procedure, Review } from '../../services/mvp.models';
@Component({
  selector: 'app-management',
  imports: [DisplayText, DatePipe, FormsModule, RouterLink],
  templateUrl: './management.html',
})
export class Management {
  store = inject(MvpStore);
  institutionId = this.store.visibleInstitutions()[0]?.id || '';
  tab = 'sources';
  sourceUrl = '';
  sourceText = '';
  procedureTitle = '';
  newInstitution = '';
  newBranch = '';
  representativeName = '';
  notice = '';
  drafts: Partial<Record<string, string>> = {};
  summaries: Partial<Record<string, string>> = {};
  checklists: Partial<Record<string, string>> = {};
  institutionName(id: string) {
    return this.store.state().institutions.find((i) => i.id === id)?.name || id;
  }
  sourceName(id: string) {
    return this.store.state().sources.find((s) => s.id === id)?.name || 'Zdroj nie je dostupný';
  }
  get admin() {
    return this.store.account().role === 'ADMIN';
  }
  get institution() {
    return this.store.state().institutions.find((i) => i.id === this.institutionId);
  }
  get sources() {
    return this.store
      .state()
      .sources.filter((s) => s.institutionId === this.institutionId && s.kind !== 'demo');
  }
  get facts() {
    return this.store.state().facts.filter((f) => f.institutionId === this.institutionId);
  }
  get procedures() {
    return this.store.state().procedures.filter((p) => p.institutionId === this.institutionId);
  }
  get pending() {
    return (
      this.facts.filter((f) => f.decision === 'pending').length +
      this.procedures.filter((p) => p.decision === 'pending').length
    );
  }
  get reviews() {
    return this.store
      .state()
      .reviews.filter((r) =>
        r.subjectType === 'institution'
          ? r.subjectId === this.institutionId
          : this.procedures.some((p) => p.id === r.subjectId),
      );
  }
  textFor(item: Fact | Procedure) {
    return this.drafts[item.id] ?? ('steps' in item ? item.steps.join('\n') : item.text);
  }
  addUrl() {
    try {
      const u = new URL(this.sourceUrl);
      if (!['https:', 'http:'].includes(u.protocol)) throw new Error();
    } catch {
      this.notice = 'Zadaj platnú http alebo https URL.';
      return;
    }
    const s = this.store.addSource(
      this.institutionId,
      this.sourceUrl,
      'url',
      this.sourceText,
      this.sourceUrl,
    );
    if (s) {
      this.sourceUrl = '';
      this.sourceText = '';
      this.notice =
        'URL bola pridaná. Na prípravu obsahu vlož text zdroja alebo pripoj textový dokument.';
    }
  }
  async file(event: Event) {
    const input = event.target as HTMLInputElement;
    const f = input.files?.[0];
    if (!f) return;
    if (f.size > 2 * 1024 * 1024) {
      this.notice = 'Použi dokument do 2 MB.';
      input.value = '';
      return;
    }
    const readable = /\.(txt|md|csv|json)$/i.test(f.name);
    try {
      const text = readable ? await f.text() : '';
      this.store.addSource(this.institutionId, f.name, 'document', text);
      this.notice = readable
        ? 'Text dokumentu bol načítaný.'
        : 'Pridaný bol názov dokumentu. Obsah PDF/DOCX momentálne nemožno spracovať.';
    } catch {
      this.notice = 'Dokument sa nepodarilo načítať.';
    }
    input.value = '';
  }
  generate() {
    this.notice = this.store.generateProfile(this.institutionId)
      ? 'Návrhy profilu, hodín a FAQ sú pripravené na kontrolu cez GrillMe.'
      : 'Najprv priraď zdroj.';
    this.tab = 'grill';
  }
  generateProcedure() {
    if (this.store.generateProcedure(this.institutionId, this.procedureTitle)) {
      this.procedureTitle = '';
      this.notice = 'Návrh postupu je pripravený v GrillMe.';
      this.tab = 'grill';
    } else this.notice = 'Vyplň názov a najprv pridaj zdroj.';
  }
  decide(kind: 'fact' | 'procedure', item: Fact | Procedure, approved: boolean) {
    const text = this.textFor(item);
    if (!text.trim()) {
      this.notice = 'Obsah nemôže byť prázdny.';
      return;
    }
    if (kind === 'procedure' && 'steps' in item)
      this.store.editProcedureMeta(
        item.id,
        this.summaries[item.id] ?? item.summary,
        this.checklists[item.id] ?? item.checklist.join('\n'),
      );
    this.store.decide(kind, item.id, approved ? 'approved' : 'rejected', text);
    this.notice = approved
      ? 'Zmeny boli potvrdené. Používateľský detail ich teraz zobrazuje.'
      : 'Obsah bol zamietnutý a používateľovi sa nezobrazí.';
  }
  addInstitution() {
    const id = this.store.addInstitution(this.newInstitution, this.newBranch);
    if (id) {
      this.institutionId = id;
      this.newInstitution = '';
      this.newBranch = '';
      this.notice = 'Inštitúcia bola pridaná. Priraď jej zástupcu a zdroje.';
    }
  }
  addRepresentative() {
    if (this.store.addRepresentative(this.representativeName, this.institutionId)) {
      this.representativeName = '';
      this.notice = 'REPRESENTATIVE bol vytvorený a priradený.';
    }
  }
  score(review: Review) {
    return Object.values(review.votes).reduce((a, b) => a + b, 0);
  }
}
