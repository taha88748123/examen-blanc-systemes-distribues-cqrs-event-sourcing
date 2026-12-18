import { Injectable, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { APP_CONFIG } from '../config';

/**
 * Service d'authentification OAuth2/OIDC base sur Keycloak (client public "enset-frontend", PKCE S256).
 */
@Injectable({ providedIn: 'root' })
export class KeycloakService {
  private readonly keycloak = new Keycloak({
    url: APP_CONFIG.keycloakUrl,
    realm: APP_CONFIG.realm,
    clientId: APP_CONFIG.clientId,
  });

  readonly authenticated = signal(false);
  readonly username = signal('');
  readonly roles = signal<string[]>([]);
  readonly initialized = signal(false);
  readonly error = signal<string | null>(null);

  async init(): Promise<void> {
    try {
      const isAuthenticated = await this.keycloak.init({
        onLoad: 'check-sso',
        pkceMethod: 'S256',
        checkLoginIframe: false,
      });
      this.updateState(isAuthenticated);

      this.keycloak.onAuthSuccess = () => this.updateState(true);
      this.keycloak.onAuthRefreshSuccess = () => this.updateState(true);
      this.keycloak.onAuthLogout = () => this.updateState(false);
      this.keycloak.onTokenExpired = () => {
        this.keycloak
          .updateToken(30)
          .then(() => this.updateState(true))
          .catch(() => this.logout());
      };
    } catch (e) {
      console.error('Initialisation Keycloak impossible', e);
      this.error.set('Keycloak est indisponible (verifiez http://localhost:8180)');
    } finally {
      this.initialized.set(true);
    }
  }

  private updateState(isAuthenticated: boolean): void {
    this.authenticated.set(isAuthenticated);
    const parsed: any = this.keycloak.tokenParsed;
    this.username.set(parsed?.preferred_username ?? '');
    this.roles.set(parsed?.realm_access?.roles ?? []);
  }

  login(): void {
    this.keycloak.login({ redirectUri: window.location.origin });
  }

  logout(): void {
    this.keycloak.logout({ redirectUri: window.location.origin });
  }

  async updateToken(): Promise<string | undefined> {
    if (!this.authenticated()) {
      return undefined;
    }
    try {
      await this.keycloak.updateToken(30);
      this.updateState(true);
    } catch {
      this.updateState(false);
    }
    return this.keycloak.token;
  }

  get token(): string | undefined {
    return this.keycloak.token;
  }

  hasRole(role: string): boolean {
    return this.roles().includes(role);
  }

  isAdmin(): boolean {
    return this.hasRole('ADMIN');
  }
}
