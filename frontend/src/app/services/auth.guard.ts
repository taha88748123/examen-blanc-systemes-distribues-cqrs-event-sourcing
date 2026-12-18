import { inject } from '@angular/core';
import { CanActivateFn } from '@angular/router';
import { KeycloakService } from './keycloak.service';

/**
 * Protege les routes necessitant une authentification Keycloak.
 */
export const authGuard: CanActivateFn = () => {
  const keycloak = inject(KeycloakService);
  if (keycloak.authenticated()) {
    return true;
  }
  keycloak.login();
  return false;
};
