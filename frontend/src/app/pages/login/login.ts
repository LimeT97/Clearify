import { DisplayText } from '../../components/display-text/display-text';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Brand } from '../../components/brand/brand';
import { MvpStore } from '../../services/mvp.store';
import { Role } from '../../services/mvp.models';
@Component({
  selector: 'app-login',
  imports: [DisplayText, FormsModule, Brand],
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class Login {
  store = inject(MvpStore);
  router = inject(Router);
  email = '';
  password = '';
  representativeId = this.store.state().representatives[0]?.id || '';
  notice = signal('');
  enter(role: Role) {
    this.store.login(role, this.representativeId);
    void this.router.navigateByUrl(
      role === 'ADMIN' ? '/admin' : role === 'REPRESENTATIVE' ? '/representative' : '/user/ask',
    );
  }
  login() {
    this.notice.set('Prihlásenie momentálne nie je dostupné. Pokračuj výberom roly.');
    this.password = '';
  }
  social(provider: string) {
    this.notice.set(
      'Prihlásenie cez ' + provider + ' momentálne nie je dostupné. Pokračuj výberom roly.',
    );
  }
}
