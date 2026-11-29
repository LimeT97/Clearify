import { Component, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { ClearifyStore } from '../../../services/clearify.store';
@Component({selector:'app-results-page',imports:[RouterLink],templateUrl:'./results.html'})
export class ResultsPage {readonly store=inject(ClearifyStore);private params=toSignal(inject(ActivatedRoute).queryParamMap);
 get chat(){return this.store.conversation(this.params()?.get('chat')||'');}
 get current(){return this.chat?this.store.chat.latest(this.chat.id):undefined;}
 get attempt(){return this.chat?.messages.filter((message)=>message.role==='assistant').at(-1);}
}
