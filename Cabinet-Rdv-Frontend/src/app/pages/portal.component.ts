import { HttpErrorResponse } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { toDateStr } from '../core/dates';
import { errorMessage } from '../core/http-error';
import { Doctor, PortalAppointment, STATUS_LABELS, Status } from '../core/models';

@Component({
  selector: 'app-portal',
  standalone: true,
  imports: [FormsModule, DatePipe],
  template: `
    <header class="bar">
      <div class="brand"><span class="mark" aria-hidden="true"></span> Cabinet médical</div>
      <div class="who">
        <span>{{ auth.user()?.fullName }}</span>
        <button class="btn btn-small" (click)="auth.logout()">Se déconnecter</button>
      </div>
    </header>

    <main class="page">
      <h1>Mes rendez-vous</h1>

      @if (message()) { <div class="ok" role="status">{{ message() }}</div> }
      @if (error()) { <div class="error" role="alert">{{ error() }}</div> }

      <section class="book" aria-labelledby="book-title">
        <h2 id="book-title">Prendre rendez-vous</h2>
        <div class="row">
          <label class="field"><span>Médecin</span>
            <select name="doctor" [ngModel]="doctorId" (ngModelChange)="onDoctor($event)">
              <option [ngValue]="null" disabled>Choisir un médecin</option>
              @for (d of doctors(); track d.id) {
                <option [ngValue]="d.id">{{ d.fullName }}{{ d.specialty ? ' – ' + d.specialty : '' }}</option>
              }
            </select>
          </label>
          <label class="field"><span>Date</span>
            <input type="date" name="date" [ngModel]="date" (ngModelChange)="onDate($event)" [min]="today">
          </label>
        </div>

        @if (doctorId != null && date) {
          @if (loadingSlots()) {
            <p class="muted">Recherche des créneaux…</p>
          } @else if (slots().length === 0) {
            <p class="muted">Aucun créneau disponible ce jour-là (cabinet fermé, médecin en congé ou journée complète). Essayez une autre date.</p>
          } @else {
            <div class="slots" role="radiogroup" aria-label="Créneaux disponibles">
              @for (s of slots(); track s) {
                <button type="button" class="slot" role="radio" [attr.aria-checked]="selected() === s"
                        [class.on]="selected() === s" (click)="selected.set(s)">{{ s.substring(11, 16) }}</button>
              }
            </div>
            <label class="field" style="margin-top:1rem"><span>Motif de la visite (facultatif)</span>
              <input name="reason" [(ngModel)]="reason" maxlength="200"></label>
            <button class="btn btn-primary" [disabled]="!selected() || booking()" (click)="book()">
              {{ booking() ? 'Envoi…' : 'Demander ce rendez-vous' }}
            </button>
          }
        }
      </section>

      <h2 style="margin: 2rem 0 .8rem">Historique et rendez-vous à venir</h2>
      @if (mine().length === 0) {
        <div class="empty">Vous n'avez aucun rendez-vous pour le moment.</div>
      } @else {
        <div class="table-wrap">
          <table class="table">
            <thead><tr><th>Date et heure</th><th>Médecin</th><th>Motif</th><th>Statut</th><th></th></tr></thead>
            <tbody>
              @for (a of mine(); track a.id) {
                <tr>
                  <td>{{ a.startTime | date:'EEE d MMM y, HH:mm' }}</td>
                  <td>{{ a.doctorName }}</td>
                  <td>{{ a.reason || '—' }}</td>
                  <td><span class="badge" [class]="'badge st-' + a.status">{{ label(a.status) }}</span></td>
                  <td class="actions">
                    @if (a.cancellable) { <button class="btn btn-small btn-danger" (click)="cancel(a)">Annuler</button> }
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
        <p class="muted note">L'annulation en ligne n'est plus possible peu de temps avant le rendez-vous : appelez alors le cabinet.</p>
      }
    </main>
  `,
  styles: [`
    .bar { display: flex; align-items: center; justify-content: space-between; gap: 1rem; flex-wrap: wrap; background: var(--ink); color: #e8edf3; padding: .8rem clamp(1rem, 4vw, 2.5rem); }
    .brand { display: flex; align-items: center; gap: .6rem; font-family: var(--serif); font-size: 1.1rem; font-weight: 600; }
    .mark { width: 22px; height: 22px; position: relative; }
    .mark::before, .mark::after { content: ""; position: absolute; background: #5fd1b3; border-radius: 2px; }
    .mark::before { left: 8px; top: 0; width: 6px; height: 22px; }
    .mark::after { top: 8px; left: 0; height: 6px; width: 22px; }
    .who { display: flex; align-items: center; gap: .8rem; font-size: .92rem; }
    .page { max-width: 860px; margin: 0 auto; padding: 2rem clamp(1rem, 3vw, 1.6rem) 3rem; }
    .page h1 { margin-bottom: 1.2rem; }
    .book { background: var(--surface); border: 1px solid var(--line); border-left: 3px solid var(--green); border-radius: 8px; padding: 1.2rem 1.4rem; }
    .book h2 { margin-bottom: 1rem; }
    .slots { display: grid; grid-template-columns: repeat(auto-fill, minmax(76px, 1fr)); gap: .5rem; }
    .slot { font: inherit; font-weight: 600; padding: .5rem 0; border: 1px solid #c5cecb; background: #fff; border-radius: 6px; cursor: pointer; }
    .slot:hover { border-color: var(--green); background: var(--green-soft); }
    .slot.on { background: var(--green); border-color: var(--green); color: #fff; }
    .ok { background: var(--green-soft); color: var(--green-dark); border-left: 3px solid var(--green); padding: .6rem .8rem; border-radius: 4px; margin-bottom: 1rem; }
    .note { font-size: .88rem; margin-top: .8rem; }
  `]
})
export class PortalComponent implements OnInit {
  private api = inject(ApiService);
  auth = inject(AuthService);

