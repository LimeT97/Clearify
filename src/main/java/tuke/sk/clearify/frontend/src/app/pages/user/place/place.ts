import { Component, inject } from '@angular/core';
import { ActivatedRoute, RouterLink, Router } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { ClearifyStore } from '../../../services/clearify.store';
import { InstitutionTheme } from '../../../components/institution-theme/institution-theme';
import { FeedbackPanel } from '../../../components/feedback-panel/feedback-panel';
import { Provenance } from '../../../components/provenance/provenance';
import { published } from '../../../services/content-policy';
@Component({selector:'app-place-page',imports:[RouterLink,InstitutionTheme,FeedbackPanel,Provenance],templateUrl:'./place.html',styleUrl:'./place.css'})
export class PlacePage {readonly store=inject(ClearifyStore);private route=inject(ActivatedRoute);private params=toSignal(this.route.paramMap);private query=toSignal(this.route.queryParamMap);
 private router=inject(Router);
 select(id:string){if(this.procedures.some((item)=>item.id===id))void this.router.navigate([],{relativeTo:this.route,queryParams:{procedure:id},queryParamsHandling:'merge'});}
 tab:'procedures'|'faq'|'reviews'='procedures';
 get place(){return this.store.branch(this.params()?.get('id')||'');}
 get chat(){return this.store.conversation(this.query()?.get('chat')||'');}
 get selected(){const id=this.query()?.get('procedure');return this.procedures.find((item)=>item.id===id);}
 get invalidSelection(){return !!this.query()?.get('procedure')&&!this.selected;}
 get procedures(){const all=this.store.content.procedures(this.place?.id);const selected=this.query()?.get('procedure');return all.sort((a,b)=>Number(b.id===selected)-Number(a.id===selected));}
 get facts(){return this.store.state().facts.filter((fact)=>fact.institutionId===this.place?.id&&published(fact)&&fact.field==='general');}
 source(id:string){return this.store.state().sources.find((source)=>source.id===id);}
 sourceName(id:string){return this.store.state().sources.find((source)=>source.id===id)?.name || 'Zdroj nie je dostupný';}
}
