import { ChangeDetectorRef, Component, ElementRef, inject, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ClearifyStore } from '../../services/clearify.store';
import { BACHELOR_QUESTION, isSecondaryPrompt } from '../../services/presentation-scenarios';
@Component({selector:'app-common-problems',imports:[FormsModule],template:`<section class="content-page"><h1>Časté problémy</h1>
 <div class="stack">@for(question of questions;track question){<button class="paper text-link" (click)="ask(question)">{{question}}</button>}</div>
 <dialog #clarification aria-labelledby="clarification-title"><form class="stack" (ngSubmit)="continue()">
 <h2 id="clarification-title">Čo plánuješ po bakalárovi?</h2>
 <label>Tvoja vysoká škola<input name="school" [(ngModel)]="school" maxlength="200" required /></label>
 <label>Tvoja fakulta<input name="faculty" [value]="faculty" (input)="setFaculty($any($event.target).value)" maxlength="200" required /></label>
 <label>Pokračuješ na II. stupni?<select aria-label="Pokračuješ na II. stupni?" name="continuing" [(ngModel)]="continuing"><option value="yes">Áno, pokračujem</option><option value="no">Nie, nepokračujem</option></select></label>
 @if(continuing==='no'){<label class="row"><input type="checkbox" name="noOtherPayer" [(ngModel)]="noOtherPayer" /> Nemám zamestnanie ani iného platiteľa poistného a nie som SZČO</label>}
 <div class="row wrap"><button class="button" [disabled]="!school.trim()||!faculty.trim()">Zobraziť moje kroky</button><button type="button" class="text-link" (click)="dialog()?.nativeElement?.close()">Zrušiť</button></div>
 </form></dialog></section>`,styles:[`
 dialog{border:1px solid var(--border);border-radius:12px;background:white;color:var(--ink);width:min(620px,calc(100% - 32px));max-height:90dvh;overflow:auto;padding:30px}
 dialog::backdrop{background:rgb(0 0 0 / .35)}dialog label{display:grid;gap:8px}dialog .row{display:flex}input[type=checkbox]{flex-shrink:0;width:18px}dialog h2{font-size:26px}
 `]})
export class CommonProblemsPage {
 private changeDetector=inject(ChangeDetectorRef);
 private store=inject(ClearifyStore);private router=inject(Router);
 readonly dialog=viewChild<ElementRef<HTMLDialogElement>>('clarification');
 questions=['Skončil som strednú školu.',BACHELOR_QUESTION,'Čo treba vybaviť po narodení dieťaťa?'];
 school='Technická univerzita v Košiciach';faculty='Fakulta elektrotechniky a informatiky';continuing='yes';noOtherPayer=true;
 ask(text:string){
   if(text===BACHELOR_QUESTION){this.dialog()?.nativeElement.showModal();return;}
   if(isSecondaryPrompt(text)){
     const id=this.store.chat.createPresentation(text,{kind:'secondary',phase:'clarify'});
     this.store.chatOpen.set(false);void this.router.navigate(['/user/ask'],{queryParams:{chat:id}});return;
   }
   const id=this.store.createConversation(text);void this.router.navigate(['/user/results'],{queryParams:{chat:id}});
 }
 setFaculty(value:string){this.faculty=value;this.changeDetector.detectChanges();}
 continue(){
   if(!this.school.trim()||!this.faculty.trim())return;
   const id=this.store.chat.createPresentation(BACHELOR_QUESTION,{kind:'bachelor',phase:'ready',
     school:this.school.trim(),faculty:this.faculty.trim(),continuing:this.continuing==='yes',noOtherPayer:this.noOtherPayer});
   this.store.send(id,`Škola: ${this.school.trim()}. Fakulta: ${this.faculty.trim()}. ${this.continuing==='yes'?'Pokračujem na II. stupni.':'Nepokračujem v štúdiu.'} ${this.continuing==='no'&&this.noOtherPayer?'Nemám iného platiteľa poistného a nie som SZČO.':''}`);
   this.store.chatOpen.set(false);this.dialog()?.nativeElement.close();
   void this.router.navigate(['/user/results'],{queryParams:{chat:id}});
 }
}
