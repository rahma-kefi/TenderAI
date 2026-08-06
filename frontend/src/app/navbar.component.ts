import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { AuthService } from './services/auth.service';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [CommonModule, RouterModule, ButtonModule],
  templateUrl: './navbar.component.html',
  styleUrls: ['./navbar.component.css']
})
export class NavbarComponent implements OnInit {
  // Injection du service AuthService
  private authService = inject(AuthService);
  
  // Variables réactives (signals) pour stocker les infos de l'utilisateur
  username = signal('');
  isAuthenticated = signal(false);
  isAdmin = signal(false);

  ngOnInit(): void {
    // Étape 3 : S'abonner aux changements de l'utilisateur (connexion/déconnexion)
    this.authService.user$.pipe().subscribe(user => {
      // Si on a un utilisateur, isAuthenticated = true, sinon false
      this.isAuthenticated.set(!!user);
      if (user) {
        this.username.set(user.username);
        this.isAdmin.set(user.roles.includes('ADMIN'));
      } else {
        this.username.set('');
        this.isAdmin.set(false);
      }
    });
  }

  // Étape 4 : Fonction pour se déconnecter (appelée lors du clic sur le bouton)
  logout(): void {
    this.authService.logout();
  }
}
