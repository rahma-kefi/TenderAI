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
import { TabViewModule } from 'primeng/tabview';
import { DropdownModule } from 'primeng/dropdown';
import { CalendarModule } from 'primeng/calendar';
import { InputNumberModule } from 'primeng/inputnumber';
import { MultiSelectModule } from 'primeng/multiselect';

import { EntrepriseService } from '../../services/entreprise.service';
import { Poste, Competence, DomaineCompetence, Certificat, EmployeCompetence, CategorieCompetence, Projet, ProjetEntreprise } from '../../models/entreprise.model';
import { EmployeResponse } from '../../models/Employe.model';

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

  postes: Poste[] = [];
  employes: EmployeResponse[] = [];
  competences: Competence[] = [];
  domaines: DomaineCompetence[] = [];
  certificats: Certificat[] = [];
  employeCompetences: EmployeCompetence[] = [];
  categories: CategorieCompetence[] = [];
  projets: Projet[] = [];
  projetsEntreprise: ProjetEntreprise[] = [];

  selectedFile: File | null = null;
  isDragging = false;
  uploadProgress = 0;
  loading = true;

  afficherDialogPoste = false;
  afficherDialogEmploye = false;
  afficherDialogCompetence = false;
  afficherDialogDomaine = false;
  afficherDialogCertificat = false;
  afficherDialogLienCompetence = false;
  afficherDialogProjet = false;
  afficherDialogProjetEntreprise = false;

  expandedPostes: { [key: string]: boolean } = {};
  expandedCompetences: { [key: string]: boolean } = {};
  expandedRowsPE: { [key: string]: boolean } = {};

  posteForm!: FormGroup;
  employeForm!: FormGroup;
  competenceForm!: FormGroup;
  domaineForm!: FormGroup;
  certificatForm!: FormGroup;
  lienCompetenceForm!: FormGroup;
  projetForm!: FormGroup;
  projetEntrepriseForm!: FormGroup;
  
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
    private messageService: MessageService,
    private fb: FormBuilder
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
      anneesExperience: [0, [Validators.min(0)]]
    });

    this.competenceForm = this.fb.group({
      nom: ['', [Validators.required, Validators.pattern(/.*\S.*/)]],
      categorie: ['', Validators.required]
    });

    this.domaineForm = this.fb.group({
      nom: ['', [Validators.required, Validators.pattern(/.*\S.*/)]],
      anneesExperience: [0, [Validators.min(0)]]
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

  toggleRowPE(pe: any): void {
    const key = String(pe.idProjetEntreprise);
    if (this.expandedRowsPE[key]) {
      delete this.expandedRowsPE[key];
    } else {
      this.expandedRowsPE = {};
      this.expandedRowsPE[key] = true;
    }
  }

  ngOnInit(): void {
    this.chargerTout();
  }

  async chargerTout(): Promise<void> {
    this.loading = true;
    try {
      const [postes, employes, competences, categories, domaines, certificats, employeCompetences, projets, projetsEntreprise] =
        await Promise.all([
          firstValueFrom(this.entrepriseService.listerPostes()),
          firstValueFrom(this.entrepriseService.listerEmployes()),
          firstValueFrom(this.entrepriseService.listerCompetences()),
          firstValueFrom(this.entrepriseService.listerCategoriesCompetence()),
          firstValueFrom(this.entrepriseService.listerDomaines()),
          firstValueFrom(this.entrepriseService.listerCertificats()),
          firstValueFrom(this.entrepriseService.listerEmployeCompetences()),
          firstValueFrom(this.entrepriseService.listerProjets()),
          firstValueFrom(this.entrepriseService.listerProjetsEntreprise()),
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
      this.domainesOptions = domaines.map(d => ({ label: d.nom, value: d.id || (d as any).idDomaine }));

      this.certificats = certificats;
      this.employeCompetences = employeCompetences;
      this.projets = projets;
      this.projetsEntreprise = projetsEntreprise;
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

  getEmployesByPoste(idPoste: any): EmployeResponse[] {
    return this.employes.filter(e => e.idPoste === idPoste);
  }

  getLiaisonsByCompetence(idCompetence: any): EmployeCompetence[] {
    return this.employeCompetences.filter(c => c.idCompetence === idCompetence);
  }

  ouvrirDialogEmploye(idPoste?: number): void {
    this.employeForm.reset({ nom: '', prenom: '', idPoste: idPoste || null, anneesExperience: 0 });
    this.afficherDialogEmploye = true;
  }

  ouvrirDialogLiaison(idCompetence?: number): void {
    this.lienCompetenceForm.reset({ idEmploye: null, idCompetence: idCompetence || null, niveauMaitrise: 1 });
    this.afficherDialogLienCompetence = true;
  }


  soumettreProjetEntreprise(): void {
    if (this.projetEntrepriseForm.invalid) {
      this.projetEntrepriseForm.markAllAsTouched();
      this.messageService.add({ severity: 'warn', summary: 'Attention', detail: 'Titre et domaine sont obligatoires.' });
      return;
    }
    const formValues = this.projetEntrepriseForm.value;
    this.entrepriseService.creerProjetEntreprise({
      titre: formValues.titre,
      description: formValues.description,
      idDomaine: formValues.idDomaine,
      idEmployes: formValues.idEmployes
    }).pipe(take(1)).subscribe({
      next: (pe) => {
        this.projetsEntreprise.push(pe);
        this.afficherDialogProjetEntreprise = false;
        this.projetEntrepriseForm.reset({ idEmployes: [] });
        this.messageService.add({ severity: 'success', summary: 'Projet entreprise ajouté', detail: pe.titre });
      },
      error: () => this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible d\'ajouter le projet.' })
    });
  }

  soumettreProjet(): void {
    if (this.projetForm.invalid) {
        this.projetForm.markAllAsTouched();
        this.messageService.add({ severity: 'warn', summary: 'Attention', detail: 'Employé, titre et domaine sont obligatoires.' });
        return;
    }
    const formValues = this.projetForm.value;
    this.entrepriseService.creerProjet({
      idEmploye: formValues.idEmploye,
      titre: formValues.titre,
      idDomaine: formValues.idDomaine,
      description: formValues.description
    }).pipe(take(1)).subscribe({
      next: (p) => {
        this.projets.push(p);
        this.afficherDialogProjet = false;
        this.projetForm.reset();
        this.messageService.add({ severity: 'success', summary: 'Projet ajouté', detail: p.titre });
      },
      error: () => this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible d\'ajouter le projet.' })
    });
  }

  soumettrePoste(): void {
    if (this.posteForm.invalid) {
      this.posteForm.markAllAsTouched();
      return;
    }
    const formValues = this.posteForm.value;
    this.entrepriseService.creerPoste(formValues).pipe(take(1)).subscribe({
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
    if (this.employeForm.invalid) {
      this.employeForm.markAllAsTouched();
      return;
    }
    const formValues = this.employeForm.value;
    this.entrepriseService.creerEmploye({
      nom: formValues.nom,
      prenom: formValues.prenom,
      idPoste: formValues.idPoste,
      anneesExperience: formValues.anneesExperience || 0
    }).pipe(take(1)).subscribe({
      next: (e) => {
        this.employes.push(e);
        this.employesOptions.push({ label: `${e.nom} ${e.prenom}`, value: e.idEmploye as number });
        this.afficherDialogEmploye = false;
        this.employeForm.reset({ anneesExperience: 0 });
        this.messageService.add({ severity: 'success', summary: 'Employé ajouté', detail: `${e.nom} ${e.prenom}` });
      },
      error: () => this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible d\'ajouter l\'employé.' })
    });
  }

  soumettreCompetence(): void {
    if (this.competenceForm.invalid) {
      this.competenceForm.markAllAsTouched();
      this.messageService.add({ severity: 'warn', summary: 'Attention', detail: 'Le nom et la catégorie sont obligatoires.' });
      return;
    }
    const formValues = this.competenceForm.value;
    this.entrepriseService.creerCompetence(formValues).pipe(take(1)).subscribe({
      next: (c) => {
        this.competences.push(c);
        this.competencesOptions.push({ label: c.nom, value: c.idCompetence });
        this.afficherDialogCompetence = false;
        this.competenceForm.reset();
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
    if (this.domaineForm.invalid) {
      this.domaineForm.markAllAsTouched();
      return;
    }
    const formValues = this.domaineForm.value;
    this.entrepriseService.creerDomaine(formValues).pipe(take(1)).subscribe({
      next: (d) => {
        this.domaines.push(d);
        this.afficherDialogDomaine = false;
        this.domaineForm.reset({ anneesExperience: 0 });
        this.messageService.add({ severity: 'success', summary: 'Domaine créé', detail: d.nom });
      },
      error: () => this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible de créer le domaine.' })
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

    const formValues = this.certificatForm.value;

    let dateIso: string | null = null;
    if (formValues.jour && formValues.mois && formValues.annee) {
      const j = String(formValues.jour).padStart(2, '0');
      const m = String(formValues.mois).padStart(2, '0');
      dateIso = `${formValues.annee}-${m}-${j}`;
    }

    const req = {
      idEmploye: formValues.idEmploye,
      nom: formValues.nom,
      organisme: formValues.organisme,
      dateExpiration: dateIso,
      reference: formValues.reference
    };

    this.entrepriseService.creerCertificat(req, this.selectedFile).pipe(take(1)).subscribe({
      next: (c) => {
        this.certificats.push(c);
        this.afficherDialogCertificat = false;
        this.certificatForm.reset();
        this.selectedFile = null;
        this.messageService.add({ severity: 'success', summary: 'Certificat ajouté', detail: c.nom });
      },
      error: () => this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible d\'ajouter le certificat.' })
    });
  }

  onDragOver(event: DragEvent): void {
    event.preventDefault();
    this.isDragging = true;
  }

  onDragLeave(event: DragEvent): void {
    event.preventDefault();
    this.isDragging = false;
  }

  onDrop(event: DragEvent): void {
    event.preventDefault();
    this.isDragging = false;
    if (event.dataTransfer?.files && event.dataTransfer.files.length > 0) {
      this.handleFile(event.dataTransfer.files[0]);
    }
  }

  onNativeFileSelect(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (input.files && input.files.length > 0) {
      this.handleFile(input.files[0]);
    }
  }

  handleFile(file: File): void {
    this.selectedFile = file;
    // Pas besoin de lire en base64 — le fichier est envoyé directement via FormData
  }

  removeFile(event: Event): void {
    event.stopPropagation();
    this.selectedFile = null;
  }

  soumettreLienCompetence(): void {
    if (this.lienCompetenceForm.invalid) {
      this.lienCompetenceForm.markAllAsTouched();
      return;
    }
    const formValues = this.lienCompetenceForm.value;
    this.entrepriseService.ajouterCompetenceEmploye({
      idEmploye: formValues.idEmploye,
      idCompetence: formValues.idCompetence,
      niveauMaitrise: formValues.niveauMaitrise
    }).pipe(take(1)).subscribe({
      next: (lien) => {
        this.employeCompetences.push(lien);
        this.afficherDialogLienCompetence = false;
        this.lienCompetenceForm.reset({ niveauMaitrise: 1 });
        this.messageService.add({ severity: 'success', summary: 'Compétence liée', detail: 'Liaison enregistrée avec succès.' });
      },
      error: () => this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible de lier la compétence.' })
    });
  }


  ouvrirDocument(certificat: Certificat): void {
    if (!certificat.nomFichier) return;
    this.entrepriseService.telechargerDocument(certificat.idCertificat).pipe(take(1)).subscribe({
      next: (blob) => {
        const blobUrl = URL.createObjectURL(blob);
        window.open(blobUrl, '_blank');
        // Libère la mémoire après 60s (laisse le temps d'afficher le fichier)
        setTimeout(() => URL.revokeObjectURL(blobUrl), 60000);
      },
      error: () => this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible d\'ouvrir le document.' })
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
