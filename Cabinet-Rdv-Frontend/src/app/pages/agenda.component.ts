import { HttpErrorResponse } from '@angular/common/http';
import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { DAY_NAMES, addDays, clock, minutesOf, startOfWeek, toDateStr, toLocalIso } from '../core/dates';
import { errorMessage } from '../core/http-error';
import { AgendaConfig, Appointment, Doctor, Patient, STATUS_LABELS, Status, TimeOff } from '../core/models';

interface Block { a: Appointment; col: number; row: number; span: number; }

@Component({
  selector: 'app-agenda',
  standalone: true,
  imports: [FormsModule, DatePipe, RouterLink],
  template: `
    <div class="page-head">
      <h1>Agenda</h1>
      <div class="nav">
        <select class="docsel" aria-label="Médecin" [ngModel]="doctorId()" (ngModelChange)="selectDoctor($event)" name="doctor">
          @for (d of doctors(); track d.id) { <option [ngValue]="d.id">{{ d.fullName }}</option> }
        </select>
        <button class="btn" (click)="shift(-1)" aria-label="Semaine précédente">‹</button>
        <button class="btn" (click)="goToday()">Aujourd'hui</button>
        <button class="btn" (click)="shift(1)" aria-label="Semaine suivante">›</button>
        <span class="range">{{ weekStart() | date:'d MMM' }} au {{ weekEnd() | date:'d MMM y' }}</span>
      </div>
    </div>

    @if (error()) { <div class="error" role="alert">{{ error() }}</div> }

    @if (ready() && doctors().length === 0) {
      <div class="empty">Aucun médecin actif. <a routerLink="/medecins">Ajoutez un médecin</a> pour commencer à planifier.</div>
    } @else if (config() && doctorId() != null) {
      <p class="legend muted">
        Cliquez sur un créneau libre pour planifier un rendez-vous.
        <span class="badge st-PENDING">À confirmer</span>
        <span class="badge st-CONFIRMED">Confirmé</span>
        <span class="badge st-DONE">Terminé</span>
        <span class="badge leave-badge">Congé</span>
      </p>
      <div class="scroll">
        <div class="grid"
             [style.grid-template-columns]="'60px repeat(' + days().length + ', minmax(128px, 1fr))'"
             [style.grid-template-rows]="'auto repeat(' + slots().length + ', 46px)'">
          <div class="corner" style="grid-row: 1; grid-column: 1"></div>
          @for (d of days(); track d.getTime(); let i = $index) {
            <div class="dayhead" [class.today]="isToday(d)" [class.leave]="isLeave(d)" [style.grid-column]="i + 2" style="grid-row: 1">
              {{ d | date:'EEE d MMM' }}
              @if (isLeave(d)) { <small>En congé</small> }
            </div>
          }
          @for (m of slots(); track m; let r = $index) {
            <div class="time" [style.grid-row]="r + 2" style="grid-column: 1">{{ clock(m) }}</div>
            @for (d of days(); track d.getTime(); let c = $index) {
              <button class="cell" [class.leave]="isLeave(d)" [style.grid-row]="r + 2" [style.grid-column]="c + 2"
                      [disabled]="isPast(d, m) || isLeave(d)" (click)="openNew(d, m)"
                      [attr.aria-label]="'Nouveau rendez-vous le ' + dateLabel(d) + ' à ' + clock(m)"></button>
            }
          }
          @for (b of blocks(); track b.a.id) {
            <button class="appt" [class]="'appt st-' + b.a.status"
                    [style.grid-row]="(b.row + 2) + ' / span ' + b.span" [style.grid-column]="b.col + 2"
                    (click)="openEdit(b.a)">
              <strong>{{ b.a.patientName }}</strong>
              <span>{{ hhmm(b.a.startTime) }} – {{ hhmm(b.a.endTime) }}</span>
              @if (b.a.reason) { <span class="why">{{ b.a.reason }}</span> }
            </button>
          }
        </div>
      </div>
    } @else if (!error()) {
      <p class="muted">Chargement de l'agenda…</p>
    }

    @if (modal()) {
      <div class="backdrop" (click)="close()">
        <form class="modal" #f="ngForm" (ngSubmit)="save()" (click)="$event.stopPropagation()" role="dialog" aria-modal="true" aria-label="Rendez-vous">
          <h2>{{ editingId ? 'Modifier le rendez-vous' : 'Nouveau rendez-vous' }}</h2>
          @if (formError()) { <div class="error" role="alert">{{ formError() }}</div> }

          @if (patients().length === 0) {
            <div class="error">Aucun patient enregistré. <a routerLink="/patients" (click)="close()">Ajoutez d'abord un patient</a>.</div>
          }

          <label class="field"><span>Patient</span>
            <select name="patientId" [(ngModel)]="form.patientId" required>
              <option [ngValue]="null" disabled>Choisir un patient</option>
              @for (p of patients(); track p.id) {
                <option [ngValue]="p.id">{{ p.lastName }} {{ p.firstName }}</option>
              }
            </select>
          </label>
          <label class="field"><span>Médecin</span>
            <select name="doctorId" [(ngModel)]="form.doctorId" required>
              @for (d of doctors(); track d.id) { <option [ngValue]="d.id">{{ d.fullName }}</option> }
            </select>
          </label>
          <div class="row">
            <label class="field"><span>Date</span><input type="date" name="date" [(ngModel)]="form.date" required></label>
            <label class="field"><span>Heure</span><input type="time" name="time" [(ngModel)]="form.time" required [step]="stepSeconds()"></label>
          </div>
          <div class="row">
            <label class="field"><span>Durée</span>
              <select name="duration" [(ngModel)]="form.duration">
                @for (n of durations(); track n) { <option [ngValue]="n">{{ n }} min</option> }
              </select>
            </label>
            @if (editingId) {
              <label class="field"><span>Statut</span>
                <select name="status" [(ngModel)]="form.status">
                  @for (s of statuses; track s) { <option [ngValue]="s">{{ label(s) }}</option> }
                </select>
              </label>
            }
          </div>
          <label class="field"><span>Motif de la visite</span><input name="reason" [(ngModel)]="form.reason" maxlength="200"></label>
          <label class="field"><span>Notes</span><textarea name="notes" [(ngModel)]="form.notes" maxlength="1000"></textarea></label>
          @if (reminderSentAt) {
            <p class="muted reminder">Rappel envoyé au patient le {{ reminderSentAt | date:'d MMM y, HH:mm' }}.</p>
          } @else if (editingId && form.status === 'CONFIRMED') {
            <p class="muted reminder">Le rappel partira automatiquement avant le rendez-vous.</p>
          }

          <div class="modal-actions">
            @if (editingId) {
              <button type="button" class="btn btn-danger spacer" (click)="remove()">Supprimer</button>
            }
            <button type="button" class="btn" (click)="close()">Fermer</button>
            <button class="btn btn-primary" [disabled]="f.invalid || saving()">{{ saving() ? 'Enregistrement…' : 'Enregistrer' }}</button>
          </div>
        </form>
      </div>
    }
  `,
  styles: [`
    .nav { display: flex; align-items: center; gap: .5rem; flex-wrap: wrap; }
    .docsel { width: auto; min-width: 200px; font-weight: 600; }
    .range { margin-left: .5rem; font-family: var(--serif); font-size: 1.05rem; }
    .legend { display: flex; gap: .5rem; align-items: center; flex-wrap: wrap; margin-bottom: .8rem; font-size: .9rem; }
    .leave-badge { background: #e7e9ee; color: #51586a; }
    .reminder { font-size: .88rem; margin-top: -.3rem; }
    .scroll { overflow-x: auto; border: 1px solid var(--line); border-radius: 8px; background: var(--surface); }
    .grid { display: grid; min-width: 760px; }
    .corner, .dayhead { position: sticky; top: 0; background: #eef2f0; border-bottom: 2px solid var(--ink); z-index: 3; }
    .dayhead { padding: .6rem .5rem; font-weight: 600; text-align: center; text-transform: capitalize; border-left: 1px solid var(--line); display: flex; flex-direction: column; }
    .dayhead small { font-weight: 500; font-size: .78rem; color: #51586a; }
    .dayhead.today { background: var(--green-soft); color: var(--green-dark); }
    .dayhead.leave { background: #e7e9ee; }
    .time { font-family: var(--serif); font-size: .82rem; color: var(--ink-soft); text-align: right; padding: .25rem .5rem 0 0; border-top: 1px solid var(--line); }
    .cell { border: 0; border-top: 1px solid var(--line); border-left: 1px solid var(--line); background: transparent; cursor: pointer; padding: 0; }
    .cell:hover:not(:disabled) { background: var(--green-soft); }
    .cell:disabled { cursor: default; background: repeating-linear-gradient(135deg, transparent 0 6px, rgba(20,35,59,.035) 6px 12px); }
    .cell.leave:disabled { background: repeating-linear-gradient(135deg, #e7e9ee 0 6px, #f0f1f5 6px 12px); }
    .appt { z-index: 2; margin: 2px 3px; padding: .3rem .5rem; border: 0; border-left: 4px solid currentColor; border-radius: 4px; text-align: left; cursor: pointer; font: inherit; font-size: .82rem; display: flex; flex-direction: column; gap: 0; overflow: hidden; line-height: 1.3; }
    .appt strong { font-size: .86rem; }
    .appt .why { opacity: .85; }
    .appt:hover { filter: brightness(.96); box-shadow: 0 1px 4px rgba(20,35,59,.25); }
  `]
})
export class AgendaComponent implements OnInit {
  private api = inject(ApiService);
  private auth = inject(AuthService);

