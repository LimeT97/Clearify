import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ClearifyStore } from '../../services/clearify.store';
@Component({selector:'app-ask-page',imports:[FormsModule],template:`
 <section class="content-page ask"><h1>Popíš svoj problém</h1><p>Čo potrebuješ vybaviť?</p>
 <form class="stack" (ngSubmit)="submit()"><label class="sr-only" for="question">Tvoja situácia</label>
 <textarea id="question" name="question" [(ngModel)]="question" maxlength="4000" rows="7" placeholder="Opíš svoju situáciu…"></textarea>
 <button class="button" [disabled]="!question.trim()">Opýtať sa</button></form></section>`,
 styles:[`.ask{max-width:960px;margin:auto;padding-top:clamp(50px,12vh,130px)}.ask .button{align-self:flex-start}`]})
export class AskPage { readonly store=inject(ClearifyStore); private router=inject(Router); question='';
 submit(){if(!this.question.trim())return;const id=this.store.createConversation(this.question);void this.router.navigate(['/user/results'],{queryParams:{chat:id}});}
}
