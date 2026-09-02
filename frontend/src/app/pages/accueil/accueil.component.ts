import { Component, OnInit, signal } from '@angular/core';
import { CommonModule, SlicePipe } from '@angular/common';
import { Router, RouterModule } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { firstValueFrom, take } from 'rxjs';

import { AppelOffresService } from '../../services/appel-offres.service';
import { AppelOffres } from '../../models/appel-offres.model';
import { MessageService } from 'primeng/api';

import { TableModule } from 'primeng/table';
import { ButtonModule } from 'primeng/button';
import { TagModule } from 'primeng/tag';
import { ToastModule } from 'primeng/toast';
import { TooltipModule } from 'primeng/tooltip';
import { CountByStatutPipe } from '../../pipes/count-by-statut.pipe';
import { ChartModule } from 'primeng/chart';
import { DialogModule } from 'primeng/dialog';

@Component({
  selector: 'app-accueil',
  standalone: true,
  imports: [
    CommonModule,
    RouterModule,
    SlicePipe,
    TableModule,
    ButtonModule,
    TagModule,
    ToastModule,
    TooltipModule,
    CountByStatutPipe,
    ChartModule,
    DialogModule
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

  statutChartData: any;
  statutChartOptions: any;

  evolutionChartData: any;
  evolutionChartOptions: any;

  top5ClientsChartData: any;
  top5ClientsChartOptions: any;

  chargeCreateurChartData: any;
  chargeCreateurChartOptions: any;

  progressBars: any[] = [];
  urgentCount = 0;
  showUrgentDialog = false;

  /** Liste des AO urgents avec le nombre de jours restants */
  get urgentAOs(): (AppelOffres & { joursRestants: number })[] {
    const now = new Date();
    return this.appelOffres
      .filter(a => {
        if (!a.dateLimiteReponse || a.statut === 'VLD') return false;
        const diff = (new Date(a.dateLimiteReponse).getTime() - now.getTime()) / (1000 * 60 * 60 * 24);
        return diff >= 0 && diff <= 7;
      })
      .map(a => ({
        ...a,
        joursRestants: Math.ceil(
          (new Date(a.dateLimiteReponse!).getTime() - now.getTime()) / (1000 * 60 * 60 * 24)
        )
      }))
      .sort((a, b) => a.joursRestants - b.joursRestants);
  }

  readonly RECENT_LIMIT = 5;

  get displayedAO(): AppelOffres[] {
    if (!this.isAdmin()) return this.appelOffres;
    return [...this.appelOffres]
      .sort((a, b) => new Date(b.dateTeleversement).getTime() - new Date(a.dateTeleversement).getTime())
      .slice(0, this.RECENT_LIMIT);
  }

  /** AOs créés par un commercial et assignés au chef de projet connecté */
  get aoAssignesParCommercial(): AppelOffres[] {
    if (!this.isChefProjet()) return [];
    return this.appelOffres.filter(ao =>
      ao.creePar && ao.traitePar && ao.creePar !== ao.traitePar
    );
  }

  /** AOs créés directement par le chef de projet lui-même */
  get aoPersonnels(): AppelOffres[] {
    if (!this.isChefProjet()) return [];
    return this.appelOffres.filter(ao =>
      !ao.creePar || !ao.traitePar || ao.creePar === ao.traitePar
    );
  }

  constructor(
    private aoService: AppelOffresService,
    private authService: AuthService,
    private router: Router,
    private messageService: MessageService
  ) {}

  ngOnInit(): void {
    this.authService.user$.pipe(take(1)).subscribe(user => {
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
      this.updateChartData();
    } catch {
      this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible de charger les données.' });
    } finally {
      this.loading = false;
    }
  }

  updateChartData() {
    const countVLD = this.appelOffres.filter(a => a.statut === 'VLD').length;
    const countANA = this.appelOffres.filter(a => a.statut === 'ANA').length;
    const countENC = this.appelOffres.filter(a => a.statut === 'ENC').length;
    const countTEL = this.appelOffres.filter(a => a.statut === 'TEL').length;
    const total = this.appelOffres.length || 1;
    const chartOpts = { family: 'Inter', size: 12 };

    

    //Évolution mensuelle réelle depuis dateTeleversement
    const monthLabels = ['Jan', 'Fév', 'Mar', 'Avr', 'Mai', 'Juin', 'Juil', 'Août', 'Sep', 'Oct', 'Nov', 'Déc'];
    const currentYear = new Date().getFullYear();
    const countsByMonth = Array(12).fill(0);
    this.appelOffres.forEach(a => {
      if (a.dateTeleversement) {
        const d = new Date(a.dateTeleversement);
        if (d.getFullYear() === currentYear) countsByMonth[d.getMonth()]++;
      }
    });
    const lastMonth = new Date().getMonth();
    const activeMonths = monthLabels.slice(0, lastMonth + 1);
    const activeData = countsByMonth.slice(0, lastMonth + 1);
    this.evolutionChartData = {
      labels: activeMonths,
      datasets: [{
        label: 'Appels d\'offres téléversés',
        data: activeData, fill: true,
        borderColor: '#4A8586', tension: 0.4,
        backgroundColor: 'rgba(74,133,134,0.08)',
        pointBackgroundColor: '#4A8586', pointBorderColor: '#fff',
        pointBorderWidth: 2, pointRadius: 5
      }]
    };
    this.evolutionChartOptions = {
      plugins: { legend: { display: false } },
      scales: {
        x: { grid: { display: false }, ticks: { color: '#94a3b8', font: chartOpts } },
        y: { grid: { color: '#f1f5f9' }, ticks: { color: '#94a3b8', stepSize: 1, font: chartOpts }, border: { display: false } }
      },
      responsive: true, maintainAspectRatio: false
    };

    //3. Top 5 organismes clients 
    const clientCounts: Record<string, number> = {};
    this.appelOffres.forEach(a => {
      const client = a.organismeClient || 'Non spécifié';
      clientCounts[client] = (clientCounts[client] || 0) + 1;
    });
    const sorted = Object.entries(clientCounts)
      .sort((a, b) => b[1] - a[1]).slice(0, 5);
    this.top5ClientsChartData = {
      labels: sorted.map(([k]) => k.length > 20 ? k.slice(0, 18) + '…' : k),
      datasets: [{
        label: 'Appels d\'offres',
        data: sorted.map(([, v]) => v),
        backgroundColor: [
          '#1B3A9A', 
          '#1A7FA6', 
          '#1EA8B8', 
          '#3ECFBF', 
          '#6ED8C8'  
        ],
        hoverBackgroundColor: [
          '#2570c4',
          '#2097c2',
          '#22c4d6',
          '#55e0d1',
          '#8de8dc'
        ],
        borderRadius: 6, barThickness: 22
      }]
    };
    this.top5ClientsChartOptions = {
      indexAxis: 'y',
      plugins: { legend: { display: false } },
      scales: {
        x: { grid: { color: 'rgba(226,232,240,0.6)' }, ticks: { color: '#94a3b8', stepSize: 1, font: chartOpts }, border: { display: false } },
        y: { grid: { display: false }, ticks: { color: '#1D3A5F', font: { family: 'Inter', size: 12, weight: '600' } } }
      },
      responsive: true, maintainAspectRatio: false
    };

    //Charge par créateur 
    const createurCounts: Record<string, number> = {};
    this.appelOffres.forEach(a => {
      const c = a.creePar || 'Inconnu';
      createurCounts[c] = (createurCounts[c] || 0) + 1;
    });
    const creatEntries = Object.entries(createurCounts).sort((a, b) => b[1] - a[1]).slice(0, 6);
    const chargeColors = [
      '#1B3A9A', 
      '#1A7FA6', 
      '#1EA8B8', 
      '#3ECFBF', 
      '#6ED8C8', 
      '#A8E8DF'  
    ];
    const chargeColorsHover = [
      '#2570c4',
      '#2097c2',
      '#22c4d6',
      '#55e0d1',
      '#8de8dc',
      '#c0f0eb'
    ];
    this.chargeCreateurChartData = {
      labels: creatEntries.map(([k]) => k),
      datasets: [{
        label: 'Dossiers créés',
        data: creatEntries.map(([, v]) => v),
        backgroundColor: chargeColors.slice(0, creatEntries.length),
        hoverBackgroundColor: chargeColorsHover.slice(0, creatEntries.length),
        borderRadius: 6, barThickness: 22
      }]
    };
    this.chargeCreateurChartOptions = {
      plugins: { legend: { display: false } },
      scales: {
        x: { grid: { display: false }, ticks: { color: '#64748b', font: chartOpts } },
        y: { grid: { color: 'rgba(226,232,240,0.6)' }, ticks: { color: '#64748b', stepSize: 1, font: chartOpts }, border: { display: false } }
      },
      responsive: true, maintainAspectRatio: false
    };

    //AOs urgents (deadline <= 7 jours) — le comptage est déduit du getter urgentAOs
    this.urgentCount = this.urgentAOs.length;

    // Progress bars
    this.progressBars = [
      { label: 'Validés', value: Math.round((countVLD / total) * 100), color: '#00A693' },
      { label :'Analysés', value: Math.round((countANA / total)*100), color: '#1B3A9A'},
      { label: 'En cours', value: Math.round((countENC / total) * 100), color: '#FF7F50' },
      { label: 'Téléversés', value: Math.round((countTEL / total) * 100), color: '#e8c39e' }
    ];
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