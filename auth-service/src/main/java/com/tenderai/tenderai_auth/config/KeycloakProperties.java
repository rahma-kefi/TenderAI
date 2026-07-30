package com.tenderai.tenderai_auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "tenderai.keycloak")
public record KeycloakProperties(String baseUrl, String realm, String clientId) {

    public String tokenUri() {
        return baseUrl + "/realms/" + realm + "/protocol/openid-connect/token";
    }

    public String logoutUri() {
        return baseUrl + "/realms/" + realm + "/protocol/openid-connect/logout";
    }
}
