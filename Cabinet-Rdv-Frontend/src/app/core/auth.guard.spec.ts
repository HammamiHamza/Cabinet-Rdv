import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { patientGuard, staffGuard } from './auth.guard';

describe('guards', () => {
  const run = (guard: typeof staffGuard) =>
    TestBed.runInInjectionContext(() => guard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot));

  const path = (result: unknown) => TestBed.inject(Router).serializeUrl(result as UrlTree);

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({ providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()] });
  });

  const signIn = (role: string) => {
    localStorage.setItem('token', 't');
    localStorage.setItem('user', JSON.stringify({ fullName: 'Test', role, doctorId: null }));
  };

  it('renvoie un visiteur non connecté vers la connexion', () => {
    expect(path(run(staffGuard))).toBe('/login');
    expect(path(run(patientGuard))).toBe('/login');
  });

  it('laisse entrer le personnel dans les pages du cabinet', () => {
    signIn('SECRETARY');
    expect(run(staffGuard)).toBe(true);
    expect(path(run(patientGuard))).toBe('/tableau-de-bord');
  });

  it('garde les patients dans leur espace', () => {
    signIn('PATIENT');
    expect(path(run(staffGuard))).toBe('/espace-patient');
    expect(run(patientGuard)).toBe(true);
  });
});
