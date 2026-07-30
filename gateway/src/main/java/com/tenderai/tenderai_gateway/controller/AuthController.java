package com.tenderai.tenderai_gateway.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/me")
public class AuthController {

    @GetMapping
    public Map<String, Object> getCurrentUser(@AuthenticationPrincipal OidcUser oidcUser) {
        Map<String, Object> userInfo = new HashMap<>();
        if (oidcUser != null) {
            userInfo.put("username", oidcUser.getPreferredUsername());
            userInfo.put("email", oidcUser.getEmail());
            // Extraction des rôles de realm_access.roles
            Map<String, Object> realmAccess = oidcUser.getClaim("realm_access");
            if (realmAccess != null && realmAccess.containsKey("roles")) {
                userInfo.put("roles", realmAccess.get("roles"));
            } else {
                userInfo.put("roles", List.of());
            }
        }
        return userInfo;
    }
}
