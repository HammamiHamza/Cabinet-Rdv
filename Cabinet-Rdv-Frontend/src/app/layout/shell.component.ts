import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <div class="layout">
      <aside class="side">
        <div class="brand">
          <span class="mark" aria-hidden="true"></span>
          <span>Cabinet médical</span>
        </div>
        <nav aria-label="Navigation principale">
          <a routerLink="/tableau-de-bord" routerLinkActive="on">Tableau de bord</a>
          <a routerLink="/agenda" routerLinkActive="on">Agenda</a>
          <a routerLink="/patients" routerLinkActive="on">Patients</a>
          <a routerLink="/medecins" routerLinkActive="on">Médecins</a>
          <a routerLink="/conges" routerLinkActive="on">Congés</a>
        </nav>
        <div class="me">
          <strong>{{ auth.user()?.fullName }}</strong>
          <span>{{ roleLabel() }}</span>
          <button class="out" (click)="auth.logout()">Se déconnecter</button>
        </div>
      </aside>
      <main class="main"><router-outlet /></main>
    </div>
  `,
  styles: [`
    .layout { display: grid; grid-template-columns: 232px 1fr; min-height: 100vh; }
    .side { background: var(--ink); color: #e8edf3; padding: 1.4rem 1rem; display: flex; flex-direction: column; gap: 1.8rem; position: sticky; top: 0; height: 100vh; }
    .brand { display: flex; align-items: center; gap: .65rem; font-family: var(--serif); font-size: 1.15rem; font-weight: 600; }
    .mark { width: 26px; height: 26px; position: relative; flex: none; }
    .mark::before, .mark::after { content: ""; position: absolute; background: #5fd1b3; border-radius: 2px; }
    .mark::before { left: 10px; top: 0; width: 6px; height: 26px; }
    .mark::after { top: 10px; left: 0; height: 6px; width: 26px; }
    nav { display: flex; flex-direction: column; gap: .2rem; }
    nav a { color: #c3ceda; text-decoration: none; padding: .55rem .75rem; border-radius: 6px; border-left: 3px solid transparent; }
    nav a:hover { background: rgba(255,255,255,.07); color: #fff; }
    nav a.on { background: rgba(255,255,255,.1); color: #fff; border-left-color: #5fd1b3; font-weight: 600; }
    .me { margin-top: auto; display: flex; flex-direction: column; gap: .1rem; font-size: .9rem; }
    .me span { color: #9fb0c3; font-size: .82rem; }
    .out { margin-top: .7rem; align-self: flex-start; background: none; border: 1px solid rgba(255,255,255,.3); color: #e8edf3; padding: .35rem .75rem; border-radius: 6px; cursor: pointer; font: inherit; font-size: .85rem; }
    .out:hover { background: rgba(255,255,255,.1); }
    .main { padding: 2rem clamp(1rem, 3vw, 2.6rem); min-width: 0; }
    @media (max-width: 800px) {
      .layout { grid-template-columns: 1fr; }
      .side { position: static; height: auto; flex-direction: row; flex-wrap: wrap; align-items: center; gap: .8rem 1.2rem; padding: .8rem 1rem; }
      nav { flex-direction: row; flex-wrap: wrap; }
      .me { margin-top: 0; margin-left: auto; flex-direction: row; align-items: center; gap: .6rem; }
      .me span, .me strong { display: none; }
      .out { margin: 0; }
    }
  `]
})
export class ShellComponent {
  auth = inject(AuthService);
  roleLabel = computed(() => (this.auth.user()?.role === 'DOCTOR' ? 'Médecin' : 'Secrétariat'));
}
