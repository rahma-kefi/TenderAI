import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';

import { TableModule } from 'primeng/table';
import { ButtonModule } from 'primeng/button';
import { TagModule } from 'primeng/tag';
import { ToastModule } from 'primeng/toast';
import { DialogModule } from 'primeng/dialog';
import { TooltipModule } from 'primeng/tooltip';
import { InputTextareaModule } from 'primeng/inputtextarea';
import { MessageService } from 'primeng/api';

import { DemandeInscriptionService } from '../../services/demande-inscription.service';
import { DemandeInscriptionResponse } from '../../models/demande-inscription.model';
import { CountByStatutValPipe } from '../../pipes/count-by-statut-val.pipe';
import { ChartModule } from 'primeng/chart';

@Component({
  selector: 'app-admin-demandes',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    TableModule,
    ButtonModule,
    TagModule,
    ToastModule,
    DialogModule,
    TooltipModule,
    InputTextareaModule,
    CountByStatutValPipe,
    ChartModule
  ],
  providers: [MessageService],
  templateUrl: './admin-demandes.component.html',
  styleUrls: ['./admin-demandes.component.css']
})
export class AdminDemandesComponent implements OnInit {
  demandes: DemandeInscriptionResponse[] = [];
  loading = true;

  // Dialog de rejet
  dialogVisible = false;
  demandeArejeter: DemandeInscriptionResponse | null = null;
  raisonRejet = '';
  rejetLoading = false;

  // Charts
  statutChartData: any;
  statutChartOptions: any;
  roleChartData: any;
  roleChartOptions: any;
  inscriptionsChartData: any;
  inscriptionsChartOptions: any;

  // Dialog voir raison
  raisonDialogVisible = false;
  demandeRaisonVisible: DemandeInscriptionResponse | null = null;

  constructor(
    private demandeService: DemandeInscriptionService,
    private messageService: MessageService
  ) {}

  ngOnInit(): void {
    this.charger();
  }

  async charger(): Promise<void> {
    this.loading = true;
    try {
      this.demandes = await firstValueFrom(this.demandeService.listerTout());
      this.updateChartsData();
    } catch {
      this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible de charger les demandes.' });
    } finally {
      this.loading = false;
    }
  }

  approuver(demande: DemandeInscriptionResponse): void {
    this.demandeService.approuver(demande.idDemande).pipe().subscribe({
      next: (updated) => {
        this.remplacerDemande(updated);
        this.updateChartsData();
        this.messageService.add({
          severity: 'success',
          summary: 'Compte créé',
          detail: `Le compte de ${demande.prenom} ${demande.nom} a été créé.`
        });
      },
      error: (err) => {
        const detail = err.error?.message ?? 'Erreur lors de la création du compte.';
        this.messageService.add({ severity: 'error', summary: 'Erreur', detail });
      }
    });
  }

  ouvrirDialogRejet(demande: DemandeInscriptionResponse): void {
    this.demandeArejeter = demande;
    this.raisonRejet = '';
    this.dialogVisible = true;
  }

  ouvrirDialogRaison(demande: DemandeInscriptionResponse): void {
    this.demandeRaisonVisible = demande;
    this.raisonDialogVisible = true;
  }

  confirmerRejet(): void {
    if (!this.demandeArejeter || !this.raisonRejet.trim()) return;
    this.rejetLoading = true;

    this.demandeService.rejeter(this.demandeArejeter.idDemande, this.raisonRejet.trim()).pipe().subscribe({
      next: (updated) => {
        this.remplacerDemande(updated);
        this.updateChartsData();
        this.dialogVisible = false;
        this.rejetLoading = false;
        this.messageService.add({
          severity: 'info',
          summary: 'Demande rejetée',
          detail: `La demande de ${this.demandeArejeter!.prenom} ${this.demandeArejeter!.nom} a été rejetée.`
        });
        this.demandeArejeter = null;
      },
      error: () => {
        this.rejetLoading = false;
        this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Erreur lors du rejet.' });
      }
    });
  }

  /** Remplace la demande dans la liste locale sans recharger tout */
  private remplacerDemande(updated: DemandeInscriptionResponse): void {
    const idx = this.demandes.findIndex(d => d.idDemande === updated.idDemande);
    if (idx !== -1) this.demandes[idx] = updated;
    this.demandes = [...this.demandes]; // déclenche la détection de changement
  }

  updateChartsData() {
    const countVal = this.demandes.filter(d => d.statutValidation === 'VAL').length;
    const countAtt = this.demandes.filter(d => d.statutValidation === 'ATT').length;
    const countRej = this.demandes.filter(d => d.statutValidation === 'REJ').length;

    this.statutChartData = {
      labels: ['Validées', 'En attente', 'Rejetées'],
      datasets: [{
        data: [countVal, countAtt, countRej],
        backgroundColor: ['#059669', '#ea580c', '#dc2626'],
        hoverBackgroundColor: ['#047857', '#c2410c', '#b91c1c'],
        borderWidth: 4,
        borderColor: '#ffffff'
      }]
    };

    this.statutChartOptions = {
      plugins: { 
        legend: { 
          position: 'bottom', 
          labels: { 
            usePointStyle: true,
            pointStyle: 'circle',
            boxWidth: 8,
            color: '#0f172a', 
            font: { family: 'Inter', size: 13, weight: '600' },
            padding: 24
          } 
        } 
      },
      cutout: '70%',
      layout: { padding: 10 },
      responsive: true,
      maintainAspectRatio: false
    };

    const countChef = this.demandes.filter(d => d.role === 'CHEF_PROJET').length;
    const countCom = this.demandes.filter(d => d.role === 'COMMERCIAL').length;

    this.roleChartData = {
      labels: ['Chef de Projet', 'Commercial'],
      datasets: [{
        label: 'Demandes par rôle',
        data: [countChef, countCom],
        backgroundColor: ['#1B3A9A', '#0f1f3d'],
        borderRadius: 4,
        barThickness: 35
      }]
    };

    this.roleChartOptions = {
      plugins: { legend: { display: false } },
      scales: {
        x: { 
          ticks: { color: '#475569', font: { family: 'Inter', size: 12, weight: '600' } }, 
          grid: { display: false },
          border: { display: true, color: '#e2e8f0' }
        },
        y: { 
          ticks: { color: '#475569', stepSize: 1, font: { family: 'Inter', size: 12 } }, 
          grid: { color: '#f1f5f9', drawBorder: false },
          border: { display: false }
        }
      },
      responsive: true,
      maintainAspectRatio: false
    };
  }

  getStatutSeverity(statut: string): 'success' | 'warning' | 'danger' | 'secondary' {
    switch (statut) {
      case 'VAL': return 'success';
      case 'ATT': return 'warning';
      case 'REJ': return 'danger';
      default:    return 'secondary';
    }
  }

  getStatutLabel(statut: string): string {
    switch (statut) {
      case 'ATT': return 'En attente';
      case 'VAL': return 'Validé';
      case 'REJ': return 'Rejeté';
      default:    return statut;
    }
  }

  getRoleLabel(role: string): string {
    return role === 'CHEF_PROJET' ? 'Chef de Projet' : 'Commercial';
  }
}
