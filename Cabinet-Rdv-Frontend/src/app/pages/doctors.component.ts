import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { errorMessage } from '../core/http-error';
import { Doctor } from '../core/models';

const EMPTY: Doctor = { fullName: '', specialty: '', active: true, accountEmail: '', accountPassword: '' };

@Component({
  selector: 'app-doctors',
  standalone: true,
  imports: [FormsModule],
  template: `
    <div class="page-head">
      <h1>Médecins</h1>
      @if (canManage) { <button class="btn btn-primary" (click)="openNew()">Ajouter un médecin</button> }
    </div>
    @if (!canManage) { <p class="muted" style="margin-bottom:1rem">Seuls les médecins peuvent ajouter ou modifier l'équipe.</p> }
    @if (error()) { <div class="error" role="alert">{{ error() }}</div> }

    <div class="table-wrap">
      <table class="table">
        <thead><tr><th>Nom</th><th>Spécialité</th><th>Statut</th>@if (canManage) { <th></th> }</tr></thead>
        <tbody>
          @for (d of doctors(); track d.id) {
            <tr>
              <td><strong>{{ d.fullName }}</strong></td>
              <td>{{ d.specialty || '—' }}</td>
              <td><span class="badge" [class]="d.active ? 'badge st-CONFIRMED' : 'badge st-DONE'">{{ d.active ? 'Actif' : 'Inactif' }}</span></td>
              @if (canManage) {
                <td class="actions">
                  <button class="btn btn-small" (click)="openEdit(d)">Modifier</button>
                  <button class="btn btn-small" [class.btn-danger]="d.active" (click)="toggle(d)">{{ d.active ? 'Désactiver' : 'Réactiver' }}</button>
                </td>
              }
            </tr>
          }
        </tbody>
      </table>
    </div>
    @if (activeCount() === 0 && doctors().length > 0) { <div class="error" style="margin-top:1rem">Aucun médecin actif : plus aucun rendez-vous ne peut être pris.</div> }

    @if (modal()) {
      <div class="backdrop" (click)="close()">
        <form class="modal" #f="ngForm" (ngSubmit)="save()" (click)="$event.stopPropagation()" role="dialog" aria-modal="true" aria-label="Médecin">
          <h2>{{ form.id ? 'Modifier le médecin' : 'Nouveau médecin' }}</h2>
          @if (formError()) { <div class="error" role="alert">{{ formError() }}</div> }
          <label class="field"><span>Nom complet</span><input name="fullName" [(ngModel)]="form.fullName" required placeholder="Dr. Prénom Nom"></label>
          <label class="field"><span>Spécialité</span><input name="specialty" [(ngModel)]="form.specialty"></label>
          @if (!form.id) {
            <fieldset class="account">
              <legend>Compte de connexion (facultatif)</legend>
              <p class="muted">Permet à ce médecin de se connecter et de voir son propre agenda.</p>
              <label class="field"><span>Adresse e-mail</span><input type="email" name="accountEmail" [(ngModel)]="form.accountEmail"></label>
              <label class="field"><span>Mot de passe (8 caractères minimum)</span>
                <input type="password" name="accountPassword" [(ngModel)]="form.accountPassword" autocomplete="new-password"></label>
            </fieldset>
          }
          <div class="modal-actions">
            <button type="button" class="btn" (click)="close()">Annuler</button>
            <button class="btn btn-primary" [disabled]="f.invalid || saving()">{{ saving() ? 'Enregistrement…' : 'Enregistrer' }}</button>
          </div>
        </form>
      </div>
    }
  `,
  styles: [`
    .account { border: 1px solid var(--line); border-radius: 6px; padding: .8rem 1rem .2rem; margin: 0; }
    .account legend { padding: 0 .4rem; font-weight: 600; font-size: .9rem; }
    .account p { margin-bottom: .8rem; font-size: .88rem; }
  `]
})
export class DoctorsComponent implements OnInit {
  private api = inject(ApiService);
  private auth = inject(AuthService);

  canManage = this.auth.user()?.role === 'DOCTOR';
  doctors = signal<Doctor[]>([]);
  activeCount = computed(() => this.doctors().filter(d => d.active).length);
  error = signal('');
  modal = signal(false);
  saving = signal(false);
  formError = signal('');
  form: Doctor = { ...EMPTY };

  ngOnInit() { this.load(); }

  load() {
    this.api.doctors().subscribe({
      next: list => { this.doctors.set(list); this.error.set(''); },
      error: (e: HttpErrorResponse) => this.error.set(errorMessage(e))
    });
  }

  openNew() { this.form = { ...EMPTY }; this.formError.set(''); this.modal.set(true); }
  openEdit(d: Doctor) { this.form = { ...d }; this.formError.set(''); this.modal.set(true); }
  close() { this.modal.set(false); }

  save() {
    this.saving.set(true);
    this.formError.set('');
    this.api.saveDoctor({
      ...this.form,
      accountEmail: this.form.accountEmail || null,
      accountPassword: this.form.accountPassword || null
    }).subscribe({
      next: () => { this.saving.set(false); this.close(); this.load(); },
      error: (e: HttpErrorResponse) => { this.saving.set(false); this.formError.set(errorMessage(e)); }
    });
  }

  toggle(d: Doctor) {
    const action = d.active ? 'désactiver' : 'réactiver';
    if (!confirm(`Voulez-vous ${action} ${d.fullName} ?`)) { return; }
    this.api.saveDoctor({ ...d, active: !d.active }).subscribe({
      next: () => this.load(),
      error: (e: HttpErrorResponse) => this.error.set(errorMessage(e))
    });
  }
}
