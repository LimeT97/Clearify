import { Component, ElementRef, afterRenderEffect, computed, inject, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { NavigationEnd, Router } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { filter, map } from 'rxjs';
import { ClearifyStore } from '../../services/clearify.store';
@Component({selector:'app-floating-chat',imports:[FormsModule],templateUrl:'./floating-chat.html',styleUrl:'./floating-chat.css'})
export class FloatingChat {
 readonly store=inject(ClearifyStore);private router=inject(Router);
 private url=toSignal(this.router.events.pipe(filter((event)=>event instanceof NavigationEnd),map(()=>this.router.url)),{initialValue:this.router.url});
 readonly historyOpen=signal(false);private selected=signal('');private following=true;private lastChat='';
 private messages=viewChild<ElementRef<HTMLElement>>('messageList');private launcher=viewChild<ElementRef<HTMLButtonElement>>('launcher');
 readonly visible=computed(()=>this.url().startsWith('/user'));
 readonly chat=computed(()=>{const id=this.router.parseUrl(this.url()).queryParams['chat']||this.selected()||this.store.chats()[0]?.id;return id?this.store.conversation(id):undefined;});
 readonly placeId=computed(()=>{const segments=this.router.parseUrl(this.url()).root.children['primary']?.segments;return segments?.[1]?.path==='place'?segments[2]?.path:undefined;});
 readonly procedureId=computed(()=>this.router.parseUrl(this.url()).queryParams['procedure'] as string|undefined);
 private draftText=signal<Record<string,string>>({});
 get draft(){return this.draftText()[this.chat()?.id||'new']||'';}set draft(value:string){this.draftText.update((drafts)=>({...drafts,[this.chat()?.id||'new']:value}));}
 constructor(){afterRenderEffect(()=>{const chat=this.chat();const tail=chat?.messages.at(-1)?.text;const open=this.store.chatOpen();const element=this.messages()?.nativeElement;
   if(chat?.id!==this.lastChat){this.lastChat=chat?.id||'';this.following=true;}if(open&&element&&this.following){element.scrollTop=element.scrollHeight;} });}
 scrolled(){const element=this.messages()?.nativeElement;if(element)this.following=element.scrollHeight-element.scrollTop-element.clientHeight<64;}
 close(){this.store.chatOpen.set(false);this.historyOpen.set(false);this.launcher()?.nativeElement.focus();}
 toggle(){if(this.store.chatOpen())this.close();else this.store.chatOpen.set(true);}
 send(){const text=this.draft.trim();if(!text||this.store.chatBusy()[this.chat()?.id||''])return;this.following=true;const chat=this.chat();
   if(chat)this.store.send(chat.id,text,this.placeId(),this.procedureId());else{const id=this.store.createConversation(text,this.placeId(),this.procedureId());void this.router.navigate(['/user/results'],{queryParams:{chat:id}});}this.draft='';}
 onEnter(event:Event){if(event instanceof KeyboardEvent&&!event.shiftKey&&!event.isComposing){event.preventDefault();this.send();}}
 resume(id:string){this.selected.set(id);this.historyOpen.set(false);void this.router.navigate(['/user/results'],{queryParams:{chat:id}});}
 startNew(){this.historyOpen.set(false);this.store.chatOpen.set(false);void this.router.navigate(['/user/ask']);}
}
