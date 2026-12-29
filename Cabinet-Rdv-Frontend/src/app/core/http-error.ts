import { HttpErrorResponse } from '@angular/common/http';

export function errorMessage(e: HttpErrorResponse): string {
  if (e.status === 0) {
    return 'Le serveur ne répond pas. Vérifiez que le backend est démarré.';
  }
  return e.error?.message ?? 'Une erreur est survenue.';
}
