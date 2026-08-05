package com.tenderai.tenderai_backend.config;

import org.springframework.data.domain.AuditorAware;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Optional;

// Fournit "qui" a l'infrastructure d'audit de Spring Data JPA (@CreatedBy,
// @LastModifiedBy, AuditingEntityListener). Lit le username du JWT valide par
// Spring Security OAuth2 Resource Server avec repli sur "SYSTEM" pour les traitements
// non lies a une requete utilisateur (ex: pipeline d'extraction IA).
@Component("auditorProvider")
public class AuditorAwareImpl implements AuditorAware<String> {

    @Override
    public Optional<String> getCurrentAuditor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            String username = jwt.getClaimAsString("preferred_username");
            // Sécurité : si le username est absent pour une raison X, on évite le NPE et on met SYSTEM
            return Optional.ofNullable(username).or(() -> Optional.of("SYSTEM"));
        }
        return Optional.of("SYSTEM");
    }
}


