import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule, ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { firstValueFrom, take } from 'rxjs';
import { MessageService } from 'primeng/api';
import { TableModule } from 'primeng/table';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { InputTextModule } from 'primeng/inputtext';
import { ToastModule } from 'primeng/toast';
import { TooltipModule } from 'primeng/tooltip';
import { TagModule } from 'primeng/tag';
import { TabViewModule, TabViewChangeEvent } from 'primeng/tabview';
import { DropdownModule } from 'primeng/dropdown';
import { CalendarModule } from 'primeng/calendar';
import { InputNumberModule } from 'primeng/inputnumber';
import { MultiSelectModule } from 'primeng/multiselect';

import { EntrepriseService } from '../../services/entreprise.service';
import {
  Poste, DomaineCompetence,
  CategorieCompetence,
  CompetenceRequest,
  CompetenceDetail, CertificatDetail, ProjetDetail,
  ProjetEntreprise, ProjetEntrepriseRequest
} from '../../models/entreprise.model';
import { EmployeResponse } from '../../models/Employe.model';

import { Router } from '@angular/router';

@Component({
  selector: 'app-admin-employes',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    ReactiveFormsModule,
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
    MultiSelectModule,
  ],
  providers: [MessageService],
  templateUrl: './admin-employes.component.html',
  styleUrls: ['./admin-employes.component.scss']
})
export class AdminEmployesComponent implements OnInit {

  // ─── Données par onglet ───────────────────────────────────────────────────
  postes: Poste[] = [];
  employes: EmployeResponse[] = [];

  competences: CompetenceDetail[] = [];
  certificats: CertificatDetail[] = [];
  domaines: DomaineCompetence[] = [];
  projets: ProjetDetail[] = [];
  projetsEntreprise: ProjetEntreprise[] = [];

  // Données légères pour les formulaires (dropdowns)
  categories: CategorieCompetence[] = [];

  // ─── État de chargement par onglet ────────────────────────────────────────
  /** Tracks quel onglet a déjà été chargé pour éviter les appels redondants */
  private loaded = {
    tab0: false, // Postes & Employés
    tab1: false, // Compétences
    tab2: false, // Certificats
    tab3: false, // Domaines
    tab4: false, // Projets
    tab5: false, // Projets Entreprise
  };
  loading = false;

  // ─── Dialogs ──────────────────────────────────────────────────────────────
  afficherDialogPoste = false;
  afficherDialogEmploye = false;
  afficherDialogCompetence = false;
  afficherDialogDomaine = false;
  afficherDialogCertificat = false;
  afficherDialogLienCompetence = false;
  competencePreSelectionnee = false;
  afficherDialogProjet = false;
  afficherDialogProjetEntreprise = false;

  // ─── Expansion des lignes ─────────────────────────────────────────────────
  expandedPostes: { [key: string]: boolean } = {};
  expandedCompetences: { [key: string]: boolean } = {};
  expandedRowsPE: { [key: string]: boolean } = {};

  // ─── Formulaires ──────────────────────────────────────────────────────────
  posteForm!: FormGroup;
  employeForm!: FormGroup;
  competenceForm!: FormGroup;
  domaineForm!: FormGroup;
  certificatForm!: FormGroup;
  lienCompetenceForm!: FormGroup;
  projetForm!: FormGroup;
  projetEntrepriseForm!: FormGroup;

  domainesOptions: { label: String; value: number }[] = [];
  postesOptions: { label: String; value: number }[] = [];
  employesOptions: { label: String; value: number }[] = [];
  competencesOptions: { label: String; value: number }[] = [];
  categoriesOptions: { label: String; value: string }[] = [];

  selectedFile: File | null = null;
  isDragging = false;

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
  niveauOptions = [
    { label: '1 — Notions', value: 1 },
    { label: '2 — Débutant', value: 2 },
    { label: '3 — Intermédiaire', value: 3 },
    { label: '4 — Avancé', value: 4 },
    { label: '5 — Expert', value: 5 },
  ];

  constructor(
    private entrepriseService: EntrepriseService,
    private messageService: MessageService,
    private fb: FormBuilder,
    private router: Router
  ) {
    this.initForms();
  }

