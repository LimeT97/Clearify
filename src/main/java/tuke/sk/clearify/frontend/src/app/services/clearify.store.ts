import { Injectable, computed } from '@angular/core';
import { LocalRepository, uid } from './local.repository';
import { ChatService } from './chat.service';
import { ContentService } from './content.service';
import { FeedbackService } from './feedback.service';
import { Decision, Role, Conversation } from './mvp.models';
import { ReviewPatch } from './contracts';
import { publishedBranch } from './content-policy';
import { PRESENTATION_PROFILE, PreparationData } from './presentation-scenarios';
@Injectable({ providedIn: 'root' })
export class ClearifyStore {
  private readonly repo = new LocalRepository();
  readonly chat = new ChatService(this.repo);
  readonly content = new ContentService(this.repo);
  readonly feedback = new FeedbackService(this.repo);
  readonly state = this.repo.state;
  readonly account = computed(() => this.state().account);
  readonly presentationProfile = computed(() => this.state().presentationProfiles?.[this.account().id] ?? PRESENTATION_PROFILE);
  savePresentationProfile(value: PreparationData) {
    this.repo.commit({...this.state(),presentationProfiles:{...this.state().presentationProfiles,[this.account().id]:{...value}}});
  }
  savePresentationForm(chatId: string, entryId: string, value: PreparationData) {
    if(!this.conversation(chatId)?.presentation)return;
    this.repo.commit({...this.state(),conversations:this.state().conversations.map(chat=>chat.id===chatId?
      {...chat,presentationForms:{...chat.presentationForms,[entryId]:{...value}}}:chat)});
  }
  readonly storageError = this.repo.storageError;
  readonly chatOpen = this.chat.open;
  readonly chatBusy = this.chat.busy;
  readonly chatErrors = this.chat.errors;
  readonly chatMetrics = this.chat.metrics;
  login(role: Role, representativeId?: string) {
    const account = role === 'REPRESENTATIVE' ? this.state().representatives.find((item) => item.id === representativeId) ?? this.state().representatives[0]
      : { id: role === 'GUEST' ? 'guest' : role.toLowerCase() + '-demo', name: role === 'GUEST' ? 'Hosť' : role === 'ADMIN' ? 'Správca platformy' : 'Používateľ', role, institutionIds: [] };
    if (account) this.repo.commit({ ...this.state(), account });
  }
  canManage(id: string) { return this.repo.canManage(id); }
  visibleInstitutions() { return this.state().institutions.filter((item) => this.canManage(item.id)); }
  branches() { return this.state().institutions.map((item) => publishedBranch(this.state(), item.id)!); }
  branch(id: string) { return publishedBranch(this.state(), id); }
  chats() { return this.chat.chats(); }
  conversation(id: string) { return this.chat.conversation(id); }
  createConversation(text: string, placeId?: string, procedureId?: string) { return this.chat.create(text, placeId, procedureId); }
  send(id: string, text: string, placeId?: string, procedureId?: string) { this.chat.send(id, text, placeId, procedureId); }
  stopChat(id: string) { this.chat.stop(id); }
  // Compatibility for existing tests/saved demo callers; new UI has no scenario routing.
  proceduresFor(chat?: Conversation) { return !chat || chat.ai ? [] : this.content.procedures(chat.placeId); }
  addReview(type: 'procedure' | 'institution', id: string, text: string, helpful: boolean) { return this.feedback.addReview(type, id, text, helpful); }
  vote(id: string, value: -1 | 1) { this.feedback.vote(id, value); }
  report(id: string) { this.feedback.report('review', id, 'Nahlásená recenzia'); }
  handleReview(id: string) { this.feedback.handle(id); }
  addSource(id: string, name: string, kind: 'url' | 'document', text: string, url?: string, publishedAt?: string) { return this.content.addSource(id, name, kind, text, url, publishedAt); }
  generateProfile(id: string) { return this.content.prepareProfile(id); }
  generateProcedure(id: string, title: string) { return this.content.prepareProcedure(id, title); }
  decide(kind: 'fact' | 'procedure', id: string, decision: Decision, text: string) { return this.content.review(kind, id, decision, { text }); }
  reviewContent(kind: 'fact' | 'procedure', id: string, decision: Decision, patch: ReviewPatch) { return this.content.review(kind, id, decision, patch); }
  editProcedureMeta(id: string, summary: string, checklist: string) { this.content.reviseProcedure(id, summary, checklist); }
  addInstitution(name: string, branchName: string) {
    if (this.account().role !== 'ADMIN' || !name.trim() || !branchName.trim()) return;
    const state = this.state();
    const id = uid();
    const existing = state.organizations?.find((item) => item.name === name.trim());
    const organization = existing ?? { id: uid(), name: name.trim(), category: 'Inštitúcia' };
    this.repo.commit({ ...state, organizations: existing ? state.organizations : [...(state.organizations ?? []), organization],
      branches: [...(state.branches ?? []), { id, institutionId: organization.id, name: branchName.trim() }],
      institutions: [...state.institutions, { id, name: organization.name, branch: branchName.trim(), category: organization.category,
        address: '', contact: '', distance: null, opening: 'unknown' }] });
    return id;
  }
  addRepresentative(name: string, branchId: string, wholeInstitution = false) {
    const branch = this.state().branches?.find((item) => item.id === branchId);
    if (this.account().role !== 'ADMIN' || !name.trim() || !branch) return false;
    this.repo.commit({ ...this.state(), representatives: [...this.state().representatives,
      { id: uid(), name: name.trim(), role: 'REPRESENTATIVE', institutionIds: wholeInstitution ? [] : [branchId],
        assignments: [{ institutionId: branch.institutionId, branchIds: wholeInstitution ? null : [branchId] }] }] });
    return true;
  }
}
