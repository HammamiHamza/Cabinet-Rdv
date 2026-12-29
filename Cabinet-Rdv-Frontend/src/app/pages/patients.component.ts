import { HttpErrorResponse } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Subject, debounceTime, distinctUntilChanged, switchMap } from 'rxjs';
import { ApiService } from '../core/api.service';
import { ageOf } from '../core/dates';
import { errorMessage } from '../core/http-error';
import { Patient } from '../core/models';

const EMPTY: Patient = { firstName: '', lastName: '', phone: '', email: '', birthDate: '', address: '', notes: '' };

@Component({
  selector: 'app-patients',
  standalone: true,
  imports: [FormsModule, DatePipe],
  template: `
    <div class="page-head">
      <h1>Patients</h1>
      <button class="btn btn-primary" (click)="openNew()">Ajouter un patient</button>
    </div>

    <div class="search">
      <input type="search" placeholder="Rechercher par nom ou téléphone" aria-label="Rechercher un patient"
             [ngModel]="query" (ngModelChange)="onSearch($event)">
    </div>

    @if (error()) { <div class="error" role="alert">{{ error() }}</div> }

    @if (patients().length === 0) {
      <div class="empty">{{ query ? 'Aucun patient ne correspond à cette recherche.' : 'Aucun patient pour le moment. Ajoutez le premier avec le bouton ci-dessus.' }}</div>
    } @else {
      <div class="table-wrap">
        <table class="table">
          <thead><tr><th>Nom</th><th>Téléphone</th><th>Naissance</th><th>E-mail</th><th></th></tr></thead>
          <tbody>
            @for (p of patients(); track p.id) {
              <tr>
                <td><strong>{{ p.lastName }}</strong> {{ p.firstName }}</td>
                <td>{{ p.phone }}</td>
                <td>@if (p.birthDate) { {{ p.birthDate | date:'dd/MM/yyyy' }} <span class="muted">({{ age(p.birthDate) }} ans)</span> } @else { — }</td>
                <td>{{ p.email || '—' }}</td>
                <td class="actions">
                  <button class="btn btn-small" (click)="openEdit(p)">Modifier</button>
                  <button class="btn btn-small btn-danger" (click)="remove(p)">Supprimer</button>
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    }

    @if (modal()) {
      <div class="backdrop" (click)="close()">
        <form class="modal" #f="ngForm" (ngSubmit)="save()" (click)="$event.stopPropagation()" role="dialog" aria-modal="true" aria-label="Fiche patient">
          <h2>{{ form.id ? 'Modifier le patient' : 'Nouveau patient' }}</h2>
          @if (formError()) { <div class="error" role="alert">{{ formError() }}</div> }
          <div class="row">
            <label class="field"><span>Prénom</span><input name="firstName" [(ngModel)]="form.firstName" required></label>
            <label class="field"><span>Nom</span><input name="lastName" [(ngModel)]="form.lastName" required></label>
          </div>
          <div class="row">
            <label class="field"><span>Téléphone</span><input name="phone" [(ngModel)]="form.phone" required></label>
            <label class="field"><span>Date de naissance</span><input type="date" name="birthDate" [(ngModel)]="form.birthDate"></label>
          </div>
          <label class="field"><span>E-mail</span><input type="email" name="email" [(ngModel)]="form.email"></label>
          <label class="field"><span>Adresse</span><input name="address" [(ngModel)]="form.address"></label>
          <label class="field"><span>Notes</span><textarea name="notes" [(ngModel)]="form.notes" maxlength="1000"></textarea></label>
          <div class="modal-actions">
            <button type="button" class="btn" (click)="close()">Annuler</button>
            <button class="btn btn-primary" [disabled]="f.invalid || saving()">{{ saving() ? 'Enregistrement…' : 'Enregistrer' }}</button>
          </div>
        </form>
      </div>
    }
  `,
  styles: [`.search { max-width: 380px; margin-bottom: 1rem; }`]
})
export class PatientsComponent implements OnInit {
  private api = inject(ApiService);
  private destroyRef = inject(DestroyRef);
  private search$ = new Subject<string>();

  patients = signal<Patient[]>([]);
  error = signal('');
  modal = signal(false);
  saving = signal(false);
  formError = signal('');
  query = '';
  form: Patient = { ...EMPTY };

  ngOnInit() {
    this.load();
    this.search$.pipe(
      debounceTime(250),
      distinctUntilChanged(),
      switchMap(q => this.api.patients(q.trim())),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe({
      next: list => this.patients.set(list),
      error: (e: HttpErrorResponse) => this.error.set(errorMessage(e))
    });
  }

  age(b?: string | null) { return ageOf(b); }

  load() {
    this.api.patients(this.query.trim()).subscribe({
      next: list => { this.patients.set(list); this.error.set(''); },
      error: (e: HttpErrorResponse) => this.error.set(errorMessage(e))
    });
  }

  onSearch(value: string) {
    this.query = value;
    this.search$.next(value);
  }

  openNew() { this.form = { ...EMPTY }; this.formError.set(''); this.modal.set(true); }
  openEdit(p: Patient) { this.form = { ...p }; this.formError.set(''); this.modal.set(true); }
  close() { this.modal.set(false); }

  save() {
    this.saving.set(true);
    this.formError.set('');
    const payload: Patient = {
      ...this.form,
      email: this.form.email || null,
      birthDate: this.form.birthDate || null,
      address: this.form.address || null,
      notes: this.form.notes || null
    };
    this.api.savePatient(payload).subscribe({
      next: () => { this.saving.set(false); this.close(); this.load(); },
      error: (e: HttpErrorResponse) => { this.saving.set(false); this.formError.set(errorMessage(e)); }
    });
  }

  remove(p: Patient) {
    if (!confirm(`Supprimer le dossier de ${p.firstName} ${p.lastName} ?`)) { return; }
    this.api.deletePatient(p.id!).subscribe({
      next: () => this.load(),
      error: (e: HttpErrorResponse) => this.error.set(errorMessage(e))
    });
  }
}
