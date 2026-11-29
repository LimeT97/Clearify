import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MvpStore } from '../../../services/mvp.store';
@Component({
  selector: 'app-ask-page',
  imports: [FormsModule, RouterLink],
  templateUrl: './section1.html',
  styleUrl: './section1.css',
})
export class AskPage {
  store = inject(MvpStore);
  router = inject(Router);
  question = '';
  submit(text = this.question) {
    if (!text.trim()) return;
    const id = this.store.createConversation(text);
    this.store.chatOpen.set(true);
    void this.router.navigate(['/user/results'], { queryParams: { chat: id } });
  }
}
