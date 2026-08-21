import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { firstValueFrom, take } from 'rxjs';
import { MessageService } from 'primeng/api';
import { TableModule } from 'primeng/table';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { InputTextModule } from 'primeng/inputtext';
import { ToastModule } from 'primeng/toast';
import { TooltipModule } from 'primeng/tooltip';
import { TagModule } from 'primeng/tag';
import { TabViewModule } from 'primeng/tabview';
import { DropdownModule } from 'primeng/dropdown';
import { CalendarModule } from 'primeng/calendar';
import { InputNumberModule } from 'primeng/inputnumber';

import { EntrepriseService } from '../../services/entreprise.service';
import { Poste, Competence, DomaineCompetence, Certificat, EmployeCompetence, CategorieCompetence, Projet } from '../../models/entreprise.model';
import { EmployeResponse } from '../../models/Employe.model';

@Component({
  selector: 'app-admin-employes',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    TableModule,
    ButtonModule,
    DialogModule,
    InputTextModule,
    ToastModule,
    TooltipModule,
    TagModule,
    TabViewModule,
    DropdownModule,
    CalendarModule,
    InputNumberModule,
  ],
  providers: [MessageService],
  templateUrl: './admin-employes.component.html',
  styleUrls: ['./admin-employes.component.scss']
})
export class AdminEmployesComponent implements OnInit {

  postes: Poste[] = [];
  employes: EmployeResponse[] = [];
  competences: Competence[] = [];
  domaines: DomaineCompetence[] = [];
  certificats: Certificat[] = [];
  employeCompetences: EmployeCompetence[] = [];
  categories: CategorieCompetence[] = [];
  projets: Projet[] = [];

  loading = true;

  afficherDialogPoste = false;
  afficherDialogEmploye = false;
  afficherDialogCompetence = false;
  afficherDialogDomaine = false;
  afficherDialogCertificat = false;
  afficherDialogLienCompetence = false;
  afficherDialogProjet = false;

  nouveauPoste = { intitule: '' };
  nouvelEmploye = { nom: '', prenom: '', idPoste: null as number | null, anneesExperience: 0 };
  nouvelleCompetence = { nom: '', categorie: '' };
  nouveauDomaine = { nom: '', anneesExperience: 0 };
  nouveauCertificat = { idEmploye: null as number | null, nom: '', organisme: '', dateExpiration: null as Date | null };
  nouveauLien = { idEmploye: null as number | null, idCompetence: null as number | null, niveauMaitrise: 1 };
  nouveauProjet = { idEmploye: null as number | null, titre: '', idDomaine: null as number | null, description: '' };
  
  domainesOptions: { label: string; value: number }[] = [];

  // Options pour les dropdowns
  postesOptions: { label: string; value: number }[] = [];
  employesOptions: { label: string; value: number }[] = [];
  competencesOptions: { label: string; value: number }[] = [];
  categoriesOptions: { label: string; value: string }[] = [];

  // Options date d'expiration (3 dropdowns)
  dateExp = { jour: null as number | null, mois: null as number | null, annee: null as number | null };
  joursOptions = Array.from({ length: 31 }, (_, i) => ({ label: String(i + 1).padStart(2, '0'), value: i + 1 }));
  moisOptions = [
    { label: 'Janvier', value: 1 }, { label: 'Février', value: 2 }, { label: 'Mars', value: 3 },
    { label: 'Avril', value: 4 }, { label: 'Mai', value: 5 }, { label: 'Juin', value: 6 },
    { label: 'Juillet', value: 7 }, { label: 'Août', value: 8 }, { label: 'Septembre', value: 9 },
    { label: 'Octobre', value: 10 }, { label: 'Novembre', value: 11 }, { label: 'Décembre', value: 12 }
  ];
  anneesOptions = Array.from({ length: 20 }, (_, i) => {
    const y = new Date().getFullYear() + i;
    return { label: String(y), value: y };
  });

  // Options niveau de maîtrise
  niveauOptions = [
    { label: '1 — Notions', value: 1 },
    { label: '2 — Débutant', value: 2 },
    { label: '3 — Intermédiaire', value: 3 },
    { label: '4 — Avancé', value: 4 },
    { label: '5 — Expert', value: 5 },
  ];

  constructor(
    private entrepriseService: EntrepriseService,
    private messageService: MessageService
  ) {}

  ngOnInit(): void {
    this.chargerTout();
  }

