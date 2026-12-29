import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  let service: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('n\'est pas connecté au départ', () => {
    expect(service.isLoggedIn()).toBe(false);
    expect(service.user()).toBeNull();
  });

  it('enregistre le jeton et le profil après une connexion', () => {
    service.login('secretaire@cabinet.tn', 'Secret123!').subscribe();
    const req = http.expectOne('/api/auth/login');
    expect(req.request.body).toEqual({ email: 'secretaire@cabinet.tn', password: 'Secret123!' });
    req.flush({ token: 'abc', fullName: 'Sonia Trabelsi', role: 'SECRETARY', doctorId: null });

    expect(service.isLoggedIn()).toBe(true);
    expect(service.token).toBe('abc');
    expect(service.user()?.fullName).toBe('Sonia Trabelsi');
    expect(service.isPatient()).toBe(false);
    expect(service.homePath()).toBe('/tableau-de-bord');
  });

  it('envoie un patient vers son espace', () => {
    service.login('p@example.tn', 'Patient123!').subscribe();
    http.expectOne('/api/auth/login').flush({ token: 't', fullName: 'Mohamed Gharbi', role: 'PATIENT', doctorId: null });

    expect(service.isPatient()).toBe(true);
    expect(service.homePath()).toBe('/espace-patient');
  });

  it('connecte directement un patient qui vient de s\'inscrire', () => {
    service.register({ firstName: 'Karim', lastName: 'Jlassi', phone: '50 555 666', email: 'k@example.tn', password: 'MotDePasse1' }).subscribe();
    http.expectOne('/api/public/register').flush({ token: 'new', fullName: 'Karim Jlassi', role: 'PATIENT', doctorId: null });

    expect(service.token).toBe('new');
    expect(service.isPatient()).toBe(true);
  });

  it('retient le médecin associé à un compte médecin', () => {
    service.login('medecin@cabinet.tn', 'Medecin123!').subscribe();
    http.expectOne('/api/auth/login').flush({ token: 't', fullName: 'Dr. Ben Salah', role: 'DOCTOR', doctorId: 7 });

    expect(service.user()?.doctorId).toBe(7);
  });

  it('efface la session à la déconnexion et revient à la page de connexion', () => {
    const navigate = jest.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    service.login('a@b.tn', 'x').subscribe();
    http.expectOne('/api/auth/login').flush({ token: 't', fullName: 'A', role: 'DOCTOR', doctorId: 1 });

    service.logout();

    expect(service.isLoggedIn()).toBe(false);
    expect(localStorage.getItem('user')).toBeNull();
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });
});
