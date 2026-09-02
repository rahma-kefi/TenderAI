import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { TableModule } from 'primeng/table';
import { ButtonModule } from 'primeng/button';
import { InputTextModule } from 'primeng/inputtext';
import { TagModule } from 'primeng/tag';
import { ToastModule } from 'primeng/toast';
import { AppelOffresService } from '../../services/appel-offres.service';
import { firstValueFrom } from 'rxjs';
import { Router } from '@angular/router';

@Component({
  selector: 'app-clients',
  standalone: true,
  imports: [CommonModule, TableModule, ButtonModule, InputTextModule, TagModule, ToastModule],
  templateUrl: './clients.component.html',
  styleUrls: ['./clients.component.css']
})
export class ClientsComponent implements OnInit {
  clients: any[] = [];
  loading: boolean = true;

  constructor(private aoService: AppelOffresService, private router: Router) {}

  async ngOnInit() {
    try {
      const appelOffres = await firstValueFrom(this.aoService.getAll());
      
      const clientMap = new Map<string, any>();
      
      appelOffres.forEach(ao => {
        const nom = ao.organismeClient || 'Non spécifié';
        if (!clientMap.has(nom)) {
          clientMap.set(nom, { 
            id: nom, 
            nom: nom, 
            nbAo: 0, 
            budgetTotal: 0,
            dernierAo: null,
            aDesAoActifs: false
          });
        }
        const client = clientMap.get(nom);
        client.nbAo++;
        
        if (ao.budgetEstime) {
          client.budgetTotal += ao.budgetEstime;
        }
        
        if (ao.dateTeleversement) {
          if (!client.dernierAo || new Date(ao.dateTeleversement) > new Date(client.dernierAo)) {
            client.dernierAo = ao.dateTeleversement;
          }
        }
        
        if (ao.statut === 'ENC' || ao.statut === 'TEL' || ao.statut === 'ANA') {
          client.aDesAoActifs = true;
        }
      });
      
      this.clients = Array.from(clientMap.values());
    } catch (err) {
      console.error('Erreur lors du chargement des clients', err);
    } finally {
      this.loading = false;
    }
  }

  retour(): void {
    this.router.navigate(['/']);
  }

  getInitials(name: string): string {
    if (!name || name === 'Non spécifié') return '?';
    const words = name.trim().split(' ');
    if (words.length === 1) return words[0].substring(0, 2).toUpperCase();
    return (words[0][0] + words[1][0]).toUpperCase();
  }

  getSeverity(statut: string): "success" | "secondary" | "info" | "warning" | "danger" | "contrast" {
    switch (statut) {
      case 'ACTIF': return 'success';
      case 'INACTIF': return 'danger';
      default: return 'info';
    }
  }
}
