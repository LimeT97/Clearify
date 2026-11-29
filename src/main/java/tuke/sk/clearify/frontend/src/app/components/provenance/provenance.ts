import { Component, inject, input } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ClearifyStore } from '../../services/clearify.store';
import { Fact, Procedure } from '../../services/mvp.models';
import { evidence, verified, revision } from '../../services/content-policy';
@Component({selector:'app-provenance',imports:[DatePipe,FormsModule],template:`<div class="provenance">
 <span class="verification-tag" [class.verified]="isVerified">{{isVerified?'Overené':'Neoverené'}}</span>
 <span>Dátum overenia: {{isVerified?(item().reviewedAt|date:'dd.MM.yyyy'):'—'}}</span>
 <span>Overil: {{isVerified?item().reviewer:'—'}}</span>
 @for(source of sources;track source.id){<span>@if(source.url){<a [href]="source.url" target="_blank" rel="noopener noreferrer">{{source.name}}</a>}
 @else{Zdroj: {{source.kind==='demo'?'Podklad postupu':source.name}}} · Publikované: {{source.publishedAt?(source.publishedAt|date:'dd.MM.yyyy'):'Neznámy dátum'}}</span>}
 @if(store.account().role!=='GUEST'){<details><summary>Nahlásiť informáciu</summary><form class="row wrap" (ngSubmit)="report()">
 <input name="reason" [(ngModel)]="reason" maxlength="500" aria-label="Dôvod nahlásenia" placeholder="Čo je nesprávne?" />
 <button class="button secondary" [disabled]="!reason.trim()">Odoslať podnet</button></form>@if(sent){<p role="status">Podnet bol uložený k revízii {{revision(item())}}.</p>}</details>}
 </div>`,styles:[`.verification-tag{align-self:flex-start;padding:3px 9px;border-radius:4px;background:var(--primary-soft);font-weight:700}.verified{background:#ddf2da}`]})
export class Provenance {readonly store=inject(ClearifyStore);item=input.required<Fact|Procedure>();kind=input<'fact'|'procedure'>('fact');reason='';sent=false;revision=revision;
 get isVerified(){return verified(this.item());}get sources(){const ids=evidence(this.item());return this.store.state().sources.filter((source)=>ids.includes(source.id));}
 report(){this.sent=this.store.feedback.report(this.kind(),this.item().id,this.reason);if(this.sent)this.reason='';}
}
