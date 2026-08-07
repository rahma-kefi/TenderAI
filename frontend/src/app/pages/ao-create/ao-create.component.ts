import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ReactiveFormsModule, FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router, RouterModule } from '@angular/router';
import { AppelOffresService } from '../../services/appel-offres.service';
import { MessageService } from 'primeng/api';

import { InputTextModule } from 'primeng/inputtext';
import { CalendarModule } from 'primeng/calendar';
import { InputNumberModule } from 'primeng/inputnumber';
import { ButtonModule } from 'primeng/button';
import { ToastModule } from 'primeng/toast';
import { ProgressBarModule } from 'primeng/progressbar';
import { take } from 'rxjs';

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
    ProgressBarModule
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
  constructor(
    private fb: FormBuilder,
    private aoService: AppelOffresService,
    private router: Router,
    private messageService: MessageService
  ) {
    this.form = this.fb.group({
      reference: ['', [Validators.required]],
      titre: ['', [Validators.required]],
      organismeClient: ['', [Validators.required]],
      dateLimiteReponse: [null, [Validators.required]],
      budgetEstime: [null]
    });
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
      if (file.type !== 'application/pdf') {
        this.messageService.add({ severity: 'warn', summary: 'Format invalide', detail: 'Veuillez déposer uniquement un fichier PDF.' });
        return;
      }
      if (file.size > 20 * 1024 * 1024) {
        this.messageService.add({ severity: 'warn', summary: 'Fichier trop volumineux', detail: 'La taille maximale est de 20 Mo.' });
        return;
      }
      this.setFile(file);
    }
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
      this.messageService.add({ severity: 'warn', summary: 'Fichier manquant', detail: 'Veuillez sélectionner un fichier PDF.' });
      return;
    }

    this.loading = true;
    const formValue = { ...this.form.value };
    if (formValue.dateLimiteReponse instanceof Date) {
      const d = formValue.dateLimiteReponse;
      formValue.dateLimiteReponse = `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}`;
    }

    // Création de l'AO avec PDF
    this.aoService.create(formValue, this.selectedFile)
    .pipe(take(1))
    .subscribe({
      next: (ao) => {
        this.messageService.add({ severity: 'success', summary: 'AO Créé', detail: 'Appel d\'offres créé avec succès.' });
        // Redirection vers la vue de détails
        setTimeout(() => this.router.navigate(['/appels-offres', ao.idAppelOffres]), 1000);
      },
      error: (err) => {
        this.loading = false;
        this.messageService.add({ severity: 'error', summary: 'Erreur', detail: err?.error?.message || 'Une erreur est survenue lors de la création.' });
      }
    });
  }

  annuler() {
    this.router.navigate(['/']);
  }
}
