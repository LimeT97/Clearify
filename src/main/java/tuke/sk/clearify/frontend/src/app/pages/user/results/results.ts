import { InstitutionTheme } from '../../../components/institution-theme/institution-theme';
import { Component, inject } from '@angular/core';

import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { MvpStore } from '../../../services/mvp.store';

@Component({
  selector: 'app-results-page',
  imports: [InstitutionTheme, FormsModule, RouterLink],
  templateUrl: './results.html',
})
export class ResultsPage {
  store = inject(MvpStore);
  params = toSignal(inject(ActivatedRoute).queryParamMap);
  sort = 'relevance';
  onlyOpen = false;
  location = 'Košice';
  locationNotice = '';
  locating = false;
  get chat() {
    return this.store.conversation(this.params()?.get('chat') || '');
  }
  get procedures() {
    return this.store.proceduresFor(this.chat);
  }
  get results() {
    const institutions = this.store.state().institutions;
    let results = this.procedures.flatMap((procedure) => {
      const institution = institutions.find((i) => i.id === procedure.institutionId);
      return institution ? [{ institution, procedure }] : [];
    });
    if (this.onlyOpen) results = results.filter((r) => r.institution.opening === 'open');
    if (this.sort === 'distance')
      results = [...results].sort(
        (a, b) => (a.institution.distance ?? Infinity) - (b.institution.distance ?? Infinity),
      );
    return results;
  }

  locate() {
    if (!navigator.geolocation) {
      this.locationNotice = 'Poloha nie je dostupná. Zadaj miesto ručne.';
      return;
    }
    this.locating = true;
    navigator.geolocation.getCurrentPosition(
      () => {
        this.locating = false;
        this.locationNotice =
          'Poloha bola získaná. Výpočet vzdialeností momentálne nie je dostupný.';
      },
      () => {
        this.locating = false;
        this.locationNotice = 'Poloha nebola sprístupnená. Zadaj cieľové miesto ručne.';
      },
      { timeout: 8000, maximumAge: 60000 },
    );
  }
}
