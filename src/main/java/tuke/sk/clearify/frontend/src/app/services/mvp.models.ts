import type { PresentationState, PreparationData } from './presentation-scenarios';
export type Role = 'USER' | 'REPRESENTATIVE' | 'ADMIN' | 'GUEST';
export type Decision = 'pending' | 'approved' | 'rejected';
export interface Account {
  id: string;
  name: string;
  role: Role;
  institutionIds: string[];
  assignments?: Assignment[];
}
export interface Source {
  id: string;
  institutionId: string;
  name: string;
  kind: 'url' | 'document' | 'demo';
  url?: string;
  text: string;
  addedAt: string;
  publishedAt?: string;
  status?: 'attached' | 'ready';
}
export interface Fact {
  id: string;
  institutionId: string;
  title: string;
  field?: 'address' | 'contact' | 'opening' | 'general';
  text: string;
  sourceId: string;
  decision: Decision;
  revision?: number;
  publication?: 'draft' | 'published' | 'withdrawn';
  origin?: 'public' | 'representative' | 'demo';
  reviewedRevision?: number;
  reviewerId?: string;
  sourceIds?: string[];
  reviewedAt?: string;
  reviewer?: string;
}
export interface Institution {
  id: string;
  name: string;
  branch: string;
  category: string;
  address: string;
  contact: string;
  distance: number | null;
  opening: 'unknown' | 'open';
  sourceUrl?: string;
  sourceCheckedAt?: string;
  dataOrigin?: 'public' | 'demo';
}
export interface Procedure {
  id: string;
  institutionId: string;
  title: string;
  summary: string;
  steps: string[];
  checklist: string[];
  checklistItems?: ChecklistItem[];
  sourceId: string;
  decision: Decision;
  revision?: number;
  publication?: 'draft' | 'published' | 'withdrawn';
  origin?: 'public' | 'representative' | 'demo';
  reviewedRevision?: number;
  reviewerId?: string;
  sourceIds?: string[];
  reviewedAt?: string;
  reviewer?: string;
  internet?: boolean;
  summarySourceId?: string;
}
export interface Message {
  failed?: boolean;
  status?: 'pending' | 'completed' | 'failed' | 'cancelled' | 'interrupted';
  error?: string;
  id: string;
  role: 'user' | 'assistant';
  text: string;
}
export interface Conversation {
  presentation?: PresentationState;
  presentationForms?: Record<string, PreparationData>;
  ai?: boolean;
  procedureId?: string;
  importantDetails?: string;
  drafts?: string;
  id: string;
  accountId: string;
  title: string;
  messages: Message[];
  placeId?: string;
  updatedAt: string;
}
export interface Review {
  id: string;
  accountId: string;
  author: string;
  subjectType: 'procedure' | 'institution';
  subjectId: string;
  text: string;
  helpful: boolean;
  createdAt: string;
  votes: Record<string, number>;
  reported?: boolean;
  handled?: boolean;
}
export interface DemoState {
  presentationProfiles?: Record<string, PreparationData>;
  version: 1;
  catalogVersion?: number;
  account: Account;
  institutions: Institution[];
  organizations?: Organization[];
  branches?: Branch[];
  reviewHistory?: ReviewDecision[];
  reports?: ContentReport[];
  sources: Source[];
  facts: Fact[];
  procedures: Procedure[];
  conversations: Conversation[];
  reviews: Review[];
  representatives: Account[];
}


export interface Organization { id: string; name: string; category: string; }
export interface Branch { id: string; institutionId: string; name: string; }
export interface Assignment { institutionId: string; branchIds: string[] | null; }
export interface ChecklistItem { text: string; sourceIds: string[]; }
export interface ReviewDecision {
  id: string; contentType: 'fact' | 'procedure'; contentId: string; revision: number;
  decision: Decision; reviewerId: string; reviewerName: string; reviewedAt: string;
  sourceIds: string[]; snapshot: Fact | Procedure;
}
export interface ContentReport {
  id: string; contentType: 'fact' | 'procedure' | 'review'; contentId: string;
  revision: number; authorId: string; reason: string; createdAt: string; handled?: boolean;
}
