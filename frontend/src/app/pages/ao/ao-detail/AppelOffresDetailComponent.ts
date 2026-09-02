

import { Component, OnInit, DestroyRef, computed, inject, signal, ViewChild, ElementRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterModule } from '@angular/router';
import { FormBuilder, ReactiveFormsModule, FormsModule, Validators } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { firstValueFrom, take } from 'rxjs';
import { AuthService } from '../../../services/auth.service';
import { renderAsync } from 'docx-preview';

import { TableModule } from 'primeng/table';
import { TabViewModule } from 'primeng/tabview';
import { AccordionModule } from 'primeng/accordion';
import { ButtonModule } from 'primeng/button';
import { DialogModule } from 'primeng/dialog';
import { DropdownModule } from 'primeng/dropdown';
import { InputTextModule } from 'primeng/inputtext';
import { InputTextareaModule } from 'primeng/inputtextarea';
import { CalendarModule } from 'primeng/calendar';
import { TagModule } from 'primeng/tag';
import { ToastModule } from 'primeng/toast';
import { MessageService } from 'primeng/api';

import { AppelOffresService } from '../../../services/appel-offres.service';
import { LotService } from '../../../services/lot.service';
import { ExigenceService } from '../../../services/exigence.service';
import { JalonService } from '../../../services/jalon.service';
import { ReferentielService } from '../../../services/referentiel.service';

import { AppelOffres } from '../../../models/appel-offres.model';
import { Lot, LotCreationRequest } from '../../../models/lot.model';
import { Exigence, ExigenceCreationRequest, ExigenceUpdateRequest } from '../../../models/exigence.model';
import { Jalon, JalonCreationRequest, JalonUpdateRequest } from '../../../models/jalon.model';
import { TypeExigence, Niveau } from '../../../models/referentiels.model';
import { MatriceConformite } from '../../../models/matrice-conformite.model';

