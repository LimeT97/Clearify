import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { Brand } from '../brand/brand';
import { InfoDropdown } from '../info-dropdown/info-dropdown';
import { ClearifyStore } from '../../services/clearify.store';
@Component({ selector: 'app-header', imports: [RouterLink, RouterLinkActive, Brand, InfoDropdown],
 templateUrl: './navigation.html', styleUrl: './navigation.css' })
export class Header {
 readonly router = inject(Router); readonly store = inject(ClearifyStore); readonly menuOpen = signal(false);
 get asking() { return ['/user/ask','/user/results','/user/place/'].some((path) => this.router.url.startsWith(path)); }
 get managementLink() { return this.store.account().role === 'ADMIN' ? '/admin' : '/representative'; }
}
