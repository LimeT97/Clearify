import { inject } from '@angular/core';
import { CanActivateFn, Router, Routes } from '@angular/router';
import { RoleLayout } from './layouts/role-layout/role-layout';
import { MvpStore } from './services/mvp.store';
const representativeGuard: CanActivateFn = () =>
  ['REPRESENTATIVE', 'ADMIN'].includes(inject(MvpStore).account().role) ||
  inject(Router).createUrlTree(['/login']);
const adminGuard: CanActivateFn = () =>
  inject(MvpStore).account().role === 'ADMIN' || inject(Router).createUrlTree(['/login']);
export const routes: Routes = [
  { path: 'login', loadComponent: () => import('./pages/login/login').then((m) => m.Login) },
  {
    path: 'representative',
    component: RoleLayout,
    canActivate: [representativeGuard],
    children: [
      {
        path: '',
        loadComponent: () => import('./pages/management/management').then((m) => m.Management),
      },
    ],
  },
  {
    path: 'admin',
    component: RoleLayout,
    canActivate: [adminGuard],
    children: [
      {
        path: '',
        loadComponent: () => import('./pages/management/management').then((m) => m.Management),
      },
    ],
  },
  {
    path: 'user',
    component: RoleLayout,
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'ask' },
      {
        path: 'ask',
        loadComponent: () => import('./pages/user/section1/section1').then((m) => m.AskPage),
      },
      {
        path: 'results',
        loadComponent: () => import('./pages/user/results/results').then((m) => m.ResultsPage),
      },
      {
        path: 'place/:id',
        loadComponent: () => import('./pages/user/place/place').then((m) => m.PlacePage),
      },
      {
        path: 'info',
        loadComponent: () => import('./pages/user/section2/section2').then((m) => m.InfoPage),
      },
      {
        path: 'faq',
        loadComponent: () => import('./pages/user/section3/section3').then((m) => m.FaqPage),
      },
      {
        path: 'profile',
        loadComponent: () => import('./pages/user/section4/section4').then((m) => m.ProfilePage),
      },
    ],
  },
  { path: '', pathMatch: 'full', redirectTo: 'login' },
  { path: '**', redirectTo: 'user/ask' },
];
