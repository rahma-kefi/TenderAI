import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
// Ajout : Importation de Router pour la redirection automatique et OnDestroy pour nettoyer le timer
import { Router, RouterModule } from '@angular/router';
import { OnDestroy } from '@angular/core';

import { InputTextModule } from 'primeng/inputtext';
import { DropdownModule } from 'primeng/dropdown';
import { ButtonModule } from 'primeng/button';
import { MessageModule } from 'primeng/message';

import { DemandeInscriptionService } from '../../services/demande-inscription.service';

@Component({
  selector: 'app-inscription',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    RouterModule,
    InputTextModule,
    DropdownModule,
    ButtonModule,
    MessageModule
  ],
  templateUrl: './inscription.component.html',
  styleUrls: ['./inscription.component.css']
})
export class InscriptionComponent implements OnDestroy { // Ajout : Implémentation de OnDestroy
  form: FormGroup;
  loading = false;
  submitted = false;
  errorMessage = '';

  // Ajout : Variables pour gérer le compte à rebours avant redirection
  countdown = 5;
  countdownInterval: any;

  roles = [
    { label: 'Chef de Projet', value: 'CHEF_PROJET' },
    { label: 'Commercial',     value: 'COMMERCIAL' }
  ];

  constructor(
    private fb: FormBuilder,
    private demandeService: DemandeInscriptionService,
    private router: Router // Ajout : Injection du Router pour naviguer vers /login
  ) {
    this.form = this.fb.group({
      nom:      ['', [Validators.required, Validators.minLength(2)]],
      prenom:   ['', [Validators.required, Validators.minLength(2)]],
      email:    ['', [Validators.required, Validators.email]],
      username: ['', [Validators.required, Validators.minLength(3), Validators.pattern(/^[a-zA-Z0-9._-]+$/)]],
      role:     [null, Validators.required]
    });
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.loading = true;
    this.errorMessage = '';

    this.demandeService.soumettre(this.form.value).subscribe({
      next: () => {
        this.submitted = true;
        this.loading = false;

        // Ajout : Démarrage du compte à rebours pour la redirection automatique
        this.countdownInterval = setInterval(() => {
          this.countdown--;
          if (this.countdown <= 0) {
            clearInterval(this.countdownInterval);
            this.router.navigate(['/login']); // Redirection vers la page de login
          }
        }, 1000); // Décrémente chaque seconde (1000 ms)
      },
      error: (err) => {
        this.loading = false;
        if (err.status === 400 || err.status === 409) {
          this.errorMessage = err.error?.message ?? 'Un compte avec cet email ou ce nom d\'utilisateur existe déjà.';
        } else {
          this.errorMessage = 'Une erreur est survenue. Veuillez réessayer plus tard.';
        }
      }
    });
  }

  /** Raccourci pour les contrôles du formulaire */
  ctrl(name: string) {
    return this.form.get(name);
  }

  isInvalid(name: string): boolean {
    const c = this.ctrl(name);
    return !!(c?.invalid && c?.touched);
  }

  // Ajout : Nettoyage du timer si l'utilisateur quitte le composant avant la fin du compte à rebours
  ngOnDestroy(): void {
    if (this.countdownInterval) {
      clearInterval(this.countdownInterval);
    }
  }
}
