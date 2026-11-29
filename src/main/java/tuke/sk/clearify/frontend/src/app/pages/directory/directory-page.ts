import { Component, inject } from '@angular/core';
import { RouterLink, ActivatedRoute } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { ClearifyStore } from '../../services/clearify.store';
import { categories } from '../../services/directory';
import { InstitutionTheme } from '../../components/institution-theme/institution-theme';
@Component({selector:'app-directory-page',imports:[RouterLink,InstitutionTheme],template:`
 <section class="content-page"><h1>Nájdi informácie</h1><nav class="catalog-filters" aria-label="Kategórie">
 <a routerLink="/user/info" [queryParams]="{chat:chatId}">Všetky</a>@for(category of categories;track category.id){<a routerLink="/user/info" [queryParams]="{category:category.id,chat:chatId}">{{category.label}}</a>}</nav>
 <div class="institution-grid">@for(branch of branches;track branch.id){
 <a class="institution-card" [appInstitutionTheme]="branch.category" [routerLink]="['/user/place',branch.id]" [queryParams]="{chat:chatId}">
 <span class="badge">{{branch.category}}</span><h2>{{branch.name}}</h2><p>{{branch.branch}}</p><span class="card-action">Zobraziť informácie</span></a>
 }@empty{<p>V tejto kategórii zatiaľ nie sú inštitúcie.</p>}</div></section>`})
export class DirectoryPage { readonly store=inject(ClearifyStore); readonly categories=categories;
 private params=toSignal(inject(ActivatedRoute).queryParamMap);
 get chatId(){return this.params()?.get('chat')||undefined;}
 get branches(){const category=categories.find((item)=>item.id===this.params()?.get('category'));return this.store.branches().filter((item)=>!category || item.category===category.label);}
}