  initForms(): void {
    this.posteForm = this.fb.group({
      intitule: ['', [Validators.required, Validators.pattern(/.*\S.*/)]]
    });

    this.employeForm = this.fb.group({
      nom: ['', [Validators.required, Validators.pattern(/.*\S.*/)]],
      prenom: ['', [Validators.required, Validators.pattern(/.*\S.*/)]],
      idPoste: [null, Validators.required],
      anneesExperience: [null, [Validators.min(0)]]
    });

    this.competenceForm = this.fb.group({
      nom: ['', [Validators.required, Validators.pattern(/.*\S.*/)]],
      categorie: ['', Validators.required]
    });

    this.domaineForm = this.fb.group({
      nom: ['', [Validators.required, Validators.pattern(/.*\S.*/)]],
      anneesExperience: [null, [Validators.min(0)]]
    });

    this.certificatForm = this.fb.group({
      idEmploye: [null, Validators.required],
      nom: ['', [Validators.required, Validators.pattern(/.*\S.*/)]],
      organisme: [''],
      reference: [''],
      jour: [null],
      mois: [null],
      annee: [null]
    });

    this.lienCompetenceForm = this.fb.group({
      idEmploye: [null, Validators.required],
      idCompetence: [null, Validators.required],
      niveauMaitrise: [1, Validators.required]
    });

    this.projetForm = this.fb.group({
      idEmploye: [null, Validators.required],
      titre: ['', [Validators.required, Validators.pattern(/.*\S.*/)]],
      idDomaine: [null, Validators.required],
      description: ['']
    });

    this.projetEntrepriseForm = this.fb.group({
      titre: ['', [Validators.required, Validators.pattern(/.*\S.*/)]],
      idDomaine: [null, Validators.required],
      idEmployes: [[]],
      description: ['']
    });
  }

  resetForm(form: FormGroup, defaultValues: Record<string, any> = {}): void {
    form.reset(defaultValues);
    form.markAsPristine();
    form.markAsUntouched();
  }

  // ─── Lifecycle ────────────────────────────────────────────────────────────

  ngOnInit(): void {
    // Charge uniquement le premier onglet visible au démarrage
    this.chargerTab0();
  }

  retour(): void {
    this.router.navigate(['/']);
  }

  // ─── Lazy Loading par onglet ──────────────────────────────────────────────

  onTabChange(event: TabViewChangeEvent): void {
    switch (event.index) {
      case 0: this.chargerTab0(); break;
      case 1: this.chargerTab1(); break;
      case 2: this.chargerTab2(); break;
      case 3: this.chargerTab3(); break;
      case 4: this.chargerTab4(); break;
      case 5: this.chargerTab5(); break;
    }
  }

  /** Onglet 0 : Postes & Employés */
  private async chargerTab0(): Promise<void> {
    if (this.loaded.tab0) return;
    this.loading = true;
    try {
      const [postes, employes] = await Promise.all([
        firstValueFrom(this.entrepriseService.listerPostes()),
        firstValueFrom(this.entrepriseService.listerEmployes()),
      ]);
      this.postes = postes;
      this.postesOptions = postes.map(p => ({ label: p.intitule, value: p.idPoste }));
      this.employes = employes;
      this.employesOptions = employes.map(e => ({ label: `${e.nom} ${e.prenom}`, value: e.idEmploye as number }));
      this.loaded.tab0 = true;
    } catch {
      this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible de charger les postes et employés.' });
    } finally {
      this.loading = false;
    }
  }

  /** Onglet 1 : Compétences — 1 seul appel API agrégé */
  private async chargerTab1(): Promise<void> {
    if (this.loaded.tab1) return;
    this.loading = true;
    try {
      const [competences, categories] = await Promise.all([
        firstValueFrom(this.entrepriseService.listerCompetencesAvecEmployes()),
        firstValueFrom(this.entrepriseService.listerCategoriesCompetence()),
        // Charge les employes et competences basiques si pas encore fait (pour les dropdowns des dialogs)
        this.loaded.tab0 ? Promise.resolve() : firstValueFrom(this.entrepriseService.listerEmployes()).then(e => {
          this.employes = e;
          this.employesOptions = e.map(emp => ({ label: `${emp.nom} ${emp.prenom}`, value: emp.idEmploye as number }));
        }),
      ]);
      this.competences = competences;
      this.competencesOptions = competences.map(c => ({ label: c.nom, value: c.idCompetence }));
      this.categories = categories;
      this.categoriesOptions = categories.map(c => ({ label: c.libelle, value: c.code }));
      this.loaded.tab1 = true;
    } catch {
      this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible de charger les compétences.' });
    } finally {
      this.loading = false;
    }
  }

