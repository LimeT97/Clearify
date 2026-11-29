import { ApplicationConfig, provideZonelessChangeDetection } from '@angular/core';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter, withInMemoryScrolling } from '@angular/router';
import { clearifyRoutes } from './clearify.routes';
export const appConfig: ApplicationConfig = {
  providers: [provideZonelessChangeDetection(), provideHttpClient(),
    provideRouter(clearifyRoutes, withInMemoryScrolling({ scrollPositionRestoration: 'enabled' }))],
};
