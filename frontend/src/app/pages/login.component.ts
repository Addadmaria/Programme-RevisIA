import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../core/auth.service';
import { errorMessage } from '../core/api.service';
import { NoticeComponent } from '../shared/notice.component';
@Component({
  selector: 'app-login', standalone: true, imports: [FormsModule, NoticeComponent],
  template: `
    <div class="login-layout"><section class="login-story"><p class="eyebrow">Votre espace de progression</p><h1>Réviser avec l’IA.<br><em>Apprendre en confiance.</em></h1><p class="lead">Transformez vos cours en quiz. Chaque question et chaque explication sont relues par un enseignant avant de rejoindre votre parcours.</p><img class="hero-illustration" src="learning.svg" width="530" height="290" alt="Illustration d’un livre ouvert accompagné de fiches de révision validées"><div class="trust-row"><span>✓ Cours de référence</span><span>✓ Validation humaine</span><span>✓ Retour immédiat</span></div></section>
    <section class="card login-card"><p class="eyebrow">Bienvenue sur RévisIA</p><h2>Se connecter</h2><p class="muted">Retrouvez votre espace enseignant ou étudiant.</p><app-notice [text]="error()" kind="error" />
      <form (ngSubmit)="login()" #form="ngForm"><label for="email">Adresse e-mail</label><input id="email" type="email" name="email" [(ngModel)]="email" required email autocomplete="username" placeholder="vous@exemple.fr"><label for="password">Mot de passe</label><input id="password" type="password" name="password" [(ngModel)]="password" required autocomplete="current-password"><button class="button full-width" [disabled]="form.invalid || busy()">{{ busy() ? 'Connexion…' : 'Accéder à mon espace' }}</button></form>
      <details class="demo-accounts"><summary>Comptes de démonstration</summary><p>Disponibles uniquement si le jeu de test est activé.</p><p><strong>Enseignant :</strong><br><code>teacher&#64;revisia.local</code><br><strong>Étudiant :</strong><br><code>student01&#64;revisia.local</code></p><p>Mot de passe initial : <code>RevisIA2026!</code><br>Il peut avoir été modifié au démarrage.</p></details>
    </section></div>
  `
})
export class LoginComponent {
  private readonly auth = inject(AuthService); readonly busy = signal(false); readonly error = signal('');
  email = ''; password = '';
  async login(): Promise<void> {
    if (this.busy()) return; this.busy.set(true); this.error.set('');
    try { await this.auth.login(this.email.trim(), this.password); }
    catch (error) { this.error.set(errorMessage(error)); } finally { this.busy.set(false); }
  }
}
