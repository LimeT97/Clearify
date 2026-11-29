import { FloatingChat } from '../../components/floating-chat/floating-chat';
import { Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Navigation } from '../../components/navigation/navigation';
import { Footer } from '../../components/footer/footer';
import { MvpStore } from '../../services/mvp.store';
@Component({
  selector: 'app-role-layout',
  imports: [RouterOutlet, Navigation, Footer, FloatingChat],
  templateUrl: './role-layout.html',
  styleUrl: './role-layout.css',
})
export class RoleLayout {
  store = inject(MvpStore);
}
