import { Repository } from './contracts';
import { uid } from './local.repository';
import { published, revision } from './content-policy';
export class FeedbackService {
  constructor(private readonly repo: Repository) {}
  addReview(subjectType: 'procedure' | 'institution', subjectId: string, text: string, helpful: boolean) {
    const state = this.repo.state();
    if (state.account.role === 'GUEST' || !text.trim()) return false;
    const exists = subjectType === 'procedure' ? state.procedures.some((item) => item.id === subjectId && published(item))
      : state.branches?.some((branch) => branch.id === subjectId);
    if (!exists) return false;
    this.repo.commit({ ...state, reviews: [{ id: uid(), accountId: state.account.id, author: state.account.name,
      subjectType, subjectId, text: text.trim(), helpful, createdAt: new Date().toISOString(), votes: {} }, ...state.reviews] });
    return true;
  }
  vote(id: string, value: -1 | 1) {
    const state = this.repo.state();
    if (state.account.role === 'GUEST' || (value !== -1 && value !== 1)) return;
    this.repo.commit({ ...state, reviews: state.reviews.map((review) => review.id !== id ? review : {
      ...review, votes: { ...review.votes, [state.account.id]: review.votes[state.account.id] === value ? 0 : value } }) });
  }
  report(kind: 'fact' | 'procedure' | 'review', id: string, reason: string) {
    const state = this.repo.state();
    if (state.account.role === 'GUEST' || !reason.trim()) return false;
    const content = kind === 'fact' ? state.facts.find((item) => item.id === id)
      : kind === 'procedure' ? state.procedures.find((item) => item.id === id) : state.reviews.find((item) => item.id === id);
    if (!content) return false;
    const report = { id: uid(), contentType: kind, contentId: id, revision: kind === 'review' ? 1 : revision(content as any),
      authorId: state.account.id, reason, createdAt: new Date().toISOString() };
    this.repo.commit({ ...state, reports: [...(state.reports ?? []), report], reviews: kind === 'review'
      ? state.reviews.map((item) => item.id === id ? { ...item, reported: true } : item) : state.reviews });
    return true;
  }
  handle(id: string) {
    const state = this.repo.state();
    const review = state.reviews.find((item) => item.id === id);
    if (!review) return;
    const branchId = review.subjectType === 'institution' ? review.subjectId : state.procedures.find((item) => item.id === review.subjectId)?.institutionId;
    if (!branchId || !this.repo.canManage(branchId)) return;
    this.repo.commit({ ...state, reviews: state.reviews.map((item) => item.id === id ? { ...item, handled: true } : item) });
  }
}
