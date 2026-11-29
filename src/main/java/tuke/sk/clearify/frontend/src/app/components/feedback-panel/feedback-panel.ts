import { Component, inject, input } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ClearifyStore } from '../../services/clearify.store';
import { Review } from '../../services/mvp.models';
@Component({selector:'app-feedback-panel',imports:[FormsModule,RouterLink],template:`<section class="reviews-block">
 <h3>{{subjectType()==='procedure'?'Skúsenosti s postupom':'Hodnotenie inštitúcie'}}</h3>
 @for(review of reviews;track review.id){<article class="review-card"><strong>{{review.author}}</strong><p>{{review.text}}</p>
 <div class="row wrap"><button class="vote" [disabled]="guest" (click)="store.vote(review.id,1)" aria-label="Kladný hlas">+1</button>
 <span>{{score(review)}}</span><button class="vote" [disabled]="guest" (click)="store.vote(review.id,-1)" aria-label="Záporný hlas">−1</button>
 <button class="text-link" [disabled]="guest" (click)="store.report(review.id)">Nahlásiť recenziu</button></div></article>
 }@empty{<p>Zatiaľ bez recenzií.</p>}
 @if(guest){<p><a routerLink="/login">Prihlás sa</a> a pridaj skúsenosť.</p>}
 @else{<form class="stack" (ngSubmit)="submit()"><label>Skúsenosť<textarea name="review" [(ngModel)]="text" maxlength="2000" rows="3"></textarea></label>
 <label><input type="checkbox" name="helpful" [(ngModel)]="helpful" /> Pomohlo mi to</label><button class="button" [disabled]="!text.trim()">Pridať hodnotenie</button></form>}
 </section>`})
export class FeedbackPanel {readonly store=inject(ClearifyStore);subjectType=input.required<'procedure'|'institution'>();subjectId=input.required<string>();text='';helpful=true;
 get guest(){return this.store.account().role==='GUEST';}
 get reviews(){return this.store.state().reviews.filter((review)=>review.subjectType===this.subjectType()&&review.subjectId===this.subjectId());}
 score(review:Review){return Object.values(review.votes).reduce((sum,vote)=>sum+vote,0);}
 submit(){if(this.store.addReview(this.subjectType(),this.subjectId(),this.text,this.helpful))this.text='';}
}
