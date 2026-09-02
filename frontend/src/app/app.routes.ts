import { Routes } from '@angular/router';
import { AuthGuard } from './guards/auth.guard';


export const routes: Routes = [

  // Groupe AUTH — login
  {
    path: 'login',
    loadComponent: () => import('./layouts/auth-layout/auth-layout.component').then(m => m.AuthLayoutComponent),
    children: [
      {
        path: '',
        loadComponent: () => import('./auth/login/login.component').then(m => m.LoginComponent)
      }
    ]
  },

  // inscription
  {
    path: 'inscription',
    loadComponent: () => import('./layouts/auth-layout/auth-layout.component').then(m => m.AuthLayoutComponent),
    children: [
      {
        path: '',
        loadComponent: () => import('./auth/inscription/inscription.component').then(m => m.InscriptionComponent)
      }
    ]
  },

  // layout avec navbar
  // Toutes ces routes nécessitent une authentification (AuthGuard)
  {
    path: '',
    // Chargement paresseux du layout applicatif (navbar incluse)
    loadComponent: () => import('./layouts/app-layout/app-layout.component').then(m => m.AppLayoutComponent),
    // AuthGuard protège tout le groupe : si non connecté → redirection vers /login
    canActivate: [AuthGuard],
    children: [
      {
        // Page d'accueil : liste des appels d'offres
        path: '',
        loadComponent: () => import('./pages/accueil/accueil.component').then(m => m.AccueilComponent),
        pathMatch: 'full'
      },
      {
        // Liste complète des appels d'offres avec filtres
        path: 'appels-offres',
        loadComponent: () => import('./pages/ao/ao-list/ao-list.component').then(m => m.AoListComponent),
        pathMatch: 'full'
      },
      {
        // Formulaire de création d'un nouvel appel d'offres
        path: 'appels-offres/nouveau',
        loadComponent: () => import('./pages/ao/ao-create/ao-create.component').then(m => m.AoCreateComponent)
      },
      {
        // Détail d'un appel d'offres (exigences, jalons, matrice IA…)
        path: 'appels-offres/:id',
        loadComponent: () => import('./pages/ao/ao-detail/AppelOffresDetailComponent').then(m => m.AppelOffresDetailComponent)
      },
      {
        // Route admin : AuthGuard vérifie isAuthenticated + rôle ADMIN
        path: 'admin/demandes',
        data: { roles: ['ADMIN'] },
        loadComponent: () => import('./pages/admin-demandes/admin-demandes.component').then(m => m.AdminDemandesComponent)
      },
      {
        // Route admin : gestion du profil capacitaire de l'entreprise
        // (postes, employés, compétences, certificats, domaines)
        // Ces données alimentent le service IA pour la matrice de conformité
        path: 'admin/employes',
        data: { roles: ['ADMIN'] },
        loadComponent: () => import('./pages/admin-employes/admin-employes.component').then(m => m.AdminEmployesComponent)
      },
      {
        path: 'clients',
        loadComponent: () => import('./pages/clients/clients.component').then(m => m.ClientsComponent)
      },
      {
        path: 'admin/activites',
        data: { roles: ['ADMIN'] },
        loadComponent: () => import('./pages/admin-activites/admin-activites.component').then(m => m.AdminActivitesComponent)
      },
      // Wildcard à l'intérieur du layout applicatif
      {
        path: '**',
        redirectTo: ''
      }
    ]
  }
];
