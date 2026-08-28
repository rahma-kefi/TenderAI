import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ChartModule } from 'primeng/chart';
import { AppelOffresService } from '../../services/appel-offres.service';
import { firstValueFrom } from 'rxjs';

@Component({
  selector: 'app-admin-rapports',
  standalone: true,
  imports: [CommonModule, ChartModule],
  templateUrl: './admin-rapports.component.html',
  styleUrls: ['./admin-rapports.component.css']
})
export class AdminRapportsComponent implements OnInit {
  basicData: any;
  basicOptions: any;

  constructor(private aoService: AppelOffresService) {}

  async ngOnInit() {
    try {
      const appelOffres = await firstValueFrom(this.aoService.getAll());
      
      const statutsCount: Record<string, number> = { 'TEL': 0, 'ENC': 0, 'ANA': 0, 'VLD': 0 };
      appelOffres.forEach(ao => {
        if (statutsCount[ao.statut] !== undefined) {
          statutsCount[ao.statut]++;
        }
      });

      this.basicData = {
        labels: ['Téléversés', 'En Cours', 'Analysés', 'Validés'],
        datasets: [
          {
            label: 'Répartition des Appels d\'offres',
            data: [statutsCount['TEL'], statutsCount['ENC'], statutsCount['ANA'], statutsCount['VLD']],
            backgroundColor: ['rgba(29, 58, 95, 0.7)', 'rgba(198, 224, 158, 0.7)', 'rgba(99, 140, 204, 0.7)', 'rgba(74, 133, 134, 0.7)'],
            borderColor: ['#1D3A5F', '#C6E09E', '#638ccc', '#4A8586'],
            borderWidth: 1
          }
        ]
      };

      this.basicOptions = {
        plugins: {
          legend: {
            labels: { color: '#495057' }
          }
        },
        scales: {
          y: {
            beginAtZero: true,
            ticks: { color: '#495057', stepSize: 1 },
            grid: { color: '#ebedef' }
          },
          x: {
            ticks: { color: '#495057' },
            grid: { color: '#ebedef' }
          }
        }
      };
    } catch (err) {
      console.error('Erreur lors du chargement des rapports', err);
    }
  }
}
