import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Brand } from '../../components/brand/brand';
import { ClearifyStore } from '../../services/clearify.store';
import { Role } from '../../services/mvp.models';
@Component({selector:'app-access-page',imports:[FormsModule,Brand],template:`
 <section class="content-page access"><app-brand [large]="true" /><h1>Vitaj v Clearify</h1>
 <p>Nájdi ďalší krok pre svoju situáciu.</p>
 <div class="stack"><button class="button" (click)="enter('GUEST')">Pokračovať ako hosť</button>
 <button class="button secondary" (click)="enter('USER')">Používateľ</button>
 <label>Zástupca inštitúcie <select [(ngModel)]="representativeId">
 @for(account of store.state().representatives;track account.id){<option [value]="account.id">{{account.name}}</option>}
 </select></label><button class="button secondary" [disabled]="!representativeId" (click)="enter('REPRESENTATIVE')">Spravovať inštitúciu</button>
 <button class="text-link" (click)="enter('ADMIN')">Správa platformy</button></div>
 <p class="small-note">Lokálny výber prístupu. Prihlásenie účtom ešte nie je zapojené.</p></section>`,
 styles:[`.access {max-width:600px;margin:auto;padding-top:70px}.access h1{margin-top:32px}.stack{gap:18px}.small-note{margin-top:24px}`]})
export class AccessPage {
 readonly store=inject(ClearifyStore); private router=inject(Router);
 representativeId=this.store.state().representatives[0]?.id || '';
 enter(role:Role){this.store.login(role,this.representativeId);void this.router.navigateByUrl(role==='ADMIN'?'/admin':role==='REPRESENTATIVE'?'/representative':'/user/ask');}
}
