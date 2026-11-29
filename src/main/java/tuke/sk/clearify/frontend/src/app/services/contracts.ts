import { WritableSignal } from '@angular/core';
import { DemoState, Fact, Procedure } from './mvp.models';
export interface Repository {
  state: WritableSignal<DemoState>;
  commit(state: DemoState): void;
  canManage(branchId: string): boolean;
}
export type Content = Fact | Procedure;
export interface ReviewPatch { field?: Fact['field']; text?: string; summary?: string; checklist?: string; sourceIds?: string[]; }