  async chargerTout(): Promise<void> {
    this.loading = true;
    try {
      const [postes, employes, competences, categories, domaines, certificats, employeCompetences, projets] =
        await Promise.all([
          firstValueFrom(this.entrepriseService.listerPostes()),
          firstValueFrom(this.entrepriseService.listerEmployes()),
          firstValueFrom(this.entrepriseService.listerCompetences()),
          firstValueFrom(this.entrepriseService.listerCategoriesCompetence()),
          firstValueFrom(this.entrepriseService.listerDomaines()),
          firstValueFrom(this.entrepriseService.listerCertificats()),
          firstValueFrom(this.entrepriseService.listerEmployeCompetences()),
          firstValueFrom(this.entrepriseService.listerProjets()),
        ]);

      this.postes = postes;
      this.postesOptions = postes.map(p => ({ label: p.intitule, value: p.idPoste }));

      this.employes = employes;
      this.employesOptions = employes.map(e => ({ label: `${e.nom} ${e.prenom}`, value: e.idEmploye as number }));

      this.competences = competences;
      this.competencesOptions = competences.map(c => ({ label: c.nom, value: c.idCompetence }));

      this.categories = categories;
      this.categoriesOptions = categories.map(c => ({ label: c.libelle, value: c.code }));

      this.domaines = domaines;
      this.domainesOptions = domaines.map(d => ({ label: d.nom, value: d.id }));

      this.certificats = certificats;
      this.employeCompetences = employeCompetences;
      this.projets = projets;
    } catch {
      this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible de charger les données.' });
    } finally {
      this.loading = false;
    }
  }


  intitulePoste(idPoste: any): string {
    return this.postes.find(p => p.idPoste === idPoste)?.intitule ?? '—';
  }

  nomEmploye(idEmploye: any): string {
    const e = this.employes.find(emp => emp.idEmploye === idEmploye);
    return e ? `${e.nom} ${e.prenom}` : '—';
  }

  nomCompetence(idCompetence: any): string {
    return this.competences.find(c => c.idCompetence === idCompetence)?.nom ?? '—';
  }

  severiteNiveau(niveau: number): 'success' | 'info' | 'warning' | 'danger' {
    if (niveau >= 4) return 'success';
    if (niveau === 3) return 'info';
    if (niveau === 2) return 'warning';
    return 'danger';
  }

  getNomEmploye(idEmp: number): string {
    return this.nomEmploye(idEmp);
  }

  getNomCompetence(idComp: number): string {
    return this.nomCompetence(idComp);
  }
  
  nomDomaine(idDomaine: number): string {
    return this.domaines.find(d => d.id === idDomaine)?.nom ?? '—';
  }


