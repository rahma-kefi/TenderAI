import { Component, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule, Router, ActivatedRoute } from '@angular/router';
import { AuthService } from '../../../services/auth.service';
import { AppelOffresService } from '../../../services/appel-offres.service';
import { AppelOffres } from '../../../models/appel-offres.model';
import { MessageService } from 'primeng/api';
import { firstValueFrom, take } from 'rxjs';

import { TableModule } from 'primeng/table';
import { ButtonModule } from 'primeng/button';
import { TagModule } from 'primeng/tag';
import { ToastModule } from 'primeng/toast';
import { DropdownModule } from 'primeng/dropdown';
import { InputTextModule } from 'primeng/inputtext';
import { FormsModule } from '@angular/forms';

@Component({
  selector: 'app-ao-list',
  standalone: true,
  imports: [
    CommonModule,
    RouterModule,
    TableModule,
    ButtonModule,
    TagModule,
    ToastModule,
    DropdownModule,
    InputTextModule,
    FormsModule
  ],
  providers: [MessageService],
  templateUrl: './ao-list.component.html',
  styleUrls: ['./ao-list.component.css']
})
export class AoListComponent implements OnInit {
  appelOffres: AppelOffres[] = [];
  appelOffresFiltres: AppelOffres[] = [];
  loading = true;
  isAdmin = signal(false);
  isChefProjet = signal(false);
  isCommercial = signal(false);
  filtrePerso = false; // true si on n'affiche que les dossiers personnels du chef de projet
  
  // Pour les filtres
  statutsOptions = [
    { label: 'Tous', value: null },
    { label: 'Téléversé', value: 'TEL' },
    { label: 'En cours', value: 'ENC' },
    { label: 'Analysé', value: 'ANA' },
    { label: 'Validé', value: 'VLD' },
  ];

  constructor(
    private aoService: AppelOffresService,
    private authService: AuthService,
    private router: Router,
    private route: ActivatedRoute,
    private messageService: MessageService
  ) {}

  ngOnInit(): void {
    this.filtrePerso = this.route.snapshot.queryParamMap.get('filtre') === 'perso';
    this.authService.user$.pipe(take(1)).subscribe(user => {
      if (user) {
        this.isAdmin.set(user.roles.includes('ADMIN'));
        this.isChefProjet.set(user.roles.includes('CHEF_PROJET'));
        this.isCommercial.set(user.roles.includes('COMMERCIAL'));
      }
    });
    this.chargerListe();
  }

  async chargerListe() {
    this.loading = true;
    try {
      this.appelOffres = await firstValueFrom(this.aoService.getAll());
      // Pour le chef de projet avec filtre=perso : ne montrer que ses propres dossiers
      if (this.filtrePerso && this.isChefProjet()) {
        this.appelOffresFiltres = this.appelOffres.filter(ao =>
          !ao.creePar || !ao.traitePar || ao.creePar === ao.traitePar
        );
      } else {
        this.appelOffresFiltres = this.appelOffres;
      }
    } catch {
      this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible de charger la liste.' });
    } finally {
      this.loading = false;
    }
  }

  voirDetail(ao: AppelOffres) {
    this.router.navigate(['/appels-offres', ao.idAppelOffres]);
  }

  retour() {
    this.router.navigate(['/']);
  }

  nouveau() {
    this.router.navigate(['/appels-offres/nouveau']);
  }
}
