import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { ClearifyStore } from '../../services/clearify.store';
import { PROFILE_FIELDS, PreparationData } from '../../services/presentation-scenarios';
@Component({selector:'app-profile-page',imports:[RouterLink,FormsModule],template:`<section class="content-page"><h1>Tvoj profil</h1>
 <p>{{store.account().name}} · {{store.account().role}}</p>
 <h2>Údaje pre formuláre</h2><p class="small-note">Predvyplnené údaje sú fiktívne. Zmeny sa ukladajú iba v tomto prehliadači.</p>
 <div class="profile-editor">@for(field of fields;track field.key){<label>{{field.label}}<input [type]="field.type||'text'" [name]="field.key" [ngModel]="store.presentationProfile()[field.key]" (ngModelChange)="save(field.key,$event)" maxlength="300" /></label>}</div>
 <h2>Tvoje konverzácie</h2>@for(chat of store.chats();track chat.id){<div class="source-row row between">
 <a routerLink="/user/results" [queryParams]="{chat:chat.id}">{{chat.title}}</a><button class="text-link" (click)="store.chat.delete(chat.id)">Vymazať</button></div>}
 <h2>Aktivita</h2><p>{{ownReviews.length}} recenzií · reputácia {{reputation}}</p></section>`,styles:[`
 .profile-editor{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:18px;max-width:900px;margin:24px 0 40px}.profile-editor label{display:grid;gap:7px;font-size:16px}.profile-editor input{width:100%;min-width:0}@media(max-width:600px){.profile-editor{grid-template-columns:minmax(0,1fr)}}
 `]})
export class ProfilePage {
 readonly store=inject(ClearifyStore);readonly fields=PROFILE_FIELDS;
 save(key:keyof PreparationData,value:string){this.store.savePresentationProfile({...this.store.presentationProfile(),[key]:value});}
 get ownReviews(){return this.store.state().reviews.filter((review)=>review.accountId===this.store.account().id);}
 get reputation(){return this.ownReviews.reduce((total,review)=>total+Object.values(review.votes).reduce((sum,vote)=>sum+vote,0),0);}
}
