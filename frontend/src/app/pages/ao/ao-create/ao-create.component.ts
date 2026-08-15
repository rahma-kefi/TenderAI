import { Component, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router, RouterModule } from '@angular/router';
import { AppelOffresService } from '../../../services/appel-offres.service';
import { ChefProjetDisponible } from '../../../models/chef-projet-disponible.model';
import { AuthService } from '../../../services/auth.service';
import { MessageService } from 'primeng/api';
import { HttpEventType } from '@angular/common/http';

import { InputTextModule } from 'primeng/inputtext';
import { CalendarModule } from 'primeng/calendar';
import { InputNumberModule } from 'primeng/inputnumber';
import { ButtonModule } from 'primeng/button';
import { ToastModule } from 'primeng/toast';
import { ProgressBarModule } from 'primeng/progressbar';
import { take } from 'rxjs';
import { DropdownModule } from 'primeng/dropdown';

@Component({
  selector: 'app-ao-create',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    RouterModule,
    InputTextModule,
    CalendarModule,
    InputNumberModule,
    ButtonModule,
    ToastModule,
    ProgressBarModule,
    DropdownModule
  ],
  providers: [MessageService],
  templateUrl: './ao-create.component.html',
  styleUrls: ['./ao-create.component.css']
})
export class AoCreateComponent {
  form: FormGroup;
  selectedFile: File | null = null;
  isDragging = false;
  loading = false;
  uploadProgress = 0;

  isCommercial=signal(false);
  chefsProjet:ChefProjetDisponible[]=[];

  
  private readonly maxFileSize = 500 * 1024 * 1024;
  private readonly allowedTypes = [
    'application/pdf',
    'application/msword',
    'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
    'image/png',
    'image/jpeg'
  ];

  constructor(
    private fb: FormBuilder,
    private aoService: AppelOffresService,
    private router: Router,
    private messageService: MessageService,
    private authService : AuthService,
  ) {
    this.form = this.fb.group({
      reference: ['', [Validators.required]],
      titre: ['', [Validators.required]],
      organismeClient: ['', [Validators.required]],
      dateLimiteReponse: [null, [Validators.required]],
      budgetEstime: [null],
      chefProjetSub: [null]
    });
  }



  ngOnInit(): void {
    this.authService.user$.subscribe(user => {
      if (user) {
        this.isCommercial.set(user.roles.includes('COMMERCIAL'));

        if (this.isCommercial()) {
          this.form.get('chefProjetSub')?.setValidators([Validators.required]);
          this.form.get('chefProjetSub')?.updateValueAndValidity();

          this.aoService.getChefProjetDisponibles().pipe(take(1)).subscribe({
            next: (chefs) => this.chefsProjet = chefs,
            error: () => this.messageService.add({
              severity: 'error', summary: 'Erreur',
              detail: 'Impossible de charger la liste des chefs de projet.'
            })
          });
        }
      }
    });
  }

  isInvalid(controlName: string): boolean {
    const control = this.form.get(controlName);
    return !!control && control.invalid && control.touched;
  }


  onNativeFileSelect(event: Event) {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (file) this.setFile(file);
  }

  onDragOver(event: DragEvent) {
    event.preventDefault();
    event.stopPropagation();
    this.isDragging = true;
  }

  onDragLeave(event: DragEvent) {
    event.preventDefault();
    event.stopPropagation();
    this.isDragging = false;
  }

  onDrop(event: DragEvent) {
    event.preventDefault();
    event.stopPropagation();
    this.isDragging = false;
    const file = event.dataTransfer?.files?.[0];
    if (file) {
      if (!this.isFileValid(file)) return;
      this.setFile(file);
    }
  }

  private isFileValid(file: File): boolean {
    if (this.allowedTypes.length && !this.allowedTypes.includes(file.type)) {
      this.messageService.add({ severity: 'warn', summary: 'Format invalide', detail: 'Format de fichier non autorisé.' });
      return false;
    }
    if (file.size > this.maxFileSize) {
      this.messageService.add({ severity: 'warn', summary: 'Fichier trop volumineux', detail: `La taille maximale est de ${this.maxFileSize / (1024 * 1024)} Mo.` });
      return false;
    }
    return true;
  }

  private setFile(file: File) {
    this.selectedFile = file;
  }

  removeFile(event: MouseEvent) {
    event.stopPropagation();
    this.selectedFile = null;
  }

  onSubmit() {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    if (!this.selectedFile) {
      this.messageService.add({ severity: 'warn', summary: 'Fichier manquant', detail: 'Veuillez sélectionner un fichier.' });
      return;
    }
 
    this.loading = true;
    this.uploadProgress = 0;
    const formValue = { ...this.form.value };
    if (formValue.dateLimiteReponse instanceof Date) {
      const d = formValue.dateLimiteReponse;
      formValue.dateLimiteReponse = `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}`;
    }
 
    // Création de l'AO avec fichier (suivi de progression pour les gros fichiers)
    this.aoService.create(formValue, this.selectedFile)
    .pipe()
    .subscribe({
      next: (event) => {
        if (event.type === HttpEventType.UploadProgress && event.total) {
          this.uploadProgress = Math.round(100 * event.loaded / event.total);
        } else if (event.type === HttpEventType.Response) {
          this.messageService.add({ severity: 'success', summary: 'AO Créé', detail: 'Appel d\'offres créé avec succès.' });
          // Redirection vers la vue de détails
          setTimeout(() => this.router.navigate(['/appels-offres', event.body!.idAppelOffres]), 1000);
        }
      },
      error: (err) => {
        this.loading = false;
        const detail = err.status === 413
          ? 'Le fichier dépasse la taille maximale autorisée par le serveur.'
          : (err?.error?.message || 'Une erreur est survenue lors de la création.');
        this.messageService.add({ severity: 'error', summary: 'Erreur', detail });
      }
    });
  }

  annuler() {
    this.router.navigate(['/']);
  }
}
