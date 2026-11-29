import { DisplayText } from '../display-text/display-text';
import { Component, inject, input } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MvpStore } from '../../services/mvp.store';
import { Review } from '../../services/mvp.models';
@Component({
  selector: 'app-reviews',
  imports: [DisplayText, FormsModule, DatePipe, RouterLink],
  templateUrl: './reviews.html',
})
export class Reviews {
  store = inject(MvpStore);
  subjectType = input.required<'procedure' | 'institution'>();
  subjectId = input.required<string>();
  text = '';
  helpful = true;
  notice = '';
  get reviews() {
    return this.store
      .state()
      .reviews.filter(
        (r) => r.subjectType === this.subjectType() && r.subjectId === this.subjectId(),
      );
  }
  score(r: Review) {
    return Object.values(r.votes).reduce((a, b) => a + b, 0);
  }
  submit() {
    if (this.store.addReview(this.subjectType(), this.subjectId(), this.text, this.helpful)) {
      this.text = '';
      this.notice = 'Recenzia bola pridaná. Podnet je dostupný správcovi inštitúcie.';
    }
  }
}
