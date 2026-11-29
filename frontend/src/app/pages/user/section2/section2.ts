import { InstitutionTheme } from '../../../components/institution-theme/institution-theme';
import { Component, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { MvpStore } from '../../../services/mvp.store';
@Component({
  selector: 'app-info-page',
  imports: [InstitutionTheme, RouterLink, DatePipe],
  templateUrl: './section2.html',
})
export class InfoPage {
  store = inject(MvpStore);
  params = toSignal(inject(ActivatedRoute).queryParamMap);
  categories = [
    { id: 'offices', label: 'Úrady' },
    { id: 'hospitals', label: 'Nemocnice' },
    { id: 'services', label: 'Služby' },
    { id: 'schools', label: 'Školy' },
    { id: 'companies', label: 'Firmy' },
    { id: 'insurance', label: 'Poisťovne' },
  ];
  get selected() {
    return this.params()?.get('category') || '';
  }
  get selectedName() {
    return this.categories.find((c) => c.id === this.selected)?.label;
  }
  get institutions() {
    const name = this.selectedName;
    return this.selected && !name
      ? []
      : this.store.state().institutions.filter((i) => !name || i.category === name);
  }
  count(name: string) {
    return this.store.state().institutions.filter((i) => i.category === name).length;
  }
}
