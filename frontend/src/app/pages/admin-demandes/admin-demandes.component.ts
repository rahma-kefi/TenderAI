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
    CountByStatutValPipe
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
        this.messageService.add({
          severity: 'success',
          summary: 'Compte créé',
          detail: `Le compte de ${demande.prenom} ${demande.nom} a été créé. Un email a été envoyé à ${demande.email}.`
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