  soumettreProjet(): void {
    if (!this.nouveauProjet.idEmploye || !this.nouveauProjet.titre.trim() || !this.nouveauProjet.idDomaine) {
        this.messageService.add({ severity: 'warn', summary: 'Attention', detail: 'Employé, titre et domaine sont obligatoires.' });
        return;
    }
    this.entrepriseService.creerProjet({
      idEmploye: this.nouveauProjet.idEmploye,
      titre: this.nouveauProjet.titre,
      idDomaine: this.nouveauProjet.idDomaine,
      description: this.nouveauProjet.description
    }).pipe(take(1)).subscribe({
      next: (p) => {
        this.projets.push(p);
        this.afficherDialogProjet = false;
        this.nouveauProjet = { idEmploye: null, titre: '', idDomaine: null, description: '' };
        this.messageService.add({ severity: 'success', summary: 'Projet ajouté', detail: p.titre });
      },
      error: () => this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible d\'ajouter le projet.' })
    });
  }

  soumettrePoste(): void {
    if (!this.nouveauPoste.intitule.trim()) return;
    this.entrepriseService.creerPoste(this.nouveauPoste).pipe(take(1)).subscribe({
      next: (p) => {
        this.postes.push(p);
        this.postesOptions.push({ label: p.intitule, value: p.idPoste });
        this.afficherDialogPoste = false;
        this.nouveauPoste = { intitule: '' };
        this.messageService.add({ severity: 'success', summary: 'Poste créé', detail: p.intitule });
      },
      error: () => this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible de créer le poste.' })
    });
  }

  soumettreEmploye(): void {
    if (!this.nouvelEmploye.nom.trim() || !this.nouvelEmploye.prenom.trim() || !this.nouvelEmploye.idPoste) return;
    this.entrepriseService.creerEmploye({
      nom: this.nouvelEmploye.nom,
      prenom: this.nouvelEmploye.prenom,
      idPoste: this.nouvelEmploye.idPoste,
      anneesExperience: this.nouvelEmploye.anneesExperience
    }).pipe(take(1)).subscribe({
      next: (e) => {
        this.employes.push(e);
        this.employesOptions.push({ label: `${e.nom} ${e.prenom}`, value: e.idEmploye as number });
        this.afficherDialogEmploye = false;
        this.nouvelEmploye = { nom: '', prenom: '', idPoste: null, anneesExperience: 0 };
        this.messageService.add({ severity: 'success', summary: 'Employé ajouté', detail: `${e.nom} ${e.prenom}` });
      },
      error: () => this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible d\'ajouter l\'employé.' })
    });
  }

  soumettreCompetence(): void {
    if (!this.nouvelleCompetence.nom.trim() || !this.nouvelleCompetence.categorie) {
      this.messageService.add({ severity: 'warn', summary: 'Attention', detail: 'Le nom et la catégorie sont obligatoires.' });
      return;
    }
    this.entrepriseService.creerCompetence(this.nouvelleCompetence).pipe(take(1)).subscribe({
      next: (c) => {
        this.competences.push(c);
        this.competencesOptions.push({ label: c.nom, value: c.idCompetence });
        this.afficherDialogCompetence = false;
        this.nouvelleCompetence = { nom: '', categorie: '' };
        this.messageService.add({ severity: 'success', summary: 'Compétence créée', detail: c.nom });
      },
      error: (err) => {
        const detail = err.status === 409
          ? (err.error || 'Cette compétence existe déjà.')
          : 'Impossible de créer la compétence.';
        this.messageService.add({ severity: 'error', summary: 'Erreur', detail });
      }
    });
  }

  soumettreDomaine(): void {
    if (!this.nouveauDomaine.nom.trim()) return;
    this.entrepriseService.creerDomaine(this.nouveauDomaine).pipe(take(1)).subscribe({
      next: (d) => {
        this.domaines.push(d);
        this.afficherDialogDomaine = false;
        this.nouveauDomaine = { nom: '', anneesExperience: 0 };
        this.messageService.add({ severity: 'success', summary: 'Domaine créé', detail: d.nom });
      },
      error: () => this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible de créer le domaine.' })
    });
  }

  soumettreCertificat(): void {
    if (!this.nouveauCertificat.idEmploye || !this.nouveauCertificat.nom.trim()) return;

    // Construire la date ISO depuis les 3 dropdowns (si tous renseignés)
    let dateIso: string | null = null;
    if (this.dateExp.jour && this.dateExp.mois && this.dateExp.annee) {
      const j = String(this.dateExp.jour).padStart(2, '0');
      const m = String(this.dateExp.mois).padStart(2, '0');
      dateIso = `${this.dateExp.annee}-${m}-${j}`;
    }

    this.entrepriseService.creerCertificat({
      idEmploye: this.nouveauCertificat.idEmploye,
      nom: this.nouveauCertificat.nom,
      organisme: this.nouveauCertificat.organisme,
      dateExpiration: dateIso
    }).pipe(take(1)).subscribe({
      next: (c) => {
        this.certificats.push(c);
        this.afficherDialogCertificat = false;
        this.nouveauCertificat = { idEmploye: null, nom: '', organisme: '', dateExpiration: null };
        this.dateExp = { jour: null, mois: null, annee: null };
        this.messageService.add({ severity: 'success', summary: 'Certificat ajouté', detail: c.nom });
      },
      error: () => this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible d\'ajouter le certificat.' })
    });
  }

  soumettreLienCompetence(): void {
    if (!this.nouveauLien.idEmploye || !this.nouveauLien.idCompetence) return;
    this.entrepriseService.ajouterCompetenceEmploye({
      idEmploye: this.nouveauLien.idEmploye,
      idCompetence: this.nouveauLien.idCompetence,
      niveauMaitrise: this.nouveauLien.niveauMaitrise
    }).pipe(take(1)).subscribe({
      next: (lien) => {
        this.employeCompetences.push(lien);
        this.afficherDialogLienCompetence = false;
        this.nouveauLien = { idEmploye: null, idCompetence: null, niveauMaitrise: 1 };
        this.messageService.add({ severity: 'success', summary: 'Compétence liée', detail: 'Liaison enregistrée avec succès.' });
      },
      error: () => this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible de lier la compétence.' })
    });
  }


  initiales(nom: string, prenom: string): string {
    return ((nom?.[0] || '') + (prenom?.[0] || '')).toUpperCase() || '—';
  }

  initialesStr(nomComplet: string): string {
    if (!nomComplet || nomComplet === '—') return '?';
    const parts = nomComplet.split(' ');
    if (parts.length >= 2) return (parts[0][0] + parts[1][0]).toUpperCase();
    return nomComplet.substring(0, 2).toUpperCase();
  }

  starsArray(exp: number): boolean[] {
    let starsCount = Math.min(5, Math.max(1, Math.ceil(exp / 2)));
    return Array.from({ length: 5 }, (_, i) => i < starsCount);
  }

  isExpiringSoon(dateStr: string | Date | null): boolean {
    if (!dateStr) return false;
    const date = new Date(dateStr);
    const today = new Date();
    const diffTime = Math.abs(date.getTime() - today.getTime());
    const diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24));
    return diffDays < 90 && date > today;
  }
}
