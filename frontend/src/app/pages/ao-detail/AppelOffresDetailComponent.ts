

import { Component, OnInit, DestroyRef, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterModule } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, FormsModule, Validators } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { AuthService } from '../../services/auth.service';

import { TableModule } from 'primeng/table';
import { TabViewModule } from 'primeng/tabview';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { DropdownModule } from 'primeng/dropdown';
import { InputTextModule } from 'primeng/inputtext';
import { InputTextareaModule } from 'primeng/inputtextarea';
import { CalendarModule } from 'primeng/calendar';
import { TagModule } from 'primeng/tag';
import { ToastModule } from 'primeng/toast';
import { MessageService } from 'primeng/api';

import { AppelOffresService } from '../../services/appel-offres.service';
import { LotService } from '../../services/lot.service';
import { ExigenceService } from '../../services/exigence.service';
import { JalonService } from '../../services/jalon.service';
import { ReferentielService } from '../../services/referentiel.service';

import { AppelOffres } from '../../models/appel-offres.model';
import { Lot, LotCreationRequest } from '../../models/lot.model';
import { Exigence, ExigenceCreationRequest } from '../../models/exigence.model';
import { Jalon, JalonCreationRequest } from '../../models/jalon.model';
import { TypeExigence, Niveau } from '../../models/referentiels.model';
import { MatriceConformite } from '../../models/matrice-conformite.model';

