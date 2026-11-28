import { Component, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';

@Component({
  selector: 'app-root',
  standalone: true,
  templateUrl: './app.html'
})
export class App {
  readonly applicationName = signal('Clearify');
  readonly backendStatus = signal('Connecting to the backend...');

  constructor() {
    inject(HttpClient).get<{ application: string; status: string }>('/api/status').subscribe({
      next: (response) => {
        this.applicationName.set(response.application);
        this.backendStatus.set(`Backend status: ${response.status}`);
      },
      error: () => this.backendStatus.set('Backend unavailable. Check the backend container logs.')
    });
  }
}
