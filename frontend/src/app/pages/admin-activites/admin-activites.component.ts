import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { TableModule } from 'primeng/table';
import { TagModule } from 'primeng/tag';
import { AuditService } from '../../services/audit.service';
import { AuditLog } from '../../models/audit.model';
import { firstValueFrom } from 'rxjs';
import { Router } from '@angular/router';

@Component({
  selector: 'app-admin-activites',
  standalone: true,
  imports: [CommonModule, TableModule, TagModule],
  templateUrl: './admin-activites.component.html',
  styleUrls: ['./admin-activites.component.css']
})
export class AdminActivitesComponent implements OnInit {
  events: AuditLog[] = [];
  loading = true;
  stats = { televersements: 0, extractions: 0, matrices: 0, inscriptions: 0 };

  private readonly ALLOWED_ACTIONS = [
    'TELEVERSEMENT',
    'EXTRACTION_IA',
    'GENERATION_MATRICE',
    'DEMANDE_INSCRIPTION',
    'APPROBATION_INSCRIPTION',
    'REJET_INSCRIPTION'
  ];

  constructor(private auditService: AuditService, private router: Router) {}

  async ngOnInit() {
    try {
      const allEvents = await firstValueFrom(this.auditService.getAll());
      
      // Filtrer uniquement les actions majeures
      this.events = allEvents.filter(e => this.ALLOWED_ACTIONS.includes(e.action));

      this.stats = {
        televersements: this.events.filter(e => e.action === 'TELEVERSEMENT').length,
        extractions:    this.events.filter(e => e.action === 'EXTRACTION_IA').length,
        matrices:       this.events.filter(e => e.action === 'GENERATION_MATRICE').length,
        inscriptions:   this.events.filter(e => e.action === 'DEMANDE_INSCRIPTION').length,
      };
    } catch (err) {
      console.error('Erreur lors du chargement des audits', err);
    } finally {
      this.loading = false;
    }
  }

  retour() {
    this.router.navigate(['/']);
  }

  getActionStyle(action: string): { bg: string; color: string; icon: string; label: string } {
    switch (action) {
      case 'TELEVERSEMENT': 
        return { bg: '#e0f2fe', color: '#0369a1', icon: 'pi pi-upload', label: 'Téléversement' };
      case 'EXTRACTION_IA': 
        return { bg: '#fae1eb', color: '#c3367c', icon: 'pi pi-bolt', label: 'Extraction IA' };
      case 'GENERATION_MATRICE': 
        return { bg: '#dcfce7', color: '#15803d', icon: 'pi pi-table', label: 'Matrice Générée' };
      case 'DEMANDE_INSCRIPTION': 
        return { bg: '#f3e8ff', color: '#7e22ce', icon: 'pi pi-user-plus', label: 'Nouvelle Inscription' };
      case 'APPROBATION_INSCRIPTION': 
        return { bg: '#dcfce7', color: '#15803d', icon: 'pi pi-user-edit', label: 'Inscription Validée' };
      case 'REJET_INSCRIPTION': 
        return { bg: '#fee2e2', color: '#dc2626', icon: 'pi pi-user-minus', label: 'Inscription Rejetée' };
      default:       
        return { bg: '#f1f5f9', color: '#475569', icon: 'pi pi-info-circle', label: action };
    }
  }

  getInitials(name: string): string {
    if (!name || name === 'SYSTEM') return 'SYS';
    const parts = name.trim().split(/[\s._-]/);
    return parts.length > 1
      ? (parts[0][0] + parts[1][0]).toUpperCase()
      : name.substring(0, 2).toUpperCase();
  }
}
