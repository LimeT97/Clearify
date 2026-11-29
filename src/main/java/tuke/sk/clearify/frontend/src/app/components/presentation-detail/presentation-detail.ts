import { Component, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ClearifyStore } from '../../services/clearify.store';
import { PresentationEntry, PRESENTATION_CHECKED_AT } from '../../services/presentation-scenarios';
import { InstitutionTheme } from '../institution-theme/institution-theme';
import { PreparationForm } from '../preparation-form/preparation-form';
@Component({selector:'app-presentation-detail',imports:[RouterLink,InstitutionTheme,PreparationForm],template:`
 <section class="workspace-content" [appInstitutionTheme]="entry().category">
 <a class="back-link" routerLink="/user/results" [queryParams]="{chat:chatId()}">Späť na výsledky</a>
 <span class="badge">{{entry().category}}</span><h1>{{entry().name}}</h1><p>{{entry().branch}}</p>
 <div class="institution-layout"><nav class="detail-tabs" aria-label="Obsah pobočky"><button class="selected">Postup a dokumenty</button></nav>
 <div class="institution-main"><article class="procedure-card"><h2>{{entry().title}}</h2><p>{{entry().summary}}</p>
 <ol class="procedure-steps">@for(step of entry().steps;track $index){<li>{{step}}</li>}</ol>
 <section class="checklist"><h3>Čo si so sebou zobrať</h3><ul>@for(item of entry().checklist;track $index){<li>{{item}}</li>}</ul></section>
 <app-preparation-form [entry]="entry()" [chatId]="chatId()" />
 <div class="source-row"><h3>Zdroje postupu</h3>@for(source of entry().sources;track source.url){<p><a [href]="source.url" target="_blank" rel="noopener noreferrer">{{source.name}} ↗</a></p>}</div>
 </article></div>
 <aside class="paper branch-info"><h2>Informácie o pobočke</h2><dl class="branch-facts">
 <div><dt>Adresa</dt><dd>{{entry().address}}</dd></div>
 <div><dt>Kontakt</dt><dd>{{entry().contact}}
 @if(entry().contactPhone;as phone){<br /><a [href]="'tel:'+phone.replaceAll(' ','')">{{phone}}</a>}
 @if(entry().contactEmail;as email){<br /><a [href]="'mailto:'+email">{{email}}</a>}
 @if(entry().contactSourceUrl;as url){<br /><a class="small-note" [href]="url" target="_blank" rel="noopener noreferrer">Oficiálny kontaktný zoznam ↗</a>}
 </dd></div>
 <div><dt>Otváracie hodiny</dt><dd class="preserve-lines">{{entry().hours}}</dd></div>
 </dl><p class="small-note">Údaje z verejného webu · skontrolované {{checkedAt}}.</p>
 <a [href]="entry().locationUrl" target="_blank" rel="noopener noreferrer">Oficiálny web pracoviska ↗</a>
 <button class="button secondary" type="button" (click)="store.chatOpen.set(true)">Spýtať sa na podrobnosti</button>
 </aside></div></section>`,styleUrls:['../../pages/user/place/place.css'],styles:[`
 .branch-info .button{margin-top:24px;width:100%}.branch-info .small-note{margin-top:24px}.checklist h3{font-size:20px}.source-row{margin-top:26px;padding-top:20px;border-top:1px solid var(--border)}.source-row h3{font-size:18px}.source-row p{font-size:14px}
 `]})
export class PresentationDetail {
 readonly store=inject(ClearifyStore);entry=input.required<PresentationEntry>();chatId=input.required<string>();readonly checkedAt=PRESENTATION_CHECKED_AT;
}
