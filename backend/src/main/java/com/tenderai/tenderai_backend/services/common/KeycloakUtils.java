package com.tenderai.tenderai_backend.services.common;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

// Service metier partage entre plusieurs services (ExigenceService, JalonService...) :
// extrait ici pour eviter de dupliquer cette methode dans chaque service qui a besoin
// de savoir "qui" a declenche une action. Un seul endroit a maintenir si la source
// d'identite change un jour (ex: passage d'un autre champ du JWT que le sub).
@Component
public class KeycloakUtils {

    // Recupere le sub (id Keycloak) depuis le JWT valide par Spring Security OAuth2 Resource Server.
    public String idKeycloak(Authentication auth) {
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            return jwt.getSubject();
        }
        return null;
    }
}