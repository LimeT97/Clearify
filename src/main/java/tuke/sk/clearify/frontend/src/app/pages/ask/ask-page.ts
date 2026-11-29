import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink, ActivatedRoute } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { ClearifyStore } from '../../services/clearify.store';
import { isSecondaryPrompt, SECONDARY_QUESTION } from '../../services/presentation-scenarios';
@Component({selector:'app-ask-page',imports:[FormsModule,RouterLink],template:`
 <section class="content-page ask"><h1>{{active?'Upresni svoju situáciu':'Popíš svoj problém'}}</h1>
 @if(active){<p class="small-note">{{active.title}}</p><article class="paper"><h2>Kompas sa pýta</h2><p>{{clarification}}</p></article>}
 @else{<p>Čo potrebuješ vybaviť?</p>}
 @if(active?.presentation?.nextDirectory;as destination){<a class="button" routerLink="/user/info" [queryParams]="destination==='schools'?{category:'schools'}:{}">{{destination==='schools'?'Zobraziť školy':'Zobraziť inštitúcie'}}</a>}
 @else{
 @if(active){<div class="row wrap clarification-choices">
 @if(active.presentation?.continuing===false){<button type="button" class="button secondary" (click)="answer('Hľadám si prácu')">Hľadám si prácu</button><button type="button" class="button secondary" (click)="answer('Už pracujem')">Už pracujem</button>}
 @else{<button type="button" class="button secondary" (click)="answer('Nepokračujem')">Nepokračujem v štúdiu</button><button type="button" class="button secondary" (click)="answer('Pokračujem na vysokú školu')">Pokračujem na vysokú školu</button>}
 </div>}
 <form class="stack" (ngSubmit)="submit()"><label class="sr-only" for="question">Tvoja situácia</label>
 <textarea id="question" name="question" [(ngModel)]="question" maxlength="4000" [rows]="active?3:7" [placeholder]="active?'Tvoja odpoveď…':'Opíš svoju situáciu…'"></textarea>
 <button class="button" [disabled]="!question.trim()">Opýtať sa</button></form>}</section>`,
 styles:[`.ask{max-width:960px;margin:auto;padding-top:clamp(50px,10vh,110px)}.ask .button{align-self:flex-start}.ask .paper{margin-bottom:24px}.ask h2{font-size:22px}.clarification-choices{margin-bottom:18px;gap:10px}`]})
export class AskPage {
 readonly store=inject(ClearifyStore); private router=inject(Router);
 private params=toSignal(inject(ActivatedRoute).queryParamMap); question='';
 get active(){const chat=this.store.conversation(this.params()?.get('chat')||'');return chat?.presentation?.phase==='clarify'?chat:undefined;}
 get clarification(){return this.active?.messages.at(-1)?.text||SECONDARY_QUESTION;}
 answer(text:string){this.question=text;this.submit();}
 submit(){
   const text=this.question.trim();if(!text)return;
   if(this.active){
     const id=this.active.id;this.store.send(id,text);this.question='';
     if(this.store.conversation(id)?.presentation?.phase==='ready'){
       this.store.chatOpen.set(false);void this.router.navigate(['/user/results'],{queryParams:{chat:id}});
     }
     return;
   }
   if(isSecondaryPrompt(text)){
     const id=this.store.chat.createPresentation(text,{kind:'secondary',phase:'clarify'});
     this.question='';this.store.chatOpen.set(false);
     void this.router.navigate(['/user/ask'],{queryParams:{chat:id}});return;
   }
   const id=this.store.createConversation(text);void this.router.navigate(['/user/results'],{queryParams:{chat:id}});
 }
}
