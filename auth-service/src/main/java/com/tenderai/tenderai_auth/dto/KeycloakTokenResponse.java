package com.tenderai.tenderai_auth.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Reflete exactement la reponse JSON de l'endpoint token de Keycloak.
 * Usage interne uniquement : jamais renvoye tel quel au frontend.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record KeycloakTokenResponse(
        @JsonProperty("access_token") String accessToken,
        @JsonProperty("refresh_token") String refreshToken,
        @JsonProperty("expires_in") long expiresIn,
        @JsonProperty("token_type") String tokenType
) {
    public TokenResponse toTokenResponse() {
        return new TokenResponse(accessToken, refreshToken, expiresIn, tokenType);
    }
}
