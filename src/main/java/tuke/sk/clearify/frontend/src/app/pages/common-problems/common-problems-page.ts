import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { ClearifyStore } from '../../services/clearify.store';
@Component({selector:'app-common-problems',template:`<section class="content-page"><h1>Časté problémy</h1>
 <div class="stack">@for(question of questions;track question){<button class="paper text-link" (click)="ask(question)">{{question}}</button>}</div></section>`})
export class CommonProblemsPage { private store=inject(ClearifyStore);private router=inject(Router);
 questions=['Čo mám vybaviť po skončení strednej školy?','Čo mám vybaviť po bakalárskom štúdiu?','Čo treba vybaviť po narodení dieťaťa?'];
 ask(text:string){const id=this.store.createConversation(text);void this.router.navigate(['/user/results'],{queryParams:{chat:id}});}
}
