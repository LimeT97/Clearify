import {
  Component,
  ElementRef,
  afterRenderEffect,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { NavigationEnd, Router } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { filter, map } from 'rxjs';
import { MvpStore } from '../../services/mvp.store';

@Component({
  selector: 'app-floating-chat',
  imports: [FormsModule],
  templateUrl: './floating-chat.html',
  styleUrl: './floating-chat.css',
})
export class FloatingChat {
  readonly store = inject(MvpStore);
  private router = inject(Router);
  private url = toSignal(
    this.router.events.pipe(
      filter((e) => e instanceof NavigationEnd),
      map(() => this.router.url),
    ),
    { initialValue: this.router.url },
  );
  private selectedId = signal('');
  private newConversation = signal(false);
  readonly historyOpen = signal(false);
  private drafts = signal<Record<string, string>>({});
  private messageList = viewChild<ElementRef<HTMLElement>>('messageList');
  private composer = viewChild<ElementRef<HTMLTextAreaElement>>('composer');
  private launcher = viewChild<ElementRef<HTMLButtonElement>>('launcher');
  readonly visible = computed(() => this.url().startsWith('/user'));
  readonly routeChatId = computed(
    () => this.router.parseUrl(this.url()).queryParams['chat'] as string | undefined,
  );
  readonly chat = computed(() => {
    const routed = this.routeChatId();
    const id =
      routed || (this.newConversation() ? '' : this.selectedId() || this.store.chats()[0]?.id);
    return id ? this.store.conversation(id) : undefined;
  });
  readonly placeId = computed(() => {
    const segments = this.router.parseUrl(this.url()).root.children['primary']?.segments;
    return segments?.[0]?.path === 'user' && segments?.[1]?.path === 'place'
      ? segments[2]?.path
      : undefined;
  });
  readonly place = computed(() =>
    this.store.state().institutions.find((i) => i.id === this.placeId()),
  );
  readonly needsClarification = computed(
    () => !this.chat()?.ai && this.chat()?.scenario === 'bachelor' && this.chat()?.continuing === null,
  );
  get draft() {
    return this.drafts()[this.chat()?.id || 'new'] || '';
  }
  set draft(value: string) {
    this.drafts.update((d) => ({ ...d, [this.chat()?.id || 'new']: value }));
  }
  constructor() {
    afterRenderEffect(() => {
      const count = this.chat()?.messages.map((message) => message.text).join('').length;
      const element = this.messageList()?.nativeElement;
      if (this.store.chatOpen() && count && element) element.scrollTop = element.scrollHeight;
    });
    afterRenderEffect(() => {
      if (this.store.chatOpen() && !this.historyOpen()) this.composer()?.nativeElement.focus();
    });
  }
  toggle() {
    if (this.store.chatOpen()) this.close();
    else this.store.chatOpen.set(true);
  }
  close() {
    this.store.chatOpen.set(false);
    this.historyOpen.set(false);
    this.launcher()?.nativeElement.focus();
  }
  send() {
    const text = this.draft.trim();
    if (!text || this.store.chatBusy()[this.chat()?.id || '']) return;
    const chat = this.chat();
    this.draft = '';
    if (chat) this.store.send(chat.id, text, this.placeId());
    else {
      const id = this.store.createConversation(text, this.placeId());
      this.selectedId.set(id);
      this.newConversation.set(false);
      void this.router.navigate(['/user/results'], { queryParams: { chat: id } });
    }
  }
  onEnter(event: Event) {
    if (event instanceof KeyboardEvent && !event.shiftKey && !event.isComposing) {
      event.preventDefault();
      this.send();
    }
  }
  choose(value: boolean) {
    const chat = this.chat();
    if (chat)
      this.store.send(
        chat.id,
        value ? 'Áno, pokračujem v štúdiu.' : 'Nie, nepokračujem v štúdiu.',
        this.placeId(),
      );
  }
  startNew() {
    this.selectedId.set('');
    this.newConversation.set(true);
    this.historyOpen.set(false);
    void this.router.navigate(['/user/ask']);
  }
  resume(id: string) {
    this.selectedId.set(id);
    this.newConversation.set(false);
    this.historyOpen.set(false);
    void this.router.navigate(['/user/results'], { queryParams: { chat: id } });
  }
}
