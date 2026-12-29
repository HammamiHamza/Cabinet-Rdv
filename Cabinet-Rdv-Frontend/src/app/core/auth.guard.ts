import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/** Pages du cabinet : réservées au personnel (médecins, secrétariat). */
export const staffGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (!auth.isLoggedIn()) { return router.createUrlTree(['/login']); }
  return auth.isPatient() ? router.createUrlTree(['/espace-patient']) : true;
};

/** Espace patient : réservé aux patients connectés. */
export const patientGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (!auth.isLoggedIn()) { return router.createUrlTree(['/login']); }
  return auth.isPatient() ? true : router.createUrlTree(['/tableau-de-bord']);
};