@Component({
  selector: 'app-appel-offres-detail',
  standalone: true,
  imports: [
    CommonModule, ReactiveFormsModule, FormsModule, RouterModule, TableModule, TabViewModule, AccordionModule, ButtonModule,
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
  private sanitizer = inject(DomSanitizer);
  private authService = inject(AuthService);

  private aoService = inject(AppelOffresService);
  private lotService = inject(LotService);
  private exigenceService = inject(ExigenceService);
  private jalonService = inject(JalonService);
  private referentielService = inject(ReferentielService);

  idAppelOffres = Number(this.route.snapshot.paramMap.get('id'));
  titre = String(this.route.snapshot.paramMap.get('titre'));

  appelOffres = signal<AppelOffres | null>(null);
  lots = signal<Lot[]>([]);
  exigences = signal<Exigence[]>([]);
  jalons = signal<Jalon[]>([]);
  typesExigence = signal<TypeExigence[]>([]);
  niveaux = signal<Niveau[]>([]);

  username = signal('');
  roleLabel = signal('');
  isChefProjet = signal(false);
  isAdmin = signal(false);
  isCommercial = signal(false);

  documentUrl = signal<SafeResourceUrl | null>(null);
  documentType = signal<string>('');
  private documentBlob: Blob | null = null;
  docChargement = signal(true);
  docErreur = signal(false);
  private objectUrlBrut: string | null = null;
  private objectUrlContentType: string = 'application/octet-stream';

  chargementExtractionLocal = signal(false);
  chargementExtraction = computed(() => {
    return this.chargementExtractionLocal() || this.appelOffres()?.statut === 'ENC';
  });

  chargementMatrice = signal(false);
  validationAoEnCours = signal(false);
  //contient la matrice affichée (qu'elle vienne de la BDD ou d'une génération IA) */
  matriceData = signal<MatriceConformite | null>(null);
  //true si la matrice a déjà été générée et persistée en base de données.
   
  matricePersistee = signal(false);

  // On maintient un index actif et on en déduit l'onglet logique par calcul.
  ongletIndex = signal<number>(0);

  // 0 = toutes, 1 = exigences, 2 = lots, 3 = jalons, 4 = matrice
  ongletActif = computed<string>(() => {
    const idx = this.ongletIndex();
    if (idx === 0) return 'toutes';
    if (idx === 1) return 'exigences';
    if (idx === 2) return 'lots';
    if (idx === 3) return 'jalons';
    if (idx === 4) return 'matrice';
    return 'toutes';
  });

  onTabChange(index: number): void {
    this.ongletIndex.set(index);
  }

  // Calcule l'index de l'onglet Matrice dans le TabView */
  private indexOngletMatrice(): number {
    return 4; // toutes(0) + exigences(1) + lots(2) + jalons(3) + matrice(4)
  }

  

  // Filtrage par lot
  exigencesDuLot(idLot: number): Exigence[] {
    return this.exigences().filter(e => e.idLot === idLot);
  }

  // Filtrage local — Exigences
  filtreTypeExigence = signal<number | null>(null);
  filtreValidationExigence = signal<string | null>(null);

  exigencesOnglet = computed(() => {
    const onglet = this.ongletActif();
    const filtreType = this.filtreTypeExigence();
    const filtreVal = this.filtreValidationExigence();
    let res = this.exigences();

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
  editingJalonId = signal<number | null>(null);
  editingExigenceId = signal<number | null>(null);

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
    datePrevue: ['', Validators.required]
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

    // Restauration état chargement matrice
    const generatingTimeStr = localStorage.getItem(`matrice_generating_${this.idAppelOffres}`);
    if (generatingTimeStr) {
      const generatingTime = parseInt(generatingTimeStr, 10);
      if (Date.now() - generatingTime < 5 * 60 * 1000) {
        this.chargementMatrice.set(true);
        setTimeout(() => {
          this.chargementMatrice.set(false);
          localStorage.removeItem(`matrice_generating_${this.idAppelOffres}`);
        }, (5 * 60 * 1000) - (Date.now() - generatingTime));
      } else {
        localStorage.removeItem(`matrice_generating_${this.idAppelOffres}`);
      }
    }

    this.chargerAppelOffres();
    this.chargerLots();
    this.chargerExigences();
    this.chargerJalons();
    this.chargerDocument();
    this.chargerMatriceDepuisBase();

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

  private pollInterval: any;

  private chargerAppelOffres(): void {
    this.aoService.getById(this.idAppelOffres)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(ao => {
        const statutPrecedent = this.appelOffres()?.statut;
        this.appelOffres.set(ao);
        
        if (statutPrecedent === 'ENC' && ao.statut !== 'ENC') {
          this.chargerLots();
          this.chargerExigences();
          this.chargerJalons();
          this.messageService.add({ severity: 'success', summary: 'Analyse terminée', detail: "Les exigences et jalons ont été mis à jour." });
        }

        if (ao.statut === 'ENC') {
          this.startPolling();
        } else {
          this.stopPolling();
        }
      });
  }

  private startPolling(): void {
    if (this.pollInterval) return;
    this.pollInterval = setInterval(() => {
      this.aoService.getById(this.idAppelOffres).subscribe(ao => {
        const statutPrecedent = this.appelOffres()?.statut;
        this.appelOffres.set(ao);

        if (statutPrecedent === 'ENC' && ao.statut !== 'ENC') {
          this.chargerLots();
          this.chargerExigences();
          this.chargerJalons();
          this.messageService.add({ severity: 'success', summary: 'Analyse terminée', detail: "Les données extraites sont disponibles." });
          this.stopPolling();
        }
      });
    }, 5000);
  }

  private stopPolling(): void {
    if (this.pollInterval) {
      clearInterval(this.pollInterval);
      this.pollInterval = null;
    }
  }

  ngOnDestroy(): void {
    this.stopPolling();
  }

  private async chargerLots(): Promise<void> {
    try {
      this.lots.set(await firstValueFrom(this.lotService.getByAppelOffresId(this.idAppelOffres)));
    } catch (e) {
      console.error('[Lots] Erreur chargement', e);
    }
  }

  private async chargerExigences(): Promise<void> {
    try {
      const data = await firstValueFrom(this.exigenceService.getByAppelOffresId(this.idAppelOffres));
      // On trie par ID pour que l'ordre reste fixe même après une modification
      this.exigences.set(data.sort((a, b) => a.idExigence - b.idExigence));
    } catch (e) {
      console.error('[Exigences] Erreur chargement', e);
    }
  }

  private async chargerJalons(): Promise<void> {
    try {
      const data = await firstValueFrom(this.jalonService.getByAppelOffresId(this.idAppelOffres));
      // On trie par ID pour que l'ordre reste fixe
      this.jalons.set(data.sort((a, b) => a.idJalon - b.idJalon));
    } catch (e) {
      console.error('[Jalons] Erreur chargement', e);
    }
  }

  private chargerDocument(): void {
    this.docChargement.set(true);
    this.docErreur.set(false);
    this.aoService.getDocumentAvecHeaders(this.idAppelOffres)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (response) => {
          const blob = response.body;
          if (!blob || blob.size === 0) {
            this.docChargement.set(false);
            this.docErreur.set(true);
            return;
          }
          // Utiliser le vrai content-type retourné par le backend
          const contentType = response.headers.get('Content-Type') || 'application/octet-stream';
          this.documentType.set(contentType);
          this.documentBlob = blob;
          
          this.objectUrlBrut = URL.createObjectURL(new Blob([blob], { type: contentType }));
          this.documentUrl.set(this.sanitizer.bypassSecurityTrustResourceUrl(this.objectUrlBrut));
          
          if (contentType === 'application/vnd.openxmlformats-officedocument.wordprocessingml.document') {
             setTimeout(() => {
                const container = document.querySelector('.docx-preview-container') as HTMLElement;
                if (container) {
                    renderAsync(blob, container, undefined, { className: 'docx', inWrapper: true, ignoreWidth: true })
                        .then(() => console.log('docx rendered'))
                        .catch(err => console.error('docx error', err));
                }
             }, 100);
          }
          
          this.docChargement.set(false);
        },
        error: (e: HttpErrorResponse) => {
          console.error('[Document] ERREUR chargement document', e.status, e.message);
          this.docChargement.set(false);
          this.docErreur.set(true);
        }
      });
  }

  telechargerDocument(): void {
     if (this.documentBlob && this.objectUrlBrut) {
        const a = document.createElement('a');
        a.href = this.objectUrlBrut;
        a.download = this.appelOffres()?.nomFichierOriginal || 'document';
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
     }
  }

  lancerExtraction(): void {
    this.chargementExtractionLocal.set(true);
    this.aoService.extraire(this.idAppelOffres).pipe(take(1)).subscribe({
      next: (res) => {
        this.chargementExtractionLocal.set(false);
        this.messageService.add({
          severity: 'info',
          summary: 'Extraction lancée',
          detail: `L'analyse du document est en cours...`
        });
        const current = this.appelOffres();
        if (current) {
          this.appelOffres.set({ ...current, statut: 'ENC' });
        }
        this.startPolling();
      },
      error: (e: HttpErrorResponse) => {
        this.chargementExtractionLocal.set(false);
        this.messageService.add({ severity: 'error', summary: 'Échec de l\'extraction IA', detail: e.error?.message ?? e.message });
      }
    });
  }

  private async chargerMatriceDepuisBase(): Promise<void> {
    try {
      const res = await firstValueFrom(this.aoService.chargerMatrice(this.idAppelOffres));
      if (res) {
        this.matriceData.set(res);
        this.matricePersistee.set(true);
      }
    } catch (e: any) {
      console.warn('[Matrice] Impossible de charger la matrice depuis la base :', e.status, e.message);
    }
  }

  genererMatrice(): void {
    this.chargementMatrice.set(true);
    localStorage.setItem(`matrice_generating_${this.idAppelOffres}`, Date.now().toString());

    this.aoService.genererMatrice(this.idAppelOffres).pipe().subscribe({
      next: (res) => {
        this.chargementMatrice.set(false);
        localStorage.removeItem(`matrice_generating_${this.idAppelOffres}`);
        this.matriceData.set(res);
        this.matricePersistee.set(true);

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
        localStorage.removeItem(`matrice_generating_${this.idAppelOffres}`);
        this.messageService.add({ severity: 'error', summary: 'Erreur', detail: 'Impossible de générer la matrice.' });
      }
    });
  }

  
  validerAO(): void {
    const ao = this.appelOffres();
    if (!ao || ao.statut !== 'ANA') return;
    this.validationAoEnCours.set(true);
    this.aoService.validerAppelOffres(this.idAppelOffres).subscribe({
      next: (aoMisAJour) => {
        this.appelOffres.set(aoMisAJour);
        this.validationAoEnCours.set(false);
        this.messageService.add({
          severity: 'success',
          summary: 'AO validé',
          detail: "L'appel d'offres a été validé avec succès."
        });
      },
      error: (e: HttpErrorResponse) => {
        this.validationAoEnCours.set(false);
        this.messageService.add({
          severity: 'error',
          summary: 'Erreur de validation',
          detail: e.error?.message ?? e.message
        });
      }
    });
  }

  exporterMatriceExcel(): void {
    // Vérification préalable : la matrice doit exister en mémoire (et donc en BDD)
    if (!this.matriceData()) {
      this.messageService.add({ severity: 'warn', summary: 'Aucune matrice', detail: 'Générez d\'abord la matrice avant de l\'exporter.' });
      return;
    }
    // GET sans body — le fichier Excel est déjà sauvegardé en base
    this.aoService.telechargerMatriceExcel(this.idAppelOffres).pipe().subscribe({
      next: (response) => {
        const blob = response.body;
        if (!blob) return;

        // On extrait le nom du fichier depuis l'en-tête du backend (Content-Disposition)
        let filename = `matrice-conformite-ao-${this.idAppelOffres}.xlsx`; // fallback
        const contentDisposition = response.headers.get('Content-Disposition');
        if (contentDisposition) {
          // On cherche filename="nomdufichier.xlsx"
          const matches = /filename[^;=\n]*=((['"]).*?\2|[^;\n]*)/.exec(contentDisposition);
          if (matches != null && matches[1]) {
            filename = matches[1].replace(/['"]/g, '');
          }
        }

        const url = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = filename; // On utilise le nom fourni par le backend !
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

  //pour vérifier si le texte reçu du backend ressemble exactement à une date au format(AAAA-MM-JJ)
  formatDateJalon(val: string): string {
    if (!val) return '';
    const match = val.match(/^(\d{4})-(\d{2})-(\d{2})$/);  
    if (match) {
      return `${match[3]}/${match[2]}/${match[1]}`;
    }
    return val;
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

  // Lot 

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

  // Exigence 

  ouvrirDialogExigence(idLotPreselectionne: number | null = null): void {
    this.editingExigenceId.set(null);
    this.exigenceForm.reset({ idLot: idLotPreselectionne });
    this.dialogExigenceVisible.set(true);
  }

  modifierExigence(exigence: Exigence): void {
    this.editingExigenceId.set(exigence.idExigence);
    this.exigenceForm.patchValue({    //on pré-remplit le formulaire
      idTypeExigence: exigence.type?.idTypeExigence ?? null,
      libelle: exigence.libelle,
      description: exigence.description ?? '',
      idNiveau: exigence.niveau?.idNiveau ?? null,
      idLot: exigence.idLot ?? null
    });
    this.dialogExigenceVisible.set(true);  //ouvre le dialog à l'écran
  }

  enregistrerExigence(): void {
    console.log('[Exigence] formulaire valide?', this.exigenceForm.valid, 'valeurs:', this.exigenceForm.getRawValue());
    if (this.exigenceForm.invalid) {
      console.warn('[Exigence] formulaire invalide, erreurs:', this.exigenceForm.errors, this.exigenceForm.controls);
      return;
    }
    const v = this.exigenceForm.getRawValue();
    const idEdition = this.editingExigenceId();

    if (idEdition) {
      // Mode édition → PUT
      const dto: ExigenceUpdateRequest = {
        libelle: v.libelle,
        description: v.description || null,
        idNiveau: v.idNiveau!
      };
      this.exigenceService.modifier(this.idAppelOffres, idEdition, dto).pipe().subscribe({
        next: () => {
          this.messageService.add({ severity: 'success', summary: 'Exigence modifiée' });
          this.dialogExigenceVisible.set(false);
          this.chargerExigences();
        },
        error: (e: HttpErrorResponse) => {
          this.messageService.add({ severity: 'error', summary: `Échec modification (${e.status})`, detail: e.error?.message ?? e.message });
        }
      });
    } else {
      // Mode création → POST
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

  // Jalon 

  validerJalon(jalon: Jalon): void {
    this.jalonService.valider(jalon.idAppelOffres,jalon.idJalon).pipe().subscribe({
      next: () => this.chargerJalons(),
      error: () => this.messageService.add({ severity: 'error', summary: 'Échec de la validation' })
    });
  }

  rejeterJalon(jalon:Jalon): void {
    this.jalonService.rejeter(this.idAppelOffres,jalon.idJalon).pipe().subscribe({
      next : ()=>this.chargerJalons(),
      error: ()=> this.messageService.add({severity: 'error', summary: 'Échec du rejet'})
    });
  }

  ouvrirDialogJalon(): void {
    this.editingJalonId.set(null);
    this.jalonForm.reset();
    this.dialogJalonVisible.set(true);
  }

  modifierJalon(jalon: Jalon): void {
    this.editingJalonId.set(jalon.idJalon);
    // Formatage de la date existante en dd/MM/yyyy pour pré-remplir le champ texte
    let datePrevueStr = '';
    if (jalon.datePrevue) {
      const d = new Date(jalon.datePrevue);
      if (!isNaN(d.getTime())) {
        const jour = String(d.getDate()).padStart(2, '0');
        const mois = String(d.getMonth() + 1).padStart(2, '0');
        const annee = d.getFullYear();
        datePrevueStr = `${jour}/${mois}/${annee}`;
      } else {
        datePrevueStr = jalon.datePrevue;
      }
    }
    this.jalonForm.patchValue({
      libelle: jalon.libelle,
      datePrevue: datePrevueStr
    });
    this.dialogJalonVisible.set(true);
  }

  enregistrerJalon(): void {
    console.log('[Jalon] formulaire valide?', this.jalonForm.valid, 'valeurs:', this.jalonForm.getRawValue());
    if (this.jalonForm.invalid) {
      console.warn('[Jalon] formulaire invalide, erreurs:', this.jalonForm.controls);
      return;
    }
    const v = this.jalonForm.getRawValue();

    const parseDateFr = (str: string): string => {
      const match = str.trim().match(/^(\d{1,2})\/(\d{1,2})\/(\d{4})$/);
      if (match) {
        return `${match[3]}-${match[2].padStart(2, '0')}-${match[1].padStart(2, '0')}`;
      }
      return str; // On retourne tel quel si ce n'est pas un format jj/mm/aaaa strict
    };

    const dto: JalonUpdateRequest = {
      libelle: v.libelle,
      datePrevue: parseDateFr(v.datePrevue)
    };
    const idEdition = this.editingJalonId();

    if (idEdition) {
      // Mode édition → PUT
      this.jalonService.modifier(this.idAppelOffres, idEdition, dto).subscribe({
        next: () => {
          this.messageService.add({ severity: 'success', summary: 'Jalon modifié' });
          this.dialogJalonVisible.set(false);
          this.chargerJalons();
        },
        error: (e: HttpErrorResponse) => {
          this.messageService.add({ severity: 'error', summary: `Échec modification (${e.status})`, detail: e.error?.message ?? e.message });
        }
      });
    } else {
      // Mode création → POST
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
}