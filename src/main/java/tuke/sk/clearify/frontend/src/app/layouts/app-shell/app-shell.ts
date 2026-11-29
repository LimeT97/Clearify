import { Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Header } from '../../components/navigation/header';
import { Footer } from '../../components/footer/footer';
import { FloatingChat } from '../../components/floating-chat/floating-chat';
import { ClearifyStore } from '../../services/clearify.store';
@Component({ selector: 'app-shell', imports: [RouterOutlet, Header, Footer, FloatingChat],
  template: `<div class="app-shell"><app-header />
    @if(store.storageError()){<p class="demo-banner" role="alert">{{store.storageError()}}</p>}
    <main id="main-content"><router-outlet /></main><app-footer /><app-floating-chat /></div>`,
  styles: [':host,.app-shell {display:flex;flex-direction:column;min-height:100dvh} main {flex:1;min-width:0}'] })
export class AppShell { readonly store = inject(ClearifyStore); }
