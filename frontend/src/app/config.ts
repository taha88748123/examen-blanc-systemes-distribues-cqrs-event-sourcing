/**
 * Configuration globale du frontend.
 * En Docker, le navigateur accede a la Gateway (8080) et a Keycloak (8180) via localhost.
 */
export const APP_CONFIG = {
  apiUrl: 'http://localhost:8080',
  keycloakUrl: 'http://localhost:8180',
  realm: 'enset-realm',
  clientId: 'enset-frontend',
};
