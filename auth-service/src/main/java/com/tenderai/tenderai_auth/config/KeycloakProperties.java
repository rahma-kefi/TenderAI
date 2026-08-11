package com.tenderai.tenderai_auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "tenderai.keycloak")
public record KeycloakProperties(
        String baseUrl,
        String realm,
        String clientId,
        // Client confidentiel unique (tenderai-backend) gérant à la fois le login
        // classique et l'API Admin de Keycloak (via client_credentials).
        String clientSecret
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
