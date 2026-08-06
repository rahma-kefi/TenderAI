package com.tenderai.tenderai_gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Configuration de la sécurité du Gateway TenderAI.
 *
 * Responsabilités :
 *  - Validation des JWT Keycloak (defense en profondeur avant le Backend)
 *  - Configuration CORS pour autoriser le Frontend Angular
 *  - Exposition des endpoints de santé sans authentification
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        // Permettre spécifiquement la soumission publique du formulaire d'inscription
                        .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/demande-inscription/").permitAll()
                        // Seules les vraies routes API exigent un JWT valide
                        .requestMatchers("/api/**", "/ia/**").authenticated()
                        // Tout le reste est public : santé, fallbacks, /auth/** (login),
                        // et surtout la coquille Angular elle-même (/, /**) qui doit
                        // pouvoir se charger sans token avant même que l'utilisateur se connecte
                        .anyRequest().permitAll())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> {}));
        return http.build();
    }

    /**
     * Configuration CORS centralisée au niveau du Gateway.
     * Le Frontend Angular (:4200) est la seule origine autorisée.
     */
    @Bean
    public UrlBasedCorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:4200"));  //la seule adresse autorise
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);  //appliquer a toute les url qui existent dans le gateway
        return source;
    }
}