  today = toDateStr(new Date());
  doctors = signal<Doctor[]>([]);
  mine = signal<PortalAppointment[]>([]);
  slots = signal<string[]>([]);
  selected = signal<string | null>(null);
  loadingSlots = signal(false);
  booking = signal(false);
  message = signal('');
  error = signal('');

  doctorId: number | null = null;
  date = '';
  reason = '';

  ngOnInit() {
    this.api.portalDoctors().subscribe({
      next: d => this.doctors.set(d),
      error: (e: HttpErrorResponse) => this.error.set(errorMessage(e))
    });
    this.loadMine();
  }

  label(s: Status) { return STATUS_LABELS[s]; }

  loadMine() {
    this.api.portalAppointments().subscribe({
      next: list => this.mine.set(list),
      error: (e: HttpErrorResponse) => this.error.set(errorMessage(e))
    });
  }

  onDoctor(id: number | null) { this.doctorId = id; this.loadSlots(); }
  onDate(d: string) { this.date = d; this.loadSlots(); }

  loadSlots() {
    this.selected.set(null);
    this.slots.set([]);
    if (this.doctorId == null || !this.date) { return; }
    this.loadingSlots.set(true);
    this.api.portalAvailability(this.doctorId, this.date).subscribe({
      next: s => { this.slots.set(s); this.loadingSlots.set(false); },
      error: (e: HttpErrorResponse) => { this.loadingSlots.set(false); this.error.set(errorMessage(e)); }
    });
  }

  book() {
    const start = this.selected();
    if (this.doctorId == null || !start) { return; }
    this.booking.set(true);
    this.error.set('');
    this.message.set('');
    this.api.portalBook({ doctorId: this.doctorId, startTime: start, reason: this.reason || null }).subscribe({
      next: a => {
        this.booking.set(false);
        this.reason = '';
        this.message.set(a.status === 'CONFIRMED'
          ? 'Votre rendez-vous est confirmé.'
          : 'Votre demande est enregistrée. Le cabinet va la confirmer et vous en informera.');
        this.loadMine();
        this.loadSlots();
      },
      error: (e: HttpErrorResponse) => {
        this.booking.set(false);
        this.error.set(errorMessage(e));
        this.loadSlots();   // le créneau a peut-être été pris entre-temps
      }
    });
  }

  cancel(a: PortalAppointment) {
    if (!confirm('Annuler ce rendez-vous ?')) { return; }
    this.error.set('');
    this.message.set('');
    this.api.portalCancel(a.id).subscribe({
      next: () => { this.message.set('Votre rendez-vous a été annulé.'); this.loadMine(); this.loadSlots(); },
      error: (e: HttpErrorResponse) => this.error.set(errorMessage(e))
    });
  }
}
