import { ChangeDetectorRef, Component, inject, input } from '@angular/core';
import { ClearifyStore } from '../../services/clearify.store';
import { EMPTY_PREPARATION, PreparationData, PROFILE_FIELDS, PresentationEntry } from '../../services/presentation-scenarios';
@Component({selector:'app-preparation-form',imports:[],template:`
 <section class="preparation-form" aria-labelledby="form-title"><span class="eyebrow">TLAČIVO · PDF</span><h3 id="form-title">{{entry().formTitle}}</h3>
 <p class="small-note">Dostupné údaje doplníme do oficiálneho tlačiva. Zvyšné údaje skontroluj, doplň a podpíš. Dokument sa nikam neodosiela.</p>
 <div class="row wrap"><button class="button secondary" type="button" (click)="autofill()">Doplniť z profilu</button>
 <button class="button" type="button" [disabled]="exporting" (click)="exportPdf(false)">Exportovať PDF</button></div>
 @if(filled){<p role="status">Údaje z profilu sú doplnené. Pred použitím ich môžeš upraviť.</p>}
 <div class="form-fields">@for(field of fields;track field.key){<label>{{field.label}}
 <input [type]="field.type||'text'" [value]="value[field.key]" (input)="set(field.key,$any($event.target).value)" [name]="field.key" maxlength="300" />
 </label>}
 @if(entry().id==='university'){<label>Študijný program<input name="programme" [value]="value.programme" (input)="set('programme',$any($event.target).value)" maxlength="300" placeholder="Vyber program II. stupňa" /></label>}
 <label>PSČ<input name="postalCode" [value]="value.postalCode||''" (input)="set('postalCode',$any($event.target).value)" maxlength="6" inputmode="numeric" /></label>
 @if(entry().id==='university'){<label>Fakulta<input name="faculty" [value]="value.faculty||''" (input)="set('faculty',$any($event.target).value)" maxlength="200" /></label>}
 <label class="wide">Poznámka k žiadosti<textarea name="note" rows="3" [value]="value.note" (input)="set('note',$any($event.target).value)" maxlength="1500"></textarea></label></div>
 <p class="small-note">Rozpracované údaje zostávajú v tejto konverzácii aj po obnovení stránky.</p>
 <p class="small-note">Poznámka zostáva v konverzácii; do tlačiva sa dopĺňajú iba údaje, pre ktoré má príslušné polia.</p>
 @if(entry().id==='university'){<p class="small-note">PDF je vyplnený oficiálny vzor prihlášky na II. stupeň. TUKE vyžaduje dokončenie prihlášky elektronicky podľa pokynov fakulty.</p>}
 <div class="row wrap pdf-actions"><button class="button" type="button" [disabled]="exporting" (click)="exportPdf(false)">Stiahnuť vyplnené PDF</button>
 <button class="button secondary" type="button" [disabled]="exporting" (click)="exportPdf(true)">Vytlačiť PDF</button></div>
 @if(exporting){<p role="status">Pripravujem PDF…</p>}
 @if(exportError){<p role="alert">{{exportError}}</p>}
 @if(exported){<p role="status">{{exported}}</p>}
 <a [href]="entry().officialFormUrl" target="_blank" rel="noopener noreferrer">Otvoriť oficiálne tlačivo / elektronickú prihlášku ↗</a>
 </section>`,styles:[`
 .preparation-form{margin-top:28px;border:1px solid var(--border);border-radius:8px;padding:22px;background:var(--primary-soft)}
 .pdf-actions{margin:22px 0}.pdf-actions .button{font-size:15px}.form-fields{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:16px;margin:22px 0}.form-fields label{display:grid;gap:7px;font-size:15px;font-weight:600;min-width:0}
 .form-fields input,.form-fields textarea{width:100%;min-width:0;background:white}.wide{grid-column:1/-1}h3{font-size:21px}
 @media(max-width:600px){.form-fields{grid-template-columns:minmax(0,1fr)}.preparation-form{padding:16px}}
 `]})
export class PreparationForm {
 private store=inject(ClearifyStore);private changeDetector=inject(ChangeDetectorRef);entry=input.required<PresentationEntry>();chatId=input.required<string>();
 readonly fields=PROFILE_FIELDS;filled=false;exporting=false;exportError='';exported='';
 get value():PreparationData{return this.store.conversation(this.chatId())?.presentationForms?.[this.entry().id]??EMPTY_PREPARATION;}
 set(key:keyof PreparationData,text:string){this.store.savePresentationForm(this.chatId(),this.entry().id,{...this.value,[key]:text});}
 async exportPdf(print:boolean){
   if(this.exporting)return;
   // Open immediately in the click handler, before asynchronous work, to preserve popup permission.
   const preview=print?window.open('','_blank'):null;
   if(print&&!preview){this.exportError='Pre tlač povoľ nové okno alebo použi stiahnutie PDF.';return;}
   if(preview){preview.document.title='Pripravujem PDF';preview.document.body.textContent='Pripravujem vyplnené tlačivo…';}
   this.exporting=true;this.exportError='';this.exported='';
   try{
     const {applicationPdf}=await import('../../services/application-pdf');
     const bytes=await applicationPdf(this.entry(),{...this.value});
     const blob=new Blob([new Uint8Array(bytes)],{type:'application/pdf'});const url=URL.createObjectURL(blob);
     if(preview){
       preview.document.body.textContent='';preview.document.body.style.margin='0';
       const frame=preview.document.createElement('iframe');frame.title='Vyplnené tlačivo na tlač';frame.style.cssText='width:100vw;height:100vh;border:0';
       frame.addEventListener('load',()=>{setTimeout(()=>{try{frame.contentWindow?.focus();frame.contentWindow?.print();}catch{/* Native PDF toolbar still provides Print. */}},600);},{once:true});
       frame.src=url;preview.document.title='Vyplnené tlačivo – tlač';preview.document.body.appendChild(frame);
       this.exported='PDF je otvorené v novom okne. Tlač spustíš aj tlačidlom tlačiarne v prehliadači PDF.';
       const release=window.setInterval(()=>{if(preview.closed){URL.revokeObjectURL(url);window.clearInterval(release);}},1000);
     }else{
       const link=document.createElement('a');link.href=url;link.download=this.entry().id==='university'?'prihlaska-TUKE-II-stupen.pdf':this.entry().id==='insurance'?'oznamenie-VsZP.pdf':'ziadost-evidencia-uchadzacov.pdf';
       link.click();window.setTimeout(()=>URL.revokeObjectURL(url),60000);this.exported='Vyplnené PDF je pripravené na stiahnutie.';
     }
   }catch(error){preview?.close();this.exportError=error instanceof Error?error.message:'PDF sa nepodarilo pripraviť.';}
   finally{this.exporting=false;this.changeDetector.detectChanges();}
 }
 autofill(){const chat=this.store.conversation(this.chatId());this.store.savePresentationForm(this.chatId(),this.entry().id,
   {...this.value,...this.store.presentationProfile(),school:chat?.presentation?.school||this.store.presentationProfile().school,
     programme:this.value.programme,note:this.value.note,faculty:this.value.faculty||chat?.presentation?.faculty,postalCode:this.value.postalCode});this.filled=true;this.changeDetector.detectChanges();}
}
