
export interface TokenResponse {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
  tokenType: string;
}

/**
 * Sous-ensemble du payload JWT Keycloak utilisé par le frontend.
 * Décodé manuellement depuis le JWT*/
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
