import { HttpErrorResponse } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { toDateStr } from '../core/dates';
import { errorMessage } from '../core/http-error';
import { Doctor, TimeOff } from '../core/models';

@Component({
  selector: 'app-timeoff',
  standalone: true,
  imports: [FormsModule, DatePipe],
  template: `
    <div class="page-head"><h1>Congés des médecins</h1></div>

    <form class="add" #f="ngForm" (ngSubmit)="create()">
      <h2>Ajouter un congé</h2>
      @if (formError()) { <div class="error" role="alert">{{ formError() }}</div> }
      <div class="grid">
        <label class="field"><span>Médecin</span>
          <select name="doctorId" [(ngModel)]="form.doctorId" required>
            <option [ngValue]="null" disabled>Choisir</option>
            @for (d of activeDoctors(); track d.id) { <option [ngValue]="d.id">{{ d.fullName }}</option> }
          </select>
        </label>
        <label class="field"><span>Du</span><input type="date" name="startDate" [(ngModel)]="form.startDate" [min]="today" required></label>
        <label class="field"><span>Au (inclus)</span><input type="date" name="endDate" [(ngModel)]="form.endDate" [min]="form.startDate || today" required></label>
        <label class="field"><span>Motif</span><input name="reason" [(ngModel)]="form.reason" maxlength="200" placeholder="Congé annuel, formation…"></label>
      </div>
      <button class="btn btn-primary" [disabled]="f.invalid || saving()">{{ saving() ? 'Enregistrement…' : 'Enregistrer le congé' }}</button>
    </form>

    <div class="filter">
      <label class="field"><span>Afficher</span>
        <select [ngModel]="filterId()" (ngModelChange)="setFilter($event)" name="filter">
          <option [ngValue]="null">Tous les médecins</option>
          @for (d of doctors(); track d.id) { <option [ngValue]="d.id">{{ d.fullName }}</option> }
        </select>
      </label>
    </div>

    @if (error()) { <div class="error" role="alert">{{ error() }}</div> }

    @if (leaves().length === 0) {
      <div class="empty">Aucun congé enregistré sur cette période.</div>
    } @else {
      <div class="table-wrap">
        <table class="table">
          <thead><tr><th>Médecin</th><th>Du</th><th>Au</th><th>Motif</th><th></th></tr></thead>
          <tbody>
            @for (l of leaves(); track l.id) {
              <tr>
                <td><strong>{{ l.doctorName }}</strong></td>
                <td>{{ l.startDate | date:'EEE d MMM y' }}</td>
                <td>{{ l.endDate | date:'EEE d MMM y' }}</td>
                <td>{{ l.reason || '—' }}</td>
                <td class="actions"><button class="btn btn-small btn-danger" (click)="remove(l)">Supprimer</button></td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    }
  `,
  styles: [`
    .add { background: var(--surface); border: 1px solid var(--line); border-left: 3px solid var(--green); border-radius: 8px; padding: 1.1rem 1.3rem; margin-bottom: 1.6rem; }
    .add h2 { margin-bottom: .8rem; }
    .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(190px, 1fr)); gap: 0 .9rem; }
    .filter { max-width: 280px; }
  `]
})
export class TimeOffComponent implements OnInit {
  private api = inject(ApiService);

  today = toDateStr(new Date());
  doctors = signal<Doctor[]>([]);
  activeDoctors = computed(() => this.doctors().filter(d => d.active));
  leaves = signal<TimeOff[]>([]);
  filterId = signal<number | null>(null);
  error = signal('');
  formError = signal('');
  saving = signal(false);
  form = { doctorId: null as number | null, startDate: '', endDate: '', reason: '' };

  ngOnInit() {
    this.api.doctors().subscribe({ next: d => this.doctors.set(d) });
    this.load();
  }

  load() {
    this.api.timeOff(this.filterId()).subscribe({
      next: list => { this.leaves.set(list); this.error.set(''); },
      error: (e: HttpErrorResponse) => this.error.set(errorMessage(e))
    });
  }

  setFilter(id: number | null) { this.filterId.set(id); this.load(); }

  create() {
    if (this.form.doctorId == null) { return; }
    this.saving.set(true);
    this.formError.set('');
    this.api.createTimeOff({
      doctorId: this.form.doctorId,
      startDate: this.form.startDate,
      endDate: this.form.endDate,
      reason: this.form.reason || null
    }).subscribe({
      next: () => {
        this.saving.set(false);
        this.form = { doctorId: this.form.doctorId, startDate: '', endDate: '', reason: '' };
        this.load();
      },
      error: (e: HttpErrorResponse) => { this.saving.set(false); this.formError.set(errorMessage(e)); }
    });
  }

  remove(l: TimeOff) {
    if (!confirm(`Supprimer le congé de ${l.doctorName} ?`)) { return; }
    this.api.deleteTimeOff(l.id).subscribe({
      next: () => this.load(),
      error: (e: HttpErrorResponse) => this.error.set(errorMessage(e))
    });
  }
}
