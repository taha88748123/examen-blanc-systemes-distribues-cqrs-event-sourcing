export function extractError(e: any): string {
  if (!e) {
    return 'Erreur inconnue';
  }
  if (e.status === 0) {
    return 'Impossible de joindre la Gateway (http://localhost:8080). Verifiez que les services sont demarres.';
  }
  if (e.status === 401) {
    return 'Authentification requise : connectez-vous avec Keycloak.';
  }
  if (e.status === 403) {
    return 'Acces refuse : le role ADMIN est requis pour cette operation.';
  }
  return e?.error?.detail || e?.error?.message || e?.error?.title || e?.message || 'Erreur serveur';
}