  /** Onglet 2 : Certificats — 1 seul appel API agrégé */
  private async chargerTab2(): Promise<void> {
    if (this.loaded.tab2) return;
    this.loading = true;
    try {
      const [certificats] = await Promise.all([
        firstValueFrom(this.entrepriseService.listerCertificatsAvecEmployes()),
        // Charge les employes si pas encore fait (pour le dropdown du dialog d'ajout)
        this.loaded.tab0 ? Promise.resolve() : firstValueFrom(this.entrepriseService.listerEmployes()).then(e => {
          this.employes = e;
          this.employesOptions = e.map(emp => ({ label: `${emp.nom} ${emp.prenom}`, value: emp.idEmploye as number }));
        }),
      ]);
      this.certificats = certificats;
      this.loaded.tab2 = true;
    } catch {
      this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible de charger les certificats.' });
    } finally {
      this.loading = false;
    }
  }

  /** Onglet 3 : Domaines */
  private async chargerTab3(): Promise<void> {
    if (this.loaded.tab3) return;
    this.loading = true;
    try {
      const domaines = await firstValueFrom(this.entrepriseService.listerDomaines());
      this.domaines = domaines;
      this.domainesOptions = domaines.map(d => ({ label: d.nom, value: d.id || (d as any).idDomaine }));
      this.loaded.tab3 = true;
    } catch {
      this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible de charger les domaines.' });
    } finally {
      this.loading = false;
    }
  }

  /** Onglet 4 : Projets Employés — 1 seul appel API agrégé */
  private async chargerTab4(): Promise<void> {
    if (this.loaded.tab4) return;
    this.loading = true;
    try {
      const [projets, employes, domaines] = await Promise.all([
        firstValueFrom(this.entrepriseService.listerProjetsAvecDetails()),
        this.loaded.tab0 ? Promise.resolve(this.employes) : firstValueFrom(this.entrepriseService.listerEmployes()),
        this.loaded.tab3 ? Promise.resolve(this.domaines) : firstValueFrom(this.entrepriseService.listerDomaines()),
      ]);
      this.projets = projets;
      if (!this.loaded.tab0) {
        this.employes = employes as EmployeResponse[];
        this.employesOptions = (employes as EmployeResponse[]).map(e => ({ label: `${e.nom} ${e.prenom}`, value: e.idEmploye as number }));
      }
      if (!this.loaded.tab3) {
        this.domaines = domaines as DomaineCompetence[];
        this.domainesOptions = (domaines as DomaineCompetence[]).map(d => ({ label: d.nom, value: d.id || (d as any).idDomaine }));
      }
      this.loaded.tab4 = true;
    } catch {
      this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible de charger les projets.' });
    } finally {
      this.loading = false;
    }
  }

  /** Onglet 5 : Projets Entreprise */
  private async chargerTab5(): Promise<void> {
    if (this.loaded.tab5) return;
    this.loading = true;
    try {
      const [projetsEntreprise, employes, domaines] = await Promise.all([
        firstValueFrom(this.entrepriseService.listerProjetsEntreprise()),
        this.loaded.tab0 ? Promise.resolve(this.employes) : firstValueFrom(this.entrepriseService.listerEmployes()),
        this.loaded.tab3 ? Promise.resolve(this.domaines) : firstValueFrom(this.entrepriseService.listerDomaines()),
      ]);
      this.projetsEntreprise = projetsEntreprise;
      if (!this.loaded.tab0) {
        this.employes = employes as EmployeResponse[];
        this.employesOptions = (employes as EmployeResponse[]).map(e => ({ label: `${e.nom} ${e.prenom}`, value: e.idEmploye as number }));
      }
      if (!this.loaded.tab3) {
        this.domaines = domaines as DomaineCompetence[];
        this.domainesOptions = (domaines as DomaineCompetence[]).map(d => ({ label: d.nom, value: d.id || (d as any).idDomaine }));
      }
      this.loaded.tab5 = true;
    } catch {
      this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible de charger les projets entreprise.' });
    } finally {
      this.loading = false;
    }
  }

