import { DisplayText } from '../../../components/display-text/display-text';
import { InstitutionTheme } from '../../../components/institution-theme/institution-theme';
import { Component, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { MvpStore } from '../../../services/mvp.store';

import { Reviews } from '../../../components/reviews/reviews';
@Component({
  selector: 'app-place-page',
  imports: [DisplayText, InstitutionTheme, DatePipe, RouterLink, Reviews],
  templateUrl: './place.html',
  styleUrl: './place.css',
})
export class PlacePage {
  store = inject(MvpStore);
  route = inject(ActivatedRoute);
  params = toSignal(this.route.paramMap);
  query = toSignal(this.route.queryParamMap);
  tab: 'procedures' | 'faq' | 'reviews' = 'procedures';
  get place() {
    return this.store.state().institutions.find((i) => i.id === this.params()?.get('id'));
  }
  get chat() {
    return this.store.conversation(this.query()?.get('chat') || '');
  }
  get procedures() {
    const id = this.place?.id;
    const relevant = this.store.proceduresFor(this.chat).map((p) => p.id);
    return this.store
      .state()
      .procedures.filter((p) => p.institutionId === id && p.decision === 'approved')
      .sort((a, b) => Number(relevant.includes(b.id)) - Number(relevant.includes(a.id)));
  }
  get facts() {
    return this.store
      .state()
      .facts.filter((f) => f.institutionId === this.place?.id && f.decision === 'approved');
  }
  source(id: string) {
    return this.store.state().sources.find((s) => s.id === id);
  }
}
