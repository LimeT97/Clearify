import { Component, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { InstitutionTheme } from '../../../components/institution-theme/institution-theme';
import { presentationEntries } from '../../../services/presentation-scenarios';
import { ClearifyStore } from '../../../services/clearify.store';
@Component({selector:'app-results-page',imports:[RouterLink,InstitutionTheme],templateUrl:'./results.html'})
export class ResultsPage {readonly store=inject(ClearifyStore);private params=toSignal(inject(ActivatedRoute).queryParamMap);
 get chat(){return this.store.conversation(this.params()?.get('chat')||'');}
 get entries(){return presentationEntries(this.chat?.presentation);}
 get current(){return this.chat?this.store.chat.latest(this.chat.id):undefined;}
 get attempt(){return this.chat?.messages.filter((message)=>message.role==='assistant').at(-1);}
}
