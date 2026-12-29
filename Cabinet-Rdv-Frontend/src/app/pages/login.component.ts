import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { errorMessage } from '../core/http-error';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: `
    <div class="wrap">
      <section class="intro">
        <div class="brand"><span class="mark" aria-hidden="true"></span> Cabinet médical</div>
        <h1>Les rendez-vous du jour, les dossiers patients, au même endroit.</h1>
        <p>Réservez un créneau en deux clics, confirmez les visites et retrouvez l'historique de chaque patient.</p>
      </section>
      <section class="panel">
        <form (ngSubmit)="submit()" #f="ngForm">
          <h2>Connexion</h2>
          @if (error()) { <div class="error" role="alert">{{ error() }}</div> }
          <label class="field"><span>Adresse e-mail</span>
            <input type="email" name="email" [(ngModel)]="email" required autocomplete="username"></label>
          <label class="field"><span>Mot de passe</span>
            <input type="password" name="password" [(ngModel)]="password" required autocomplete="current-password"></label>
          <button class="btn btn-primary" style="width:100%" [disabled]="f.invalid || loading()">
            {{ loading() ? 'Connexion en cours…' : 'Se connecter' }}
          </button>
          <p class="alt">Vous êtes patient ? <a routerLink="/inscription">Créez votre compte</a> pour réserver en ligne.</p>
        </form>
      </section>
    </div>
  `,
  styles: [`
    .wrap { min-height: 100vh; display: grid; grid-template-columns: 1.1fr 1fr; }
    .intro { background: var(--ink); color: #e8edf3; padding: clamp(2rem, 6vw, 5rem); display: flex; flex-direction: column; justify-content: center; gap: 1.4rem; }
    .intro h1 { font-size: clamp(1.8rem, 3.4vw, 2.7rem); max-width: 18ch; color: #fff; }
    .intro p { color: #b8c5d4; max-width: 44ch; }
    .brand { display: flex; align-items: center; gap: .65rem; font-family: var(--serif); font-size: 1.1rem; }
    .mark { width: 24px; height: 24px; position: relative; }
    .mark::before, .mark::after { content: ""; position: absolute; background: #5fd1b3; border-radius: 2px; }
    .mark::before { left: 9px; top: 0; width: 6px; height: 24px; }
    .mark::after { top: 9px; left: 0; height: 6px; width: 24px; }
    .panel { display: flex; align-items: center; justify-content: center; padding: 2rem; }
    form { width: 100%; max-width: 360px; }
    form h2 { margin-bottom: 1.2rem; font-size: 1.5rem; }
    .alt { margin-top: 1.1rem; font-size: .9rem; color: var(--ink-soft); }
    @media (max-width: 800px) { .wrap { grid-template-columns: 1fr; } .intro { padding: 2rem 1.4rem; } }
  `]
})
export class LoginComponent {
  private auth = inject(AuthService);
  private router = inject(Router);
  email = '';
  password = '';
  error = signal('');
  loading = signal(false);

  submit() {
    this.error.set('');
    this.loading.set(true);
    this.auth.login(this.email, this.password).subscribe({
      next: () => this.router.navigate([this.auth.homePath()]),
      error: (e: HttpErrorResponse) => {
        this.loading.set(false);
        this.error.set(errorMessage(e));
      }
    });
  }
}
