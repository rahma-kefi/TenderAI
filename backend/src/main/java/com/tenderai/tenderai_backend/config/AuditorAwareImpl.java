package com.tenderai.tenderai_backend.config;

import org.springframework.data.domain.AuditorAware;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Optional;

// Fournit "qui" a l'infrastructure d'audit de Spring Data JPA (@CreatedBy,
// @LastModifiedBy, AuditingEntityListener). Lit le sub du JWT valide par
// Spring Security OAuth2 Resource Server (meme source que idKeycloak() dans
// les services existants), avec repli sur "SYSTEM" pour les traitements
// non lies a une requete utilisateur (ex: pipeline d'extraction IA).
@Component("auditorProvider")
public class AuditorAwareImpl implements AuditorAware<String> {

    @Override
    public Optional<String> getCurrentAuditor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            return Optional.of(jwt.getSubject());
        }
        return Optional.of("SYSTEM");
    }
}