  config = signal<AgendaConfig | null>(null);
  doctors = signal<Doctor[]>([]);
  doctorId = signal<number | null>(null);
  ready = signal(false);
  weekStart = signal(startOfWeek(new Date()));
  appointments = signal<Appointment[]>([]);
  leaves = signal<TimeOff[]>([]);
  patients = signal<Patient[]>([]);
  error = signal('');

  modal = signal(false);
  saving = signal(false);
  formError = signal('');
  editingId: number | null = null;
  reminderSentAt: string | null = null;
  statuses: Status[] = ['PENDING', 'CONFIRMED', 'DONE', 'CANCELLED'];
  form = this.blankForm();

  clock = clock;
  weekEnd = computed(() => addDays(this.weekStart(), 6));

  days = computed(() => {
    const c = this.config();
    if (!c) { return []; }
    return Array.from({ length: 7 }, (_, i) => addDays(this.weekStart(), i))
      .filter(d => c.workingDays.includes(DAY_NAMES[d.getDay()]));
  });

  slots = computed(() => {
    const c = this.config();
    const out: number[] = [];
    if (!c) { return out; }
    for (let m = c.startHour * 60; m + c.slotMinutes <= c.endHour * 60; m += c.slotMinutes) { out.push(m); }
    return out;
  });

