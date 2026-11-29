import { inject } from '@angular/core';
import { CanActivateFn, Router, Routes } from '@angular/router';
import { AppShell } from './layouts/app-shell/app-shell';
import { ClearifyStore } from './services/clearify.store';
const roleGuard = (roles: string[]): CanActivateFn => () => roles.includes(inject(ClearifyStore).account().role)
  || inject(Router).createUrlTree(['/login']);
export const clearifyRoutes: Routes = [
 { path:'login', loadComponent:()=>import('./pages/access/access-page').then((m)=>m.AccessPage) },
 { path:'user', component:AppShell, children:[
   {path:'',pathMatch:'full',redirectTo:'ask'},
   {path:'ask',loadComponent:()=>import('./pages/ask/ask-page').then((m)=>m.AskPage)},
   {path:'results',loadComponent:()=>import('./pages/user/results/results').then((m)=>m.ResultsPage)},
   {path:'place/:id',loadComponent:()=>import('./pages/user/place/place').then((m)=>m.PlacePage)},
   {path:'info',loadComponent:()=>import('./pages/directory/directory-page').then((m)=>m.DirectoryPage)},
   {path:'faq',loadComponent:()=>import('./pages/common-problems/common-problems-page').then((m)=>m.CommonProblemsPage)},
   {path:'profile',loadComponent:()=>import('./pages/profile/profile-page').then((m)=>m.ProfilePage)},
 ]},
 {path:'representative',component:AppShell,canActivate:[roleGuard(['REPRESENTATIVE','ADMIN'])],children:[
   {path:'',loadComponent:()=>import('./pages/management/management').then((m)=>m.Management)}]},
 {path:'admin',component:AppShell,canActivate:[roleGuard(['ADMIN'])],children:[
   {path:'',loadComponent:()=>import('./pages/management/management').then((m)=>m.Management)}]},
 {path:'',pathMatch:'full',redirectTo:'login'}, {path:'**',redirectTo:'user/ask'},
];
