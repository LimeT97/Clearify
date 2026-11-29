import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { MvpStore } from '../../../services/mvp.store';
@Component({ selector: 'app-faq-page', templateUrl: './section3.html' })
export class FaqPage {
  store = inject(MvpStore);
  router = inject(Router);
  start(q: string) {
    const chat = this.store.createConversation(q);
    void this.router.navigate(['/user/results'], { queryParams: { chat } });
  }
}
