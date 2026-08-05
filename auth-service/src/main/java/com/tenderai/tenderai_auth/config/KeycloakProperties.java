package com.tenderai.tenderai_auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "tenderai.keycloak")
public record KeycloakProperties(
        String baseUrl,
        String realm,
        String clientId,
        // Client confidentiel avec compte de service (roles realm-management :
        // manage-users) : utilise UNIQUEMENT pour la creation de comptes suite
        // a l'approbation d'une demande d'inscription. Jamais utilise pour le
        // login normal (qui reste sur clientId, public, ci-dessus).
        String adminClientId,
        String adminClientSecret
) {

    public String tokenUri() {
        return baseUrl + "/realms/" + realm + "/protocol/openid-connect/token";
    }

    public String logoutUri() {
        return baseUrl + "/realms/" + realm + "/protocol/openid-connect/logout";
    }

    public String adminUsersUri() {
        return baseUrl + "/admin/realms/" + realm + "/users";
    }

    public String adminRealmRoleUri(String roleName) {
        return baseUrl + "/admin/realms/" + realm + "/roles/" + roleName;
    }
}
