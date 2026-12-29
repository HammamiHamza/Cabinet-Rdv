import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { AuthService } from './auth.service';
import { authInterceptor } from './auth.interceptor';

describe('authInterceptor', () => {
  let http: HttpClient;
  let controller: HttpTestingController;
  let navigate: jest.SpyInstance;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(withInterceptors([authInterceptor])), provideHttpClientTesting()]
    });
    http = TestBed.inject(HttpClient);
    controller = TestBed.inject(HttpTestingController);
    navigate = jest.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
  });

  afterEach(() => controller.verify());

  it('ajoute le jeton aux requêtes quand on est connecté', () => {
    localStorage.setItem('token', 'abc');
    http.get('/api/patients').subscribe();
    expect(controller.expectOne('/api/patients').request.headers.get('Authorization')).toBe('Bearer abc');
  });

  it('n\'ajoute rien sans jeton', () => {
    http.get('/api/patients').subscribe();
    expect(controller.expectOne('/api/patients').request.headers.has('Authorization')).toBe(false);
  });

  it('déconnecte l\'utilisateur quand la session a expiré (401)', () => {
    localStorage.setItem('token', 'expired');
    http.get('/api/patients').subscribe({ error: () => undefined });
    controller.expectOne('/api/patients').flush({}, { status: 401, statusText: 'Unauthorized' });

    expect(TestBed.inject(AuthService).isLoggedIn()).toBe(false);
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });

  it('ne déconnecte pas pour un mauvais mot de passe', () => {
    localStorage.setItem('token', 'still-valid');
    http.post('/api/auth/login', {}).subscribe({ error: () => undefined });
    controller.expectOne('/api/auth/login').flush({ message: 'E-mail ou mot de passe incorrect.' }, { status: 401, statusText: 'Unauthorized' });

    expect(navigate).not.toHaveBeenCalled();
    expect(localStorage.getItem('token')).toBe('still-valid');
  });
});
