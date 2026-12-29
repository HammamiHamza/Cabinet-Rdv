import { HttpErrorResponse } from '@angular/common/http';
import { errorMessage } from './http-error';

describe('errorMessage', () => {
  it('affiche le message envoyé par le serveur', () => {
    const e = new HttpErrorResponse({ status: 409, error: { message: 'Ce créneau est déjà occupé par un autre rendez-vous.' } });
    expect(errorMessage(e)).toBe('Ce créneau est déjà occupé par un autre rendez-vous.');
  });

  it('explique que le serveur est injoignable', () => {
    expect(errorMessage(new HttpErrorResponse({ status: 0 }))).toContain('Le serveur ne répond pas');
  });

  it('retombe sur un message générique', () => {
    expect(errorMessage(new HttpErrorResponse({ status: 500 }))).toBe('Une erreur est survenue.');
  });
});
