import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { errorMessage } from '../core/http-error';
import { RegisterRequest } from '../core/models';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: `
    <main class="wrap">
      <form (ngSubmit)="submit()" #f="ngForm">
        <h1>Créer mon compte patient</h1>
        <p class="muted lead">Réservez et gérez vos rendez-vous en ligne.</p>
        @if (error()) { <div class="error" role="alert">{{ error() }}</div> }
        <div class="row">
          <label class="field"><span>Prénom</span><input name="firstName" [(ngModel)]="form.firstName" required autocomplete="given-name"></label>
          <label class="field"><span>Nom</span><input name="lastName" [(ngModel)]="form.lastName" required autocomplete="family-name"></label>
        </div>
        <label class="field"><span>Téléphone</span><input type="tel" name="phone" [(ngModel)]="form.phone" required autocomplete="tel"></label>
        <label class="field"><span>Adresse e-mail</span><input type="email" name="email" [(ngModel)]="form.email" required autocomplete="email"></label>
        <label class="field"><span>Mot de passe (8 caractères minimum)</span>
          <input type="password" name="password" [(ngModel)]="form.password" required minlength="8" autocomplete="new-password"></label>
        <button class="btn btn-primary" style="width:100%" [disabled]="f.invalid || loading()">
          {{ loading() ? 'Création du compte…' : 'Créer mon compte' }}
        </button>
        <p class="alt">Déjà un compte ? <a routerLink="/login">Se connecter</a></p>
      </form>
    </main>
  `,
  styles: [`
    .wrap { min-height: 100vh; display: flex; align-items: center; justify-content: center; padding: 2rem 1rem; }
    form { width: 100%; max-width: 460px; background: var(--surface); border: 1px solid var(--line); border-top: 3px solid var(--green); border-radius: 8px; padding: 1.8rem; }
    h1 { font-size: 1.6rem; }
    .lead { margin: .3rem 0 1.3rem; }
    .alt { margin-top: 1.1rem; font-size: .9rem; color: var(--ink-soft); }
  `]
})
export class RegisterComponent {
  private auth = inject(AuthService);
  private router = inject(Router);
  form: RegisterRequest = { firstName: '', lastName: '', phone: '', email: '', password: '' };
  error = signal('');
  loading = signal(false);

  submit() {
    this.error.set('');
    this.loading.set(true);
    this.auth.register(this.form).subscribe({
      next: () => this.router.navigate(['/espace-patient']),
      error: (e: HttpErrorResponse) => {
        this.loading.set(false);
        this.error.set(errorMessage(e));
      }
    });
  }
}