@Component({
  selector: 'app-appel-offres-detail',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule, FormsModule, RouterModule, TableModule, TabViewModule, ButtonModule,
    DialogModule, DropdownModule, InputTextModule, InputTextareaModule, CalendarModule,
    TagModule, ToastModule
  ],
  providers: [MessageService],
  templateUrl: './AppelOffresDetail.component.html',
  styleUrls: ['./AppelOffresDetail.component.css']
})
export class AppelOffresDetailComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private destroyRef = inject(DestroyRef);
  private fb = inject(FormBuilder);
  private messageService = inject(MessageService);
  //un service Angular de sécurité pour bloquer l'injection de scripts malveillants
  private sanitizer = inject(DomSanitizer);
  private authService = inject(AuthService);

  private aoService = inject(AppelOffresService);
  private lotService = inject(LotService);
  private exigenceService = inject(ExigenceService);
  private jalonService = inject(JalonService);
  private referentielService = inject(ReferentielService);

  idAppelOffres = Number(this.route.snapshot.paramMap.get('id'));

  appelOffres = signal<AppelOffres | null>(null);
  lots = signal<Lot[]>([]);
  exigences = signal<Exigence[]>([]);
  jalons = signal<Jalon[]>([]);
  typesExigence = signal<TypeExigence[]>([]);
  niveaux = signal<Niveau[]>([]);

  // ----- Navbar (identique à l'écran d'accueil) -----
  username = signal('');
  roleLabel = signal('');
  isChefProjet = signal(false);
  isAdmin = signal(false);
  isCommercial = signal(false);

  // ----- Visionneuse PDF -----
  documentUrl = signal<SafeResourceUrl | null>(null);
  pdfChargement = signal(true);
  pdfErreur = signal(false);
  private objectUrlBrut: string | null = null;

  // ----- Extraction IA -----
  chargementExtraction = signal(false);

  // ----- Matrice de Conformité -----
  chargementMatrice = signal(false);
  matriceData = signal<MatriceConformite | null>(null);

  // PrimeNG v17 TabView travaille avec un index (number) et non une valeur string.
  // On maintient un index actif et on en déduit l'onglet logique par calcul.
  ongletIndex = signal<number>(0);

  // 0 = toutes, 1 = exigences, 2..N+1 = lots, N+2 = jalons, N+3 = matrice
  ongletActif = computed<string>(() => {
    const idx = this.ongletIndex();
    const lotsCount = this.lots().length;
    if (idx === 0) return 'toutes';
    if (idx === 1) return 'exigences';
    if (idx === lotsCount + 2) return 'jalons';
    if (idx === lotsCount + 3) return 'matrice';
    return String(this.lots()[idx - 2]?.idLot ?? 'toutes');
  });

  onTabChange(index: number): void {
    this.ongletIndex.set(index);
  }

  /** Calcule l'index de l'onglet Matrice dans le TabView */
  private indexOngletMatrice(): number {
    return this.lots().length + 3; // toutes(0) + exigences(1) + lots + jalons + matrice
  }

  // Filtrage local — Exigences
  filtreTypeExigence = signal<number | null>(null);
  filtreValidationExigence = signal<string | null>(null);

  exigencesOnglet = computed(() => {
    const onglet = this.ongletActif();
    const filtreType = this.filtreTypeExigence();
    const filtreVal = this.filtreValidationExigence();
    let res = this.exigences();

    if (onglet !== 'toutes' && onglet !== 'exigences' && onglet !== 'jalons') {
      res = res.filter(e => e.idLot === Number(onglet));
    }

    if (filtreType) {
      res = res.filter(e => e.type?.idTypeExigence === filtreType);
    }
    if (filtreVal) {
      res = res.filter(e => e.statutValidation === filtreVal);
    }
    return res;
  });

  // Filtrage local — Jalons
  filtreValidationJalon = signal<string | null>(null);

  jalonsFiltres = computed(() => {
    const filtreVal = this.filtreValidationJalon();
    if (!filtreVal) return this.jalons();
    return this.jalons().filter(j => j.statutValidation === filtreVal);
  });

  dialogLotVisible = signal(false);
  dialogExigenceVisible = signal(false);
  dialogJalonVisible = signal(false);

  lotForm = this.fb.nonNullable.group({
    numero: ['', Validators.required],
    intitule: ['', Validators.required]
  });

  exigenceForm = this.fb.nonNullable.group({
    idTypeExigence: [null as number | null, Validators.required],
    libelle: ['', Validators.required],
    description: [''],
    idNiveau: [null as number | null, Validators.required],
    idLot: [null as number | null]
  });

  jalonForm = this.fb.nonNullable.group({
    libelle: ['', Validators.required],
    datePrevue: [null as Date | null, Validators.required]
  });

  ngOnInit(): void {
    this.authService.user$.subscribe(user => {
      if (user) {
        this.username.set(user.username);
        this.roleLabel.set(this.libelleRole(user.roles));
        this.isChefProjet.set(user.roles.includes('CHEF_PROJET'));
        this.isAdmin.set(user.roles.includes('ADMIN'));
        this.isCommercial.set(user.roles.includes('COMMERCIAL'));
      }
    });

    this.chargerAppelOffres();
    this.chargerLots();
    this.chargerExigences();
    this.chargerJalons();
    this.chargerDocument();

    this.destroyRef.onDestroy(() => {
      if (this.objectUrlBrut) URL.revokeObjectURL(this.objectUrlBrut);
    });

    this.referentielService.listerTypesExigence()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: t => { console.log('[Referentiel] types chargés:', t); this.typesExigence.set(t); },
        error: (e: HttpErrorResponse) => console.error('[Referentiel] ERREUR types exigence', e.status, e.message, e.error)
      });

    this.referentielService.listerNiveaux()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: n => { console.log('[Referentiel] niveaux chargés:', n); this.niveaux.set(n); },
        error: (e: HttpErrorResponse) => console.error('[Referentiel] ERREUR niveaux', e.status, e.message, e.error)
      });
  }

  private chargerAppelOffres(): void {
    this.aoService.getById(this.idAppelOffres)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(ao => this.appelOffres.set(ao));
  }

  private chargerLots(): void {
    this.lotService.getByAppelOffresId(this.idAppelOffres)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(l => this.lots.set(l));
  }

  private chargerExigences(): void {
    this.exigenceService.getByAppelOffresId(this.idAppelOffres)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(e => this.exigences.set(e));
  }

  private chargerJalons(): void {
    this.jalonService.getByAppelOffresId(this.idAppelOffres)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(j => this.jalons.set(j));
  }

  private chargerDocument(): void {
    this.pdfChargement.set(true);
    this.pdfErreur.set(false);
    this.aoService.getDocument(this.idAppelOffres)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (blob) => {
          if (blob.size === 0) {
            this.pdfChargement.set(false);
            this.pdfErreur.set(true);
            return;
          }
          this.objectUrlBrut = URL.createObjectURL(new Blob([blob], { type: 'application/pdf' }));
          this.documentUrl.set(this.sanitizer.bypassSecurityTrustResourceUrl(this.objectUrlBrut));
          this.pdfChargement.set(false);
        },
        error: (e: HttpErrorResponse) => {
          console.error('[Document] ERREUR chargement PDF', e.status, e.message);
          this.pdfChargement.set(false);
          this.pdfErreur.set(true);
        }
      });
  }

  lancerExtraction(): void {
    this.chargementExtraction.set(true);
    this.aoService.extraire(this.idAppelOffres).pipe().subscribe({
      next: (res) => {
        this.chargementExtraction.set(false);
        this.messageService.add({
          severity: 'success',
          summary: 'Extraction terminée',
          detail: `${res.exigencesCreees} exigences et ${res.jalonsCreees} jalons extraits.`
        });
        this.chargerAppelOffres();
        this.chargerExigences();
        this.chargerJalons();
      },
      error: (e: HttpErrorResponse) => {
        this.chargementExtraction.set(false);
        this.messageService.add({ severity: 'error', summary: 'Échec de l\'extraction IA', detail: e.error?.message ?? e.message });
      }
    });
  }

  genererMatrice(): void {
    this.chargementMatrice.set(true);
    this.aoService.genererMatrice(this.idAppelOffres).pipe().subscribe({
      next: (res) => {
        this.chargementMatrice.set(false);
        this.matriceData.set(res);
        
        // Attendre que le cycle de détection de changement Angular rende le nouvel onglet dans le DOM
        setTimeout(() => {
          this.ongletIndex.set(this.indexOngletMatrice());
        });

        this.messageService.add({
          severity: 'success',
          summary: 'Matrice de Conformité générée',
          detail: `Score global de conformité : ${res.scoreConformite}% — Voir l'onglet "Matrice".`,
          life: 6000
        });
      },
      error: (e: HttpErrorResponse) => {
        this.chargementMatrice.set(false);
        this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible de générer la matrice.' });
      }
    });
  }

  exporterMatriceExcel(): void {
    const matrice = this.matriceData();
    if (!matrice) {
      this.messageService.add({ severity: 'warn', summary: 'Aucune matrice', detail: 'Générez d\'abord la matrice avant de l\'exporter.' });
      return;
    }
    this.aoService.telechargerMatriceExcel(this.idAppelOffres, matrice).pipe().subscribe({
      next: (blob) => {
        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `matrice-conformite-ao-${this.idAppelOffres}.xlsx`;
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        window.URL.revokeObjectURL(url);
        this.messageService.add({ severity: 'success', summary: 'Export Excel', detail: 'Fichier téléchargé avec succès.' });
      },
      error: () => this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Échec du téléchargement.' })
    });
  }

  statutLabel(statut: string): string {
    switch (statut) {
      case 'TEL': return 'Téléversé';
      case 'ENC': return 'Analyse en cours';
      case 'ANA': return 'Analysé';
      case 'VLD': return 'Validé';
      default: return statut;
    }
  }

  private libelleRole(roles: string[]): string {
    if (roles.includes('ADMIN')) return 'Administrateur';
    if (roles.includes('CHEF_PROJET')) return 'Chef de projet';
    if (roles.includes('COMMERCIAL')) return 'Commercial';
    return '';
  }

  logout(): void {
    this.authService.logout();
  }

  // --- Lot ---

  ouvrirDialogLot(): void {
    this.lotForm.reset();
    this.dialogLotVisible.set(true);
  }

  enregistrerLot(): void {
    if (this.lotForm.invalid) return;
    const dto: LotCreationRequest = this.lotForm.getRawValue();
    console.log('[Lot] POST vers:', this.idAppelOffres, dto);
    this.lotService.creer(this.idAppelOffres, dto).pipe().subscribe({
      next: () => {
        this.messageService.add({ severity: 'success', summary: 'Lot ajouté' });
        this.dialogLotVisible.set(false);
        this.chargerLots();
      },
      error: (e: HttpErrorResponse) => {
        console.error('[Lot] ERREUR ajout', e.status, e.error);
        this.messageService.add({ severity: 'error', summary: `Échec ajout lot (${e.status})`, detail: e.error?.message ?? e.message });
      }
    });
  }

  // --- Exigence ---

  ouvrirDialogExigence(): void {
    // Pré-sélectionne le lot courant si on est sur un onglet de lot précis — évite à
    // l'utilisateur de le rechoisir alors qu'il vient de cliquer "+" depuis cet onglet.
    const onglet = this.ongletActif();
    const idLotPreselectionne = onglet !== 'toutes' && onglet !== 'jalons' ? Number(onglet) : null;
    this.exigenceForm.reset({ idLot: idLotPreselectionne });
    this.dialogExigenceVisible.set(true);
  }

  enregistrerExigence(): void {
    console.log('[Exigence] formulaire valide?', this.exigenceForm.valid, 'valeurs:', this.exigenceForm.getRawValue());
    if (this.exigenceForm.invalid) {
      console.warn('[Exigence] formulaire invalide, erreurs:', this.exigenceForm.errors, this.exigenceForm.controls);
      return;
    }
    const v = this.exigenceForm.getRawValue();
    const dto: ExigenceCreationRequest = {
      idTypeExigence: v.idTypeExigence!,
      libelle: v.libelle,
      description: v.description || null,
      idNiveau: v.idNiveau!,
      idLot: v.idLot ?? undefined
    };
    console.log('[Exigence] POST vers idAppelOffres=', this.idAppelOffres, 'dto=', dto);
    this.exigenceService.creerManuellement(this.idAppelOffres, dto).pipe().subscribe({
      next: () => {
        this.messageService.add({ severity: 'success', summary: 'Exigence ajoutée' });
        this.dialogExigenceVisible.set(false);
        this.chargerExigences();
      },
      error: (e: HttpErrorResponse) => {
        console.error('[Exigence] ERREUR ajout', e.status, e.error);
        this.messageService.add({ severity: 'error', summary: `Échec ajout exigence (${e.status})`, detail: e.error?.message ?? e.message });
      }
    });
  }

  valider(exigence: Exigence): void {
    this.exigenceService.valider(this.idAppelOffres, exigence.idExigence).pipe().subscribe({
      next: () => this.chargerExigences(),
      error: () => this.messageService.add({ severity: 'error', summary: 'Échec de la validation' })
    });
  }

  rejeter(exigence: Exigence): void {
    this.exigenceService.rejeter(this.idAppelOffres, exigence.idExigence).pipe().subscribe({
      next: () => this.chargerExigences(),
      error: () => this.messageService.add({ severity: 'error', summary: 'Échec du rejet' })
    });
  }

  // --- Jalon ---

  validerJalon(jalon: Jalon): void {
    this.jalonService.valider(jalon.idAppelOffres,jalon.idJalon).pipe().subscribe({
      next: () => this.chargerJalons(),
      error: () => this.messageService.add({ severity: 'error', summary: 'Échec de la validation' })
    });
  }

  ouvrirDialogJalon(): void {
    this.jalonForm.reset();
    this.dialogJalonVisible.set(true);
  }

  enregistrerJalon(): void {
    console.log('[Jalon] formulaire valide?', this.jalonForm.valid, 'valeurs:', this.jalonForm.getRawValue());
    if (this.jalonForm.invalid) {
      console.warn('[Jalon] formulaire invalide, erreurs:', this.jalonForm.controls);
      return;
    }
    const v = this.jalonForm.getRawValue();
    const dto: JalonCreationRequest = {
      libelle: v.libelle,
      datePrevue: v.datePrevue!.toISOString().slice(0, 10)
    };
    console.log('[Jalon] POST vers idAppelOffres=', this.idAppelOffres, 'dto=', dto);
    this.jalonService.creerManuellement(this.idAppelOffres, dto).subscribe({
      next: () => {
        this.messageService.add({ severity: 'success', summary: 'Jalon ajouté' });
        this.dialogJalonVisible.set(false);
        this.chargerJalons();
      },
      error: (e: HttpErrorResponse) => {
        console.error('[Jalon] ERREUR ajout', e.status, e.error);
        this.messageService.add({ severity: 'error', summary: `Échec ajout jalon (${e.status})`, detail: e.error?.message ?? e.message });
      }
    });
  }
}