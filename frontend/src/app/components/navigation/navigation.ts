import { DisplayText } from '../display-text/display-text';
import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { Brand } from '../brand/brand';
import { InfoDropdown } from '../info-dropdown/info-dropdown';
import { MvpStore } from '../../services/mvp.store';
@Component({
  selector: 'app-header',
  imports: [DisplayText, RouterLink, RouterLinkActive, Brand, InfoDropdown],
  templateUrl: './navigation.html',
  styleUrl: './navigation.css',
})
export class Navigation {
  router = inject(Router);
  store = inject(MvpStore);
  menuOpen = signal(false);
  get asking() {
    return ['/user/ask', '/user/results', '/user/place/'].some((path) =>
      this.router.url.startsWith(path),
    );
  }
  get managementLink() {
    return this.store.account().role === 'ADMIN' ? '/admin' : '/representative';
  }
}
