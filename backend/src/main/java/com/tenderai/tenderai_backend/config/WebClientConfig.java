package com.tenderai.tenderai_backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.client.RestClient;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Value("${tenderai.ia-service.url:http://localhost:8080/ia}")
    private String iaServiceUrl;

    @Value("${tenderai.auth-service.url:http://localhost:8083}")
    private String authServiceUrl;

    // Bean WebClient pour communiquer avec le service IA Python (flux réactif)
    @Bean
    public WebClient iaWebClient() {
        return WebClient.builder()
                .baseUrl(iaServiceUrl)
                .filter((request, next) -> {
                    var auth = SecurityContextHolder.getContext().getAuthentication();
                    if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
                        return next.exchange(org.springframework.web.reactive.function.client.ClientRequest.from(request)
                                .headers(headers -> headers.setBearerAuth(jwt.getTokenValue()))
                                .build());
                    }
                    return next.exchange(request);
                })
                .build();
    }

    // Bean RestClient pour communiquer avec auth-service (appels bloquants simples)
    // Bean RestClient pour communiquer avec auth-service (appels bloquants simples).
    // Relaie le JWT de l'utilisateur courant (Token Relay) : auth-service protege
    // /internal/** avec .authenticated(), donc chaque appel sortant doit porter
    // le meme Authorization: Bearer <token> que la requete entrante recue par le backend.
    @Bean
    public RestClient authServiceRestClient() {
        return RestClient.builder()
                .baseUrl(authServiceUrl)
                .requestInterceptor((request, body, execution) -> {
                    var auth = SecurityContextHolder.getContext().getAuthentication();
                    if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
                        request.getHeaders().setBearerAuth(jwt.getTokenValue());
                    }
                    return execution.execute(request, body);
                })
                .build();
    }
}
