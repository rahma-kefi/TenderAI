/**
 * Modèles d'authentification côté Frontend.
 * Aucune dépendance Keycloak : le frontend ne parle qu'au Gateway (→ auth-service).
 */

/**
 * Réponse renvoyée par auth-service (POST /auth/login et /auth/refresh).
 * Correspond au record TokenResponse.java côté Java.
 */
export interface TokenResponse {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
  tokenType: string;
}

/**
 * Sous-ensemble du payload JWT Keycloak utilisé par le frontend.
 * Décodé manuellement depuis le JWT – aucune lib externe nécessaire.
 */
export interface JwtPayload {
  sub: string;
  preferred_username: string;
  email?: string;
  given_name?: string;
  family_name?: string;
  realm_access?: {
    roles: string[];
  };
  exp: number;
  iat: number;
}
