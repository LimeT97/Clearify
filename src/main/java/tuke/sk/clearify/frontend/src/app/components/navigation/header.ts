import { Component, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { filter } from 'rxjs';
import { Brand } from '../brand/brand';
import { InfoDropdown } from '../info-dropdown/info-dropdown';
import { ClearifyStore } from '../../services/clearify.store';
@Component({ selector: 'app-header', imports: [RouterLink, RouterLinkActive, Brand, InfoDropdown],
 templateUrl: './navigation.html', styleUrl: './navigation.css' })
export class Header {
 readonly router = inject(Router); readonly store = inject(ClearifyStore); readonly menuOpen = signal(false);
 constructor(){this.router.events.pipe(filter(event=>event instanceof NavigationEnd),takeUntilDestroyed()).subscribe(()=>this.menuOpen.set(false));}
 get asking() { return ['/user/ask','/user/results','/user/place/'].some((path) => this.router.url.startsWith(path)); }
 get managementLink() { return this.store.account().role === 'ADMIN' ? '/admin' : '/representative'; }
}
