export type Role = 'USER' | 'REPRESENTATIVE' | 'ADMIN' | 'GUEST';
export type Decision = 'pending' | 'approved' | 'rejected';
export interface Account {
  id: string;
  name: string;
  role: Role;
  institutionIds: string[];
}
export interface Source {
  id: string;
  institutionId: string;
  name: string;
  kind: 'url' | 'document' | 'demo';
  url?: string;
  text: string;
  addedAt: string;
}
export interface Fact {
  id: string;
  institutionId: string;
  title: string;
  text: string;
  sourceId: string;
  decision: Decision;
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
  scenario: 'secondary' | 'bachelor-continue' | 'bachelor-stop' | 'custom';
  summary: string;
  steps: string[];
  checklist: string[];
  sourceId: string;
  decision: Decision;
  reviewedAt?: string;
  reviewer?: string;
  internet?: boolean;
  summarySourceId?: string;
}
export interface Message {
  failed?: boolean;
  id: string;
  role: 'user' | 'assistant';
  text: string;
}
export interface Conversation {
  ai?: boolean;
  id: string;
  accountId: string;
  title: string;
  messages: Message[];
  scenario: 'secondary' | 'bachelor' | 'general';
  continuing: boolean | null;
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
  version: 1;
  catalogVersion?: number;
  account: Account;
  institutions: Institution[];
  sources: Source[];
  facts: Fact[];
  procedures: Procedure[];
  conversations: Conversation[];
  reviews: Review[];
  representatives: Account[];
}
