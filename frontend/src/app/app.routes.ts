import { Routes } from '@angular/router';
import { AuthGuard } from './guards/auth.guard';

export const routes: Routes = [
  {
    path: 'login',
    loadComponent: () => import('./login/login.component').then(m => m.LoginComponent)
  },
  {
    // Route publique : pas de canActivate, accessible sans JWT
    path: 'inscription',
    loadComponent: () => import('./pages/inscription/inscription.component').then(m => m.InscriptionComponent)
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
    // Route admin : AuthGuard vérifie isAuthenticated + role ADMIN
    path: 'admin/demandes',
    canActivate: [AuthGuard],
    data: { roles: ['ADMIN'] },
    loadComponent: () => import('./pages/admin-demandes/admin-demandes.component').then(m => m.AdminDemandesComponent)
  },
  {
    path: '**',
    redirectTo: ''
  }
];

