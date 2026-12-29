import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import { LoginResponse, RegisterRequest, Role } from './models';

export interface SessionUser { fullName: string; role: Role; doctorId: number | null; }

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);

  private _user = signal<SessionUser | null>(this.readUser());
  readonly user = this._user.asReadonly();

  get token(): string | null {
    return localStorage.getItem('token');
  }

  isLoggedIn(): boolean {
    return !!this.token;
  }

  isPatient(): boolean {
    return this._user()?.role === 'PATIENT';
  }

  /** Page d'accueil selon le rôle : le patient va sur son espace, le personnel sur le tableau de bord. */
  homePath(): string {
    return this.isPatient() ? '/espace-patient' : '/tableau-de-bord';
  }

  login(email: string, password: string) {
    return this.http.post<LoginResponse>('/api/auth/login', { email, password }).pipe(tap(r => this.store(r)));
  }

  register(request: RegisterRequest) {
    return this.http.post<LoginResponse>('/api/public/register', request).pipe(tap(r => this.store(r)));
  }

  logout(): void {
    localStorage.removeItem('token');
    localStorage.removeItem('user');
    this._user.set(null);
    this.router.navigate(['/login']);
  }

  private store(r: LoginResponse): void {
    const user: SessionUser = { fullName: r.fullName, role: r.role, doctorId: r.doctorId ?? null };
    localStorage.setItem('token', r.token);
    localStorage.setItem('user', JSON.stringify(user));
    this._user.set(user);
  }

  private readUser(): SessionUser | null {
    try {
      return JSON.parse(localStorage.getItem('user') ?? 'null');
    } catch {
      return null;
    }
  }
}
