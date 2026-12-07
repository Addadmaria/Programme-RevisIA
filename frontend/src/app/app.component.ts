import { Component, inject } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';

@Component({
  selector: 'app-root', standalone: true, imports: [RouterLink, RouterOutlet],
  template: `
    <a class="skip-link" href="#main-content">Aller au contenu</a>
    <header class="site-header"><div class="header-inner">
      <a class="brand" [routerLink]="auth.user() ? auth.home() : '/login'" aria-label="RévisIA, accueil"><img src="favicon.svg" alt="" width="38" height="38"><span>Révis<span class="brand-accent">IA</span></span></a>
      <span class="header-tagline">Apprendre en confiance</span>
      @if (auth.user(); as user) {
        <nav class="account-nav" aria-label="Compte utilisateur">
          <a [routerLink]="auth.home()" class="nav-home">{{ user.role === 'TEACHER' ? 'Mon espace enseignant' : 'Mes révisions' }}</a>
          <span class="account-name">{{ user.fullName }}</span><button class="button small secondary" (click)="auth.logout()">Déconnexion</button>
        </nav>
      }
    </div></header>
    <main id="main-content" class="main-content"><router-outlet /></main>
    <footer class="site-footer"><span>RévisIA</span><p>Des cours aux connaissances. L’IA propose, l’enseignant décide.</p></footer>
  `
})
export class AppComponent { readonly auth = inject(AuthService); }
