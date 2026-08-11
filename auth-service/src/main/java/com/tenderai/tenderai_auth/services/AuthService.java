package com.tenderai.tenderai_auth.services;

import com.tenderai.tenderai_auth.config.KeycloakProperties;
import com.tenderai.tenderai_auth.dto.KeycloakTokenResponse;
import com.tenderai.tenderai_auth.dto.LoginRequest;
import com.tenderai.tenderai_auth.dto.RefreshRequest;
import com.tenderai.tenderai_auth.dto.TokenResponse;
import com.tenderai.tenderai_auth.exceptions.InvalidCredentialsException;
import com.tenderai.tenderai_auth.exceptions.KeycloakUnavailableException;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Seul composant de tout le systeme TenderAI a communiquer directement
 * avec Keycloak. Le Gateway et Angular ne connaissent que cette classe
 * (via /auth/** sur le Gateway), jamais Keycloak lui-meme.
 */
@Service
public class AuthService {

    private final RestClient keycloakRestClient;
    private final KeycloakProperties properties;

    public AuthService(RestClient keycloakRestClient, KeycloakProperties properties) {
        this.keycloakRestClient = keycloakRestClient;
        this.properties = properties;
    }

    public TokenResponse login(LoginRequest request) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "password");
        form.add("client_id", properties.clientId());
        form.add("client_secret", properties.clientSecret()); // Requis pour un client confidentiel
        form.add("username", request.username());
        form.add("password", request.password());
        return exchange(form);
    }

    public TokenResponse refresh(RefreshRequest request) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "refresh_token");
        form.add("client_id", properties.clientId());
        form.add("client_secret", properties.clientSecret()); // Requis pour un client confidentiel
        form.add("refresh_token", request.refreshToken());
        return exchange(form);
    }

    public void logout(RefreshRequest request) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", properties.clientId());
        form.add("client_secret", properties.clientSecret()); // Requis pour un client confidentiel
        form.add("refresh_token", request.refreshToken());

        String logoutPath = UriComponentsBuilder.fromUriString(properties.logoutUri())
                .toUriString()
                .replace(properties.baseUrl(), "");

        try {
            keycloakRestClient.post()
                    .uri(logoutPath)
                    .body(form)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            throw new KeycloakUnavailableException("Echec de la deconnexion aupres de Keycloak", ex);
        }
    }

    private TokenResponse exchange(MultiValueMap<String, String> form) {
        String tokenPath = properties.tokenUri().replace(properties.baseUrl(), "");
        try {
            KeycloakTokenResponse response = keycloakRestClient.post()
                    .uri(tokenPath)
                    .body(form)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
                        throw new InvalidCredentialsException("Keycloak a rejete la demande de token");
                    })
                    .body(KeycloakTokenResponse.class);

            if (response == null) {
                throw new InvalidCredentialsException("Reponse vide de Keycloak");
            }
            return response.toTokenResponse();
        } catch (InvalidCredentialsException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new KeycloakUnavailableException("Keycloak est injoignable", ex);
        }
    }
}