  blocks = computed<Block[]>(() => {
    const c = this.config();
    if (!c) { return []; }
    const dayKeys = this.days().map(toDateStr);
    return this.appointments()
      .filter(a => a.status !== 'CANCELLED')
      .map(a => {
        const s = minutesOf(a.startTime);
        const e = minutesOf(a.endTime);
        return {
          a,
          col: dayKeys.indexOf(a.startTime.substring(0, 10)),
          row: Math.floor((s - c.startHour * 60) / c.slotMinutes),
          span: Math.max(1, Math.ceil((e - s) / c.slotMinutes))
        };
      })
      .filter(b => b.col >= 0 && b.row >= 0);
  });

  ngOnInit() {
    forkJoin({
      config: this.api.agendaConfig(),
      doctors: this.api.doctors(),
      patients: this.api.patients()
    }).subscribe({
      next: ({ config, doctors, patients }) => {
        const active = doctors.filter(d => d.active);
        this.config.set(config);
        this.doctors.set(active);
        this.patients.set(patients);
        // Un médecin ouvre son propre agenda ; le secrétariat commence par le premier médecin.
        const own = this.auth.user()?.doctorId;
        this.doctorId.set(active.find(d => d.id === own)?.id ?? active[0]?.id ?? null);
        this.ready.set(true);
        this.load();
      },
      error: (e: HttpErrorResponse) => this.error.set(errorMessage(e))
    });
  }

