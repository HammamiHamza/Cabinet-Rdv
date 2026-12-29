import { HttpErrorResponse } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { errorMessage } from '../core/http-error';
import { Appointment, Dashboard, STATUS_LABELS, Status } from '../core/models';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [DatePipe, RouterLink],
  template: `
    <div class="page-head">
      <div>
        <h1>Bonjour, {{ auth.user()?.fullName }}</h1>
        <p class="muted">{{ today | date:'EEEE d MMMM y' }}@if (scoped) { · vos rendez-vous }</p>
      </div>
      <a class="btn btn-primary" routerLink="/agenda" style="text-decoration:none">Ouvrir l'agenda</a>
    </div>

    @if (error()) { <div class="error" role="alert">{{ error() }}</div> }

    @if (data(); as d) {
      <section class="figures" aria-label="Chiffres clés">
        <div><strong>{{ d.todayAppointments }}</strong><span>rendez-vous aujourd'hui</span></div>
        <div><strong>{{ d.weekAppointments }}</strong><span>cette semaine</span></div>
        <div><strong>{{ d.pending }}</strong><span>à confirmer</span></div>
        <div><strong>{{ d.totalPatients }}</strong><span>patients au dossier</span></div>
      </section>

      <h2 style="margin: 2rem 0 .8rem">Prochains rendez-vous</h2>
      @if (d.upcoming.length === 0) {
        <div class="empty">Aucun rendez-vous à venir. Ouvrez l'agenda pour en planifier un.</div>
      } @else {
        <div class="table-wrap">
          <table class="table">
            <thead><tr><th>Date et heure</th><th>Patient</th><th>Médecin</th><th>Motif</th><th>Statut</th><th></th></tr></thead>
            <tbody>
              @for (a of d.upcoming; track a.id) {
                <tr>
                  <td>{{ a.startTime | date:'EEE d MMM, HH:mm' }}</td>
                  <td><strong>{{ a.patientName }}</strong></td>
                  <td>{{ a.doctorName }}</td>
                  <td>{{ a.reason || '—' }}</td>
                  <td><span class="badge" [class]="'badge st-' + a.status">{{ label(a.status) }}</span></td>
                  <td class="actions">
                    @if (a.status === 'PENDING') {
                      <button class="btn btn-small btn-primary" (click)="change(a, 'CONFIRMED')">Confirmer</button>
                    }
                    <button class="btn btn-small btn-danger" (click)="change(a, 'CANCELLED')">Annuler</button>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
    } @else if (!error()) {
      <p class="muted">Chargement…</p>
    }
  `,
  styles: [`
    .figures { display: grid; grid-template-columns: repeat(auto-fit, minmax(170px, 1fr)); border-top: 2px solid var(--ink); border-bottom: 1px solid var(--line); }
    .figures div { padding: 1rem 1rem 1rem 0; display: flex; flex-direction: column; }
    .figures div + div { padding-left: 1rem; border-left: 1px solid var(--line); }
    .figures strong { font-family: var(--serif); font-size: 2.4rem; line-height: 1.1; }
    .figures span { color: var(--ink-soft); font-size: .9rem; }
  `]
})
export class DashboardComponent implements OnInit {
  private api = inject(ApiService);
  auth = inject(AuthService);
  today = new Date();
  /** Un médecin voit ses propres chiffres ; le secrétariat voit tout le cabinet. */
  scoped = this.auth.user()?.role === 'DOCTOR' && this.auth.user()?.doctorId != null;
  data = signal<Dashboard | null>(null);
  error = signal('');

  ngOnInit() { this.load(); }

  load() {
    this.api.dashboard(this.scoped ? this.auth.user()?.doctorId : null).subscribe({
      next: d => this.data.set(d),
      error: (e: HttpErrorResponse) => this.error.set(errorMessage(e))
    });
  }

  label(s: Status) { return STATUS_LABELS[s]; }

  change(a: Appointment, status: Status) {
    if (status === 'CANCELLED' && !confirm(`Annuler le rendez-vous de ${a.patientName} ?`)) { return; }
    this.api.setStatus(a.id, status).subscribe({
      next: () => this.load(),
      error: (e: HttpErrorResponse) => this.error.set(errorMessage(e))
    });
  }
}
