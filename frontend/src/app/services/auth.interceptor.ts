import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { KeycloakService } from './keycloak.service';

/**
 * Ajoute le header Authorization: Bearer <access_token> a chaque requete HTTP
 * lorsque l'utilisateur est authentifie (rafraichit le token si necessaire).
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const keycloak = inject(KeycloakService);
  if (!keycloak.authenticated()) {
    return next(req);
  }
  return from(keycloak.updateToken()).pipe(
    switchMap((token) => {
      if (!token) {
        return next(req);
      }
      return next(req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }));
    })
  );
};