  load() {
    const doctorId = this.doctorId();
    if (doctorId == null) { return; }
    const from = this.weekStart();
    this.api.appointments(toLocalIso(from), toLocalIso(addDays(from, 7)), doctorId).subscribe({
      next: list => { this.appointments.set(list); this.error.set(''); },
      error: (e: HttpErrorResponse) => this.error.set(errorMessage(e))
    });
    this.api.timeOff(doctorId, toDateStr(from), toDateStr(addDays(from, 6))).subscribe({
      next: list => this.leaves.set(list),
      error: (e: HttpErrorResponse) => this.error.set(errorMessage(e))
    });
  }

  selectDoctor(id: number) { this.doctorId.set(id); this.load(); }
  shift(weeks: number) { this.weekStart.set(addDays(this.weekStart(), weeks * 7)); this.load(); }
  goToday() { this.weekStart.set(startOfWeek(new Date())); this.load(); }

  isToday(d: Date) { return toDateStr(d) === toDateStr(new Date()); }
  isLeave(d: Date) {
    const key = toDateStr(d);
    return this.leaves().some(l => l.startDate <= key && l.endDate >= key);
  }
  isPast(d: Date, minutes: number) { return new Date(d.getFullYear(), d.getMonth(), d.getDate(), 0, minutes) < new Date(); }
  hhmm(iso: string) { return iso.substring(11, 16); }
  dateLabel(d: Date) { return d.toLocaleDateString('fr-FR', { weekday: 'long', day: 'numeric', month: 'long' }); }
  label(s: Status) { return STATUS_LABELS[s]; }
  stepSeconds() { return (this.config()?.slotMinutes ?? 30) * 60; }

  durations() {
    return [...new Set([15, 30, 45, 60, 90, this.form.duration])].sort((a, b) => a - b);
  }

  private blankForm() {
    return {
      patientId: null as number | null,
      doctorId: null as number | null,
      date: '', time: '', duration: 30,
      reason: '', notes: '', status: 'PENDING' as Status
    };
  }

  openNew(d: Date, minutes: number) {
    this.editingId = null;
    this.reminderSentAt = null;
    this.form = {
      ...this.blankForm(),
      doctorId: this.doctorId(),
      date: toDateStr(d), time: clock(minutes),
      duration: this.config()?.slotMinutes ?? 30
    };
    this.formError.set('');
    this.modal.set(true);
  }

  openEdit(a: Appointment) {
    this.editingId = a.id;
    this.reminderSentAt = a.reminderSentAt ?? null;
    this.form = {
      patientId: a.patientId,
      doctorId: a.doctorId,
      date: a.startTime.substring(0, 10),
      time: a.startTime.substring(11, 16),
      duration: minutesOf(a.endTime) - minutesOf(a.startTime),
      reason: a.reason ?? '',
      notes: a.notes ?? '',
      status: a.status
    };
    this.formError.set('');
    this.modal.set(true);
  }

  close() { this.modal.set(false); }

  save() {
    const f = this.form;
    if (f.patientId == null || f.doctorId == null) { return; }
    this.saving.set(true);
    this.formError.set('');
    this.api.saveAppointment(this.editingId, {
      patientId: f.patientId,
      doctorId: f.doctorId,
      startTime: `${f.date}T${f.time.substring(0, 5)}:00`,
      durationMinutes: f.duration,
      reason: f.reason || null,
      notes: f.notes || null,
      status: this.editingId ? f.status : undefined
    }).subscribe({
      next: () => {
        this.saving.set(false);
        this.close();
        // Si le rendez-vous a été déplacé chez un autre médecin, on suit son agenda.
        if (f.doctorId !== this.doctorId()) { this.doctorId.set(f.doctorId); }
        this.load();
      },
      error: (e: HttpErrorResponse) => { this.saving.set(false); this.formError.set(errorMessage(e)); }
    });
  }

  remove() {
    if (this.editingId == null || !confirm('Supprimer définitivement ce rendez-vous ?')) { return; }
    this.api.deleteAppointment(this.editingId).subscribe({
      next: () => { this.close(); this.load(); },
      error: (e: HttpErrorResponse) => this.formError.set(errorMessage(e))
    });
  }
}