  // ─── Helpers ──────────────────────────────────────────────────────────────

  toggleRowPE(pe: any): void {
    const key = String(pe.idProjetEntreprise);
    if (this.expandedRowsPE[key]) {
      delete this.expandedRowsPE[key];
    } else {
      this.expandedRowsPE = {};
      this.expandedRowsPE[key] = true;
    }
  }

  getEmployesByPoste(idPoste: any): EmployeResponse[] {
    return this.employes.filter(e => e.idPoste === idPoste);
  }

  severiteNiveau(niveau: number): 'success' | 'info' | 'warning' | 'danger' {
    if (niveau >= 4) return 'success';
    if (niveau === 3) return 'info';
    if (niveau === 2) return 'warning';
    return 'danger';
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

  // ─── Dialogs d'ouverture ──────────────────────────────────────────────────

  ouvrirDialogEmploye(idPoste?: number): void {
    this.employeForm.reset({ nom: '', prenom: '', idPoste: idPoste || null, anneesExperience: null });
    this.afficherDialogEmploye = true;
  }

  ouvrirDialogLiaison(idCompetence?: number): void {
    this.competencePreSelectionnee = !!idCompetence;
    const competenceCtrl = this.lienCompetenceForm.get('idCompetence')!;
    if (idCompetence) {
      competenceCtrl.setValue(idCompetence);
      competenceCtrl.clearValidators();
    } else {
      competenceCtrl.setValue(null);
      competenceCtrl.setValidators(Validators.required);
    }
    competenceCtrl.updateValueAndValidity();
    this.lienCompetenceForm.patchValue({ idEmploye: null, niveauMaitrise: 1 });
    this.lienCompetenceForm.markAsPristine();
    this.lienCompetenceForm.markAsUntouched();
    this.afficherDialogLienCompetence = true;
  }

  // ─── Soumissions ──────────────────────────────────────────────────────────

  soumettrePoste(): void {
    if (this.posteForm.invalid) { this.posteForm.markAllAsTouched(); return; }
    this.entrepriseService.creerPoste(this.posteForm.value).pipe(take(1)).subscribe({
      next: (p) => {
        this.postes.push(p);
        this.postesOptions.push({ label: p.intitule, value: p.idPoste });
        this.afficherDialogPoste = false;
        this.posteForm.reset();
        this.messageService.add({ severity: 'success', summary: 'Poste créé', detail: p.intitule });
      },
      error: () => this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible de créer le poste.' })
    });
  }

  soumettreEmploye(): void {
    if (this.employeForm.invalid) { this.employeForm.markAllAsTouched(); return; }
    const v = this.employeForm.value;
    this.entrepriseService.creerEmploye({ nom: v.nom, prenom: v.prenom, idPoste: v.idPoste, anneesExperience: v.anneesExperience || 0 })
      .pipe(take(1)).subscribe({
        next: (e) => {
          this.employes = [...this.employes, e];
          this.employesOptions = [...this.employesOptions, { label: `${e.nom} ${e.prenom}`, value: e.idEmploye as number }];
          this.afficherDialogEmploye = false;
          this.employeForm.reset();
          // Invalide les onglets qui utilisent la liste des employés dans leurs dropdowns
          this.loaded.tab1 = false;
          this.loaded.tab2 = false;
          this.loaded.tab4 = false;
          this.loaded.tab5 = false;
          this.messageService.add({ severity: 'success', summary: 'Employé ajouté', detail: `${e.nom} ${e.prenom}` });
        },
        error: () => this.messageService.add({ severity: 'error', summary: 'Erreur', detail: "Impossible d'ajouter l'employé." })
      });
  }

  soumettreCompetence(): void {
    if (this.competenceForm.invalid) {
      this.competenceForm.markAllAsTouched();
      this.messageService.add({ severity: 'warn', summary: 'Attention', detail: 'Le nom et la catégorie sont obligatoires.' });
      return;
    }
    this.entrepriseService.creerCompetence(this.competenceForm.value).pipe(take(1)).subscribe({
      next: (c) => {
        // On ajoute une entrée au format CompetenceDetail avec une liste d'employés vide
        this.competences = [...this.competences, { idCompetence: c.idCompetence, nom: c.nom, categorie: c.categorie, employes: [] }];
        this.competencesOptions = [...this.competencesOptions, { label: c.nom, value: c.idCompetence }];
        this.afficherDialogCompetence = false;
        this.competenceForm.reset();
        this.messageService.add({ severity: 'success', summary: 'Compétence créée', detail: c.nom });
      },
      error: (err) => {
        const detail = err.status === 409 ? (err.error || 'Cette compétence existe déjà.') : 'Impossible de créer la compétence.';
        this.messageService.add({ severity: 'error', summary: 'Erreur', detail });
      }
    });
  }

  soumettreDomaine(): void {
    if (this.domaineForm.invalid) { this.domaineForm.markAllAsTouched(); return; }
    this.entrepriseService.creerDomaine(this.domaineForm.value).pipe(take(1)).subscribe({
      next: (d) => {
        this.domaines = [...this.domaines, d];
        this.domainesOptions = [...this.domainesOptions, { label: d.nom, value: d.id || (d as any).idDomaine }];
        this.afficherDialogDomaine = false;
        this.domaineForm.reset();
        // Invalide les onglets qui utilisent la liste des domaines dans leurs dropdowns
        this.loaded.tab4 = false;
        this.loaded.tab5 = false;
        this.messageService.add({ severity: 'success', summary: 'Domaine créé', detail: d.nom });
      },
      error: () => this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible de créer le domaine.' })
    });
  }

  soumettreLienCompetence(): void {
    if (this.lienCompetenceForm.invalid) { this.lienCompetenceForm.markAllAsTouched(); return; }
    const v = this.lienCompetenceForm.value;
    this.entrepriseService.ajouterCompetenceEmploye({ idEmploye: v.idEmploye, idCompetence: v.idCompetence, niveauMaitrise: v.niveauMaitrise })
      .pipe(take(1)).subscribe({
        next: (lien) => {
          // Met à jour la liste locale de la compétence concernée
          const comp = this.competences.find(c => c.idCompetence === lien.idCompetence);
          if (comp) {
            const emp = this.employes.find(e => e.idEmploye === lien.idEmploye);
            if (emp) {
              comp.employes.push({ idEmploye: emp.idEmploye as number, nom: emp.nom, prenom: emp.prenom, niveauMaitrise: lien.niveauMaitrise });
            }
          }
          this.afficherDialogLienCompetence = false;
          this.lienCompetenceForm.reset({ niveauMaitrise: 1 });
          this.messageService.add({ severity: 'success', summary: 'Compétence liée', detail: 'Liaison enregistrée avec succès.' });
        },
        error: () => this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible de lier la compétence.' })
      });
  }

  soumettreCertificat(): void {
    if (this.certificatForm.invalid) {
      this.certificatForm.markAllAsTouched();
      this.messageService.add({ severity: 'warn', summary: 'Champs requis', detail: 'Veuillez remplir tous les champs obligatoires.' });
      return;
    }
    if (!this.selectedFile) {
      this.messageService.add({ severity: 'warn', summary: 'Document requis', detail: 'Veuillez sélectionner un fichier.' });
      return;
    }
    const v = this.certificatForm.value;
    let dateIso: string | null = null;
    if (v.jour && v.mois && v.annee) {
      const j = String(v.jour).padStart(2, '0');
      const m = String(v.mois).padStart(2, '0');
      dateIso = `${v.annee}-${m}-${j}`;
    }
    this.entrepriseService.creerCertificat(
      { idEmploye: v.idEmploye, nom: v.nom, organisme: v.organisme, dateExpiration: dateIso, reference: v.reference },
      this.selectedFile
    ).pipe(take(1)).subscribe({
      next: (c) => {
        const emp = this.employes.find(e => e.idEmploye === c.idEmploye);
        this.certificats.push({
          idCertificat: c.idCertificat,
          idEmploye: c.idEmploye,
          nomEmploye: emp?.nom ?? '—',
          prenomEmploye: emp?.prenom ?? '',
          nom: c.nom,
          organisme: c.organisme,
          reference: c.reference,
          nomFichier: c.nomFichier,
          documentType: c.documentType,
          dateExpiration: c.dateExpiration ? String(c.dateExpiration) : null,
        });
        this.afficherDialogCertificat = false;
        this.certificatForm.reset();
        this.selectedFile = null;
        this.messageService.add({ severity: 'success', summary: 'Certificat ajouté', detail: c.nom });
      },
      error: () => this.messageService.add({ severity: 'error', summary: 'Erreur', detail: "Impossible d'ajouter le certificat." })
    });
  }

  soumettreProjet(): void {
    if (this.projetForm.invalid) {
      this.projetForm.markAllAsTouched();
      this.messageService.add({ severity: 'warn', summary: 'Attention', detail: 'Employé, titre et domaine sont obligatoires.' });
      return;
    }
    const v = this.projetForm.value;
    this.entrepriseService.creerProjet({ idEmploye: v.idEmploye, titre: v.titre, idDomaine: v.idDomaine, description: v.description })
      .pipe(take(1)).subscribe({
        next: (p) => {
          const emp = this.employes.find(e => e.idEmploye === p.idEmploye);
          const dom = this.domaines.find(d => (d.id || (d as any).idDomaine) === p.idDomaine);
          this.projets.push({
            idprojet: p.idprojet,
            idEmploye: p.idEmploye,
            nomEmploye: emp?.nom ?? '—',
            prenomEmploye: emp?.prenom ?? '',
            titre: p.titre,
            idDomaine: p.idDomaine,
            nomDomaine: dom?.nom ?? '—',
            description: p.description
          });
          this.afficherDialogProjet = false;
          this.projetForm.reset();
          this.messageService.add({ severity: 'success', summary: 'Projet ajouté', detail: p.titre });
        },
        error: () => this.messageService.add({ severity: 'error', summary: 'Erreur', detail: "Impossible d'ajouter le projet." })
      });
  }

  soumettreProjetEntreprise(): void {
    if (this.projetEntrepriseForm.invalid) {
      this.projetEntrepriseForm.markAllAsTouched();
      this.messageService.add({ severity: 'warn', summary: 'Attention', detail: 'Titre et domaine sont obligatoires.' });
      return;
    }
    const v = this.projetEntrepriseForm.value;
    this.entrepriseService.creerProjetEntreprise({ titre: v.titre, description: v.description, idDomaine: v.idDomaine, idEmployes: v.idEmployes })
      .pipe(take(1)).subscribe({
        next: (pe) => {
          this.projetsEntreprise.push(pe);
          this.afficherDialogProjetEntreprise = false;
          this.projetEntrepriseForm.reset({ idEmployes: [] });
          this.messageService.add({ severity: 'success', summary: 'Projet entreprise ajouté', detail: pe.titre });
        },
        error: () => this.messageService.add({ severity: 'error', summary: 'Erreur', detail: "Impossible d'ajouter le projet." })
      });
  }

  // ─── Fichier (Certificat) ─────────────────────────────────────────────────

  onDragOver(event: DragEvent): void { event.preventDefault(); this.isDragging = true; }
  onDragLeave(event: DragEvent): void { event.preventDefault(); this.isDragging = false; }
  onDrop(event: DragEvent): void {
    event.preventDefault(); this.isDragging = false;
    if (event.dataTransfer?.files?.length) this.handleFile(event.dataTransfer.files[0]);
  }
  onNativeFileSelect(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (input.files?.length) this.handleFile(input.files[0]);
  }
  handleFile(file: File): void { this.selectedFile = file; }
  removeFile(event: Event): void { event.stopPropagation(); this.selectedFile = null; }

  ouvrirDocument(idCertificat: number, nomFichier?: string): void {
    if (!nomFichier) return;
    this.entrepriseService.telechargerDocument(idCertificat).pipe(take(1)).subscribe({
      next: (blob) => {
        const blobUrl = URL.createObjectURL(blob);
        window.open(blobUrl, '_blank');
        setTimeout(() => URL.revokeObjectURL(blobUrl), 60000);
      },
      error: () => this.messageService.add({ severity: 'error', summary: 'Erreur', detail: "Impossible d'ouvrir le document." })
    });
  }
}
