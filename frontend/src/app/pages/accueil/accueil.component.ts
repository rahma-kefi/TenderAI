import { Component, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterModule } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { firstValueFrom } from 'rxjs';

import { AppelOffresService } from '../../services/appel-offres.service';
import { AppelOffres } from '../../models/appel-offres.model';
import { MessageService } from 'primeng/api';

import { TableModule } from 'primeng/table';
import { ButtonModule } from 'primeng/button';
import { TagModule } from 'primeng/tag';
import { ToastModule } from 'primeng/toast';
import { TooltipModule } from 'primeng/tooltip';
import { CountByStatutPipe } from '../../pipes/count-by-statut.pipe';

@Component({
  selector: 'app-accueil',
  standalone: true,
  imports: [
    CommonModule,
    RouterModule,
    TableModule,
    ButtonModule,
    TagModule,
    ToastModule,
    TooltipModule,
    CountByStatutPipe
  ],
  providers: [MessageService],
  templateUrl: './accueil.component.html',
  styleUrls: ['./accueil.component.css']
})
export class AccueilComponent implements OnInit {
  appelOffres: AppelOffres[] = [];
  loading = true;
  username = '';
  isChefProjet = signal(false);
  isAdmin = signal(false);
  isCommercial=signal(false);

  constructor(
    private aoService: AppelOffresService,
    private authService: AuthService,
    private router: Router,
    private messageService: MessageService
  ) {}

  ngOnInit(): void {
    this.authService.user$.subscribe(user => {
      if (user) {
        this.username = user.username;
        this.isChefProjet.set(user.roles.includes('CHEF_PROJET'));
        this.isAdmin.set(user.roles.includes('ADMIN'));
        this.isCommercial.set(user.roles.includes('COMMERCIAL'));
      }
    })
    this.chargerListe();
  }

  async chargerListe() {
    this.loading = true;
    try {
      this.appelOffres = await firstValueFrom(this.aoService.getAll());
    } catch {
      this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible de charger les données.' });
    } finally {
      this.loading = false;
    }
  }

  voirDetail(ao: AppelOffres) {
    this.router.navigate(['/appels-offres', ao.idAppelOffres]);
  }

  nouveau() {
    this.router.navigate(['/appels-offres/nouveau']);
  }

  lancerExtraction(ao: AppelOffres) {
    this.messageService.add({ severity: 'info', summary: 'IA en cours...', detail: 'L\'extraction a été lancée pour : ' + ao.reference });
    this.aoService.extraire(ao.idAppelOffres).subscribe({
      next: (res) => {
        this.messageService.add({ severity: 'success', summary: 'Extraction terminée', detail: `${res.exigencesCreees} exigences et ${res.jalonsCreees} jalons extraits.` });
        this.chargerListe();
      },
      error: (err) => {
        const detail = err?.error?.message ?? err?.error?.detail ?? err?.message ?? 'L\'extraction a échoué.';
        this.messageService.add({ severity: 'error', summary: 'Erreur IA', detail });
        this.chargerListe();
      }
    });
  }

  getSeverity(statut: string): "success" | "info" | "warning" | "danger" | "secondary" | "contrast" {
    switch (statut) {
      case 'VLD': return 'success';
      case 'ANA': return 'success';
      case 'ENC': return 'info';
      case 'TEL': return 'warning';
      case 'ERREUR': return 'danger';
      default: return 'secondary';
    }
  }

  logout() {
    this.authService.logout();
  }
}