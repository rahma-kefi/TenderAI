import { Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { KeycloakService } from 'keycloak-angular';

// PrimeNG Modules
import { TableModule } from 'primeng/table';
import { TagModule } from 'primeng/tag';
import { ButtonModule } from 'primeng/button';
import { ToastModule } from 'primeng/toast';
import { ToolbarModule } from 'primeng/toolbar';
import { MessageService } from 'primeng/api';

// App
import { AppelOffresService } from '../../services/appel-offres.service';
import { AppelOffres } from '../../models/appel-offres.model';

@Component({
  selector: 'app-accueil',
  standalone: true,
  imports: [
    CommonModule,
    TableModule,
    TagModule,
    ButtonModule,
    ToastModule,
    ToolbarModule,
  ],
  providers: [MessageService],
  templateUrl: './accueil.component.html',
  styleUrl: './accueil.component.scss'
})
export class AccueilComponent implements OnInit {

  private keycloak = inject(KeycloakService);
  private appelOffresService = inject(AppelOffresService);

  /** Nom de l'utilisateur connecté (lu depuis le token Keycloak) */
  username: string = '';

  /** Rôles de l'utilisateur connecté */
  roles: string[] = [];

  /** Liste des appels d'offres récupérés depuis le backend */
  appelOffres: AppelOffres[] = [];

  /** Indique si le chargement initial est en cours */
  loading: boolean = true;

  ngOnInit(): void {
    // Récupérer le nom et les rôles de l'utilisateur connecté
    this.username = this.keycloak.getUsername();
    this.roles = this.keycloak.getUserRoles();

    // Charger la liste des appels d'offres
    this.appelOffresService.getAll().subscribe({
      next: (data) => {
        this.appelOffres = data;
        this.loading = false;
      },
      error: () => {
        this.loading = false;
      }
    });
  }

  /**
   * Retourne la sévérité PrimeNG du Tag selon le statut de l'appel d'offres.
   */
  getSeverity(statut: string): 'success' | 'info' | 'warning' | 'danger' | 'secondary' {
    switch (statut) {
      case 'PUBLIE':       return 'success';
      case 'EN_COURS':     return 'info';
      case 'ANALYSE_IA':   return 'warning';
      case 'CLOS':         return 'danger';
      default:             return 'secondary';
    }
  }

  /**
   * Déclenche l'extraction IA pour un appel d'offres.
   * Réservé au rôle CHEF_PROJET.
   */
  lancerExtraction(ao: AppelOffres): void {
    ao.statut = 'ANALYSE_IA';
    this.appelOffresService.extraire(ao.id).subscribe({
      next: (res) => {
        console.log(`Extraction terminée : ${res.exigencesCreees} exigences, ${res.jalonsCreees} jalons`);
        ao.statut = 'ANALYSE_TERMINEE';
      },
      error: () => {
        ao.statut = 'ERREUR';
      }
    });
  }

  /** Déconnexion de l'utilisateur via Keycloak */
  logout(): void {
    this.keycloak.logout(window.location.origin);
  }

  /** Vérifie si l'utilisateur est Chef de Projet */
  get isChefProjet(): boolean {
    return this.roles.includes('CHEF_PROJET');
  }
}
