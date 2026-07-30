import { Routes } from '@angular/router';
import { AuthGuard } from './guards/auth.guard';

export const routes: Routes = [
  {
    path: 'login',
    loadComponent: () => import('./pages/login/login.component').then(m => m.LoginComponent)
  },
  {
    path: '',
    canActivate: [AuthGuard],
    loadComponent: () => import('./pages/accueil/accueil.component').then(m => m.AccueilComponent)
  },
  {
    path: 'appels-offres/nouveau',
    canActivate: [AuthGuard],
    loadComponent: () => import('./pages/ao-create/ao-create.component').then(m => m.AoCreateComponent)
  },
  {
    path: 'appels-offres/:id',
    canActivate: [AuthGuard],
    loadComponent: () => import('./pages/ao-detail/AppelOffresDetailComponent').then(m => m.AppelOffresDetailComponent)
  },
  {
    path: '**',
    redirectTo: ''
  }
];
