import { DisplayText } from '../../../components/display-text/display-text';
import { Component, inject } from '@angular/core';
import { MvpStore } from '../../../services/mvp.store';
@Component({ selector: 'app-profile-page', imports: [DisplayText], templateUrl: './section4.html' })
export class ProfilePage {
  store = inject(MvpStore);
  fields = [
    'Meno',
    'Priezvisko',
    'Dátum narodenia',
    'Bydlisko',
    'Kontaktná adresa',
    'Škola',
    'Povolanie',
    'Telefón',
    'E-mail',
    'Údaje z dokladu',
  ];
  get reviews() {
    return this.store.state().reviews.filter((r) => r.accountId === this.store.account().id);
  }
  get reputation() {
    return this.reviews.reduce(
      (total, r) => total + Object.values(r.votes).reduce((a, b) => a + b, 0),
      0,
    );
  }
}
