import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ClearifyStore } from '../../services/clearify.store';
@Component({selector:'app-profile-page',imports:[RouterLink],template:`<section class="content-page"><h1>Tvoj profil</h1>
 <p>{{store.account().name}} · {{store.account().role}}</p><dl class="profile-fields">@for(field of fields;track field){<div><dt>{{field}}</dt><dd>PLACEHOLDER</dd></div>}</dl>
 <h2>Tvoje konverzácie</h2>@for(chat of store.chats();track chat.id){<div class="source-row row between">
 <a routerLink="/user/results" [queryParams]="{chat:chat.id}">{{chat.title}}</a><button class="text-link" (click)="store.chat.delete(chat.id)">Vymazať</button></div>}
 <h2>Aktivita</h2><p>{{ownReviews.length}} recenzií · reputácia {{reputation}}</p></section>`})
export class ProfilePage {readonly store=inject(ClearifyStore); fields=['Meno','Priezvisko','Adresa','Kontaktná adresa','Škola','Povolanie','Telefón','E-mail','Dátum narodenia'];
 get ownReviews(){return this.store.state().reviews.filter((review)=>review.accountId===this.store.account().id);}
 get reputation(){return this.ownReviews.reduce((total,review)=>total+Object.values(review.votes).reduce((sum,vote)=>sum+vote,0),0);}
}
